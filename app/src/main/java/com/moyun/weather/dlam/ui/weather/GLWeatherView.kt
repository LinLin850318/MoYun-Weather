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
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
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

    /**
     * 降水强度 0.3(毛毛雨/小雨)~1.4(暴雨)，驱动 GL 粒子数量/尺寸/速度分级，
     * 实现「下雨的各种状态」。仅对 RAIN/THUNDER/SLEET 等降水类型生效。
     */
    fun setWeatherIntensity(intensity: Float) {
        renderer.weatherIntensity = intensity.coerceIn(0.3f, 1.5f)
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
    /** 降水强度（小雨→暴雨），默认 1 */
    var weatherIntensity = 1f
    var running = true

    private var startTime = 0L

    /** v1.9.12 真实天空渲染引擎（多档渐变 + 体积云 + 纹理粒子） */
    private val sky = SkyRenderer(context)
    // 天空天体层（太阳/月亮/星星/闪电），自包含
    private var celestialLayer: CelestialLayer? = null

    // 粒子数据：每项 7 float → x,y, size, alpha, angle, type, blur
    private val maxParticles = 600
    private var particleCount = 0
    private val particleData = FloatArray(maxParticles * 7)
    // CPU 端运动状态（不下发 GPU）：vx,vy,vsize
    private val pVel = FloatArray(maxParticles * 2)

    // 云数据：每项 7 float → x,y, size, alpha, rot, texIdx, disp
    private val maxClouds = 90
    private var cloudCount = 0
    private val cloudData = FloatArray(maxClouds * 7)
    private val cloudVel = FloatArray(maxClouds)     // 横向速度
    private val cloudBaseSize = FloatArray(maxClouds)

    // 时间
    private var animTime = 0f
    private var lastFrameTime = 0L

    // 天气过渡
    private var weatherBlend = 1f // 0=旧天气, 1=新天气

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.10f, 0.14f, 0.24f, 1f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)

        sky.init()
        celestialLayer = CelestialLayer().also { it.init() }

        startTime = SystemClock.elapsedRealtime()
        initParticles()
        initClouds()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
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

        // v1.9.13：区分「黄昏(DUSK)」与「深夜(NIGHT)」—— 黄昏出夕阳暖色天空，
        // 天体层（星/月）仍按夜间逻辑（黄昏可见初星）
        val dusk = timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT || dusk
        // 1) 天空
        val cur = getSkyStops(currentWeatherType, night, dusk)
        val dst = getSkyStops(targetWeatherType, night, dusk)
        sky.drawSky(cur[0], cur[1], cur[2], cur[3], dst[0], dst[1], dst[2], dst[3], 1f - weatherBlend, animTime)
        // 2) 云（用天空底部色作为云底部着色）
        val ct = getCloudTint(currentWeatherType, night, dusk)
        sky.drawClouds(cloudData, cloudCount, animTime, ct[0], ct[1])
        // 3) 粒子
        sky.drawParticles(particleData, particleCount, animTime)
        // 4) 天体
        celestialLayer?.draw(currentWeatherType, night, animTime)
    }

    /** 仅夜间触发流星雨（长按星空） */
    fun triggerMeteorShowerIfNight() {
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT ||
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
        if (night) celestialLayer?.triggerMeteorShower()
    }

    private fun initParticles() {
        particleCount = 0
        val type = currentWeatherType
        // v1.9.13：降水强度分级 —— 小雨 0.45 / 中雨 0.8 / 大雨暴雨 1.25，驱动数量+尺寸+速度
        val inten = if (type == DynamicWeatherBackground.WeatherType.RAIN ||
            type == DynamicWeatherBackground.WeatherType.THUNDER ||
            type == DynamicWeatherBackground.WeatherType.SLEET ||
            type == DynamicWeatherBackground.WeatherType.HAIL
        ) weatherIntensity else 1f
        val count = when (type) {
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> (420 * inten).toInt()
            DynamicWeatherBackground.WeatherType.SNOW -> 300
            DynamicWeatherBackground.WeatherType.SAND -> 280
            DynamicWeatherBackground.WeatherType.WIND -> 120
            DynamicWeatherBackground.WeatherType.HAZE -> 90
            DynamicWeatherBackground.WeatherType.HAIL -> (180 * inten).toInt()
            DynamicWeatherBackground.WeatherType.SLEET -> (300 * inten).toInt()
            DynamicWeatherBackground.WeatherType.SMOKE -> 140
            DynamicWeatherBackground.WeatherType.FOG -> 110
            else -> 0
        }
        particleCount = count.coerceAtMost(maxParticles)
        for (i in 0 until particleCount) {
            val b = i * 7
            particleData[b] = Random.nextFloat() * 2f - 1f       // x NDC
            particleData[b + 1] = Random.nextFloat() * 2f - 1f    // y NDC
            particleData[b + 2] = when (type) {                   // size px
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                    (26f + Random.nextFloat() * 40f) * (0.72f + 0.38f * inten)
                DynamicWeatherBackground.WeatherType.SNOW -> 14f + Random.nextFloat() * 22f
                DynamicWeatherBackground.WeatherType.SAND -> 10f + Random.nextFloat() * 16f
                DynamicWeatherBackground.WeatherType.WIND -> 30f + Random.nextFloat() * 40f
                DynamicWeatherBackground.WeatherType.HAIL -> 18f + Random.nextFloat() * 22f
                DynamicWeatherBackground.WeatherType.SLEET -> 16f + Random.nextFloat() * 20f
                DynamicWeatherBackground.WeatherType.SMOKE -> 70f + Random.nextFloat() * 90f
                DynamicWeatherBackground.WeatherType.FOG -> 100f + Random.nextFloat() * 140f
                else -> 10f
            }
            particleData[b + 3] = when (type) {                    // alpha
                DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG ->
                    0.05f + Random.nextFloat() * 0.10f
                DynamicWeatherBackground.WeatherType.RAIN -> 0.35f + Random.nextFloat() * 0.45f
                else -> 0.45f + Random.nextFloat() * 0.5f
            }
            particleData[b + 4] = when (type) {                    // angle(弧度)，雨略斜
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                    0.10f + Random.nextFloat() * 0.08f
                else -> Random.nextFloat() * 6.2832f
            }
            particleData[b + 5] = when (type) {                    // type
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 0f
                DynamicWeatherBackground.WeatherType.SNOW -> 1f
                DynamicWeatherBackground.WeatherType.HAIL -> 2f
                DynamicWeatherBackground.WeatherType.SAND, DynamicWeatherBackground.WeatherType.HAZE -> 3f
                DynamicWeatherBackground.WeatherType.SLEET -> 1f
                DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG -> 3f
                DynamicWeatherBackground.WeatherType.WIND -> 0f
                else -> 1f
            }
            // 景深：越靠"后"越虚
            val depthRand = Random.nextFloat()
            particleData[b + 6] = depthRand
            particleData[b + 2] *= (1f + depthRand * 0.8f)
            pVel[i * 2] = when (type) {                            // vx NDC/s
                DynamicWeatherBackground.WeatherType.SAND -> 0.25f + Random.nextFloat() * 0.35f
                DynamicWeatherBackground.WeatherType.WIND -> 0.5f + Random.nextFloat() * 0.6f
                DynamicWeatherBackground.WeatherType.SMOKE -> 0.06f + Random.nextFloat() * 0.14f
                DynamicWeatherBackground.WeatherType.FOG -> 0.03f + Random.nextFloat() * 0.08f
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 0.06f + Random.nextFloat() * 0.05f
                else -> Random.nextFloat() * 0.06f - 0.03f
            }
            pVel[i * 2 + 1] = when (type) {                        // vy NDC/s (负=下落)
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                    -(1.4f + Random.nextFloat() * 1.0f) * (0.62f + 0.55f * inten)
                DynamicWeatherBackground.WeatherType.SNOW -> -(0.10f + Random.nextFloat() * 0.14f)
                DynamicWeatherBackground.WeatherType.HAIL -> -(1.6f + Random.nextFloat() * 0.8f)
                DynamicWeatherBackground.WeatherType.SLEET -> -(0.7f + Random.nextFloat() * 0.5f)
                DynamicWeatherBackground.WeatherType.SAND -> -(0.05f + Random.nextFloat() * 0.1f)
                DynamicWeatherBackground.WeatherType.SMOKE -> -(0.02f + Random.nextFloat() * 0.05f)
                DynamicWeatherBackground.WeatherType.FOG -> -(0.01f + Random.nextFloat() * 0.03f)
                else -> 0f
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (i in 0 until particleCount) {
            val b = i * 7
            particleData[b] += pVel[i * 2] * dt
            particleData[b + 1] += pVel[i * 2 + 1] * dt
            // 循环
            if (particleData[b + 1] < -1.1f) {
                particleData[b + 1] = 1.1f
                particleData[b] = Random.nextFloat() * 2f - 1f
            }
            if (particleData[b] > 1.1f) particleData[b] = -1.1f
            if (particleData[b] < -1.1f) particleData[b] = 1.1f
            // 雪花/雾轻微摆动
            val t = particleData[b + 5].toInt()
            if (t == 1 || t == 3) particleData[b] += sin(animTime * 1.2f + i) * 0.0008f
        }
    }

    private fun initClouds() {
        cloudCount = 0
        val type = currentWeatherType
        val count = when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY -> 18
            DynamicWeatherBackground.WeatherType.CLOUDY -> 46
            DynamicWeatherBackground.WeatherType.OVERCAST -> 70
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 60
            DynamicWeatherBackground.WeatherType.SNOW -> 44
            DynamicWeatherBackground.WeatherType.HAIL, DynamicWeatherBackground.WeatherType.SLEET -> 56
            DynamicWeatherBackground.WeatherType.FOG, DynamicWeatherBackground.WeatherType.HAZE -> 34
            else -> 30
        }
        cloudCount = count.coerceAtMost(maxClouds)
        // 云的"层"：越上层越小越远（更像真实层积云）
        for (i in 0 until cloudCount) {
            val b = i * 7
            cloudData[b] = Random.nextFloat() * 2.4f - 1.2f      // x NDC
            // y：多云/晴分布在中上，雨/阴铺满
            cloudData[b + 1] = when (type) {
                DynamicWeatherBackground.WeatherType.SUNNY, DynamicWeatherBackground.WeatherType.CLOUDY ->
                    0.0f + Random.nextFloat() * 0.9f
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER,
                DynamicWeatherBackground.WeatherType.OVERCAST ->
                    -0.6f + Random.nextFloat() * 1.5f
                else -> -0.4f + Random.nextFloat() * 1.3f
            }
            val base = when (type) {
                DynamicWeatherBackground.WeatherType.SUNNY -> 90f + Random.nextFloat() * 130f
                DynamicWeatherBackground.WeatherType.CLOUDY -> 120f + Random.nextFloat() * 170f
                DynamicWeatherBackground.WeatherType.OVERCAST -> 150f + Random.nextFloat() * 220f
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 160f + Random.nextFloat() * 240f
                DynamicWeatherBackground.WeatherType.SNOW -> 130f + Random.nextFloat() * 180f
                DynamicWeatherBackground.WeatherType.FOG, DynamicWeatherBackground.WeatherType.HAZE -> 180f + Random.nextFloat() * 220f
                else -> 120f + Random.nextFloat() * 160f
            }
            cloudBaseSize[i] = base
            cloudData[b + 2] = base
            cloudData[b + 3] = when (type) {
                DynamicWeatherBackground.WeatherType.SUNNY -> 0.30f + Random.nextFloat() * 0.35f
                DynamicWeatherBackground.WeatherType.CLOUDY -> 0.55f + Random.nextFloat() * 0.40f
                DynamicWeatherBackground.WeatherType.OVERCAST -> 0.70f + Random.nextFloat() * 0.30f
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 0.60f + Random.nextFloat() * 0.38f
                DynamicWeatherBackground.WeatherType.SNOW -> 0.55f + Random.nextFloat() * 0.38f
                else -> 0.40f + Random.nextFloat() * 0.35f
            }
            cloudData[b + 4] = Random.nextFloat() * 6.2832f   // rot
            cloudData[b + 5] = when (type) {                  // 纹理：0 puff 1 puff2 2 layer
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER,
                DynamicWeatherBackground.WeatherType.OVERCAST -> if (Random.nextFloat() < 0.55f) 2f else Random.nextInt(2).toFloat()
                else -> Random.nextInt(2).toFloat()
            }
            cloudData[b + 6] = 0.06f + Random.nextFloat() * 0.10f // 噪声位移强度（体积感）
            cloudVel[i] = (0.008f + Random.nextFloat() * 0.02f) * (if (Random.nextBoolean()) 1f else 1f)
        }
    }

    private fun updateClouds(dt: Float) {
        for (i in 0 until cloudCount) {
            val b = i * 7
            cloudData[b] += cloudVel[i] * dt
            if (cloudData[b] > 1.5f) cloudData[b] = -1.5f
            cloudData[b + 4] += 0.02f * dt
        }
    }

    /** 4 档天空色停靠：返回 [顶, 上中, 下中, 底] */
    private fun getSkyStops(
        type: DynamicWeatherBackground.WeatherType,
        night: Boolean,
        dusk: Boolean = false
    ): Array<FloatArray> {
        // 参考图取色：
        //  多云白天：顶 #3E7FD6 → 上 #6FA6E6 → 下 #A9CBEF → 底 #D6E6F5
        //  夜间晴：  顶 #2A2350 → 上 #3E3A78 → 下 #6B6296 → 底 #E8B98F(地平线暮色)
        //  中到大雨：顶 #4A5A6E → 上 #64768A → 下 #8698A8 → 底 #A9B6C0
        //  夕阳(v1.9.13)：顶 #2B3A67 → #6E4E86 → #C86A54 → 底 #FFCE8F(金橙地平线)
        if (dusk) {
            return when (type) {
                // 晴朗黄昏 → 夕阳暖色
                DynamicWeatherBackground.WeatherType.SUNNY, DynamicWeatherBackground.WeatherType.CLOUDY,
                DynamicWeatherBackground.WeatherType.WIND ->
                    arr4(0.169f, 0.227f, 0.404f, 0.431f, 0.306f, 0.525f, 0.784f, 0.416f, 0.329f, 1.0f, 0.808f, 0.561f)
                // 降水/阴沉黄昏 → 压暗的蓝灰
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                    arr4(0.09f, 0.11f, 0.17f, 0.14f, 0.17f, 0.25f, 0.22f, 0.26f, 0.34f, 0.30f, 0.34f, 0.42f)
                else ->
                    arr4(0.12f, 0.13f, 0.24f, 0.20f, 0.19f, 0.32f, 0.34f, 0.28f, 0.40f, 0.55f, 0.40f, 0.36f)
            }
        }
        if (night) {
            return when (type) {
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                    arr4(0.09f, 0.11f, 0.17f, 0.14f, 0.17f, 0.25f, 0.22f, 0.26f, 0.34f, 0.30f, 0.34f, 0.42f)
                DynamicWeatherBackground.WeatherType.SUNNY, DynamicWeatherBackground.WeatherType.CLOUDY ->
                    arr4(0.10f, 0.09f, 0.22f, 0.16f, 0.14f, 0.33f, 0.28f, 0.24f, 0.44f, 0.62f, 0.44f, 0.36f)
                else ->
                    arr4(0.08f, 0.10f, 0.18f, 0.15f, 0.18f, 0.28f, 0.24f, 0.28f, 0.38f, 0.34f, 0.38f, 0.46f)
            }
        }
        return when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY ->
                arr4(0.18f, 0.45f, 0.83f, 0.34f, 0.60f, 0.90f, 0.56f, 0.76f, 0.95f, 0.78f, 0.88f, 0.98f)
            DynamicWeatherBackground.WeatherType.CLOUDY ->
                arr4(0.24f, 0.50f, 0.84f, 0.44f, 0.65f, 0.90f, 0.66f, 0.80f, 0.94f, 0.84f, 0.90f, 0.96f)
            DynamicWeatherBackground.WeatherType.OVERCAST ->
                arr4(0.42f, 0.48f, 0.55f, 0.52f, 0.58f, 0.65f, 0.62f, 0.68f, 0.74f, 0.74f, 0.78f, 0.82f)
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                arr4(0.28f, 0.34f, 0.42f, 0.37f, 0.44f, 0.53f, 0.50f, 0.57f, 0.65f, 0.64f, 0.70f, 0.76f)
            DynamicWeatherBackground.WeatherType.SNOW ->
                arr4(0.55f, 0.62f, 0.72f, 0.66f, 0.72f, 0.81f, 0.78f, 0.83f, 0.89f, 0.90f, 0.93f, 0.96f)
            DynamicWeatherBackground.WeatherType.SAND ->
                arr4(0.52f, 0.40f, 0.24f, 0.66f, 0.54f, 0.34f, 0.78f, 0.66f, 0.44f, 0.88f, 0.78f, 0.56f)
            DynamicWeatherBackground.WeatherType.HAIL ->
                arr4(0.30f, 0.36f, 0.44f, 0.40f, 0.46f, 0.54f, 0.54f, 0.60f, 0.68f, 0.70f, 0.76f, 0.82f)
            DynamicWeatherBackground.WeatherType.SLEET ->
                arr4(0.40f, 0.46f, 0.55f, 0.50f, 0.56f, 0.65f, 0.64f, 0.70f, 0.78f, 0.80f, 0.85f, 0.90f)
            DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.HAZE ->
                arr4(0.48f, 0.50f, 0.52f, 0.58f, 0.60f, 0.62f, 0.68f, 0.70f, 0.72f, 0.80f, 0.82f, 0.84f)
            DynamicWeatherBackground.WeatherType.WIND ->
                arr4(0.34f, 0.40f, 0.48f, 0.44f, 0.50f, 0.58f, 0.58f, 0.64f, 0.70f, 0.72f, 0.78f, 0.84f)
            else ->
                arr4(0.24f, 0.48f, 0.82f, 0.46f, 0.66f, 0.90f, 0.66f, 0.80f, 0.94f, 0.84f, 0.90f, 0.96f)
        }
    }

    private fun arr4(
        r0: Float, g0: Float, b0: Float,
        r1: Float, g1: Float, b1: Float,
        r2: Float, g2: Float, b2: Float,
        r3: Float, g3: Float, b3: Float
    ): Array<FloatArray> = arrayOf(
        floatArrayOf(r0, g0, b0),  // 顶
        floatArrayOf(r1, g1, b1),  // 上中
        floatArrayOf(r2, g2, b2),  // 下中
        floatArrayOf(r3, g3, b3)   // 底
    )

    /** 云着色：[顶部色, 底部色] */
    private fun getCloudTint(
        type: DynamicWeatherBackground.WeatherType,
        night: Boolean,
        dusk: Boolean = false
    ): Array<FloatArray> {
        if (dusk) {
            // 夕阳：云顶被落日染金、云底偏紫灰
            return when (type) {
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                    arrayOf(floatArrayOf(0.55f, 0.52f, 0.60f), floatArrayOf(0.24f, 0.22f, 0.30f))
                else ->
                    arrayOf(floatArrayOf(1.05f, 0.88f, 0.74f), floatArrayOf(0.48f, 0.38f, 0.46f))
            }
        }
        if (night) return arrayOf(floatArrayOf(0.55f, 0.60f, 0.72f), floatArrayOf(0.22f, 0.26f, 0.38f))
        return when (type) {
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                arrayOf(floatArrayOf(0.72f, 0.76f, 0.82f), floatArrayOf(0.42f, 0.47f, 0.56f))
            DynamicWeatherBackground.WeatherType.OVERCAST ->
                arrayOf(floatArrayOf(0.82f, 0.85f, 0.88f), floatArrayOf(0.55f, 0.58f, 0.64f))
            DynamicWeatherBackground.WeatherType.SNOW ->
                arrayOf(floatArrayOf(1.0f, 1.0f, 1.0f), floatArrayOf(0.72f, 0.78f, 0.86f))
            else ->
                arrayOf(floatArrayOf(1.0f, 1.0f, 1.0f), floatArrayOf(0.80f, 0.85f, 0.92f))
        }
    }
}

