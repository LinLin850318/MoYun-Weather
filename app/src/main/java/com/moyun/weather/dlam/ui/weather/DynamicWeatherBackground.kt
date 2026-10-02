package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

import android.graphics.Bitmap
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.SweepGradient

/**
 * 动态天气背景（参考OPPO天气全息渲染效果，Canvas实现）。
 *
 * 集成至应用底层，根据天气和时间实时渲染：
 *  - 渐变天空（黎明/白天/黄昏/夜间）
 *  - 太阳/月亮（带光晕）
 *  - 闪烁星星（夜间）
 *  - 多层飘动云朵
 *  - 雨滴/雪花粒子
 *  - 闪电效果（雷暴）
 *  - 雾霾朦胧层
 *
 * 天气类型：晴/多云/阴/雨/雪/雷暴/雾/霾
 */
class DynamicWeatherBackground @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class WeatherType { SUNNY, CLOUDY, OVERCAST, RAIN, SNOW, THUNDER, FOG, HAZE, WIND, SAND, HAIL, SLEET, SMOKE }
    enum class TimeOfDay { DAWN, MORNING, NOON, AFTERNOON, DUSK, NIGHT }

    /**
     * 全中文天气词 → 动画类型映射。
     * 覆盖中国气象标准全部常见天气现象（含雨量/雪量分级、雷阵雨伴有冰雹、雨夹雪、
     * 冻雨、沙尘暴/浮尘扬沙/强沙尘暴、霾、烟等）。判定顺序：先特判后通用。
     */
    companion object {
        fun parseWeatherType(text: String?): WeatherType {
            if (text == null) return WeatherType.SUNNY
            return when {
                text.contains("冰雹") -> WeatherType.HAIL
                text.contains("雨夹雪") || text.contains("冻雨") -> WeatherType.SLEET
                text.contains("烟") -> WeatherType.SMOKE
                text.contains("雷") -> WeatherType.THUNDER
                text.contains("雪") -> WeatherType.SNOW
                // v1.9.13：修复「霜」此前落到 SUNNY 的问题（霜冻按冷白雪天渲染）
                text.contains("霜") -> WeatherType.SNOW
                text.contains("雨") -> WeatherType.RAIN
                text.contains("雾") -> WeatherType.FOG
                text.contains("霾") -> WeatherType.HAZE
                text.contains("沙") || text.contains("尘") || text.contains("扬沙") -> WeatherType.SAND
                text.contains("大风") || text.contains("风") -> WeatherType.WIND
                text.contains("阴") -> WeatherType.OVERCAST
                text.contains("多云") || text.contains("云") -> WeatherType.CLOUDY
                else -> WeatherType.SUNNY
            }
        }
    }

    private var weatherType = WeatherType.SUNNY
    private var isNight = false
    private var timeOfDay = TimeOfDay.NOON

    // 修复：未加载到天气数据（城市未就绪/网络慢）时，也默认按当前时间渲染背景
    // （清晨/正午/黄昏/夜晚色调随时间变化），而不是固定正午晴天。
    // 天气加载成功后 setWeather() 会按天气类型 + 时间重新设置。
    init {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        isNight = hour < 6 || hour >= 19
        timeOfDay = when (hour) {
            in 5..6 -> TimeOfDay.DAWN
            in 7..9 -> TimeOfDay.MORNING
            in 10..13 -> TimeOfDay.NOON
            in 14..16 -> TimeOfDay.AFTERNOON
            in 17..18 -> TimeOfDay.DUSK
            else -> TimeOfDay.NIGHT
        }
    }

    private var animTime = 0f
    private var isRunning = false

    // 粒子
    private data class Particle(var x: Float, var y: Float, var speed: Float, var size: Float, var drift: Float)
    private val rainDrops = mutableListOf<Particle>()
    private val snowFlakes = mutableListOf<Particle>()
    private val stars = mutableListOf<Star>()

    // 增强特效粒子
    private data class RainSplash(var x: Float, var y: Float, var life: Float, var maxLife: Float)
    private val rainSplashes = mutableListOf<RainSplash>()
    private data class SunRay(var angle: Float, var length: Float, var alpha: Float)
    private val sunRays = mutableListOf<SunRay>()
    private data class LightningBolt(var points: List<Pair<Float, Float>>, var life: Float, var maxLife: Float)
    private var lightningBolt: LightningBolt? = null
    private data class FogLayer(var y: Float, var speed: Float, var alpha: Int, var scale: Float)
    private val fogLayers = mutableListOf<FogLayer>()
    private data class DustParticle(var x: Float, var y: Float, var speed: Float, var size: Float, var alpha: Int)
    private val dustParticles = mutableListOf<DustParticle>()
    private data class Bird(var x: Float, var y: Float, var speed: Float, var wingPhase: Float)
    private val birds = mutableListOf<Bird>()
    // 大风条纹
    private data class WindStreak(var x: Float, var y: Float, var speed: Float, var length: Float, var alpha: Int)
    private val windStreaks = mutableListOf<WindStreak>()
    // 沙尘粒子（比普通尘埃更大更密集）
    private data class SandParticle(var x: Float, var y: Float, var speed: Float, var size: Float, var alpha: Int, var drift: Float)
    private val sandParticles = mutableListOf<SandParticle>()

    private data class Star(var x: Float, var y: Float, var size: Float, var phase: Float, var speed: Float)
    // 体积云实例：引用预渲染位图精灵 + 变换参数（近/远景视差）
    private data class CloudInst(
        var x: Float, var y: Float,
        var wFactor: Float,   // 显示宽度占屏幕宽度比例
        var speed: Float,     // px/秒（向左滚动）
        var alpha: Int,
        var sprite: Int       // 0=积云 1=卷云
    )
    // 光斑 bokeh
    private data class Bokeh(var x: Float, var y: Float, var r: Float, var alpha: Int)
    // 流星
    private data class Meteor(var x: Float, var y: Float, var angle: Float, var len: Float, var life: Float, var maxLife: Float)

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var atmosPaint: Paint? = null
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hailPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val splashPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val birdPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starTrailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bokehPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val meteorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    // ---- 预渲染位图与天体/光效结构（init/resize 时构建，onDraw 只做绘制）----
    private var cumulusBmp: Bitmap? = null      // 积云精灵
    private var cirrusBmp: Bitmap? = null       // 卷云精灵
    private var overcastBmp: Bitmap? = null     // 阴云幕精灵
    private var bokehBmp: Bitmap? = null        // 光斑精灵
    private var cloudStyle: Int = 0
    private val cloudInsts = mutableListOf<CloudInst>()
    private val starTrailPaths = mutableListOf<Path>()   // 5 条星轨弧（以天极为原点预构建）
    private var starTrailGain = 0f                        // 呼吸增益：晴夜1.0 / 多云夜0.5 / 其他0
    private val starTrailPhase = FloatArray(5)
    private val bokehs = mutableListOf<Bokeh>()
    private var meteor: Meteor? = null
    private var nextMeteor = 6f + Random.nextFloat() * 8f
    private var overcastScrollSpeed = 0f
    private var spritesReady = false
    private var lastBuiltWeather: WeatherType? = null
    private var lastBuiltNight: Boolean? = null

    private val CLOUD_NONE = 0
    private val CLOUD_CUMULUS = 1
    private val CLOUD_CIRRUS = 2
    private val CLOUD_OVERCAST = 3

    private var lightningAlpha = 0f
    private var nextLightning = 3f + Random.nextFloat() * 5f

    // 长按加速：OPPO天气风格，长按背景加速云/雨/雪移动并振动
    private var speedMultiplier = 1f
    fun setSpeedMultiplier(multiplier: Float) { speedMultiplier = multiplier }
    private var isLongPressing = false
    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onLongPress(e: MotionEvent) {
            isLongPressing = true
            speedMultiplier = 6f
            // 振动反馈：短震
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(30)
            }
        }
    })

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (isRunning) {
                animTime += 0.016f * speedMultiplier
                updateParticles()
                invalidate()
                postDelayed(this, 16)
            }
        }
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                viewTreeObserver.removeOnPreDrawListener(this)
                initParticles()
                return true
            }
        })
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            if (isLongPressing) {
                isLongPressing = false
                speedMultiplier = 1f
                // 释放时轻振动反馈
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(15)
                }
            }
        }
        return true
    }

    fun setWeather(weatherText: String?) {
        val newType = parseWeatherType(weatherText)
        if (newType != weatherType) {
            weatherType = newType
            initParticles()
        }
        setTimeOfDay(deriveTimeOfDay())
    }

    /**
     * 显式设置时段（v1.9.12）。供全局 [WeatherBackgroundHolder] 统一驱动，
     * 保证 Canvas 与 GL 两条渲染路径的昼夜配色完全一致。
     */
    fun setTimeOfDay(time: TimeOfDay) {
        timeOfDay = time
        isNight = time == TimeOfDay.NIGHT || time == TimeOfDay.DUSK
        val w = width.toFloat().takeIf { it > 0 } ?: 1080f
        val h = height.toFloat().takeIf { it > 0 } ?: 1920f
        ensureBuilt(w, h)
        postInvalidateOnAnimation()
    }

    /** 按本机时钟推导时段。 */
    fun deriveTimeOfDay(): TimeOfDay {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..6 -> TimeOfDay.DAWN
            in 7..10 -> TimeOfDay.MORNING
            in 11..13 -> TimeOfDay.NOON
            in 14..16 -> TimeOfDay.AFTERNOON
            in 17..19 -> TimeOfDay.DUSK
            else -> TimeOfDay.NIGHT
        }
    }

    fun start() {
        if (!isRunning) {
            isRunning = true
            post(frameRunnable)
        }
    }

    fun stop() {
        isRunning = false
        removeCallbacks(frameRunnable)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        start()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stop()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            buildSprites(w.toFloat(), h.toFloat())
            buildStarTrails(w.toFloat(), h.toFloat())
            setupBokeh(w.toFloat(), h.toFloat())
            lastBuiltWeather = weatherType
            lastBuiltNight = isNight
        }
    }

    private fun initParticles() {
        val w = width.toFloat().takeIf { it > 0 } ?: 1080f
        val h = height.toFloat().takeIf { it > 0 } ?: 1920f

        rainDrops.clear()
        snowFlakes.clear()
        stars.clear()
        cloudInsts.clear()
        rainSplashes.clear()
        sunRays.clear()
        fogLayers.clear()
        dustParticles.clear()
        birds.clear()
        bokehs.clear()
        lightningBolt = null
        meteor = null
        nextMeteor = 6f + Random.nextFloat() * 8f
        starTrailPaths.clear()
        starTrailGain = 0f

        // 星星（夜间）— OPPO风格：密集明亮的小星星
        if (isNight && weatherType != WeatherType.FOG && weatherType != WeatherType.HAZE) {
            repeat(120) {
                stars.add(Star(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h * 0.55f,
                    size = 0.8f + Random.nextFloat() * 2f,
                    phase = Random.nextFloat() * Math.PI.toFloat() * 2,
                    speed = 0.3f + Random.nextFloat() * 1.5f
                ))
            }
        }

        // 晴天：太阳光芒 + 飞鸟
        if (weatherType == WeatherType.SUNNY && !isNight) {
            repeat(12) {
                sunRays.add(SunRay(
                    angle = it * 30f + Random.nextFloat() * 10f,
                    length = w * 0.3f + Random.nextFloat() * w * 0.2f,
                    alpha = (15 + Random.nextInt(20)).toFloat()
                ))
            }
            repeat(3) {
                birds.add(Bird(
                    x = Random.nextFloat() * w,
                    y = h * (0.15f + Random.nextFloat() * 0.2f),
                    speed = 30f + Random.nextFloat() * 20f,
                    wingPhase = Random.nextFloat() * Math.PI.toFloat() * 2
                ))
            }
        }

        // 雨滴
        if (weatherType == WeatherType.RAIN || weatherType == WeatherType.THUNDER) {
            val count = if (weatherType == WeatherType.THUNDER) 150 else 100
            repeat(count) {
                rainDrops.add(Particle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    speed = 400f + Random.nextFloat() * 300f,
                    size = 2f + Random.nextFloat() * 2f,
                    drift = -20f + Random.nextFloat() * 40f
                ))
            }
        }

        // 雪花
        if (weatherType == WeatherType.SNOW) {
            repeat(120) {
                snowFlakes.add(Particle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    speed = 40f + Random.nextFloat() * 80f,
                    size = 2f + Random.nextFloat() * 5f,
                    drift = -30f + Random.nextFloat() * 60f
                ))
            }
        }

        // 雾层（雾天）：多层流动雾
        if (weatherType == WeatherType.FOG) {
            repeat(5) { i ->
                fogLayers.add(FogLayer(
                    y = h * (0.2f + i * 0.15f),
                    speed = 8f + Random.nextFloat() * 12f,
                    alpha = 40 + Random.nextInt(40),
                    scale = 1.5f + Random.nextFloat() * 1.5f
                ))
            }
        }

        // 尘埃粒子（霾天）
        if (weatherType == WeatherType.HAZE) {
            repeat(60) {
                dustParticles.add(DustParticle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    speed = 10f + Random.nextFloat() * 20f,
                    size = 1f + Random.nextFloat() * 3f,
                    alpha = 30 + Random.nextInt(50)
                ))
            }
        }

        // 大风条纹（大风天）
        if (weatherType == WeatherType.WIND) {
            repeat(40) {
                windStreaks.add(WindStreak(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    speed = 300f + Random.nextFloat() * 400f,
                    length = 40f + Random.nextFloat() * 80f,
                    alpha = 20 + Random.nextInt(40)
                ))
            }
        }

        // 沙尘粒子（沙尘天）
        if (weatherType == WeatherType.SAND) {
            repeat(150) {
                sandParticles.add(SandParticle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    speed = 150f + Random.nextFloat() * 250f,
                    size = 2f + Random.nextFloat() * 6f,
                    alpha = 40 + Random.nextInt(80),
                    drift = -10f + Random.nextFloat() * 20f
                ))
            }
        }

        // 预渲染天空体积云 / 星轨 / 光斑（保持雨/雪/雷/雾/沙等粒子不变）
        ensureBuilt(w, h)
    }

    private fun updateParticles() {
        val w = width.toFloat()
        val h = height.toFloat()
        val dt = 0.016f * speedMultiplier

        // 体积云（近/远景）视差滚动（向左）
        if (cloudStyle == CLOUD_CUMULUS || cloudStyle == CLOUD_CIRRUS) {
            cloudInsts.forEach { c ->
                c.x -= c.speed * dt
                if (c.x + c.wFactor * w < -60f) c.x = w + 60f
            }
        }
        // 阴云幕由 animTime 驱动滚动，无需逐帧更新实例

        // 雨滴 + 落地飞溅
        rainDrops.forEach { r ->
            r.y += r.speed * dt
            r.x += r.drift * dt
            if (r.y > h) {
                r.y = -20f
                r.x = Random.nextFloat() * w
                // 生成雨滴飞溅
                if (Random.nextFloat() < 0.3f) {
                    rainSplashes.add(RainSplash(
                        x = r.x, y = h - 5f,
                        life = 0f, maxLife = 0.3f + Random.nextFloat() * 0.2f
                    ))
                }
            }
            if (r.x < -20) r.x = w + 20
            if (r.x > w + 20) r.x = -20f
        }

        // 雨滴飞溅更新
        rainSplashes.removeAll { it.life >= it.maxLife }
        rainSplashes.forEach { it.life += dt }

        // 雪花
        snowFlakes.forEach { s ->
            s.y += s.speed * dt
            s.x += sin(animTime * 2 + s.y * 0.01f) * s.drift * dt
            if (s.y > h) {
                s.y = -20f
                s.x = Random.nextFloat() * w
            }
        }

        // 闪电
        if (weatherType == WeatherType.THUNDER) {
            nextLightning -= dt
            if (nextLightning <= 0) {
                lightningAlpha = 0.8f + Random.nextFloat() * 0.2f
                nextLightning = 2f + Random.nextFloat() * 6f
                // 生成锯齿闪电
                val startX = w * (0.2f + Random.nextFloat() * 0.6f)
                val points = mutableListOf(startX to 0f)
                var cx = startX
                var cy = 0f
                while (cy < h * 0.6f) {
                    cx += -30f + Random.nextFloat() * 60f
                    cy += 30f + Random.nextFloat() * 50f
                    points.add(cx to cy)
                }
                lightningBolt = LightningBolt(points, 0f, 0.25f)
            }
            lightningAlpha = (lightningAlpha - dt * 3f).coerceAtLeast(0f)
            lightningBolt?.let { bolt ->
                bolt.life += dt
                if (bolt.life >= bolt.maxLife) lightningBolt = null
            }
        }

        // 太阳光芒缓慢旋转
        sunRays.forEach { it.angle += dt * 3f }

        // 飞鸟
        birds.forEach { b ->
            b.x += b.speed * dt
            b.wingPhase += dt * 8f
            if (b.x > w + 50) {
                b.x = -50f
                b.y = h * (0.15f + Random.nextFloat() * 0.2f)
            }
        }

        // 雾层流动
        fogLayers.forEach { f ->
            f.y += sin(animTime + f.y * 0.01f) * f.speed * dt * 0.3f
        }

        // 尘埃粒子飘动
        dustParticles.forEach { d ->
            d.x += d.speed * dt
            d.y += sin(animTime * 1.5f + d.x * 0.01f) * 5f * dt
            if (d.x > w + 10) d.x = -10f
        }

        // 大风条纹
        windStreaks.forEach { ws ->
            ws.x += ws.speed * dt
            ws.y += sin(animTime * 3 + ws.x * 0.005f) * 20f * dt
            if (ws.x > w + ws.length) {
                ws.x = -ws.length
                ws.y = Random.nextFloat() * h
            }
        }

        // 沙尘粒子
        sandParticles.forEach { s ->
            s.x += s.speed * dt
            s.y += s.drift * dt + sin(animTime * 4 + s.x * 0.01f) * 10f * dt
            if (s.x > w + 10) {
                s.x = -10f
                s.y = Random.nextFloat() * h
            }
        }

        // 光斑 bokeh 漂动（上-左）
        if (bokehs.isNotEmpty()) {
            val vx = w * 0.004f * dt
            bokehs.forEach { b ->
                b.x -= vx
                b.y -= vx
                if (b.x < -b.r) b.x = w + b.r
                if (b.y < -b.r) b.y = h + b.r
            }
        }

        // 流星（晴夜专属，最多 1 条）
        if (weatherType == WeatherType.SUNNY && isNight) {
            nextMeteor -= dt
            if (meteor == null && nextMeteor <= 0f) {
                meteor = Meteor(
                    x = Random.nextFloat() * w * 0.9f,
                    y = Random.nextFloat() * h * 0.4f,
                    angle = 0f,
                    len = w * 0.15f,
                    life = 0f, maxLife = 0.7f
                )
            }
            meteor?.let { m ->
                m.life += dt
                if (m.life >= m.maxLife) {
                    meteor = null
                    nextMeteor = 6f + Random.nextFloat() * 8f
                }
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // 1. 渐变天空
        drawSky(canvas, w, h)

        // 2. 星星（夜间）+ 星轨
        if (isNight) {
            drawStars(canvas)
            drawStarTrails(canvas, w, h)
        }

        // 3. 太阳光芒（晴天白天）
        if (weatherType == WeatherType.SUNNY && !isNight) drawSunRays(canvas, w, h)

        // 4. 太阳/月亮 + 流星（晴夜）/ 光斑（白天）
        if (weatherType == WeatherType.SUNNY || weatherType == WeatherType.CLOUDY) {
            if (isNight) {
                drawMoon(canvas, w, h)
                drawMeteor(canvas, w, h)
            } else {
                drawSun(canvas, w, h)
                drawBokeh(canvas, w, h)
            }
        }

        // 5. 飞鸟（晴天白天）
        if (weatherType == WeatherType.SUNNY && !isNight) drawBirds(canvas)

        // 6. 云朵
        drawClouds(canvas, w, h)

        // 7. 雨 + 雨滴飞溅 + 地面湿润反光
        if (weatherType == WeatherType.RAIN || weatherType == WeatherType.THUNDER) {
            drawRain(canvas)
            drawRainSplashes(canvas, w, h)
            drawWetGround(canvas, w, h)
        }

        // 8. 雪 + 底部积雪
        if (weatherType == WeatherType.SNOW) {
            drawSnow(canvas)
            drawSnowAccumulation(canvas, w, h)
        }

        // 9. 闪电（锯齿 + 全屏闪光）
        if (weatherType == WeatherType.THUNDER) {
            lightningBolt?.let { drawLightningBolt(canvas, it) }
            if (lightningAlpha > 0) {
                flashPaint.color = Color.argb((lightningAlpha * 255).toInt(), 200, 220, 255)
                canvas.drawRect(0f, 0f, w, h, flashPaint)
            }
        }

        // 10. 雾层（雾天）
        if (weatherType == WeatherType.FOG) drawFogLayers(canvas, w, h)

        // 11. 尘埃粒子（霾天）
        if (weatherType == WeatherType.HAZE) drawDustParticles(canvas)

        // 12. 大风条纹
        if (weatherType == WeatherType.WIND) drawWindStreaks(canvas)

        // 13. 沙尘粒子
        if (weatherType == WeatherType.SAND) drawSandParticles(canvas)

        // 13.1 冰雹（Canvas 兜底：用雨滴 + 半透明白点叠加）
        if (weatherType == WeatherType.HAIL) {
            drawRain(canvas)
            drawHailChips(canvas, w, h)
        }
        // 13.2 雨夹雪（Canvas 兜底：雨 + 雪叠加）
        if (weatherType == WeatherType.SLEET) {
            drawRain(canvas)
            drawSnow(canvas)
        }
        // 13.3 烟（Canvas 兜底：灰白弥漫层）
        if (weatherType == WeatherType.SMOKE) drawFogLayers(canvas, w, h)

        // 14. 雾霾覆盖层
        if (weatherType == WeatherType.FOG || weatherType == WeatherType.HAZE || weatherType == WeatherType.SAND) {
            drawFog(canvas, w, h)
        }
    }

    // ---- 晴天特效：太阳光芒 ----
    private fun drawSunRays(canvas: Canvas, w: Float, h: Float) {
        val (cx, cy) = when (timeOfDay) {
            TimeOfDay.DAWN -> w * 0.15f to h * 0.55f
            TimeOfDay.MORNING -> w * 0.35f to h * 0.28f
            TimeOfDay.NOON -> w * 0.5f to h * 0.12f
            TimeOfDay.AFTERNOON -> w * 0.65f to h * 0.25f
            TimeOfDay.DUSK -> w * 0.85f to h * 0.55f
            TimeOfDay.NIGHT -> w * 0.75f to h * 0.18f
        }
        sunRays.forEach { ray ->
            val rad = Math.toRadians(ray.angle.toDouble()).toFloat()
            val endX = cx + cos(rad) * ray.length
            val endY = cy + sin(rad) * ray.length
            rayPaint.shader = LinearGradient(cx, cy, endX, endY,
                intArrayOf(Color.argb(ray.alpha.toInt(), 255, 230, 150), Color.argb(0, 255, 230, 150)),
                null, Shader.TileMode.CLAMP)
            rayPaint.strokeWidth = 40f
            rayPaint.style = Paint.Style.STROKE
            rayPaint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(cx, cy, endX, endY, rayPaint)
        }
        rayPaint.shader = null
    }

    // ---- 晴天特效：飞鸟 ----
    private fun drawBirds(canvas: Canvas) {
        birdPaint.color = Color.argb(180, 40, 40, 50)
        birdPaint.style = Paint.Style.STROKE
        birdPaint.strokeWidth = 2.5f
        birdPaint.strokeCap = Paint.Cap.ROUND
        birds.forEach { b ->
            val wing = sin(b.wingPhase) * 6f
            // 左翅膀
            canvas.drawLine(b.x, b.y, b.x - 10f, b.y - wing, birdPaint)
            // 右翅膀
            canvas.drawLine(b.x, b.y, b.x + 10f, b.y - wing, birdPaint)
        }
    }

    // ---- 雨天特效：雨滴飞溅 ----
    private fun drawRainSplashes(canvas: Canvas, w: Float, h: Float) {
        splashPaint.style = Paint.Style.STROKE
        splashPaint.strokeWidth = 1.5f
        rainSplashes.forEach { s ->
            val progress = s.life / s.maxLife
            val radius = 2f + progress * 12f
            val alpha = ((1 - progress) * 120).toInt()
            splashPaint.color = Color.argb(alpha, 180, 210, 240)
            canvas.drawCircle(s.x, h - 3f, radius, splashPaint)
        }
    }

    // ---- 雨天特效：地面湿润反光 ----
    private fun drawWetGround(canvas: Canvas, w: Float, h: Float) {
        // 底部湿润地面渐变（模拟OPPO天气的地面反光）
        val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        groundPaint.shader = LinearGradient(0f, h * 0.75f, 0f, h,
            intArrayOf(0x00000000, 0x224A90D9.toInt(), 0x443A7BC8.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h * 0.75f, w, h, groundPaint)
        // 水波纹反光
        groundPaint.shader = null
        groundPaint.color = Color.argb(30, 150, 190, 230)
        groundPaint.style = Paint.Style.STROKE
        groundPaint.strokeWidth = 1f
        for (i in 0..3) {
            val y = h * 0.82f + i * h * 0.04f
            val offset = sin(animTime * 0.5f + i) * 20f
            canvas.drawLine(0f + offset, y, w * 0.3f + offset, y, groundPaint)
            canvas.drawLine(w * 0.5f - offset, y + 5, w * 0.8f - offset, y + 5, groundPaint)
        }
    }

    // ---- 雪天特效：底部积雪 ----
    private fun drawSnowAccumulation(canvas: Canvas, w: Float, h: Float) {
        snowPaint.style = Paint.Style.FILL
        // 底部积雪渐变
        snowPaint.shader = LinearGradient(0f, h * 0.88f, 0f, h,
            intArrayOf(0x00FFFFFF.toInt(), 0x44FFFFFF.toInt(), 0x88FFFFFF.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        // 波浪形积雪边缘
        val path = Path()
        path.moveTo(0f, h)
        path.lineTo(0f, h * 0.92f)
        for (x in 0..w.toInt() step 20) {
            val y = h * 0.92f + sin(x * 0.02f + animTime) * 4f
            path.lineTo(x.toFloat(), y)
        }
        path.lineTo(w, h)
        path.close()
        canvas.drawPath(path, snowPaint)
        snowPaint.shader = null
    }

    // ---- 雷暴特效：锯齿闪电 ----
    private fun drawLightningBolt(canvas: Canvas, bolt: LightningBolt) {
        val progress = bolt.life / bolt.maxLife
        val alpha = ((1 - progress) * 255).toInt()
        boltPaint.style = Paint.Style.STROKE
        boltPaint.strokeWidth = 4f
        boltPaint.strokeCap = Paint.Cap.ROUND
        boltPaint.color = Color.argb(alpha, 220, 235, 255)
        boltPaint.setShadowLayer(15f, 0f, 0f, Color.argb(alpha, 150, 180, 255))
        val path = Path()
        bolt.points.forEachIndexed { i, (x, y) ->
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, boltPaint)
        boltPaint.setShadowLayer(0f, 0f, 0f, 0)
    }

    // ---- 雾天特效：多层流动雾 ----
    private fun drawFogLayers(canvas: Canvas, w: Float, h: Float) {
        fogLayers.forEach { f ->
            fogPaint.style = Paint.Style.FILL
            fogPaint.shader = LinearGradient(0f, f.y - 60 * f.scale, 0f, f.y + 60 * f.scale,
                intArrayOf(0x00FFFFFF.toInt(), Color.argb(f.alpha, 220, 225, 230), 0x00FFFFFF.toInt()),
                null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, f.y - 60 * f.scale, w, f.y + 60 * f.scale, fogPaint)
        }
        fogPaint.shader = null
    }

    // ---- 霾天特效：尘埃粒子 ----
    private fun drawDustParticles(canvas: Canvas) {
        dustPaint.style = Paint.Style.FILL
        dustParticles.forEach { d ->
            dustPaint.color = Color.argb(d.alpha, 180, 150, 100)
            canvas.drawCircle(d.x, d.y, d.size, dustPaint)
        }
    }

    // ---- 大风特效：风条纹 ----
    private fun drawWindStreaks(canvas: Canvas) {
        rayPaint.style = Paint.Style.STROKE
        rayPaint.strokeWidth = 2f
        rayPaint.strokeCap = Paint.Cap.ROUND
        windStreaks.forEach { ws ->
            rayPaint.color = Color.argb(ws.alpha, 220, 230, 240)
            canvas.drawLine(ws.x, ws.y, ws.x + ws.length, ws.y + sin(animTime * 3 + ws.x * 0.01f) * 5f, rayPaint)
        }
    }

    // ---- 沙尘特效：黄褐色沙尘粒子 ----
    private fun drawSandParticles(canvas: Canvas) {
        dustPaint.style = Paint.Style.FILL
        sandParticles.forEach { s ->
            dustPaint.color = Color.argb(s.alpha, 190, 150, 80)
            canvas.drawCircle(s.x, s.y, s.size, dustPaint)
        }
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float) {
        val base = skyColorsFor(weatherType, timeOfDay)
        val colors = applyBgStyle(base)
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h, colors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, skyPaint)

        // v1.9.12：地平线大气霾带（越靠近底部越朦胧），提升真实感
        if (atmosPaint == null) atmosPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val horizonAlpha = when (weatherType) {
            WeatherType.FOG, WeatherType.HAZE, WeatherType.SMOKE -> 0.34f
            WeatherType.RAIN, WeatherType.THUNDER, WeatherType.OVERCAST -> 0.22f
            WeatherType.SNOW -> 0.26f
            else -> 0.14f
        }
        val horizonTint = if (isNight) 0xFF1a2030.toInt() else 0xFFDCE6F0.toInt()
        val hr = Color.red(horizonTint); val hg = Color.green(horizonTint); val hb = Color.blue(horizonTint)
        atmosPaint!!.shader = LinearGradient(
            0f, h * 0.5f, 0f, h,
            intArrayOf(
                Color.argb(0, hr, hg, hb),
                Color.argb((horizonAlpha * 255).toInt(), hr, hg, hb)
            ),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.5f, w, h, atmosPaint!!)
        atmosPaint!!.shader = null
    }

    /**
     * 按所选背景风格对天空色做风格化处理：
     *  - OPPO：提升饱和与明度，色彩更通透鲜艳（参考 OPPO 天气全息渐变）
     *  - 小米：轻微降饱和、提亮，色调更柔和写实（参考小米天气）
     */
    private fun applyBgStyle(colors: IntArray): IntArray {
        return when (com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle) {
            "oppo" -> colors.map { adjustColor(it, satMul = 1.22f, brightMul = 1.08f) }.toIntArray()
            "miui" -> colors.map { adjustColor(it, satMul = 0.88f, brightMul = 1.05f) }.toIntArray()
            else -> colors
        }
    }

    private fun adjustColor(c: Int, satMul: Float, brightMul: Float): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(c, hsv)
        hsv[1] = (hsv[1] * satMul).coerceIn(0f, 1f)
        hsv[2] = (hsv[2] * brightMul).coerceIn(0f, 1f)
        return (android.graphics.Color.alpha(c) shl 24) or
            (android.graphics.Color.HSVToColor(hsv) and 0x00FFFFFF)
    }

    /**
     * 当前天气 + 当前时段下的「天空顶部色」（渐变第一个色标）。
     *
     * 供液态玻璃工具条判断**真实背景**的明暗：动态天气背景是全局绘制在页面最底层的，
     * 它的明暗与主题调色板无关。过去玻璃取色只看 `ThemeController.bgTop`，
     * 在「浅色主题 + 夜间天空」这类组合下会把深色天空误判成浅色，
     * 于是底栏取浅色玻璃，在深色天空上变成一块突兀的浅灰板（用户反馈「底栏颜色不对」）。
     */
    fun skyTopColorNow(): Int = skyColorsFor(weatherType, timeOfDay).first()

    /**
     * 4 档多停靠点渐变：天空顶部→底部（依据 ColorOS 天气参考视频实测规格调校：
     * 深靛蓝夜空、紫粉晨昏、蔚蓝昼空、灰蓝阴夜等质感，整体加深降饱和避免过亮）。
     */
    private fun skyColorsFor(type: WeatherType, time: TimeOfDay): IntArray = when (type) {
        WeatherType.SUNNY -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF080E33.toInt(), 0xFF16204A.toInt(), 0xFF1E2A55.toInt(), 0xFF232F5E.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF313D83.toInt(), 0xFF766BA9.toInt(), 0xFF9E78A5.toInt(), 0xFFDA9EA5.toInt())
            else -> intArrayOf(0xFF436BC1.toInt(), 0xFF4F7BD9.toInt(), 0xFF5486E4.toInt(), 0xFF78A2F4.toInt())
        }
        WeatherType.CLOUDY -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF070626.toInt(), 0xFF0D1338.toInt(), 0xFF141B45.toInt(), 0xFF1B274F.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF2A2E5A.toInt(), 0xFF4A4A7E.toInt(), 0xFF6E6A92.toInt(), 0xFF9A8EA0.toInt())
            else -> intArrayOf(0xFF1E2A38.toInt(), 0xFF31455A.toInt(), 0xFF4A647E.toInt(), 0xFF6E8AA8.toInt())
        }
        WeatherType.OVERCAST -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF2A3550.toInt(), 0xFF3A4660.toInt(), 0xFF4C5B7A.toInt(), 0xFF5C677E.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF2E3242.toInt(), 0xFF404656.toInt(), 0xFF565E72.toInt(), 0xFF747C90.toInt())
            else -> intArrayOf(0xFF2A323C.toInt(), 0xFF3A4452.toInt(), 0xFF4E5A6A.toInt(), 0xFF6A788A.toInt())
        }
        WeatherType.RAIN -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF050810.toInt(), 0xFF0C101C.toInt(), 0xFF141A2A.toInt(), 0xFF1C2438.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF0A0F2E.toInt(), 0xFF121A4A.toInt(), 0xFF1A237E.toInt(), 0xFF283593.toInt())
            else -> intArrayOf(0xFF0D1442.toInt(), 0xFF1A237E.toInt(), 0xFF283593.toInt(), 0xFF36408F.toInt())
        }
        WeatherType.THUNDER -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF030510.toInt(), 0xFF080C1E.toInt(), 0xFF0F1528.toInt(), 0xFF161E34.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF080818.toInt(), 0xFF0D0D20.toInt(), 0xFF12122A.toInt(), 0xFF1A1A2E.toInt())
            else -> intArrayOf(0xFF0D0D20.toInt(), 0xFF12122A.toInt(), 0xFF1A1A2E.toInt(), 0xFF223052.toInt())
        }
        WeatherType.SNOW -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF080E18.toInt(), 0xFF121C2E.toInt(), 0xFF1E2C42.toInt(), 0xFF2A3C58.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF5B6BA0.toInt(), 0xFF7986CB.toInt(), 0xFF9FA8DA.toInt(), 0xFFC5CAE9.toInt())
            else -> intArrayOf(0xFF2A78A8.toInt(), 0xFF4E9AC8.toInt(), 0xFF82C2E0.toInt(), 0xFFB8E2F2.toInt())
        }
        WeatherType.FOG -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF121212.toInt(), 0xFF1E1E1E.toInt(), 0xFF2A2A2A.toInt(), 0xFF363636.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF607D8B.toInt())
            else -> intArrayOf(0xFF455A64.toInt(), 0xFF607D8B.toInt(), 0xFF78909C.toInt(), 0xFF94A8B4.toInt())
        }
        WeatherType.HAZE -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF12100C.toInt(), 0xFF1E1A14.toInt(), 0xFF2A241C.toInt(), 0xFF363028.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF5D4037.toInt(), 0xFF6D4C41.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt())
            else -> intArrayOf(0xFF6D4C41.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBFA89C.toInt())
        }
        WeatherType.WIND -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF080C10.toInt(), 0xFF10161C.toInt(), 0xFF182028.toInt(), 0xFF222C36.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF1A2226.toInt(), 0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt())
            else -> intArrayOf(0xFF1E282D.toInt(), 0xFF2E3A42.toInt(), 0xFF44525C.toInt(), 0xFF5E6E78.toInt())
        }
        WeatherType.SAND -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF1A1410.toInt(), 0xFF261E18.toInt(), 0xFF322820.toInt(), 0xFF3E3024.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF5D4037.toInt(), 0xFF6D4C41.toInt(), 0xFF795548.toInt(), 0xFF8D6E63.toInt())
            else -> intArrayOf(0xFF6D4C41.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCA89C.toInt())
        }
        WeatherType.HAIL, WeatherType.SLEET -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF050810.toInt(), 0xFF0C101C.toInt(), 0xFF141A2A.toInt(), 0xFF1C2438.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF0C1428.toInt(), 0xFF16222E.toInt(), 0xFF1E2C40.toInt(), 0xFF2A3A54.toInt())
            else -> intArrayOf(0xFF142444.toInt(), 0xFF1E2E50.toInt(), 0xFF2A3A5C.toInt(), 0xFF3C4E72.toInt())
        }
        WeatherType.SMOKE -> when (time) {
            TimeOfDay.NIGHT -> intArrayOf(0xFF0C0E12.toInt(), 0xFF16181E.toInt(), 0xFF20222A.toInt(), 0xFF2C2E36.toInt())
            TimeOfDay.DAWN, TimeOfDay.DUSK -> intArrayOf(0xFF26292E.toInt(), 0xFF34373C.toInt(), 0xFF42454A.toInt(), 0xFF5E6166.toInt())
            else -> intArrayOf(0xFF2B2F35.toInt(), 0xFF3B3F45.toInt(), 0xFF4B4F55.toInt(), 0xFF5E6268.toInt())
        }
    }

    private fun drawStars(canvas: Canvas) {
        stars.forEach { s ->
            val twinkle = 0.5f + 0.5f * (0.5f + 0.5f * sin(animTime * s.speed + s.phase))
            starPaint.color = Color.argb((twinkle * 230).toInt(), 240, 245, 255)
            starPaint.strokeWidth = s.size
            canvas.drawPoint(s.x, s.y, starPaint)
            // 大星星加十字光芒
            if (s.size > 2f) {
                starPaint.color = Color.argb((twinkle * 100).toInt(), 255, 255, 255)
                starPaint.strokeWidth = 0.8f
                canvas.drawLine(s.x - s.size * 2, s.y, s.x + s.size * 2, s.y, starPaint)
                canvas.drawLine(s.x, s.y - s.size * 2, s.x, s.y + s.size * 2, starPaint)
            }
        }
    }

    private fun drawSun(canvas: Canvas, w: Float, h: Float) {
        // 太阳位置随时间段变化：黎明低左→正午高中→黄昏低右
        val (cx, cy) = when (timeOfDay) {
            TimeOfDay.DAWN -> w * 0.15f to h * 0.55f
            TimeOfDay.MORNING -> w * 0.35f to h * 0.28f
            TimeOfDay.NOON -> w * 0.5f to h * 0.12f
            TimeOfDay.AFTERNOON -> w * 0.65f to h * 0.25f
            TimeOfDay.DUSK -> w * 0.85f to h * 0.55f
            TimeOfDay.NIGHT -> w * 0.75f to h * 0.18f // 不应显示
        }
        val radius = w * 0.075f

        // 大柔光（径向，半径 w*0.22，alpha 70→0）
        sunPaint.shader = RadialGradient(cx, cy, w * 0.22f,
            intArrayOf(0x46FFFDF4.toInt(), 0x1CFFFDF4.toInt(), 0x00FFFDF4.toInt()),
            floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, w * 0.22f, sunPaint)

        // 亮核（白金 #FFFDF4）
        sunPaint.shader = RadialGradient(cx, cy, radius,
            intArrayOf(0xFFFFFDF4.toInt(), 0xFFFFFDF4.toInt(), 0xFFFCEFCB.toInt()),
            floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, sunPaint)
        sunPaint.shader = null

        // 彩虹日晕（SweepGradient 环，普通 alpha 叠加避免性能坑）
        val haloR = w * 0.13f
        val ringW = w * 0.02f
        val sweep = SweepGradient(cx, cy,
            intArrayOf(0xFFFF4D4D.toInt(), 0xFFFFA64D.toInt(), 0xFFFFE04D.toInt(),
                       0xFF4DFF7A.toInt(), 0xFF4D9DFF.toInt(), 0xFFFF4D4D.toInt()),
            null)
        val haloAlpha = if (timeOfDay == TimeOfDay.DAWN || timeOfDay == TimeOfDay.DUSK) 36 else 26
        sunPaint.shader = sweep
        sunPaint.alpha = haloAlpha
        sunPaint.style = Paint.Style.STROKE
        sunPaint.strokeWidth = ringW
        sunPaint.strokeCap = Paint.Cap.BUTT
        canvas.drawCircle(cx, cy, haloR, sunPaint)
        sunPaint.shader = null
        sunPaint.alpha = 255
        sunPaint.style = Paint.Style.FILL
    }

    private fun drawMoon(canvas: Canvas, w: Float, h: Float) {
        // OPPO风格：月亮位于左上方，明亮白光晕
        val cx = w * 0.2f
        val cy = h * 0.16f
        val radius = w * 0.055f
        // 光晕缓慢呼吸（±15%，周期 8s）
        val breath = 1f + 0.15f * sin(animTime * (2f * Math.PI.toFloat() / 8f))
        val glowR = radius * 3.5f * breath

        // 3 层暖白光晕（alpha 60/32/16，#FFF7E8）
        moonPaint.shader = RadialGradient(cx, cy, glowR,
            intArrayOf(0x3CFFF7E8.toInt(), 0x20FFF7E8.toInt(), 0x10FFF7E8.toInt(), 0x00FFF7E8.toInt()),
            floatArrayOf(0f, 0.4f, 0.7f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, glowR, moonPaint)

        // 亮核（#F6F9FF，2 层圆柔化边缘）
        moonPaint.shader = null
        moonPaint.color = 0xFFF6F9FF.toInt()
        moonPaint.alpha = 130
        canvas.drawCircle(cx, cy, radius * 1.2f, moonPaint)
        moonPaint.alpha = 255
        moonPaint.shader = RadialGradient(cx - radius * 0.2f, cy - radius * 0.2f, radius,
            intArrayOf(0xFFF6F9FF.toInt(), 0xFFF6F9FF.toInt(), 0xFFE8EEF5.toInt()),
            floatArrayOf(0f, 0.75f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, moonPaint)

        // 月海阴影（微妙的灰色斑点，增加真实感）
        moonPaint.shader = null
        moonPaint.color = Color.argb(22, 150, 160, 180)
        canvas.drawCircle(cx + radius * 0.2f, cy + radius * 0.15f, radius * 0.3f, moonPaint)
        moonPaint.color = Color.argb(18, 150, 160, 180)
        canvas.drawCircle(cx - radius * 0.15f, cy - radius * 0.25f, radius * 0.2f, moonPaint)
        moonPaint.color = Color.argb(16, 150, 160, 180)
        canvas.drawCircle(cx + radius * 0.35f, cy - radius * 0.1f, radius * 0.15f, moonPaint)
        canvas.drawCircle(cx - radius * 0.3f, cy + radius * 0.3f, radius * 0.18f, moonPaint)

        moonPaint.shader = null
        moonPaint.alpha = 255
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float) {
        if (cloudStyle == CLOUD_NONE) return
        cloudPaint.isFilterBitmap = true
        if (cloudStyle == CLOUD_OVERCAST) {
            // 阴云幕：顶部 ~35% 大云幕，缓慢左移 + 正弦 billowing 起伏
            val bmp = overcastBmp ?: return
            val cw = bmp.width.toFloat()
            val ch = bmp.height.toFloat()
            var baseX = -(animTime * overcastScrollSpeed) % cw
            if (baseX > 0f) baseX -= cw
            val y = -h * 0.05f + sin(animTime * (2f * Math.PI.toFloat() / 9f)) * h * 0.008f
            cloudPaint.alpha = 255
            repeat(2) { i ->
                val x = baseX + i * cw
                canvas.drawBitmap(bmp, null, RectF(x, y, x + cw, y + ch), cloudPaint)
            }
            return
        }
        // 积云 / 卷云：预渲染精灵 + 近/远景视差
        val bmp = if (cloudStyle == CLOUD_CIRRUS) cirrusBmp else cumulusBmp
        if (bmp == null) return
        cloudInsts.forEach { c ->
            val dw = c.wFactor * w
            val dh = dw * bmp.height / bmp.width
            cloudPaint.alpha = c.alpha
            canvas.drawBitmap(bmp, null, RectF(c.x, c.y, c.x + dw, c.y + dh), cloudPaint)
        }
        cloudPaint.alpha = 255
    }

    private fun drawRain(canvas: Canvas) {
        // OPPO风格：细而长的白色半透明雨滴，带轻微模糊
        rainPaint.color = Color.argb(140, 200, 215, 235)
        rainPaint.strokeWidth = 1.5f
        rainPaint.strokeCap = Paint.Cap.ROUND
        rainPaint.maskFilter = android.graphics.BlurMaskFilter(2f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        rainDrops.forEach { r ->
            val dropLength = r.size * 6
            canvas.drawLine(r.x, r.y, r.x + r.drift * 0.08f, r.y + dropLength, rainPaint)
        }
        rainPaint.maskFilter = null
        // 前景大雨滴（更亮更清晰）
        rainPaint.color = Color.argb(200, 220, 232, 245)
        rainPaint.strokeWidth = 1f
        rainDrops.forEachIndexed { i, r ->
            if (i % 3 == 0) {
                canvas.drawLine(r.x + 5, r.y - 10, r.x + 5 + r.drift * 0.08f, r.y - 10 + r.size * 5, rainPaint)
            }
        }
    }

    private fun drawSnow(canvas: Canvas) {
        snowPaint.color = Color.argb(220, 255, 255, 255)
        snowFlakes.forEach { s ->
            canvas.drawCircle(s.x, s.y, s.size, snowPaint)
        }
    }

    /** 冰雹粒子（Canvas 兜底）：半透明冰核 + 亮边小圆，快速下落 */
    private fun drawHailChips(canvas: Canvas, w: Float, h: Float) {
        val n = 26
        val t = animTime
        for (i in 0 until n) {
            val speed = 9f + (i % 7) * 1.5f
            val y = ((i * 37.7f + t * speed) % (h + 80f)) - 40f
            val x = ((i * 53.9f) % (w + 40f)) - 20f + sin(t * 2f + i) * 6f
            val size = 4f + (i % 5) * 1.4f
            hailPaint.color = Color.argb(190, 235, 245, 255)
            canvas.drawCircle(x, y, size, hailPaint)
            hailPaint.color = Color.argb(90, 255, 255, 255)
            canvas.drawCircle(x, y, size * 0.5f, hailPaint)
        }
    }

    private fun drawFog(canvas: Canvas, w: Float, h: Float) {
        val fogColor = if (weatherType == WeatherType.HAZE)
            0x55A1887F.toInt() else 0x66CFD8DC.toInt()
        fogPaint.color = fogColor
        // 多层朦胧雾
        for (i in 0 until 3) {
            val y = h * (0.3f + i * 0.25f)
            val offset = sin(animTime * 0.3f + i) * 50f
            fogPaint.shader = LinearGradient(0f, y - 100f, 0f, y + 100f,
                intArrayOf(0x00FFFFFF.toInt(), fogColor, 0x00FFFFFF.toInt()),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(-50f + offset, y - 100f, w + 50f + offset, y + 100f, fogPaint)
        }
        fogPaint.shader = null
    }

    // ================= 预渲染与新增光效（init/resize 时构建，onDraw 仅绘制） =================

    private fun fract(x: Float) = x - Math.floor(x.toDouble()).toFloat()
    private fun smoothstep(e0: Float, e1: Float, x: Float): Float {
        val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
    private fun argb(a: Int, r: Int, g: Int, b: Int) = Color.argb(a, r, g, b)
    private fun dp(v: Float) = v * resources.displayMetrics.density

    /** 仅在天气/昼夜变化时重建精灵，避免逐帧重绘 */
    private fun ensureBuilt(w: Float, h: Float) {
        if (weatherType == lastBuiltWeather && isNight == lastBuiltNight && spritesReady) return
        buildSprites(w, h)
        buildStarTrails(w, h)
        setupBokeh(w, h)
        lastBuiltWeather = weatherType
        lastBuiltNight = isNight
    }

    private fun buildSprites(w: Float, h: Float) {
        spritesReady = false
        cumulusBmp?.recycle(); cirrusBmp?.recycle(); overcastBmp?.recycle()
        cumulusBmp = null; cirrusBmp = null; overcastBmp = null
        cloudInsts.clear()

        cloudStyle = when {
            weatherType == WeatherType.OVERCAST -> CLOUD_OVERCAST
            weatherType == WeatherType.SUNNY && !isNight -> CLOUD_CIRRUS
            else -> CLOUD_CUMULUS
        }

        when (cloudStyle) {
            CLOUD_CUMULUS -> {
                val pal = cumulusPalette()
                cumulusBmp = renderCumulus(pal.first, pal.second, pal.third)
                // 近景 1-2 朵大云（宽 ~w*0.45，alpha 200-255）
                val near = 1 + Random.nextInt(2)
                repeat(near) { i ->
                    cloudInsts.add(CloudInst(
                        x = w * (0.08f + i * 0.62f) + Random.nextFloat() * w * 0.08f,
                        y = h * (0.10f + Random.nextFloat() * 0.12f),
                        wFactor = 0.42f + Random.nextFloat() * 0.10f,
                        speed = w * 0.018f,
                        alpha = 200 + Random.nextInt(56),
                        sprite = 0
                    ))
                }
                // 远景 3-4 朵小云（宽 ~w*0.2-0.3，alpha 90-150）
                val far = 3 + Random.nextInt(2)
                repeat(far) {
                    cloudInsts.add(CloudInst(
                        x = Random.nextFloat() * w * 1.4f,
                        y = h * (0.06f + Random.nextFloat() * 0.16f),
                        wFactor = 0.20f + Random.nextFloat() * 0.10f,
                        speed = w * 0.008f,
                        alpha = 90 + Random.nextInt(61),
                        sprite = 0
                    ))
                }
            }
            CLOUD_CIRRUS -> {
                cirrusBmp = renderCirrus()
                val n = 3 + Random.nextInt(3)
                repeat(n) {
                    cloudInsts.add(CloudInst(
                        x = Random.nextFloat() * w * 1.4f,
                        y = h * (0.08f + Random.nextFloat() * 0.30f),
                        wFactor = 0.5f + Random.nextFloat() * 0.35f,
                        speed = w * 0.006f,
                        alpha = 30 + Random.nextInt(61),
                        sprite = 1
                    ))
                }
            }
            CLOUD_OVERCAST -> {
                overcastBmp = renderOvercast(w, h)
                overcastScrollSpeed = w * 0.004f
            }
        }
        if (bokehBmp == null) bokehBmp = renderBokeh()
        spritesReady = true
    }

    /** 体积积云调色：云顶受光（亮）、云底阴影（暗），光来自上方 */
    private fun cumulusPalette(): Triple<Int, Int, Int> {
        val top: Int; val body: Int; val shadow: Int
        when (weatherType) {
            WeatherType.SUNNY -> if (isNight) {
                top = 0xFFA8B4D4.toInt(); body = 0xFF6E7CA0.toInt(); shadow = 0xFF3A4568.toInt()
            } else {
                top = 0xFFFFFFFF.toInt(); body = 0xFFF2F6FA.toInt(); shadow = 0xFFC8D0DA.toInt()
            }
            WeatherType.CLOUDY -> if (isNight) {
                top = 0xFFA8B4D4.toInt(); body = 0xFF6E7CA0.toInt(); shadow = 0xFF3A4568.toInt()
            } else {
                top = 0xFFFFFFFF.toInt(); body = 0xFFEDF1F5.toInt(); shadow = 0xFFB8C2CC.toInt()
            }
            WeatherType.RAIN, WeatherType.THUNDER -> if (isNight) {
                top = 0xFF4A5570.toInt(); body = 0xFF3A4560.toInt(); shadow = 0xFF2A3350.toInt()
            } else {
                top = 0xFF9FB0BC.toInt(); body = 0xFF7E90A0.toInt(); shadow = 0xFF5A6878.toInt()
            }
            WeatherType.SNOW -> {
                top = 0xFFF0F7FF.toInt(); body = 0xFFDCEBF8.toInt(); shadow = 0xFFB8D2E8.toInt()
            }
            WeatherType.FOG, WeatherType.HAZE -> {
                top = 0xFFD8DEE4.toInt(); body = 0xFFC2CAD2.toInt(); shadow = 0xFFA8B2BC.toInt()
            }
            WeatherType.WIND -> {
                top = 0xFFC8D0D8.toInt(); body = 0xFFAEB8C2.toInt(); shadow = 0xFF94A0AC.toInt()
            }
            WeatherType.SAND -> {
                top = 0xFFD8C9B0.toInt(); body = 0xFFC2B298.toInt(); shadow = 0xFFA89478.toInt()
            }
            WeatherType.HAIL, WeatherType.SLEET -> {
                top = 0xFFB8C4D0.toInt(); body = 0xFF9AA8B8.toInt(); shadow = 0xFF78889A.toInt()
            }
            WeatherType.SMOKE -> {
                top = 0xFFC8CAC8.toInt(); body = 0xFFB0B2B0.toInt(); shadow = 0xFF989A98.toInt()
            }
            else -> {
                top = 0xFFC8D0D8.toInt(); body = 0xFFAEB8C2.toInt(); shadow = 0xFF94A0AC.toInt()
            }
        }
        return Triple(top, body, shadow)
    }

    /** 预渲染积云精灵（多圆团 + 云顶高光 + 云底阴影 + 边缘羽化） */
    private fun renderCumulus(top: Int, body: Int, shadow: Int): Bitmap {
        val W = 360; val H = 220
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = W * 0.5f; val cy = H * 0.58f
        // 底部阴影层
        listOf(Triple(0f, 15f, 65f), Triple(45f, 18f, 50f), Triple(-40f, 18f, 48f),
            Triple(80f, 15f, 38f), Triple(-70f, 16f, 36f)).forEach { (dx, dy, r) ->
            val bx = cx + dx; val by = cy + dy; val br = r
            p.shader = RadialGradient(bx, by, br,
                intArrayOf(shadow, shadow, 0x00000000),
                floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(bx, by, br, p)
        }
        // 主云体（云顶受光）
        listOf(Triple(0f, 0f, 58f), Triple(52f, 6f, 48f), Triple(-48f, 8f, 45f),
            Triple(28f, -20f, 40f), Triple(-22f, -15f, 37f), Triple(75f, 2f, 34f),
            Triple(-68f, 5f, 32f), Triple(10f, -28f, 28f)).forEach { (dx, dy, r) ->
            val bx = cx + dx; val by = cy + dy; val br = r
            p.shader = RadialGradient(bx, by - br * 0.2f, br,
                intArrayOf(top, body, shadow, 0x00000000),
                floatArrayOf(0f, 0.4f, 0.8f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(bx, by, br, p)
        }
        // 顶部高光
        listOf(Triple(-10f, -25f, 25f), Triple(20f, -30f, 20f),
            Triple(-35f, -18f, 18f), Triple(40f, -22f, 16f)).forEach { (dx, dy, r) ->
            val bx = cx + dx; val by = cy + dy; val br = r
            p.shader = RadialGradient(bx, by, br,
                intArrayOf(top, 0x00FFFFFF.toInt()),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(bx, by, br, p)
        }
        // 底部扁平基座
        val basePath = Path().apply {
            moveTo(cx - 75f, cy + 8f)
            cubicTo(cx - 55f, cy + 30f, cx + 55f, cy + 30f, cx + 80f, cy + 8f)
            lineTo(cx + 75f, cy + 18f)
            cubicTo(cx + 50f, cy + 40f, cx - 50f, cy + 40f, cx - 70f, cy + 18f)
            close()
        }
        p.shader = LinearGradient(cx, cy, cx, cy + 40f,
            intArrayOf(body, shadow, 0x00000000),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(basePath, p)
        p.shader = null
        return bmp
    }

    /** 预渲染卷云精灵（细长丝状 + 渐隐） */
    private fun renderCirrus(): Bitmap {
        val W = 420; val H = 140
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val filaments = listOf(0.25f, 0.5f, 0.72f)
        filaments.forEachIndexed { i, fx ->
            val cx = W * fx
            val cy = H * (0.5f + (i - 1) * 0.06f)
            val rx = W * 0.22f
            val ry = H * 0.10f
            p.shader = RadialGradient(cx, cy, rx,
                intArrayOf(0xCCFFFFFF.toInt(), 0x55FFFFFF.toInt(), 0x00FFFFFF.toInt()),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            c.save(); c.translate(cx, cy); c.scale(1f, ry / rx); c.translate(-cx, -cy)
            c.drawCircle(cx, cy, rx, p)
            c.restore()
        }
        p.shader = null
        return bmp
    }

    /** 预渲染阴云幕（顶部大云幕，6-10 大圆重叠 + 顶部羽化） */
    private fun renderOvercast(w: Float, h: Float): Bitmap {
        val W = (w * 1.3f).toInt().coerceAtLeast(64)
        val H = (h * 0.42f).toInt().coerceAtLeast(64)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val top: Int; val mid: Int; val bot: Int
        if (isNight) { top = 0xFF5C677E.toInt(); mid = 0xFF4C5B7A.toInt(); bot = 0xFF3A4660.toInt() }
        else { top = 0xFF9AA6B4.toInt(); mid = 0xFF8290A0.toInt(); bot = 0xFF6A788A.toInt() }
        val n = 8 + Random.nextInt(3)
        val cyBase = H * 0.16f
        repeat(n) { i ->
            val cx = (i + 0.5f) / n * W + (Random.nextFloat() - 0.5f) * W * 0.07f
            val cr = H * (0.15f + Random.nextFloat() * 0.10f)
            val cyy = cyBase + (Random.nextFloat() - 0.5f) * H * 0.08f
            p.shader = RadialGradient(cx, cyy, cr,
                intArrayOf(top, mid, bot, 0x00000000),
                floatArrayOf(0f, 0.55f, 0.82f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cyy, cr, p)
        }
        p.shader = null
        // 顶部羽化：用 DST_IN 让幕顶渐隐融入天空
        val mask = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        mask.shader = LinearGradient(0f, 0f, 0f, H * 0.55f,
            intArrayOf(0x00000000, 0x00000000, 0xFF000000.toInt()),
            floatArrayOf(0f, 0.18f, 0.5f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), mask)
        return bmp
    }

    /** 预渲染光斑精灵（柔和白圆） */
    private fun renderBokeh(): Bitmap {
        val S = 64
        val bmp = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = S * 0.5f
        p.shader = RadialGradient(r, r, r,
            intArrayOf(0xFFFFFFFF.toInt(), 0x55FFFFFF.toInt(), 0x00FFFFFF.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(r, r, r, p)
        return bmp
    }

    /** 预构建 5 条星轨弧（以天极为原点），旋转由 canvas.rotate 实现 */
    private fun buildStarTrails(w: Float, h: Float) {
        starTrailPaths.clear()
        starTrailGain = 0f
        if (!isNight) return
        if (weatherType != WeatherType.SUNNY && weatherType != WeatherType.CLOUDY) return
        starTrailGain = if (weatherType == WeatherType.SUNNY) 1.0f else 0.5f
        val r0 = h * 0.34f
        val rStep = h * 0.115f
        for (k in 0..4) {
            val r = r0 + k * rStep
            val start = -120f + k * 52f
            val path = Path()
            path.addArc(RectF(-r, -r, r, r), start, 110f)
            starTrailPaths.add(path)
            starTrailPhase[k] = k * 0.17f
        }
    }

    /** 光斑 bokeh 实例（白天晴/多云） */
    private fun setupBokeh(w: Float, h: Float) {
        bokehs.clear()
        if (isNight) return
        if (weatherType != WeatherType.SUNNY && weatherType != WeatherType.CLOUDY) return
        val n = 6 + Random.nextInt(5)
        repeat(n) {
            bokehs.add(Bokeh(
                x = Random.nextFloat() * w,
                y = Random.nextFloat() * h,
                r = dp(6f + Random.nextFloat() * 18f),
                alpha = 10 + Random.nextInt(19)
            ))
        }
    }

    private fun drawStarTrails(canvas: Canvas, w: Float, h: Float) {
        if (starTrailGain <= 0f || starTrailPaths.isEmpty()) return
        val cx = w * 0.48f
        val cy = -h * 0.08f
        val deg = Math.toDegrees((animTime * 0.021f).toDouble()).toFloat() // 顺时针 0.021 rad/s
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(deg)
        starTrailPaths.forEachIndexed { k, path ->
            val local = fract(animTime / 16f + starTrailPhase[k])
            val env = smoothstep(0f, 0.22f, local) * (1f - smoothstep(0.68f, 0.95f, local))
            val alpha = (255f * starTrailGain * env).toInt().coerceIn(0, 255)
            if (alpha > 0) {
                starTrailPaint.color = Color.argb(alpha, 255, 255, 255)
                starTrailPaint.strokeWidth = 1.5f + (1f - k / 4f) * 1.2f // 近极处略粗
                canvas.drawPath(path, starTrailPaint)
            }
        }
        canvas.restore()
    }

    private fun drawBokeh(canvas: Canvas, w: Float, h: Float) {
        val bmp = bokehBmp ?: return
        bokehPaint.isFilterBitmap = true
        bokehs.forEach { b ->
            bokehPaint.alpha = b.alpha
            canvas.drawBitmap(bmp, null, RectF(b.x - b.r, b.y - b.r, b.x + b.r, b.y + b.r), bokehPaint)
        }
        bokehPaint.alpha = 255
    }

    /** 流星（晴夜专属，最多 1 条，寿命 0.7s，头白亮点 + 渐隐尾迹） */
    private fun drawMeteor(canvas: Canvas, w: Float, h: Float) {
        val m = meteor ?: return
        val t = m.life / m.maxLife
        val alpha = (255f * (1f - t) * (1f - t)).toInt().coerceIn(0, 255)
        if (alpha <= 0) return
        val dx = cos(Math.toRadians(28.0)).toFloat() * m.len
        val dy = sin(Math.toRadians(28.0)).toFloat() * m.len
        val hx = m.x + dx * t
        val hy = m.y + dy * t
        val tx = hx - dx
        val ty = hy - dy
        meteorPaint.shader = LinearGradient(hx, hy, tx, ty,
            intArrayOf(Color.argb(alpha, 255, 255, 255), Color.argb(0, 255, 255, 255)),
            null, Shader.TileMode.CLAMP)
        meteorPaint.strokeWidth = 2.5f
        canvas.drawLine(hx, hy, tx, ty, meteorPaint)
        meteorPaint.shader = null
        meteorPaint.color = Color.argb(alpha, 255, 255, 255)
        canvas.drawCircle(hx, hy, 3f, meteorPaint)
    }
}
