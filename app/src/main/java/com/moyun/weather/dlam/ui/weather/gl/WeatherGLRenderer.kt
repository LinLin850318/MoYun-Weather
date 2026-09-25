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
 * OpenGL ES天气渲染器
 * 移植自OPPO天气(com.coloros.weather2)的GLSL着色器渲染管线
 * 使用点精灵(GL_POINTS)渲染雨滴、雪花、云朵、星星等粒子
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

    private val rainCount = 150
    private val cloudCount = 12
    private val snowCount = 120
    private val starCount = 80

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.1f, 0.15f, 0.25f, 1f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        startTime = SystemClock.elapsedRealtime()

        // 编译着色器
        skyProgram = ShaderHelper.buildProgram(WeatherShaders.SKY_VERTEX, WeatherShaders.SKY_FRAGMENT)
        rainProgram = ShaderHelper.buildProgram(WeatherShaders.RAIN_VERTEX, WeatherShaders.RAIN_FRAGMENT)
        cloudProgram = ShaderHelper.buildProgram(WeatherShaders.CLOUD_VERTEX, WeatherShaders.CLOUD_FRAGMENT)
        snowProgram = ShaderHelper.buildProgram(WeatherShaders.SNOW_VERTEX, WeatherShaders.SNOW_FRAGMENT)
        starProgram = ShaderHelper.buildProgram(WeatherShaders.STAR_VERTEX, WeatherShaders.STAR_FRAGMENT)
        sunProgram = ShaderHelper.buildProgram(WeatherShaders.SUN_VERTEX, WeatherShaders.SUN_FRAGMENT)

        initBuffers()
    }

    private fun initBuffers() {
        // 天空四边形（两个三角形）
        val skyData = floatArrayOf(
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f
        )
        skyVertices = allocateFloatBuffer(skyData)

        // 雨滴粒子: x, y, size, alpha, speed
        val rainData = FloatArray(rainCount * 5)
        for (i in 0 until rainCount) {
            rainData[i * 5] = Random.nextFloat()
            rainData[i * 5 + 1] = Random.nextFloat()
            rainData[i * 5 + 2] = 1.5f + Random.nextFloat() * 2f
            rainData[i * 5 + 3] = 0.3f + Random.nextFloat() * 0.5f
            rainData[i * 5 + 4] = 0.15f + Random.nextFloat() * 0.2f
        }
        rainVertices = allocateFloatBuffer(rainData)

        // 云朵粒子: x, y, size, alpha, speed
        val cloudData = FloatArray(cloudCount * 5)
        for (i in 0 until cloudCount) {
            cloudData[i * 5] = Random.nextFloat()
            cloudData[i * 5 + 1] = 0.55f + Random.nextFloat() * 0.3f
            cloudData[i * 5 + 2] = 0.8f + Random.nextFloat() * 1.2f
            cloudData[i * 5 + 3] = 0.4f + Random.nextFloat() * 0.4f
            cloudData[i * 5 + 4] = 0.3f + Random.nextFloat() * 0.5f
        }
        cloudVertices = allocateFloatBuffer(cloudData)

        // 雪花粒子
        val snowData = FloatArray(snowCount * 5)
        for (i in 0 until snowCount) {
            snowData[i * 5] = Random.nextFloat()
            snowData[i * 5 + 1] = Random.nextFloat()
            snowData[i * 5 + 2] = 2f + Random.nextFloat() * 4f
            snowData[i * 5 + 3] = 0.5f + Random.nextFloat() * 0.5f
            snowData[i * 5 + 4] = 0.03f + Random.nextFloat() * 0.06f
        }
        snowVertices = allocateFloatBuffer(snowData)

        // 星星粒子: x, y, size, phase
        val starData = FloatArray(starCount * 4)
        for (i in 0 until starCount) {
            starData[i * 4] = Random.nextFloat()
            starData[i * 4 + 1] = 0.3f + Random.nextFloat() * 0.5f
            starData[i * 4 + 2] = 1f + Random.nextFloat() * 2f
            starData[i * 4 + 3] = Random.nextFloat() * 6.28f
        }
        starVertices = allocateFloatBuffer(starData)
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

        // 1. 绘制天空渐变
        drawSky(time)

        // 2. 绘制星星（夜间）
        if (isNight) drawStars(time)

        // 3. 绘制太阳/月亮
        if (weatherType == WeatherType.SUNNY || weatherType == WeatherType.CLOUDY) {
            drawSun(time)
        }

        // 4. 绘制云朵
        if (weatherType != WeatherType.SUNNY || isNight) {
            drawClouds(time)
        }

        // 5. 绘制雨/雪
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
        val timeLoc = GLES20.glGetUniformLocation(skyProgram, "u_Time")

        skyVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 16, skyVertices)
        skyVertices.position(2)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 16, skyVertices)

        val colors = getSkyColors()
        GLES20.glUniform3f(topLoc, colors[0], colors[1], colors[2])
        GLES20.glUniform3f(bottomLoc, colors[3], colors[4], colors[5])
        GLES20.glUniform1f(timeLoc, time)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun drawRain(time: Float) {
        GLES20.glUseProgram(rainProgram)
        val posLoc = GLES20.glGetAttribLocation(rainProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(rainProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(rainProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(rainProgram, "a_Speed")
        val timeLoc = GLES20.glGetUniformLocation(rainProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(rainProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(rainProgram, "u_Resolution")

        rainVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 20, rainVertices)
        rainVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 20, rainVertices)
        rainVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, 20, rainVertices)
        rainVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, 20, rainVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, rainCount)
    }

    private fun drawClouds(time: Float) {
        GLES20.glUseProgram(cloudProgram)
        val posLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(cloudProgram, "a_Speed")
        val timeLoc = GLES20.glGetUniformLocation(cloudProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(cloudProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(cloudProgram, "u_Resolution")
        val colorLoc = GLES20.glGetUniformLocation(cloudProgram, "u_CloudColor")
        val highLoc = GLES20.glGetUniformLocation(cloudProgram, "u_HighlightColor")
        val shadowLoc = GLES20.glGetUniformLocation(cloudProgram, "u_ShadowColor")

        cloudVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 20, cloudVertices)
        cloudVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 20, cloudVertices)
        cloudVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, 20, cloudVertices)
        cloudVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, 20, cloudVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        val cloudColors = getCloudColors()
        GLES20.glUniform3f(colorLoc, cloudColors[0], cloudColors[1], cloudColors[2])
        GLES20.glUniform3f(highLoc, cloudColors[3], cloudColors[4], cloudColors[5])
        GLES20.glUniform3f(shadowLoc, cloudColors[6], cloudColors[7], cloudColors[8])

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, cloudCount)
    }

    private fun drawSnow(time: Float) {
        GLES20.glUseProgram(snowProgram)
        val posLoc = GLES20.glGetAttribLocation(snowProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(snowProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(snowProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(snowProgram, "a_Speed")
        val timeLoc = GLES20.glGetUniformLocation(snowProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(snowProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(snowProgram, "u_Resolution")

        snowVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 20, snowVertices)
        snowVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 20, snowVertices)
        snowVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, 20, snowVertices)
        snowVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, 20, snowVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, snowCount)
    }

    private fun drawStars(time: Float) {
        GLES20.glUseProgram(starProgram)
        val posLoc = GLES20.glGetAttribLocation(starProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(starProgram, "a_Size")
        val phaseLoc = GLES20.glGetAttribLocation(starProgram, "a_Phase")
        val timeLoc = GLES20.glGetUniformLocation(starProgram, "u_Time")
        val resLoc = GLES20.glGetUniformLocation(starProgram, "u_Resolution")

        starVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 16, starVertices)
        starVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 16, starVertices)
        starVertices.position(3)
        GLES20.glEnableVertexAttribArray(phaseLoc)
        GLES20.glVertexAttribPointer(phaseLoc, 1, GLES20.GL_FLOAT, false, 16, starVertices)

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
        val resLoc = GLES20.glGetUniformLocation(sunProgram, "u_Resolution")

        val sunX = 0.5f + sin(time * 0.05f) * 0.02f
        val sunY = if (isNight) 0.75f else 0.25f
        val sunSize = if (isNight) 1.2f else 1.5f
        val sunColor = if (isNight) floatArrayOf(0.9f, 0.92f, 1f) else floatArrayOf(1f, 0.95f, 0.8f)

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
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, 1)
    }

    private fun getSkyColors(): FloatArray {
        return when (weatherType) {
            WeatherType.SUNNY -> if (isNight) floatArrayOf(0.02f, 0.03f, 0.08f, 0.05f, 0.08f, 0.15f)
                                 else floatArrayOf(0.2f, 0.5f, 0.9f, 0.5f, 0.75f, 0.95f)
            WeatherType.CLOUDY -> if (isNight) floatArrayOf(0.05f, 0.07f, 0.12f, 0.08f, 0.1f, 0.18f)
                                  else floatArrayOf(0.45f, 0.6f, 0.75f, 0.65f, 0.75f, 0.85f)
            WeatherType.OVERCAST -> if (isNight) floatArrayOf(0.04f, 0.05f, 0.08f, 0.06f, 0.08f, 0.12f)
                                     else floatArrayOf(0.35f, 0.4f, 0.48f, 0.5f, 0.55f, 0.62f)
            WeatherType.RAIN, WeatherType.THUNDER -> if (isNight) floatArrayOf(0.03f, 0.04f, 0.08f, 0.05f, 0.07f, 0.12f)
                                     else floatArrayOf(0.25f, 0.32f, 0.42f, 0.4f, 0.48f, 0.58f)
            WeatherType.SNOW -> if (isNight) floatArrayOf(0.05f, 0.06f, 0.1f, 0.08f, 0.1f, 0.16f)
                                else floatArrayOf(0.5f, 0.6f, 0.72f, 0.7f, 0.8f, 0.9f)
            WeatherType.FOG -> floatArrayOf(0.3f, 0.35f, 0.4f, 0.45f, 0.5f, 0.55f)
            WeatherType.HAZE -> floatArrayOf(0.4f, 0.32f, 0.25f, 0.55f, 0.45f, 0.35f)
            WeatherType.WIND -> floatArrayOf(0.2f, 0.28f, 0.35f, 0.35f, 0.42f, 0.5f)
            WeatherType.SAND -> floatArrayOf(0.45f, 0.35f, 0.22f, 0.6f, 0.48f, 0.32f)
        }
    }

    private fun getCloudColors(): FloatArray {
        return when (weatherType) {
            WeatherType.SUNNY -> if (isNight) floatArrayOf(0.3f, 0.35f, 0.45f, 0.4f, 0.45f, 0.55f, 0.2f, 0.25f, 0.35f)
                                 else floatArrayOf(1f, 1f, 1f, 1f, 1f, 1f, 0.75f, 0.8f, 0.85f)
            WeatherType.CLOUDY -> if (isNight) floatArrayOf(0.35f, 0.4f, 0.5f, 0.45f, 0.5f, 0.6f, 0.25f, 0.3f, 0.4f)
                                  else floatArrayOf(0.95f, 0.97f, 0.98f, 1f, 1f, 1f, 0.7f, 0.75f, 0.8f)
            WeatherType.OVERCAST -> floatArrayOf(0.7f, 0.74f, 0.78f, 0.8f, 0.83f, 0.86f, 0.55f, 0.58f, 0.62f)
            WeatherType.RAIN, WeatherType.THUNDER -> floatArrayOf(0.55f, 0.62f, 0.7f, 0.65f, 0.72f, 0.78f, 0.4f, 0.45f, 0.52f)
            WeatherType.SNOW -> floatArrayOf(0.9f, 0.95f, 1f, 1f, 1f, 1f, 0.7f, 0.78f, 0.88f)
            else -> floatArrayOf(0.7f, 0.75f, 0.8f, 0.8f, 0.85f, 0.9f, 0.55f, 0.6f, 0.65f)
        }
    }
}
