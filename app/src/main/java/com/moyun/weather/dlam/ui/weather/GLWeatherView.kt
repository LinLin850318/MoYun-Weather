package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.AttributeSet
import android.view.MotionEvent
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * OpenGL ES 天气动画渲染器
 * 使用点精灵(Point Sprite)粒子系统 + 3D投影矩阵，参考OPPO天气GLSL渲染
 * 支持：雨、雪、沙尘、大风、雾、霾、雷暴等天气的GPU加速粒子动画
 */
class GLWeatherView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    companion object {
        /** 检测设备是否支持OpenGL ES 3.0 */
        fun isSupported(context: Context): Boolean {
            return try {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                val configInfo = am.deviceConfigurationInfo
                // reqGLEsVersion: 高16位为主版本，低16位为次版本
                val major = configInfo.reqGlEsVersion shr 16
                major >= 3
            } catch (_: Exception) {
                // 无法检测时保守返回true，让GL尝试初始化
                true
            }
        }
    }

    private val renderer = GLWeatherRenderer(context)
    var pressSpeedMultiplier = 1f
        set(value) {
            field = value
            renderer.speedMultiplier = value
        }

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    fun setWeatherType(type: DynamicWeatherBackground.WeatherType) {
        renderer.targetWeatherType = type
    }

    fun setTimeOfDay(time: DynamicWeatherBackground.TimeOfDay) {
        renderer.timeOfDay = time
    }

    /** 夜间长按星空：仅在夜间（含黄昏）触发流星雨，白天不响应 */
    fun triggerMeteorShowerIfNight() = renderer.triggerMeteorShowerIfNight()

    override fun onPause() {
        super.onPause()
        renderer.running = false
    }

    override fun onResume() {
        super.onResume()
        renderer.running = true
    }

    /** 按压加速：触摸时6倍速+震动 */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                renderer.speedMultiplier = 6f
                vibrate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                renderer.speedMultiplier = 1f
            }
        }
        return true
    }

    private fun vibrate() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(15)
                }
            }
        } catch (_: Exception) {}
    }
}

/**
 * GL渲染器：3D投影矩阵 + 点精灵粒子系统
 */
class GLWeatherRenderer(private val context: Context) : GLSurfaceView.Renderer {

    var targetWeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var currentWeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var timeOfDay = DynamicWeatherBackground.TimeOfDay.NOON
    var speedMultiplier = 1f
    var running = true

    private var startTime = 0L
    private var programSky = 0
    private var programParticle = 0
    private var programCloud = 0
    // 天空天体层（太阳/月亮/星星/闪电），自包含
    private var celestialLayer: CelestialLayer? = null

    // 矩阵
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val projViewMatrix = FloatArray(16)

    // 粒子数据
    private val maxParticles = 500
    private var particleBuffer: FloatBuffer? = null
    private var particleCount = 0
    private val particleData = FloatArray(maxParticles * 8) // x,y,z, vx,vy, size, alpha, type

    // 云粒子
    private val maxClouds = 60
    private var cloudBuffer: FloatBuffer? = null
    private var cloudCount = 0
    private val cloudData = FloatArray(maxClouds * 7) // x,y,z, size, alpha, rotation, type

    // 时间
    private var animTime = 0f
    private var lastFrameTime = 0L

    // 天气过渡
    private var weatherBlend = 1f // 0=旧天气, 1=新天气

    companion object {
        // 天空渐变着色器
        private const val SKY_VERTEX = """
            #version 300 es
            in vec4 a_position;
            out vec2 v_uv;
            void main() {
                v_uv = a_position.xy * 0.5 + 0.5;
                gl_Position = a_position;
            }
        """

        private const val SKY_FRAGMENT = """
            #version 300 es
            precision mediump float;
            in vec2 v_uv;
            out vec4 fragColor;
            uniform vec3 u_topColor;
            uniform vec3 u_bottomColor;
            uniform vec3 u_topColor2;
            uniform vec3 u_bottomColor2;
            uniform float u_blend;
            uniform float u_time;
            void main() {
                vec3 c1 = mix(u_bottomColor, u_topColor, smoothstep(0.0, 1.0, v_uv.y));
                vec3 c2 = mix(u_bottomColor2, u_topColor2, smoothstep(0.0, 1.0, v_uv.y));
                vec3 color = mix(c1, c2, u_blend);
                //  subtle noise
                float n = sin(v_uv.x * 30.0 + u_time * 0.1) * sin(v_uv.y * 20.0) * 0.01;
                color += n;
                fragColor = vec4(color, 1.0);
            }
        """

        // 点精灵粒子着色器（雨/雪/沙尘）
        private const val PARTICLE_VERTEX = """
            #version 300 es
            in vec3 a_position;
            in float a_size;
            in float a_alpha;
            in float a_type;
            uniform mat4 u_projView;
            uniform float u_time;
            uniform float u_speed;
            out float v_alpha;
            out float v_type;
            out float v_depth;
            void main() {
                vec3 pos = a_position;
                // 基于类型的运动在CPU端更新，这里只做变换
                gl_Position = u_projView * vec4(pos, 1.0);
                gl_PointSize = a_size * (3.0 / max(0.1, -pos.z));
                v_alpha = a_alpha;
                v_type = a_type;
                v_depth = -pos.z / 20.0;
            }
        """

        private const val PARTICLE_FRAGMENT = """
            #version 300 es
            precision mediump float;
            in float v_alpha;
            in float v_type;
            in float v_depth;
            out vec4 fragColor;
            uniform vec3 u_particleColor;
            void main() {
                vec2 uv = gl_PointCoord - 0.5;
                float dist = length(uv);
                float type = v_type;
                float alpha = v_alpha;
                vec3 color = u_particleColor;

                if (type < 0.5) {
                    // 雨滴：细长形
                    if (abs(uv.x) > 0.15) discard;
                    float y = uv.y * 2.0;
                    alpha *= smoothstep(1.0, 0.0, abs(y));
                    alpha *= 0.8;
                } else if (type < 1.5) {
                    // 雪花：圆形柔和
                    if (dist > 0.5) discard;
                    alpha *= smoothstep(0.5, 0.1, dist);
                } else if (type < 2.5) {
                    // 沙尘：不规则点
                    if (dist > 0.5) discard;
                    alpha *= smoothstep(0.5, 0.2, dist);
                    color = vec3(0.75, 0.59, 0.31);
                } else if (type < 3.5) {
                    // 风条纹
                    if (abs(uv.y) > 0.1) discard;
                    alpha *= smoothstep(0.5, 0.0, abs(uv.x));
                } else if (type < 4.5) {
                    // 冰雹：透明冰核 + 亮边圆
                    if (dist > 0.5) discard;
                    float core = smoothstep(0.35, 0.05, dist);
                    float rim = smoothstep(0.5, 0.35, dist);
                    color = vec3(0.92, 0.96, 1.0);
                    alpha *= (core * 0.8 + rim * 0.5);
                } else if (type < 5.5) {
                    // 雨夹雪：细亮滴
                    if (abs(uv.x) > 0.25) discard;
                    float y = uv.y * 2.0;
                    alpha *= smoothstep(1.0, 0.0, abs(y));
                    color = vec3(0.95, 0.97, 1.0);
                } else {
                    // 雾 / 烟：大面积柔和漂浮
                    if (dist > 0.5) discard;
                    float inner = smoothstep(0.5, 0.05, dist);
                    alpha *= inner;
                    color = mix(color, vec3(0.9, 0.92, 0.96), 0.6);
                }

                // 景深雾化
                float fog = smoothstep(0.0, 1.0, v_depth);
                alpha *= (1.0 - fog * 0.5);

                fragColor = vec4(color, alpha);
            }
        """

        // 云点精灵着色器
        private const val CLOUD_VERTEX = """
            #version 300 es
            in vec3 a_position;
            in float a_size;
            in float a_alpha;
            in float a_rotation;
            uniform mat4 u_projView;
            uniform float u_time;
            out float v_alpha;
            out float v_rotation;
            out float v_depth;
            void main() {
                vec3 pos = a_position;
                pos.x += sin(u_time * 0.1 + pos.y) * 0.5;
                gl_Position = u_projView * vec4(pos, 1.0);
                gl_PointSize = a_size * (5.0 / max(0.1, -pos.z));
                v_alpha = a_alpha;
                v_rotation = a_rotation;
                v_depth = -pos.z / 15.0;
            }
        """

        private const val CLOUD_FRAGMENT = """
            #version 300 es
            precision mediump float;
            in float v_alpha;
            in float v_rotation;
            in float v_depth;
            out vec4 fragColor;
            uniform vec3 u_cloudColor;
            uniform vec3 u_cloudHighlight;
            uniform vec3 u_cloudShadow;
            uniform float u_time;
            void main() {
                vec2 uv = gl_PointCoord - 0.5;
                // 旋转
                float c = cos(v_rotation);
                float s = sin(v_rotation);
                vec2 ruv = vec2(c * uv.x - s * uv.y, s * uv.x + c * uv.y);
                float dist = length(ruv);
                if (dist > 0.5) discard;

                // 多层云：中心亮边缘暗
                float center = smoothstep(0.5, 0.0, dist);
                float highlight = smoothstep(0.3, 0.0, dist);
                float shadow = smoothstep(0.5, 0.3, dist);

                vec3 color = u_cloudColor * center;
                color += u_cloudHighlight * highlight * 0.3;
                color += u_cloudShadow * shadow * 0.2;

                // 噪声扰动
                float noise = sin(ruv.x * 20.0 + u_time * 0.2) * sin(ruv.y * 15.0) * 0.05;
                color += noise;

                float alpha = v_alpha * smoothstep(0.5, 0.15, dist);
                // 景深雾化
                float fog = smoothstep(0.0, 1.0, v_depth);
                alpha *= (1.0 - fog * 0.6);

                fragColor = vec4(color, alpha);
            }
        """
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.1f, 0.15f, 0.25f, 1f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        programSky = createProgram(SKY_VERTEX, SKY_FRAGMENT)
        programParticle = createProgram(PARTICLE_VERTEX, PARTICLE_FRAGMENT)
        programCloud = createProgram(CLOUD_VERTEX, CLOUD_FRAGMENT)

        // 天空天体层（太阳/月亮/星星/闪电）
        celestialLayer = CelestialLayer().also { it.init() }

        // 初始化粒子缓冲
        particleBuffer = ByteBuffer.allocateDirect(particleData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        cloudBuffer = ByteBuffer.allocateDirect(cloudData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()

        startTime = SystemClock.elapsedRealtime()
        initParticles()
        initClouds()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        // 3D透视投影矩阵
        val aspect = width.toFloat() / height.toFloat()
        MatrixHelper.perspectiveM(projectionMatrix, 0, 60f, aspect, 0.1f, 100f)
        // 视图矩阵：相机在(0,0,8)，看向原点
        MatrixHelper.setLookAtM(viewMatrix, 0, 0f, 0f, 8f, 0f, 0f, 0f, 0f, 1f, 0f)
        MatrixHelper.multiplyMM(projViewMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        celestialLayer?.onSizeChanged(width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!running) return
        val now = SystemClock.elapsedRealtime()
        val dt = if (lastFrameTime > 0) (now - lastFrameTime) / 1000f else 0.016f
        lastFrameTime = now
        animTime += dt * speedMultiplier

        // 天气类型过渡
        if (currentWeatherType != targetWeatherType) {
            weatherBlend -= dt * 2f
            if (weatherBlend <= 0f) {
                currentWeatherType = targetWeatherType
                weatherBlend = 1f
                initParticles()
                initClouds()
            }
        }

        updateParticles(dt * speedMultiplier)
        updateClouds(dt * speedMultiplier)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        drawSky()
        drawClouds()
        drawParticles()

        // 天空天体层：太阳/月亮/星星/闪电
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT ||
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
        celestialLayer?.draw(currentWeatherType, night, animTime)
    }

    /** 仅夜间触发流星雨（长按星空） */
    fun triggerMeteorShowerIfNight() {
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT ||
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
        if (night) celestialLayer?.triggerMeteorShower()
    }

    private fun drawSky() {
        GLES20.glUseProgram(programSky)
        val colors = getSkyColors(currentWeatherType, timeOfDay)
        val colors2 = getSkyColors(targetWeatherType, timeOfDay)

        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_topColor"),
            colors[0], colors[1], colors[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_bottomColor"),
            colors[3], colors[4], colors[5])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_topColor2"),
            colors2[0], colors2[1], colors2[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_bottomColor2"),
            colors2[3], colors2[4], colors2[5])
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programSky, "u_blend"), 1f - weatherBlend)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programSky, "u_time"), animTime)

        // 全屏四边形
        val vertices = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val vb = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vb.put(vertices).position(0)
        val posLoc = GLES20.glGetAttribLocation(programSky, "a_position")
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, vb)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posLoc)
    }

    private fun drawParticles() {
        if (particleCount == 0) return
        GLES20.glUseProgram(programParticle)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(programParticle, "u_projView"), 1, false, projViewMatrix, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programParticle, "u_time"), animTime)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programParticle, "u_speed"), speedMultiplier)

        val pColor = getParticleColor(currentWeatherType)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programParticle, "u_particleColor"),
            pColor[0], pColor[1], pColor[2])

        particleBuffer?.clear()
        particleBuffer?.put(particleData, 0, particleCount * 8)
        particleBuffer?.position(0)

        val stride = 8 * 4
        val posLoc = GLES20.glGetAttribLocation(programParticle, "a_position")
        val sizeLoc = GLES20.glGetAttribLocation(programParticle, "a_size")
        val alphaLoc = GLES20.glGetAttribLocation(programParticle, "a_alpha")
        val typeLoc = GLES20.glGetAttribLocation(programParticle, "a_type")

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer?.position(3)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer?.position(4)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer?.position(5)
        GLES20.glEnableVertexAttribArray(typeLoc)
        GLES20.glVertexAttribPointer(typeLoc, 1, GLES20.GL_FLOAT, false, stride, particleBuffer)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, particleCount)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(sizeLoc)
        GLES20.glDisableVertexAttribArray(alphaLoc)
        GLES20.glDisableVertexAttribArray(typeLoc)
    }

    private fun drawClouds() {
        if (cloudCount == 0) return
        GLES20.glUseProgram(programCloud)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(programCloud, "u_projView"), 1, false, projViewMatrix, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programCloud, "u_time"), animTime)

        val cColors = getCloudColors(currentWeatherType)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programCloud, "u_cloudColor"), cColors[0], cColors[1], cColors[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programCloud, "u_cloudHighlight"), cColors[3], cColors[4], cColors[5])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programCloud, "u_cloudShadow"), cColors[6], cColors[7], cColors[8])

        cloudBuffer?.clear()
        cloudBuffer?.put(cloudData, 0, cloudCount * 7)
        cloudBuffer?.position(0)

        val stride = 7 * 4
        val posLoc = GLES20.glGetAttribLocation(programCloud, "a_position")
        val sizeLoc = GLES20.glGetAttribLocation(programCloud, "a_size")
        val alphaLoc = GLES20.glGetAttribLocation(programCloud, "a_alpha")
        val rotLoc = GLES20.glGetAttribLocation(programCloud, "a_rotation")

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, cloudBuffer)
        cloudBuffer?.position(3)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, cloudBuffer)
        cloudBuffer?.position(4)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, cloudBuffer)
        cloudBuffer?.position(5)
        GLES20.glEnableVertexAttribArray(rotLoc)
        GLES20.glVertexAttribPointer(rotLoc, 1, GLES20.GL_FLOAT, false, stride, cloudBuffer)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, cloudCount)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(sizeLoc)
        GLES20.glDisableVertexAttribArray(alphaLoc)
        GLES20.glDisableVertexAttribArray(rotLoc)
    }

    private fun initParticles() {
        particleCount = 0
        val type = currentWeatherType
        val count = when (type) {
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 300
            DynamicWeatherBackground.WeatherType.SNOW -> 200
            DynamicWeatherBackground.WeatherType.SAND -> 250
            DynamicWeatherBackground.WeatherType.WIND -> 100
            DynamicWeatherBackground.WeatherType.HAZE -> 80
            DynamicWeatherBackground.WeatherType.HAIL -> 140
            DynamicWeatherBackground.WeatherType.SLEET -> 220
            DynamicWeatherBackground.WeatherType.SMOKE -> 120
            DynamicWeatherBackground.WeatherType.FOG -> 90
            else -> 0
        }
        particleCount = count.coerceAtMost(maxParticles)
        for (i in 0 until particleCount) {
            val base = i * 8
            particleData[base] = Random.nextFloat() * 16f - 8f      // x
            particleData[base + 1] = Random.nextFloat() * 12f - 2f   // y
            particleData[base + 2] = -(Random.nextFloat() * 12f + 2f) // z (depth)
            particleData[base + 3] = when (type) {                   // vx
                DynamicWeatherBackground.WeatherType.SAND -> 3f + Random.nextFloat() * 5f
                DynamicWeatherBackground.WeatherType.WIND -> 5f + Random.nextFloat() * 8f
                DynamicWeatherBackground.WeatherType.SMOKE -> 0.8f + Random.nextFloat() * 2f
                DynamicWeatherBackground.WeatherType.FOG -> 0.4f + Random.nextFloat() * 1.2f
                else -> -0.5f + Random.nextFloat()
            }
            particleData[base + 4] = when (type) {                   // vy (negative = falling)
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> -(8f + Random.nextFloat() * 6f)
                DynamicWeatherBackground.WeatherType.SNOW -> -(1f + Random.nextFloat() * 2f)
                DynamicWeatherBackground.WeatherType.SAND -> -(0.5f + Random.nextFloat())
                DynamicWeatherBackground.WeatherType.HAIL -> -(9f + Random.nextFloat() * 4f)
                DynamicWeatherBackground.WeatherType.SLEET -> -(4f + Random.nextFloat() * 3f)
                DynamicWeatherBackground.WeatherType.SMOKE -> -(0.15f + Random.nextFloat() * 0.3f)
                DynamicWeatherBackground.WeatherType.FOG -> -(0.05f + Random.nextFloat() * 0.1f)
                else -> 0f
            }
            particleData[base + 5] = when (type) {                   // size
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 8f + Random.nextFloat() * 12f
                DynamicWeatherBackground.WeatherType.SNOW -> 15f + Random.nextFloat() * 25f
                DynamicWeatherBackground.WeatherType.SAND -> 10f + Random.nextFloat() * 20f
                DynamicWeatherBackground.WeatherType.WIND -> 20f + Random.nextFloat() * 30f
                DynamicWeatherBackground.WeatherType.HAIL -> 22f + Random.nextFloat() * 30f
                DynamicWeatherBackground.WeatherType.SLEET -> 10f + Random.nextFloat() * 14f
                DynamicWeatherBackground.WeatherType.SMOKE -> 60f + Random.nextFloat() * 80f
                DynamicWeatherBackground.WeatherType.FOG -> 90f + Random.nextFloat() * 120f
                else -> 8f
            }
            particleData[base + 6] = when (type) {
                DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG ->
                    0.06f + Random.nextFloat() * 0.12f   // 烟雾/雾低透明度
                else -> 0.3f + Random.nextFloat() * 0.5f // alpha
            }
            particleData[base + 7] = when (type) {                    // type: 0=rain,1=snow,2=sand,3=wind,4=hail,5=sleet,6=smoke/fog
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 0f
                DynamicWeatherBackground.WeatherType.SNOW -> 1f
                DynamicWeatherBackground.WeatherType.SAND, DynamicWeatherBackground.WeatherType.HAZE -> 2f
                DynamicWeatherBackground.WeatherType.WIND -> 3f
                DynamicWeatherBackground.WeatherType.HAIL -> 4f
                DynamicWeatherBackground.WeatherType.SLEET -> 5f
                DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG -> 6f
                else -> 0f
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (i in 0 until particleCount) {
            val base = i * 8
            particleData[base] += particleData[base + 3] * dt
            particleData[base + 1] += particleData[base + 4] * dt

            // 边界循环
            if (particleData[base + 1] < -6f) {
                particleData[base + 1] = 10f
                particleData[base] = Random.nextFloat() * 16f - 8f
            }
            if (particleData[base] > 10f) particleData[base] = -10f
            if (particleData[base] < -10f) particleData[base] = 10f
        }
    }

    private fun initClouds() {
        cloudCount = 0
        val type = currentWeatherType
        val count = when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY -> 15
            DynamicWeatherBackground.WeatherType.CLOUDY -> 40
            DynamicWeatherBackground.WeatherType.OVERCAST -> 55
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 45
            DynamicWeatherBackground.WeatherType.SNOW -> 35
            else -> 20
        }
        cloudCount = count.coerceAtMost(maxClouds)
        for (i in 0 until cloudCount) {
            val base = i * 7
            cloudData[base] = Random.nextFloat() * 20f - 10f      // x
            cloudData[base + 1] = Random.nextFloat() * 4f + 1f     // y
            cloudData[base + 2] = -(Random.nextFloat() * 10f + 3f) // z
            cloudData[base + 3] = 30f + Random.nextFloat() * 50f   // size
            cloudData[base + 4] = 0.2f + Random.nextFloat() * 0.4f // alpha
            cloudData[base + 5] = Random.nextFloat() * 6.28f       // rotation
            cloudData[base + 6] = 0f                               // type
        }
    }

    private fun updateClouds(dt: Float) {
        for (i in 0 until cloudCount) {
            val base = i * 7
            cloudData[base] += 0.3f * dt * (1f + cloudData[base + 2] * -0.05f)
            if (cloudData[base] > 14f) cloudData[base] = -14f
            cloudData[base + 5] += 0.05f * dt
        }
    }

    private fun getSkyColors(type: DynamicWeatherBackground.WeatherType, time: DynamicWeatherBackground.TimeOfDay): FloatArray {
        val night = time == DynamicWeatherBackground.TimeOfDay.NIGHT || time == DynamicWeatherBackground.TimeOfDay.DUSK
        return when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY -> if (night)
                floatArrayOf(0.02f, 0.03f, 0.08f, 0.05f, 0.08f, 0.15f)
            else
                floatArrayOf(0.2f, 0.5f, 0.9f, 0.5f, 0.8f, 1f)
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                floatArrayOf(0.15f, 0.2f, 0.3f, 0.25f, 0.3f, 0.4f)
            DynamicWeatherBackground.WeatherType.SNOW ->
                floatArrayOf(0.3f, 0.4f, 0.55f, 0.6f, 0.7f, 0.8f)
            DynamicWeatherBackground.WeatherType.OVERCAST ->
                floatArrayOf(0.3f, 0.35f, 0.4f, 0.5f, 0.55f, 0.6f)
            DynamicWeatherBackground.WeatherType.CLOUDY ->
                floatArrayOf(0.25f, 0.35f, 0.5f, 0.45f, 0.55f, 0.65f)
            DynamicWeatherBackground.WeatherType.SAND ->
                floatArrayOf(0.45f, 0.35f, 0.2f, 0.6f, 0.5f, 0.35f)
            DynamicWeatherBackground.WeatherType.HAIL ->
                floatArrayOf(0.12f, 0.18f, 0.28f, 0.3f, 0.38f, 0.5f)
            DynamicWeatherBackground.WeatherType.SLEET ->
                floatArrayOf(0.18f, 0.24f, 0.34f, 0.4f, 0.48f, 0.6f)
            DynamicWeatherBackground.WeatherType.SMOKE ->
                floatArrayOf(0.3f, 0.32f, 0.34f, 0.5f, 0.52f, 0.55f)
            DynamicWeatherBackground.WeatherType.WIND ->
                floatArrayOf(0.2f, 0.25f, 0.3f, 0.35f, 0.4f, 0.45f)
            else -> floatArrayOf(0.2f, 0.3f, 0.5f, 0.4f, 0.6f, 0.8f)
        }
    }

    private fun getParticleColor(type: DynamicWeatherBackground.WeatherType): FloatArray {
        return when (type) {
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                floatArrayOf(0.78f, 0.84f, 0.92f)
            DynamicWeatherBackground.WeatherType.SNOW ->
                floatArrayOf(1f, 1f, 1f)
            DynamicWeatherBackground.WeatherType.SAND ->
                floatArrayOf(0.75f, 0.59f, 0.31f)
            DynamicWeatherBackground.WeatherType.HAIL ->
                floatArrayOf(0.85f, 0.92f, 1f)
            DynamicWeatherBackground.WeatherType.SLEET ->
                floatArrayOf(0.9f, 0.94f, 1f)
            DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG ->
                floatArrayOf(0.88f, 0.9f, 0.94f)
            DynamicWeatherBackground.WeatherType.WIND ->
                floatArrayOf(0.85f, 0.9f, 0.95f)
            else -> floatArrayOf(0.8f, 0.85f, 0.9f)
        }
    }

    private fun getCloudColors(type: DynamicWeatherBackground.WeatherType): FloatArray {
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT
        return if (night) {
            floatArrayOf(0.25f, 0.3f, 0.4f, 0.35f, 0.4f, 0.5f, 0.15f, 0.18f, 0.25f)
        } else when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY ->
                floatArrayOf(1f, 1f, 1f, 1f, 1f, 1f, 0.75f, 0.8f, 0.85f)
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                floatArrayOf(0.6f, 0.65f, 0.72f, 0.7f, 0.75f, 0.8f, 0.4f, 0.45f, 0.5f)
            DynamicWeatherBackground.WeatherType.SNOW ->
                floatArrayOf(0.92f, 0.96f, 1f, 1f, 1f, 1f, 0.65f, 0.75f, 0.85f)
            DynamicWeatherBackground.WeatherType.OVERCAST ->
                floatArrayOf(0.7f, 0.73f, 0.78f, 0.8f, 0.82f, 0.85f, 0.5f, 0.53f, 0.58f)
            else ->
                floatArrayOf(0.9f, 0.93f, 0.97f, 1f, 1f, 1f, 0.65f, 0.7f, 0.78f)
        }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            GLES20.glDeleteProgram(program)
            return 0
        }
        return program
    }

    private fun loadShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}

/** 矩阵工具类（避免依赖android.opengl.Matrix在GL线程外的问题） */
object MatrixHelper {
    fun perspectiveM(m: FloatArray, offset: Int, fovy: Float, aspect: Float, near: Float, far: Float) {
        val f = (1.0 / Math.tan(fovy * Math.PI / 360.0)).toFloat()
        m[offset] = f / aspect
        m[offset + 1] = 0f
        m[offset + 2] = 0f
        m[offset + 3] = 0f
        m[offset + 4] = 0f
        m[offset + 5] = f
        m[offset + 6] = 0f
        m[offset + 7] = 0f
        m[offset + 8] = 0f
        m[offset + 9] = 0f
        m[offset + 10] = (far + near) / (near - far)
        m[offset + 11] = -1f
        m[offset + 12] = 0f
        m[offset + 13] = 0f
        m[offset + 14] = 2f * far * near / (near - far)
        m[offset + 15] = 0f
    }

    fun setLookAtM(m: FloatArray, offset: Int, eyeX: Float, eyeY: Float, eyeZ: Float,
                   centerX: Float, centerY: Float, centerZ: Float, upX: Float, upY: Float, upZ: Float) {
        // 简化的lookAt实现
        var fx = centerX - eyeX
        var fy = centerY - eyeY
        var fz = centerZ - eyeZ
        var fl = Math.sqrt((fx * fx + fy * fy + fz * fz).toDouble()).toFloat()
        fx /= fl; fy /= fl; fz /= fl
        var sx = fy * upZ - fz * upY
        var sy = fz * upX - fx * upZ
        var sz = fx * upY - fy * upX
        val sl = Math.sqrt((sx * sx + sy * sy + sz * sz).toDouble()).toFloat()
        sx /= sl; sy /= sl; sz /= sl
        val ux = sy * fz - sz * fy
        val uy = sz * fx - sx * fz
        val uz = sx * fy - sy * fx
        m[offset] = sx; m[offset + 1] = ux; m[offset + 2] = -fx; m[offset + 3] = 0f
        m[offset + 4] = sy; m[offset + 5] = uy; m[offset + 6] = -fy; m[offset + 7] = 0f
        m[offset + 8] = sz; m[offset + 9] = uz; m[offset + 10] = -fz; m[offset + 11] = 0f
        m[offset + 12] = -(sx * eyeX + sy * eyeY + sz * eyeZ)
        m[offset + 13] = -(ux * eyeX + uy * eyeY + uz * eyeZ)
        m[offset + 14] = fx * eyeX + fy * eyeY + fz * eyeZ
        m[offset + 15] = 1f
    }

    fun multiplyMM(result: FloatArray, resultOffset: Int, lhs: FloatArray, lhsOffset: Int, rhs: FloatArray, rhsOffset: Int) {
        for (i in 0..3) {
            for (j in 0..3) {
                var sum = 0f
                for (k in 0..3) {
                    sum += lhs[lhsOffset + i * 4 + k] * rhs[rhsOffset + k * 4 + j]
                }
                result[resultOffset + i * 4 + j] = sum
            }
        }
    }
}
