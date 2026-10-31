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

    /**
     * 静态模式：开启动态背景总开关后仍想保留一张静态天气底图时使用。
     * 此时只绘制天空渐变与全息/风格化覆盖层，不启动粒子动画循环，避免耗电。
     */
    var isStaticMode: Boolean = false
        set(value) {
            val changed = field != value
            field = value
            if (value) {
                stop()
            } else if (isAttachedToWindow) {
                start()
            }
            if (changed) invalidate()
        }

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
    private val clouds = mutableListOf<Cloud>()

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
    private data class Cloud(var x: Float, var y: Float, var scale: Float, var speed: Float, var alpha: Int, var type: Int)

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hailPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val holographicPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val splashPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val birdPaint = Paint(Paint.ANTI_ALIAS_FLAG)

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
        // 白屏防御：先铺一层不透明夜间天空渐变作为兜底背景，
        // 即使 onDraw 尚未执行 / 纹理解码失败 / GL 上下文丢失，也绝不透出白色窗口底色。
        // 多层降级：onDraw 的 drawSky 会覆盖此底色；若 GL 后端失败由 WeatherBackgroundHolder.reportRuntimeBlank 切回本视图。
        val fallback = intArrayOf(0xFF0d1b2a.toInt(), 0xFF1b263b.toInt(), 0xFF2e4057.toInt())
        setBackground(android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, fallback))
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
        if (!isStaticMode) start()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stop()
    }

    private fun initParticles() {
        val w = width.toFloat().takeIf { it > 0 } ?: 1080f
        val h = height.toFloat().takeIf { it > 0 } ?: 1920f
        // PolarLight：粒子数量按设备质量分级 + 实时掉帧情况自适应缩放
        val pScale = com.moyun.weather.dlam.engine.PolarLight.particleScale()
        fun pn(base: Int): Int = (base * pScale).toInt().coerceAtLeast((base / 4).coerceAtLeast(1))

        rainDrops.clear()
        snowFlakes.clear()
        stars.clear()
        clouds.clear()
        rainSplashes.clear()
        sunRays.clear()
        fogLayers.clear()
        dustParticles.clear()
        birds.clear()
        lightningBolt = null

        // 星星（夜间）— OPPO风格：密集明亮的小星星
        if (isNight && weatherType != WeatherType.FOG && weatherType != WeatherType.HAZE) {
            repeat(pn(120)) {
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
            repeat(pn(12)) {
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

        // 云朵 — OPPO风格：大尺寸、多层、缓慢飘动
        val cloudCount = when (weatherType) {
            WeatherType.SUNNY -> 4
            WeatherType.CLOUDY -> 8
            WeatherType.OVERCAST -> 12
            WeatherType.RAIN, WeatherType.THUNDER -> 10
            WeatherType.SNOW -> 9
            WeatherType.FOG, WeatherType.HAZE -> 6
            WeatherType.WIND -> 7
            WeatherType.SAND -> 5
            WeatherType.HAIL, WeatherType.SLEET -> 10
            WeatherType.SMOKE -> 7
            else -> 6
        }
        repeat(pn(cloudCount)) { i ->
            clouds.add(Cloud(
                x = Random.nextFloat() * w * 1.5f - w * 0.25f,
                y = h * (0.06f + Random.nextFloat() * 0.3f),
                scale = 1.0f + Random.nextFloat() * 1.2f,
                speed = 5f + Random.nextFloat() * 12f,
                alpha = when (weatherType) {
                    WeatherType.SUNNY -> 140 + Random.nextInt(50)
                    WeatherType.CLOUDY -> 170 + Random.nextInt(60)
                    WeatherType.OVERCAST -> 200 + Random.nextInt(40)
                    WeatherType.RAIN, WeatherType.THUNDER -> 160 + Random.nextInt(60)
                    WeatherType.SNOW -> 180 + Random.nextInt(50)
                    else -> 130 + Random.nextInt(50)
                },
                type = i % 3
            ))
        }

        // 雨滴
        if (weatherType == WeatherType.RAIN || weatherType == WeatherType.THUNDER) {
            val count = pn(if (weatherType == WeatherType.THUNDER) 150 else 100)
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
            repeat(pn(120)) {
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
            repeat(pn(60)) {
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
            repeat(pn(40)) {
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
            repeat(pn(150)) {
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
    }

    private fun updateParticles() {
        val w = width.toFloat()
        val h = height.toFloat()
        val dt = 0.016f * speedMultiplier

        // 云朵移动
        clouds.forEach { c ->
            c.x += c.speed * dt
            if (c.x > w + 200 * c.scale) c.x = -300 * c.scale
        }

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
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // 1. 渐变天空
        drawSky(canvas, w, h)

        // 静态模式：仅保留天空渐变，不绘制粒子动画，避免耗电
        if (isStaticMode) return

        // 2. 星星（夜间）
        if (isNight) drawStars(canvas)

        // 3. 太阳光芒（晴天白天）
        if (weatherType == WeatherType.SUNNY && !isNight) drawSunRays(canvas, w, h)

        // 4. 太阳/月亮
        if (weatherType == WeatherType.SUNNY || weatherType == WeatherType.CLOUDY) {
            if (isNight) drawMoon(canvas, w, h) else drawSun(canvas, w, h)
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

        // 15. 全息天气动效覆盖层（扫描线 + 辉光 + 动态光斑）
        // ColorOS17 复用全息扫描层，并额外叠加专属鲜艳辉光（更通透、饱和度更高）
        val bgStyle = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        if (bgStyle == "holographic" || bgStyle == "coloros17") {
            drawHolographicOverlay(canvas, w, h)
        }
        if (bgStyle == "coloros17") {
            drawColorOS17Glow(canvas, w, h)
        }
    }

    /**
     * ColorOS17 专属鲜艳辉光：在全息层之上叠加随时间缓慢流动的青蓝/暖橙双色光晕，
     * 并整体轻微提亮，呈现 ColorOS17 标志性的通透高饱和天空。
     */
    private fun drawColorOS17Glow(canvas: Canvas, w: Float, h: Float) {
        val t = animTime
        val base = minOf(w, h)
        holographicPaint.style = Paint.Style.FILL
        // 冷色（青蓝）光晕，白天偏上、夜间整体下沉
        val cool = arrayOf(
            0.28f + 0.05f * sin(t * 0.4f), 0.30f + 0.04f * cos(t * 0.5f),
            0.62f, 64f, 156f, 255f
        )
        // 暖色（品红/橙）光晕
        val warm = arrayOf(
            0.74f + 0.05f * cos(t * 0.45f), 0.66f + 0.04f * sin(t * 0.55f),
            0.58f, 255f, 122f, 200f
        )
        for (b in arrayOf(cool, warm)) {
            val cx = b[0] * w; val cy = b[1] * h; val r = b[2] * base
            val cr = b[3].toInt(); val cg = b[4].toInt(); val cb = b[5].toInt()
            holographicPaint.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(Color.argb(46, cr, cg, cb), Color.argb(0, cr, cg, cb)),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r, holographicPaint)
        }
        // 顶部轻微提亮，增强通透感
        holographicPaint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.5f,
            intArrayOf(Color.argb(22, 255, 255, 255), Color.argb(0, 255, 255, 255)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h * 0.5f, holographicPaint)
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

    /**
     * 全息天气动效覆盖层（OPPO 风格）。
     * 由三部分叠加而成：
     *  1. 缓慢漂移的极光光斑（青 / 紫 / 品红 RadialGradient）——全息光感主体；
     *  2. 竖向扫描线——营造"全息屏幕"扫描质感；
     *  3. 虹彩斜带——缓慢横向移动，强化色散。
     * 仅在 dynamicBgStyle == "holographic" 且非静态模式下绘制。
     */
    private fun drawHolographicOverlay(canvas: Canvas, w: Float, h: Float) {
        val t = animTime
        val base = minOf(w, h)

        // 1) 极光光斑
        holographicPaint.style = Paint.Style.FILL
        val blobs = arrayOf(
            floatArrayOf(0.30f, 0.35f, 0.55f, 0f, 229f, 255f),
            floatArrayOf(0.72f, 0.28f, 0.50f, 179f, 0f, 255f),
            floatArrayOf(0.50f, 0.78f, 0.60f, 0f, 255f, 214f)
        )
        blobs.forEachIndexed { i, b ->
            val cx = (b[0] + sin(t * 0.6f + i * 2.1f) * 0.06f) * w
            val cy = (b[1] + cos(t * 0.5f + i * 1.3f) * 0.05f) * h
            val r = b[2] * base
            val ir = (0.16f + 0.06f * sin(t * 0.8f + i)).coerceIn(0.06f, 0.24f) * 255
            val cr = b[3].toInt(); val cg = b[4].toInt(); val cb = b[5].toInt()
            holographicPaint.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(Color.argb(ir.toInt(), cr, cg, cb), Color.argb(0, cr, cg, cb)),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r, holographicPaint)
        }

        // 2) 竖向扫描线
        holographicPaint.shader = null
        holographicPaint.color = Color.argb(28, 255, 255, 255)
        val lineGap = h / 14f
        var y = -lineGap + (t * 26f) % lineGap
        while (y < h) {
            canvas.drawRect(0f, y, w, y + 1.2f, holographicPaint)
            y += lineGap
        }

        // 3) 虹彩斜带
        holographicPaint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(
                Color.argb(0, 0, 255, 255),
                Color.argb(22, 180, 0, 255),
                Color.argb(0, 255, 0, 180)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.save()
        canvas.translate((sin(t * 0.4f)) * w * 0.2f, 0f)
        canvas.drawRect(-w, 0f, w * 2f, h, holographicPaint)
        canvas.restore()
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float) {
        val base = skyColorsFor(weatherType, timeOfDay)
        val colors = applyBgStyle(base)
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h, colors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, skyPaint)
    }

    /**
     * 按所选背景风格对天空色做风格化处理：
     *  - default：经典原色
     *  - oppo：提升饱和与明度，色彩更通透鲜艳（参考 OPPO 天气全息渐变）
     *  - miui：轻微降饱和、提亮，色调更柔和写实（参考小米天气）
     *  - holographic：全息天气动效，高饱和 + 青紫色调偏移 + 扫描光覆盖层
     */
    private fun applyBgStyle(colors: IntArray): IntArray {
        return when (com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle) {
            "oppo" -> colors.map { adjustColor(it, satMul = 1.22f, brightMul = 1.08f) }.toIntArray()
            "miui" -> colors.map { adjustColor(it, satMul = 0.88f, brightMul = 1.05f) }.toIntArray()
            "holographic" -> colors.map {
                // 高饱和 + 轻微青紫色调偏移，营造全息光感
                val shifted = shiftHue(it, hueShift = 12f)
                adjustColor(shifted, satMul = 1.35f, brightMul = 1.12f)
            }.toIntArray()
            else -> colors
        }
    }

    /**
     * 色相偏移（ degrees ），用于全息天气动效
     */
    private fun shiftHue(color: Int, hueShift: Float): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color, hsv)
        hsv[0] = (hsv[0] + hueShift) % 360f
        return (android.graphics.Color.alpha(color) shl 24) or
            (android.graphics.Color.HSVToColor(hsv) and 0x00FFFFFF)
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

    /** 8种天气 × 6个时间段 = 48种独特天空渐变 */
    private fun skyColorsFor(type: WeatherType, time: TimeOfDay): IntArray = when (type) {
        WeatherType.SUNNY -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF1a237e.toInt(), 0xFF5c3d7a.toInt(), 0xFFc94f6d.toInt(), 0xFFf4a261.toInt(), 0xFFffe0b2.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF1565C0.toInt(), 0xFF1E88E5.toInt(), 0xFF42A5F5.toInt(), 0xFF90CAF9.toInt(), 0xFFE3F2FD.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF0D47A1.toInt(), 0xFF1565C0.toInt(), 0xFF1E88E5.toInt(), 0xFF42A5F5.toInt(), 0xFFBBDEFB.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF1565C0.toInt(), 0xFF1976D2.toInt(), 0xFF1E88E5.toInt(), 0xFF64B5F6.toInt(), 0xFFE3F2FD.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF1a237e.toInt(), 0xFF4a3b6b.toInt(), 0xFF8e4468.toInt(), 0xFFe07a5f.toInt(), 0xFFf4d35e.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF050a1a.toInt(), 0xFF0d1530.toInt(), 0xFF1a2547.toInt(), 0xFF253354.toInt())
        }
        WeatherType.CLOUDY -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF2c3e50.toInt(), 0xFF4a5568.toInt(), 0xFF718096.toInt(), 0xFFa0aec0.toInt(), 0xFFcbd5e0.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF37474F.toInt(), 0xFF546E7A.toInt(), 0xFF78909C.toInt(), 0xFF90A4AE.toInt(), 0xFFB0BEC5.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF607D8B.toInt(), 0xFF90A4AE.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF78909C.toInt(), 0xFFB0BEC5.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF1e2a38.toInt(), 0xFF2d3e50.toInt(), 0xFF4a5568.toInt(), 0xFF718096.toInt(), 0xFFa0aec0.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF040814.toInt(), 0xFF0a1228.toInt(), 0xFF111d3a.toInt(), 0xFF1a2a4a.toInt())
        }
        WeatherType.OVERCAST -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF78909C.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF78909C.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF1e282d.toInt(), 0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF607D8B.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF78909C.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF1a2226.toInt(), 0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF060910.toInt(), 0xFF0e1320.toInt(), 0xFF161d2e.toInt())
        }
        WeatherType.RAIN -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF1a237e.toInt(), 0xFF283593.toInt(), 0xFF3949AB.toInt(), 0xFF5C6BC0.toInt(), 0xFF7986CB.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF1a237e.toInt(), 0xFF283593.toInt(), 0xFF3949AB.toInt(), 0xFF5C6BC0.toInt(), 0xFF7986CB.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF0d1442.toInt(), 0xFF1a237e.toInt(), 0xFF283593.toInt(), 0xFF3949AB.toInt(), 0xFF5C6BC0.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF121a4a.toInt(), 0xFF1a237e.toInt(), 0xFF283593.toInt(), 0xFF3949AB.toInt(), 0xFF5C6BC0.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF0a0f2e.toInt(), 0xFF121a4a.toInt(), 0xFF1a237e.toInt(), 0xFF283593.toInt(), 0xFF3949AB.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF050810.toInt(), 0xFF0c101c.toInt(), 0xFF141a2a.toInt())
        }
        WeatherType.THUNDER -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF1a1a2e.toInt(), 0xFF16213e.toInt(), 0xFF0f3460.toInt(), 0xFF1a3a5c.toInt(), 0xFF2d4a6f.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF12122a.toInt(), 0xFF1a1a2e.toInt(), 0xFF16213e.toInt(), 0xFF0f3460.toInt(), 0xFF1a3a5c.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF0d0d20.toInt(), 0xFF12122a.toInt(), 0xFF1a1a2e.toInt(), 0xFF16213e.toInt(), 0xFF0f3460.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF0f0f24.toInt(), 0xFF14142e.toInt(), 0xFF1a1a2e.toInt(), 0xFF16213e.toInt(), 0xFF0f3460.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF080818.toInt(), 0xFF0d0d20.toInt(), 0xFF12122a.toInt(), 0xFF1a1a2e.toInt(), 0xFF16213e.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF030510.toInt(), 0xFF080c1e.toInt(), 0xFF0f1528.toInt())
        }
        WeatherType.SNOW -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF4FC3F7.toInt(), 0xFF81D4FA.toInt(), 0xFFB3E5FC.toInt(), 0xFFE1F5FE.toInt(), 0xFFF3E5F5.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF4FC3F7.toInt(), 0xFF81D4FA.toInt(), 0xFFB3E5FC.toInt(), 0xFFE1F5FE.toInt(), 0xFFF5F5F5.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF29B6F6.toInt(), 0xFF4FC3F7.toInt(), 0xFF81D4FA.toInt(), 0xFFB3E5FC.toInt(), 0xFFE1F5FE.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF4FC3F7.toInt(), 0xFF81D4FA.toInt(), 0xFFB3E5FC.toInt(), 0xFFE1F5FE.toInt(), 0xFFF5F5F5.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF7986CB.toInt(), 0xFF9FA8DA.toInt(), 0xFFC5CAE9.toInt(), 0xFFE8EAF6.toInt(), 0xFFF3E5F5.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF080e18.toInt(), 0xFF121c2e.toInt(), 0xFF1e2c42.toInt())
        }
        WeatherType.FOG -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF546E7A.toInt(), 0xFF78909C.toInt(), 0xFF90A4AE.toInt(), 0xFFB0BEC5.toInt(), 0xFFCFD8DC.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF607D8B.toInt(), 0xFF78909C.toInt(), 0xFF90A4AE.toInt(), 0xFFB0BEC5.toInt(), 0xFFCFD8DC.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF455A64.toInt(), 0xFF607D8B.toInt(), 0xFF78909C.toInt(), 0xFF90A4AE.toInt(), 0xFFB0BEC5.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF546E7A.toInt(), 0xFF607D8B.toInt(), 0xFF78909C.toInt(), 0xFF90A4AE.toInt(), 0xFFB0BEC5.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF607D8B.toInt(), 0xFF78909C.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF121212.toInt(), 0xFF1e1e1e.toInt(), 0xFF2a2a2a.toInt())
        }
        WeatherType.HAZE -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF6D4C41.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt(), 0xFFEFEBE9.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF795548.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt(), 0xFFEFEBE9.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF5D4037.toInt(), 0xFF6D4C41.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF12100c.toInt(), 0xFF1e1a14.toInt(), 0xFF2a241c.toInt())
        }
        WeatherType.WIND -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF607D8B.toInt(), 0xFF78909C.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF607D8B.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF1e282d.toInt(), 0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt(), 0xFF607D8B.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF1a2226.toInt(), 0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF080c10.toInt(), 0xFF10161c.toInt(), 0xFF182028.toInt())
        }
        WeatherType.SAND -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt(), 0xFFEFEBE9.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF795548.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF6D4C41.toInt(), 0xFF795548.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF795548.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF5D4037.toInt(), 0xFF6D4C41.toInt(), 0xFF795548.toInt(), 0xFF8D6E63.toInt(), 0xFFA1887F.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF1a1410.toInt(), 0xFF261e18.toInt(), 0xFF322820.toInt())
        }
        // 冰雹 / 雨夹雪：接近雷雨 / 雨雪的灰蓝天空
        WeatherType.HAIL, WeatherType.SLEET -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF2a3a5c.toInt(), 0xFF3a4a6c.toInt(), 0xFF4a5a7c.toInt(), 0xFF6a7a9c.toInt(), 0xFF8a9abc.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF1a2a4c.toInt(), 0xFF2a3a5c.toInt(), 0xFF3a4a6c.toInt(), 0xFF4a5a7c.toInt(), 0xFF6a7a9c.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF142444.toInt(), 0xFF1e2e50.toInt(), 0xFF2a3a5c.toInt(), 0xFF3a4a6c.toInt(), 0xFF4a5a7c.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF18284a.toInt(), 0xFF223254.toInt(), 0xFF2e3e60.toInt(), 0xFF3e4e70.toInt(), 0xFF5e6e90.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF0c1428.toInt(), 0xFF16222e.toInt(), 0xFF1e2c40.toInt(), 0xFF2a3a54.toInt(), 0xFF3e4e68.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF050810.toInt(), 0xFF0c101c.toInt(), 0xFF141a2a.toInt())
        }
        // 烟：灰白弥漫天空
        WeatherType.SMOKE -> when (time) {
            TimeOfDay.DAWN -> intArrayOf(0xFF3c4048.toInt(), 0xFF4c5058.toInt(), 0xFF5c6068.toInt(), 0xFF7c8088.toInt())
            TimeOfDay.MORNING -> intArrayOf(0xFF33373d.toInt(), 0xFF43474d.toInt(), 0xFF53575d.toInt(), 0xFF73777d.toInt())
            TimeOfDay.NOON -> intArrayOf(0xFF2b2f35.toInt(), 0xFF3b3f45.toInt(), 0xFF4b4f55.toInt(), 0xFF6b6f75.toInt())
            TimeOfDay.AFTERNOON -> intArrayOf(0xFF33373d.toInt(), 0xFF43474d.toInt(), 0xFF53575d.toInt(), 0xFF73777d.toInt())
            TimeOfDay.DUSK -> intArrayOf(0xFF26292e.toInt(), 0xFF34373c.toInt(), 0xFF42454a.toInt(), 0xFF5e6166.toInt())
            TimeOfDay.NIGHT -> intArrayOf(0xFF0c0e12.toInt(), 0xFF16181e.toInt(), 0xFF20222a.toInt())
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
        val radius = w * 0.08f

        // 太阳颜色随时间段变化：黎明/黄昏偏橙红，正午偏亮白
        val (glowColors, bodyColors) = when (timeOfDay) {
            TimeOfDay.DAWN -> Triple(0x66FF8A65.toInt(), 0x33FF7043.toInt(), 0x00E64A19.toInt()) to
                Triple(0xFFFFCCBC.toInt(), 0xFFFFAB91.toInt(), 0xFFFF8A65.toInt())
            TimeOfDay.DUSK -> Triple(0x66FF7043.toInt(), 0x33F4511E.toInt(), 0x00D84315.toInt()) to
                Triple(0xFFFFCC80.toInt(), 0xFFFFA726.toInt(), 0xFFFF7043.toInt())
            else -> Triple(0x66FFD54F.toInt(), 0x33FFB300.toInt(), 0x00FF8F00.toInt()) to
                Triple(0xFFFFF9C4.toInt(), 0xFFFFEB3B.toInt(), 0xFFFFC107.toInt())
        }

        // 光晕
        val glowShader = RadialGradient(cx, cy, radius * 3f,
            intArrayOf(glowColors.first, glowColors.second, glowColors.third),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        sunPaint.shader = glowShader
        canvas.drawCircle(cx, cy, radius * 3f, sunPaint)

        // 太阳本体
        sunPaint.shader = RadialGradient(cx, cy, radius,
            intArrayOf(bodyColors.first, bodyColors.second, bodyColors.third),
            floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, sunPaint)
        sunPaint.shader = null
    }

    private fun drawMoon(canvas: Canvas, w: Float, h: Float) {
        // OPPO风格：月亮位于左上方，明亮白光晕
        val cx = w * 0.2f
        val cy = h * 0.16f
        val radius = w * 0.07f

        // 外层大气光晕（大范围淡蓝白光）
        val outerGlow = RadialGradient(cx, cy, radius * 4f,
            intArrayOf(0x33B3E5FC.toInt(), 0x1881D4FA.toInt(), 0x004FC3F7.toInt()),
            floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP)
        moonPaint.shader = outerGlow
        canvas.drawCircle(cx, cy, radius * 4f, moonPaint)

        // 内层光晕（亮白）
        val innerGlow = RadialGradient(cx, cy, radius * 2f,
            intArrayOf(0x66FFFFFF.toInt(), 0x22E3F2FD.toInt(), 0x00FFFFFF.toInt()),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        moonPaint.shader = innerGlow
        canvas.drawCircle(cx, cy, radius * 2f, moonPaint)

        // 月亮本体（明亮白色，带微妙渐变）
        moonPaint.shader = RadialGradient(cx - radius * 0.2f, cy - radius * 0.2f, radius,
            intArrayOf(0xFFFFFFFF.toInt(), 0xFFF5F5F5.toInt(), 0xFFE0E0E0.toInt()),
            floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, moonPaint)

        // 月海阴影（微妙的灰色斑点，增加真实感）
        moonPaint.shader = null
        moonPaint.color = Color.argb(25, 140, 150, 170)
        canvas.drawCircle(cx + radius * 0.2f, cy + radius * 0.15f, radius * 0.3f, moonPaint)
        canvas.drawCircle(cx - radius * 0.15f, cy - radius * 0.25f, radius * 0.2f, moonPaint)
        canvas.drawCircle(cx + radius * 0.35f, cy - radius * 0.1f, radius * 0.15f, moonPaint)
        canvas.drawCircle(cx - radius * 0.3f, cy + radius * 0.3f, radius * 0.18f, moonPaint)
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float) {
        clouds.forEach { c ->
            val baseY = c.y
            val s = c.scale
            val cx = c.x

            // OPPO风格体积云：多层径向渐变+顶部高光+底部阴影
            val cloudColor = when (weatherType) {
                WeatherType.SUNNY -> if (isNight) 0xFF5a6a8a.toInt() else 0xFFFFFFFF.toInt()
                WeatherType.CLOUDY -> if (isNight) 0xFF6a7a9a.toInt() else 0xFFF5F8FA.toInt()
                WeatherType.OVERCAST -> if (isNight) 0xFF4a5565.toInt() else 0xFFD8DEE4.toInt()
                WeatherType.RAIN, WeatherType.THUNDER -> if (isNight) 0xFF3a4050.toInt() else 0xFFA0B0BC.toInt()
                WeatherType.SNOW -> if (isNight) 0xFF5a6a7f.toInt() else 0xFFEBF5FF.toInt()
                else -> 0xFFB8C4CC.toInt()
            }
            val highlightColor = when (weatherType) {
                WeatherType.SUNNY -> if (isNight) 0xFF7a8aaa.toInt() else 0xFFFFFFFF.toInt()
                WeatherType.CLOUDY -> if (isNight) 0xFF8a9aba.toInt() else 0xFFFFFFFF.toInt()
                WeatherType.OVERCAST -> if (isNight) 0xFF6a7585.toInt() else 0xFFE8EEF2.toInt()
                WeatherType.RAIN, WeatherType.THUNDER -> if (isNight) 0xFF5a6070.toInt() else 0xFFC0D0DC.toInt()
                WeatherType.SNOW -> if (isNight) 0xFF7a8a9f.toInt() else 0xFFFFFFFF.toInt()
                else -> 0xFFD0DCE4.toInt()
            }
            val shadowColor = when (weatherType) {
                WeatherType.SUNNY -> if (isNight) 0xFF3a4560.toInt() else 0xFFC0C8D0.toInt()
                WeatherType.CLOUDY -> if (isNight) 0xFF4a5570.toInt() else 0xFFA8B4BE.toInt()
                WeatherType.OVERCAST -> if (isNight) 0xFF2a3240.toInt() else 0xFF8894A0.toInt()
                WeatherType.RAIN, WeatherType.THUNDER -> if (isNight) 0xFF202636.toInt() else 0xFF708090.toInt()
                WeatherType.SNOW -> if (isNight) 0xFF3a4a5f.toInt() else 0xFFA8C8E0.toInt()
                else -> 0xFF8894A0.toInt()
            }

            cloudPaint.alpha = c.alpha

            // 第一层：底部暗部（大而扁，制造体积感）
            val shadowBlobs = listOf(
                Triple(0f, 15f, 65f),
                Triple(45f, 18f, 50f),
                Triple(-40f, 18f, 48f),
                Triple(80f, 15f, 38f),
                Triple(-70f, 16f, 36f)
            )
            shadowBlobs.forEach { (dx, dy, r) ->
                val bx = cx + dx * s
                val by = baseY + dy * s
                val br = r * s
                cloudPaint.shader = RadialGradient(bx, by, br,
                    intArrayOf(shadowColor, shadowColor, 0x00000000),
                    floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(bx, by, br, cloudPaint)
            }

            // 第二层：主云体（多层圆形叠加）
            val mainBlobs = listOf(
                Triple(0f, 0f, 58f),
                Triple(52f, 6f, 48f),
                Triple(-48f, 8f, 45f),
                Triple(28f, -20f, 40f),
                Triple(-22f, -15f, 37f),
                Triple(75f, 2f, 34f),
                Triple(-68f, 5f, 32f),
                Triple(10f, -28f, 28f)
            )
            mainBlobs.forEach { (dx, dy, r) ->
                val bx = cx + dx * s
                val by = baseY + dy * s
                val br = r * s
                cloudPaint.shader = RadialGradient(bx, by - br * 0.2f, br,
                    intArrayOf(highlightColor, cloudColor, shadowColor, 0x00000000),
                    floatArrayOf(0f, 0.4f, 0.8f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(bx, by, br, cloudPaint)
            }

            // 第三层：顶部高光（小而亮，制造3D凸起感）
            val highlightBlobs = listOf(
                Triple(-10f, -25f, 25f),
                Triple(20f, -30f, 20f),
                Triple(-35f, -18f, 18f),
                Triple(40f, -22f, 16f)
            )
            highlightBlobs.forEach { (dx, dy, r) ->
                val bx = cx + dx * s
                val by = baseY + dy * s
                val br = r * s
                cloudPaint.shader = RadialGradient(bx, by, br,
                    intArrayOf(highlightColor, 0x00FFFFFF.toInt()),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(bx, by, br, cloudPaint)
            }

            // 底部扁平延伸（云的基座，柔和过渡）
            val basePath = Path().apply {
                moveTo(cx - 75f * s, baseY + 8f * s)
                cubicTo(cx - 55f * s, baseY + 30f * s, cx + 55f * s, baseY + 30f * s, cx + 80f * s, baseY + 8f * s)
                lineTo(cx + 75f * s, baseY + 18f * s)
                cubicTo(cx + 50f * s, baseY + 40f * s, cx - 50f * s, baseY + 40f * s, cx - 70f * s, baseY + 18f * s)
                close()
            }
            cloudPaint.shader = LinearGradient(cx, baseY, cx, baseY + 40f * s,
                intArrayOf(cloudColor, shadowColor, 0x00000000),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            canvas.drawPath(basePath, cloudPaint)

            cloudPaint.shader = null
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
}
