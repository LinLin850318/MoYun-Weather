package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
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

    enum class WeatherType { SUNNY, CLOUDY, OVERCAST, RAIN, SNOW, THUNDER, FOG, HAZE }

    private var weatherType = WeatherType.SUNNY
    private var isNight = false
    private var animTime = 0f
    private var isRunning = false

    // 粒子
    private data class Particle(var x: Float, var y: Float, var speed: Float, var size: Float, var drift: Float)
    private val rainDrops = mutableListOf<Particle>()
    private val snowFlakes = mutableListOf<Particle>()
    private val stars = mutableListOf<Star>()
    private val clouds = mutableListOf<Cloud>()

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
    private val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var lightningAlpha = 0f
    private var nextLightning = 3f + Random.nextFloat() * 5f

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (isRunning) {
                animTime += 0.016f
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

    fun setWeather(weatherText: String?) {
        val newType = when {
            weatherText == null -> WeatherType.SUNNY
            weatherText.contains("雷") -> WeatherType.THUNDER
            weatherText.contains("雪") -> WeatherType.SNOW
            weatherText.contains("雨") -> WeatherType.RAIN
            weatherText.contains("雾") -> WeatherType.FOG
            weatherText.contains("霾") -> WeatherType.HAZE
            weatherText.contains("阴") -> WeatherType.OVERCAST
            weatherText.contains("多云") || weatherText.contains("云") -> WeatherType.CLOUDY
            else -> WeatherType.SUNNY
        }
        if (newType != weatherType) {
            weatherType = newType
            initParticles()
        }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        isNight = hour < 6 || hour >= 18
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

    private fun initParticles() {
        val w = width.toFloat().takeIf { it > 0 } ?: 1080f
        val h = height.toFloat().takeIf { it > 0 } ?: 1920f

        rainDrops.clear()
        snowFlakes.clear()
        stars.clear()
        clouds.clear()

        // 星星（夜间）
        if (isNight && weatherType != WeatherType.FOG && weatherType != WeatherType.HAZE) {
            repeat(80) {
                stars.add(Star(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h * 0.6f,
                    size = 1f + Random.nextFloat() * 2.5f,
                    phase = Random.nextFloat() * Math.PI.toFloat() * 2,
                    speed = 0.5f + Random.nextFloat() * 2f
                ))
            }
        }

        // 云朵
        val cloudCount = when (weatherType) {
            WeatherType.SUNNY -> 3
            WeatherType.CLOUDY -> 6
            WeatherType.OVERCAST -> 10
            WeatherType.RAIN, WeatherType.THUNDER -> 8
            WeatherType.SNOW -> 7
            WeatherType.FOG, WeatherType.HAZE -> 5
        }
        repeat(cloudCount) { i ->
            clouds.add(Cloud(
                x = Random.nextFloat() * w * 1.5f - w * 0.25f,
                y = h * (0.05f + Random.nextFloat() * 0.35f),
                scale = 0.6f + Random.nextFloat() * 0.8f,
                speed = 8f + Random.nextFloat() * 20f,
                alpha = when (weatherType) {
                    WeatherType.SUNNY -> 160 + Random.nextInt(60)
                    WeatherType.CLOUDY -> 180 + Random.nextInt(50)
                    WeatherType.OVERCAST -> 200 + Random.nextInt(40)
                    WeatherType.RAIN, WeatherType.THUNDER -> 170 + Random.nextInt(60)
                    WeatherType.SNOW -> 190 + Random.nextInt(50)
                    else -> 140 + Random.nextInt(60)
                },
                type = i % 3
            ))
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
    }

    private fun updateParticles() {
        val w = width.toFloat()
        val h = height.toFloat()
        val dt = 0.016f

        // 云朵移动
        clouds.forEach { c ->
            c.x += c.speed * dt
            if (c.x > w + 200 * c.scale) c.x = -300 * c.scale
        }

        // 雨滴
        rainDrops.forEach { r ->
            r.y += r.speed * dt
            r.x += r.drift * dt
            if (r.y > h) {
                r.y = -20f
                r.x = Random.nextFloat() * w
            }
            if (r.x < -20) r.x = w + 20
            if (r.x > w + 20) r.x = -20f
        }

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
            }
            lightningAlpha = (lightningAlpha - dt * 3f).coerceAtLeast(0f)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // 1. 渐变天空
        drawSky(canvas, w, h)

        // 2. 星星（夜间）
        if (isNight) drawStars(canvas)

        // 3. 太阳/月亮
        if (weatherType == WeatherType.SUNNY || weatherType == WeatherType.CLOUDY) {
            if (isNight) drawMoon(canvas, w, h) else drawSun(canvas, w, h)
        }

        // 4. 云朵
        drawClouds(canvas, w, h)

        // 5. 雨
        if (weatherType == WeatherType.RAIN || weatherType == WeatherType.THUNDER) {
            drawRain(canvas)
        }

        // 6. 雪
        if (weatherType == WeatherType.SNOW) {
            drawSnow(canvas)
        }

        // 7. 闪电
        if (weatherType == WeatherType.THUNDER && lightningAlpha > 0) {
            flashPaint.color = Color.argb((lightningAlpha * 255).toInt(), 200, 220, 255)
            canvas.drawRect(0f, 0f, w, h, flashPaint)
        }

        // 8. 雾霾层
        if (weatherType == WeatherType.FOG || weatherType == WeatherType.HAZE) {
            drawFog(canvas, w, h)
        }
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float) {
        val colors = when (weatherType) {
            WeatherType.SUNNY -> if (isNight)
                intArrayOf(0xFF0a0e27.toInt(), 0xFF1a1f3a.toInt(), 0xFF2d3561.toInt())
            else
                intArrayOf(0xFF1565C0.toInt(), 0xFF1E88E5.toInt(), 0xFF42A5F5.toInt(), 0xFF64B5F6.toInt())
            WeatherType.CLOUDY -> if (isNight)
                intArrayOf(0xFF0d1117.toInt(), 0xFF1a1f2e.toInt(), 0xFF2d3345.toInt())
            else
                intArrayOf(0xFF37474F.toInt(), 0xFF546E7A.toInt(), 0xFF78909C.toInt(), 0xFF90A4AE.toInt())
            WeatherType.OVERCAST -> if (isNight)
                intArrayOf(0xFF0a0c10.toInt(), 0xFF14171c.toInt(), 0xFF1e2228.toInt())
            else
                intArrayOf(0xFF263238.toInt(), 0xFF37474F.toInt(), 0xFF455A64.toInt(), 0xFF546E7A.toInt())
            WeatherType.RAIN -> if (isNight)
                intArrayOf(0xFF0a0d12.toInt(), 0xFF12161c.toInt(), 0xFF1a2030.toInt())
            else
                intArrayOf(0xFF1a237e.toInt(), 0xFF283593.toInt(), 0xFF3949AB.toInt(), 0xFF5C6BC0.toInt())
            WeatherType.THUNDER -> if (isNight)
                intArrayOf(0xFF050714.toInt(), 0xFF0d1025.toInt(), 0xFF151a30.toInt())
            else
                intArrayOf(0xFF1a1a2e.toInt(), 0xFF16213e.toInt(), 0xFF0f3460.toInt(), 0xFF1a3a5c.toInt())
            WeatherType.SNOW -> if (isNight)
                intArrayOf(0xFF0d1520.toInt(), 0xFF1a2535.toInt(), 0xFF2a3a4f.toInt())
            else
                intArrayOf(0xFF4FC3F7.toInt(), 0xFF81D4FA.toInt(), 0xFFB3E5FC.toInt(), 0xFFE1F5FE.toInt())
            WeatherType.FOG -> if (isNight)
                intArrayOf(0xFF1a1a1a.toInt(), 0xFF2a2a2a.toInt(), 0xFF3a3a3a.toInt())
            else
                intArrayOf(0xFF607D8B.toInt(), 0xFF78909C.toInt(), 0xFF90A4AE.toInt(), 0xFFB0BEC5.toInt())
            WeatherType.HAZE -> if (isNight)
                intArrayOf(0xFF1a1510.toInt(), 0xFF2a2318.toInt(), 0xFF3a3020.toInt())
            else
                intArrayOf(0xFF8D6E63.toInt(), 0xFFA1887F.toInt(), 0xFFBCAAA4.toInt(), 0xFFD7CCC8.toInt())
        }
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h, colors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, skyPaint)
    }

    private fun drawStars(canvas: Canvas) {
        stars.forEach { s ->
            val twinkle = 0.4f + 0.6f * (0.5f + 0.5f * sin(animTime * s.speed + s.phase))
            starPaint.color = Color.argb((twinkle * 255).toInt(), 255, 255, 255)
            starPaint.strokeWidth = s.size
            canvas.drawPoint(s.x, s.y, starPaint)
        }
    }

    private fun drawSun(canvas: Canvas, w: Float, h: Float) {
        val cx = w * 0.75f
        val cy = h * 0.18f
        val radius = w * 0.08f

        // 光晕
        val glowShader = RadialGradient(cx, cy, radius * 3f,
            intArrayOf(0x66FFD54F.toInt(), 0x33FFB300.toInt(), 0x00FF8F00.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        sunPaint.shader = glowShader
        canvas.drawCircle(cx, cy, radius * 3f, sunPaint)

        // 太阳本体
        sunPaint.shader = RadialGradient(cx, cy, radius,
            intArrayOf(0xFFFFF9C4.toInt(), 0xFFFFEB3B.toInt(), 0xFFFFC107.toInt()),
            floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, sunPaint)
        sunPaint.shader = null
    }

    private fun drawMoon(canvas: Canvas, w: Float, h: Float) {
        val cx = w * 0.7f
        val cy = h * 0.15f
        val radius = w * 0.065f

        // 月光晕
        val glowShader = RadialGradient(cx, cy, radius * 2.5f,
            intArrayOf(0x44B3E5FC.toInt(), 0x2281D4FA.toInt(), 0x004FC3F7.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        moonPaint.shader = glowShader
        canvas.drawCircle(cx, cy, radius * 2.5f, moonPaint)

        // 月亮本体
        moonPaint.shader = RadialGradient(cx - radius * 0.3f, cy - radius * 0.3f, radius,
            intArrayOf(0xFFF5F5F5.toInt(), 0xFFE0E0E0.toInt(), 0xFFBDBDBD.toInt()),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, moonPaint)

        // 月亮阴影（月牙效果）
        moonPaint.shader = null
        moonPaint.color = Color.argb(40, 100, 120, 150)
        canvas.drawCircle(cx + radius * 0.25f, cy + radius * 0.1f, radius * 0.85f, moonPaint)
        moonPaint.color = Color.argb(30, 80, 100, 130)
        canvas.drawCircle(cx + radius * 0.1f, cy - radius * 0.2f, radius * 0.3f, moonPaint)
        canvas.drawCircle(cx - radius * 0.2f, cy + radius * 0.3f, radius * 0.2f, moonPaint)
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float) {
        clouds.forEach { c ->
            cloudPaint.alpha = c.alpha
            val baseY = c.y
            val s = c.scale

            // 云朵颜色根据天气
            val cloudColor = when (weatherType) {
                WeatherType.SUNNY -> if (isNight) 0xFF3a4a6a.toInt() else 0xFFFFFFFF.toInt()
                WeatherType.CLOUDY -> if (isNight) 0xFF2a3545.toInt() else 0xFFECEFF1.toInt()
                WeatherType.OVERCAST -> if (isNight) 0xFF1e2530.toInt() else 0xFFCFD8DC.toInt()
                WeatherType.RAIN, WeatherType.THUNDER -> if (isNight) 0xFF1a2030.toInt() else 0xFF90A4AE.toInt()
                WeatherType.SNOW -> if (isNight) 0xFF2a3a4f.toInt() else 0xFFE3F2FD.toInt()
                else -> 0xFFB0BEC5.toInt()
            }
            cloudPaint.color = cloudColor

            // 画云朵（多个圆叠加）
            val cx = c.x
            canvas.drawCircle(cx, baseY, 40f * s, cloudPaint)
            canvas.drawCircle(cx + 45f * s, baseY + 5f * s, 35f * s, cloudPaint)
            canvas.drawCircle(cx - 40f * s, baseY + 8f * s, 32f * s, cloudPaint)
            canvas.drawCircle(cx + 20f * s, baseY - 15f * s, 30f * s, cloudPaint)
            canvas.drawCircle(cx - 15f * s, baseY - 10f * s, 28f * s, cloudPaint)
            // 底部扁平部分
            val path = Path().apply {
                moveTo(cx - 50f * s, baseY + 10f * s)
                lineTo(cx + 60f * s, baseY + 10f * s)
                lineTo(cx + 55f * s, baseY + 25f * s)
                lineTo(cx - 45f * s, baseY + 25f * s)
                close()
            }
            canvas.drawPath(path, cloudPaint)
        }
        cloudPaint.alpha = 255
    }

    private fun drawRain(canvas: Canvas) {
        rainPaint.color = Color.argb(180, 174, 194, 224)
        rainPaint.strokeWidth = 2f
        rainPaint.strokeCap = Paint.Cap.ROUND
        rainDrops.forEach { r ->
            canvas.drawLine(r.x, r.y, r.x + r.drift * 0.05f, r.y + r.size * 4, rainPaint)
        }
    }

    private fun drawSnow(canvas: Canvas) {
        snowPaint.color = Color.argb(220, 255, 255, 255)
        snowFlakes.forEach { s ->
            canvas.drawCircle(s.x, s.y, s.size, snowPaint)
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
