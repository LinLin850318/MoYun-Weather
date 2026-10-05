package com.moyun.weather.dlam.ui.weather.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin
import kotlin.random.Random

/**
 * OpenGL ES 天气渲染器（墨云天气自研真实天空引擎）
 *
 * 采用 GL_POINTS 点精灵粒子体系渲染云、雨、雪、星、月。
 * 相比早期实现，本版为每个粒子引入 **随机旋转** 与 **深度** 两个属性：
 * - 随机旋转：破除规整的同心圆观感，还原真实云体/雨条的随机取向
 * - 深度：驱动视差运动（远景更慢更小）与空气透视雾化（远景更淡更蓝）
 *
 * 着色器侧的物理渲染近似（FBM 域扭曲云、消光抖动、六段光照分层、米氏光晕）
 * 见 [WeatherShaders]。
 */
class WeatherGLRenderer : GLSurfaceView.Renderer {

    enum class WeatherType {
        SUNNY, CLOUDY, OVERCAST, RAIN, SNOW, THUNDER, FOG, HAZE, WIND, SAND
    }

    @Volatile
    var weatherType: WeatherType = WeatherType.CLOUDY
    @Volatile
    var isNight: Boolean = false
    @Volatile
    var speedMultiplier: Float = 1f

    private var startTime = 0L
    private var width = 1f
    private var height = 1f

    // 着色器程序
    private var skyProgram = 0
    private var rainProgram = 0
    private var cloudProgram = 0
    private var snowProgram = 0
    private var starProgram = 0
    private var sunProgram = 0

    // 顶点缓冲
    private lateinit var skyVertices: FloatBuffer
    private lateinit var rainVertices: FloatBuffer
    private lateinit var cloudVertices: FloatBuffer
    private lateinit var snowVertices: FloatBuffer
    private lateinit var starVertices: FloatBuffer

    // 粒子数量：云采用多层叠加以营造纵深，其余为常规量级
    private val rainCount = 220
    private val cloudCount = 26
    private val snowCount = 160
    private val starCount = 110

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.1f, 0.15f, 0.25f, 1f)
        GLES20.glEnable(GLES20.GL_BLEND)
        // 使用预乘感更强的混合：先绘制的远景云作为底，远景因雾化本已偏淡
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        startTime = SystemClock.elapsedRealtime()

        // 编译着色器（注入公共函数库）
        skyProgram = ShaderHelper.buildProgram(WeatherShaders.SKY_VERTEX, WeatherShaders.SKY_FRAGMENT)
        rainProgram = ShaderHelper.buildProgram(WeatherShaders.RAIN_VERTEX, WeatherShaders.RAIN_FRAGMENT)
        cloudProgram = ShaderHelper.buildProgram(WeatherShaders.CLOUD_VERTEX, WeatherShaders.CLOUD_FRAGMENT)
        snowProgram = ShaderHelper.buildProgram(WeatherShaders.SNOW_VERTEX, WeatherShaders.SNOW_FRAGMENT)
        starProgram = ShaderHelper.buildProgram(WeatherShaders.STAR_VERTEX, WeatherShaders.STAR_FRAGMENT)
        sunProgram = ShaderHelper.buildProgram(WeatherShaders.SUN_VERTEX, WeatherShaders.SUN_FRAGMENT)

        initBuffers()
    }

    private fun initBuffers() {
        // 天空四边形（TRIANGLE_STRIP）
        val skyData = floatArrayOf(
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f
        )
        skyVertices = allocateFloatBuffer(skyData)

        // 雨滴：x, y, size, alpha, speed, rotation, depth（stride 28）
        val rainData = FloatArray(rainCount * 7)
        for (i in 0 until rainCount) {
            val depth = depthFor(i, rainCount)
            rainData[i * 7] = Random.nextFloat()
            rainData[i * 7 + 1] = Random.nextFloat()
            rainData[i * 7 + 2] = 1.5f + Random.nextFloat() * 2f
            rainData[i * 7 + 3] = (0.32f + Random.nextFloat() * 0.5f) * (1f - depth * 0.45f)
            rainData[i * 7 + 4] = 0.15f + Random.nextFloat() * 0.2f
            // 雨滴倾角：小幅随机，主方向近乎竖直（真实降雨的倾角分布）
            rainData[i * 7 + 5] = (Random.nextFloat() - 0.5f) * 0.42f
            rainData[i * 7 + 6] = depth
        }
        rainVertices = allocateFloatBuffer(rainData)

        // 云：x, y, size, alpha, speed, rotation, depth（stride 28）
        val cloudData = FloatArray(cloudCount * 7)
        for (i in 0 until cloudCount) {
            val depth = depthFor(i, cloudCount)
            cloudData[i * 7] = Random.nextFloat()
            // 云带分布：偏上为主，少量低空积云，增加层次
            cloudData[i * 7 + 1] = if (Random.nextFloat() < 0.72f)
                0.55f + Random.nextFloat() * 0.32f
            else
                0.30f + Random.nextFloat() * 0.22f
            // 远景云更大但更淡（体积感来自尺度对比）
            cloudData[i * 7 + 2] = (0.85f + Random.nextFloat() * 1.5f) * (1f + depth * 0.5f)
            cloudData[i * 7 + 3] = (0.34f + Random.nextFloat() * 0.34f) * (1f - depth * 0.5f)
            cloudData[i * 7 + 4] = 0.25f + Random.nextFloat() * 0.5f
            // 逐粒子完全随机旋转（0~2π），这是消除"规整圆盘感"的关键
            cloudData[i * 7 + 5] = Random.nextFloat() * 6.2832f
            cloudData[i * 7 + 6] = depth
        }
        cloudVertices = allocateFloatBuffer(cloudData)

        // 雪花：x, y, size, alpha, speed, rotation, depth（stride 28）
        val snowData = FloatArray(snowCount * 7)
        for (i in 0 until snowCount) {
            val depth = depthFor(i, snowCount)
            snowData[i * 7] = Random.nextFloat()
            snowData[i * 7 + 1] = Random.nextFloat()
            snowData[i * 7 + 2] = 2f + Random.nextFloat() * 4f
            snowData[i * 7 + 3] = (0.5f + Random.nextFloat() * 0.5f) * (1f - depth * 0.4f)
            // 雪花下落显著慢于雨滴
            snowData[i * 7 + 4] = 0.03f + Random.nextFloat() * 0.05f
            snowData[i * 7 + 5] = Random.nextFloat() * 6.2832f
            snowData[i * 7 + 6] = depth
        }
        snowVertices = allocateFloatBuffer(snowData)

        // 星星：x, y, size, phase, magnitude（stride 20）
        val starData = FloatArray(starCount * 5)
        for (i in 0 until starCount) {
            // 星等分布偏暗（真实夜空暗星远多于亮星），pow 使多数暗、少数亮
            val mag = Random.nextFloat().let { it * it * it }
            starData[i * 5] = Random.nextFloat()
            // 低空星星更稀疏（贴近地平线消光强）
            starData[i * 5 + 1] = 0.30f + Random.nextFloat() * 0.55f
            starData[i * 5 + 2] = (0.8f + mag * 2.6f)
            starData[i * 5 + 3] = Random.nextFloat() * 6.28f
            starData[i * 5 + 4] = mag
        }
        starVertices = allocateFloatBuffer(starData)
    }

    /** 均匀分层取深度，保证远近粒子比例稳定（0=近，1=远） */
    private fun depthFor(index: Int, total: Int): Float {
        val t = (index % 3) / 3f
        // 叠加轻微随机，避免规则分层产生条带
        return (t * 0.85f + Random.nextFloat() * 0.15f).coerceIn(0f, 1f)
    }

    private fun allocateFloatBuffer(data: FloatArray): FloatBuffer {
        val buffer = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buffer.put(data).position(0)
        return buffer
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        this.width = width.toFloat()
        this.height = height.toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val time = (SystemClock.elapsedRealtime() - startTime) / 1000f

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        // 1. 天空渐变（含地平线雾霭与消光抖动）
        drawSky(time)

        // 2. 星星（夜间，位于云层之后）
        if (isNight) drawStars(time)

        // 3. 太阳/月亮
        if (weatherType == WeatherType.SUNNY || weatherType == WeatherType.CLOUDY) {
            drawSun(time)
        }

        // 4. 云层
        if (weatherType != WeatherType.SUNNY || isNight) {
            drawClouds(time)
        }

        // 5. 雨/雪
        when (weatherType) {
            WeatherType.RAIN, WeatherType.THUNDER -> drawRain(time)
            WeatherType.SNOW -> drawSnow(time)
            else -> {}
        }
    }

    private fun drawSky(time: Float) {
        GLES20.glUseProgram(skyProgram)
        val posLoc = GLES20.glGetAttribLocation(skyProgram, "a_Position")
        val texLoc = GLES20.glGetAttribLocation(skyProgram, "a_TexCoord")
        val topLoc = GLES20.glGetUniformLocation(skyProgram, "u_TopColor")
        val bottomLoc = GLES20.glGetUniformLocation(skyProgram, "u_BottomColor")
        val hazeLoc = GLES20.glGetUniformLocation(skyProgram, "u_HazeColor")
        val hazeHLoc = GLES20.glGetUniformLocation(skyProgram, "u_HazeHeight")
        val timeLoc = GLES20.glGetUniformLocation(skyProgram, "u_Time")

        skyVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 16, skyVertices)
        skyVertices.position(2)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 16, skyVertices)

        // 天空配色：[topRGB, bottomRGB, hazeRGB, hazeHeight]
        val c = getSkyColors()
        GLES20.glUniform3f(topLoc, c[0], c[1], c[2])
        GLES20.glUniform3f(bottomLoc, c[3], c[4], c[5])
        GLES20.glUniform3f(hazeLoc, c[6], c[7], c[8])
        GLES20.glUniform1f(hazeHLoc, c[9])
        GLES20.glUniform1f(timeLoc, time)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun drawRain(time: Float) {
        GLES20.glUseProgram(rainProgram)
        val stride = 28
        val posLoc = GLES20.glGetAttribLocation(rainProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(rainProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(rainProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(rainProgram, "a_Speed")
        val rotLoc = GLES20.glGetAttribLocation(rainProgram, "a_Rotation")
        val depthLoc = GLES20.glGetAttribLocation(rainProgram, "a_Depth")
        val timeLoc = GLES20.glGetUniformLocation(rainProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(rainProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(rainProgram, "u_Resolution")

        rainVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(5)
        GLES20.glEnableVertexAttribArray(rotLoc)
        GLES20.glVertexAttribPointer(rotLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(6)
        GLES20.glEnableVertexAttribArray(depthLoc)
        GLES20.glVertexAttribPointer(depthLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, rainCount)
    }

    private fun drawClouds(time: Float) {
        GLES20.glUseProgram(cloudProgram)
        val stride = 28
        val posLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Speed")
        val rotLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Rotation")
        val depthLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Depth")
        val timeLoc = GLES20.glGetUniformLocation(cloudProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(cloudProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(cloudProgram, "u_Resolution")
        val colorLoc = GLES20.glGetUniformLocation(cloudProgram, "u_CloudColor")
        val highLoc = GLES20.glGetUniformLocation(cloudProgram, "u_HighlightColor")
        val shadowLoc = GLES20.glGetUniformLocation(cloudProgram, "u_ShadowColor")

        cloudVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, stride, cloudVertices)
        cloudVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, cloudVertices)
        cloudVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, cloudVertices)
        cloudVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, stride, cloudVertices)
        cloudVertices.position(5)
        GLES20.glEnableVertexAttribArray(rotLoc)
        GLES20.glVertexAttribPointer(rotLoc, 1, GLES20.GL_FLOAT, false, stride, cloudVertices)
        cloudVertices.position(6)
        GLES20.glEnableVertexAttribArray(depthLoc)
        GLES20.glVertexAttribPointer(depthLoc, 1, GLES20.GL_FLOAT, false, stride, cloudVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        // 云配色：[bodyRGB, highlightRGB, shadowRGB]
        val cc = getCloudColors()
        GLES20.glUniform3f(colorLoc, cc[0], cc[1], cc[2])
        GLES20.glUniform3f(highLoc, cc[3], cc[4], cc[5])
        GLES20.glUniform3f(shadowLoc, cc[6], cc[7], cc[8])

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, cloudCount)
    }

    private fun drawSnow(time: Float) {
        GLES20.glUseProgram(snowProgram)
        val stride = 28
        val posLoc = GLES20.glGetAttribLocation(snowProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(snowProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(snowProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(snowProgram, "a_Speed")
        val rotLoc = GLES20.glGetAttribLocation(snowProgram, "a_Rotation")
        val depthLoc = GLES20.glGetAttribLocation(snowProgram, "a_Depth")
        val timeLoc = GLES20.glGetUniformLocation(snowProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(snowProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(snowProgram, "u_Resolution")

        snowVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(5)
        GLES20.glEnableVertexAttribArray(rotLoc)
        GLES20.glVertexAttribPointer(rotLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(6)
        GLES20.glEnableVertexAttribArray(depthLoc)
        GLES20.glVertexAttribPointer(depthLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, snowCount)
    }

    private fun drawStars(time: Float) {
        GLES20.glUseProgram(starProgram)
        val stride = 20
        val posLoc = GLES20.glGetAttribLocation(starProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(starProgram, "a_Size")
        val phaseLoc = GLES20.glGetAttribLocation(starProgram, "a_Phase")
        val magLoc = GLES20.glGetAttribLocation(starProgram, "a_Mag")
        val timeLoc = GLES20.glGetUniformLocation(starProgram, "u_Time")
        val resLoc = GLES20.glGetUniformLocation(starProgram, "u_Resolution")

        starVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, stride, starVertices)
        starVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, starVertices)
        starVertices.position(3)
        GLES20.glEnableVertexAttribArray(phaseLoc)
        GLES20.glVertexAttribPointer(phaseLoc, 1, GLES20.GL_FLOAT, false, stride, starVertices)
        starVertices.position(4)
        GLES20.glEnableVertexAttribArray(magLoc)
        GLES20.glVertexAttribPointer(magLoc, 1, GLES20.GL_FLOAT, false, stride, starVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)
    }

    private fun drawSun(time: Float) {
        GLES20.glUseProgram(sunProgram)
        val posLoc = GLES20.glGetAttribLocation(sunProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(sunProgram, "a_Size")
        val colorLoc = GLES20.glGetUniformLocation(sunProgram, "u_Color")
        val timeLoc = GLES20.glGetUniformLocation(sunProgram, "u_Time")
        val intensityLoc = GLES20.glGetUniformLocation(sunProgram, "u_Intensity")
        val resLoc = GLES20.glGetUniformLocation(sunProgram, "u_Resolution")

        // 天体位置：极缓慢横向漂移，模拟视差；夜间月亮偏高
        val sunX = 0.5f + sin(time * 0.03f) * 0.03f
        val sunY = if (isNight) 0.74f else 0.24f
        val sunSize = if (isNight) 1.15f else 1.5f
        // 日轮白金暖，月轮偏冷白；阴天时穿云而过需显著减弱
        val sunColor = if (isNight)
            floatArrayOf(0.90f, 0.93f, 1.0f)
        else
            floatArrayOf(1.0f, 0.95f, 0.82f)
        // 多云/阴天时日晕被云层削弱
        val intensity = when (weatherType) {
            WeatherType.SUNNY -> 1.0f
            WeatherType.CLOUDY -> 0.62f
            else -> 0.3f
        }

        val sunData = floatArrayOf(sunX, sunY, sunSize)
        val sunBuffer = allocateFloatBuffer(sunData)

        sunBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 12, sunBuffer)
        sunBuffer.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 12, sunBuffer)

        GLES20.glUniform3f(colorLoc, sunColor[0], sunColor[1], sunColor[2])
        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(intensityLoc, intensity)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, 1)
    }

    /**
     * 天空配色表
     *
     * 返回 [topRGB, bottomRGB, hazeRGB, hazeHeight]
     *
     * 配色依据（近似真实天空的物理成因）：
     * - **天顶色**：晴空受瑞利散射主导，蓝紫成分高；阴天则因多次散射而偏灰
     * - **地平色**：靠近地面受长光程消光影响，发白/偏暖
     * - **雾霭色**：低空大气消光最强烈，混合后向天顶的过渡色
     * - **雾霭高度**：晴天消光层薄（0.18），阴天消光层厚（0.42）
     */
    private fun getSkyColors(): FloatArray = when (weatherType) {
        // 晴：深蔚蓝天顶 → 地平浅蓝白；薄雾霭
        WeatherType.SUNNY -> if (isNight)
            floatArrayOf(0.015f, 0.025f, 0.065f, 0.045f, 0.065f, 0.115f, 0.09f, 0.11f, 0.17f, 0.20f)
        else
            floatArrayOf(0.13f, 0.38f, 0.80f, 0.58f, 0.76f, 0.93f, 0.80f, 0.87f, 0.95f, 0.16f)

        // 多云：蓝灰天顶 → 乳白地平；消光层加厚
        WeatherType.CLOUDY -> if (isNight)
            floatArrayOf(0.035f, 0.05f, 0.09f, 0.075f, 0.095f, 0.145f, 0.13f, 0.15f, 0.21f, 0.26f)
        else
            floatArrayOf(0.40f, 0.53f, 0.68f, 0.72f, 0.78f, 0.84f, 0.83f, 0.87f, 0.91f, 0.30f)

        // 阴：深灰蓝厚重层积云幕，整体压暗
        WeatherType.OVERCAST -> if (isNight)
            floatArrayOf(0.025f, 0.032f, 0.055f, 0.055f, 0.068f, 0.098f, 0.10f, 0.12f, 0.16f, 0.34f)
        else
            floatArrayOf(0.30f, 0.345f, 0.41f, 0.47f, 0.51f, 0.56f, 0.60f, 0.64f, 0.69f, 0.42f)

        // 雨/雷：更暗更冷，消光最强
        WeatherType.RAIN, WeatherType.THUNDER -> if (isNight)
            floatArrayOf(0.018f, 0.024f, 0.045f, 0.042f, 0.052f, 0.078f, 0.085f, 0.10f, 0.14f, 0.38f)
        else
            floatArrayOf(0.20f, 0.255f, 0.335f, 0.38f, 0.44f, 0.52f, 0.50f, 0.55f, 0.62f, 0.40f)

        // 雪：整体提亮但保持冷调，低云压制
        WeatherType.SNOW -> if (isNight)
            floatArrayOf(0.04f, 0.05f, 0.085f, 0.085f, 0.105f, 0.155f, 0.14f, 0.16f, 0.22f, 0.30f)
        else
            floatArrayOf(0.46f, 0.545f, 0.655f, 0.74f, 0.81f, 0.885f, 0.85f, 0.89f, 0.93f, 0.32f)

        // 雾：近乎无天空色，乳白主导
        WeatherType.FOG -> floatArrayOf(0.62f, 0.65f, 0.69f, 0.76f, 0.78f, 0.81f, 0.80f, 0.82f, 0.85f, 0.60f)

        // 霾：棕黄基调，能见度低
        WeatherType.HAZE -> floatArrayOf(0.46f, 0.38f, 0.30f, 0.66f, 0.57f, 0.46f, 0.74f, 0.66f, 0.55f, 0.55f)

        // 大风：灰蓝，云被吹散
        WeatherType.WIND -> floatArrayOf(0.24f, 0.32f, 0.40f, 0.44f, 0.52f, 0.60f, 0.60f, 0.67f, 0.74f, 0.34f)

        // 沙尘：土黄橙，能见度极低
        WeatherType.SAND -> floatArrayOf(0.52f, 0.40f, 0.25f, 0.72f, 0.60f, 0.42f, 0.80f, 0.70f, 0.55f, 0.58f)
    }

    /**
     * 云体配色表
     *
     * 返回 [bodyRGB（云体本色）, highlightRGB（云顶受光）, shadowRGB（云底阴影）]
     *
     * 物理依据：云体是强多次散射介质——云顶受太阳直射最亮、略偏暖白；
     * 云体中部为基色；云底接收地面反射光与上方衰减光，偏冷暗。
     */
    private fun getCloudColors(): FloatArray = when (weatherType) {
        // 晴/少云：白云（白天）或月照云（夜间）
        WeatherType.SUNNY -> if (isNight)
            floatArrayOf(0.30f, 0.35f, 0.45f, 0.46f, 0.51f, 0.60f, 0.17f, 0.21f, 0.31f)
        else
            floatArrayOf(0.99f, 0.995f, 1.0f, 1.0f, 1.0f, 1.0f, 0.72f, 0.77f, 0.85f)

        WeatherType.CLOUDY -> if (isNight)
            floatArrayOf(0.32f, 0.37f, 0.47f, 0.48f, 0.53f, 0.62f, 0.19f, 0.23f, 0.33f)
        else
            floatArrayOf(0.94f, 0.96f, 0.98f, 1.0f, 1.0f, 1.0f, 0.65f, 0.70f, 0.78f)

        // 阴天：整体压暗，阴影更重，呈现厚重感
        WeatherType.OVERCAST -> floatArrayOf(0.66f, 0.70f, 0.75f, 0.78f, 0.81f, 0.845f, 0.44f, 0.47f, 0.52f)

        // 雨/雷：云底最暗（雨幕遮光）
        WeatherType.RAIN, WeatherType.THUNDER ->
            floatArrayOf(0.50f, 0.565f, 0.65f, 0.62f, 0.68f, 0.745f, 0.31f, 0.36f, 0.44f)

        // 雪：云体明亮偏冷，阴影仍淡（雪地反射率高）
        WeatherType.SNOW -> floatArrayOf(0.92f, 0.95f, 0.99f, 1.0f, 1.0f, 1.0f, 0.70f, 0.76f, 0.86f)

        else -> floatArrayOf(0.72f, 0.77f, 0.83f, 0.84f, 0.88f, 0.92f, 0.50f, 0.55f, 0.62f)
    }
}
