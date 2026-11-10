package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 星云主题背景（自研 Canvas 引擎）。
 *
 * 取代原先依赖厂商 COE `weather.coz2` 的星云场景：那套效果需要系统私有 vfxsdk，
 * 在非对应 ROM 上会以 COE_Render 线程崩溃，因此这里用纯 Canvas 复刻同类观感：
 *  - 三层星空：远景星点 + 中景亮星（带闪烁相位）+ 近景流星；
 *  - 体积星云：多组低透明度彩色云团缓慢漂移、旋转，叠加径向渐变形成层次；
 *  - 尘埃带：斜向细长光带与噪点，避免整屏是“纯渐变”；
 *  - 昼夜：夜间深蓝紫，白天降饱和并抬高亮度；
 *  - 天气：雨/雪时叠加降水与云层遮蔽，保持与其它主题一致的天气表达。
 *
 * 所有绘制在单帧内完成，不依赖 GLES/厂商库，任何设备都不会因缺少类而崩溃。
 */
class NebulaBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val meteorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private var night = true
    private var weather = "晴"
    private var running = false
    private var lastFrameNs = 0L
    private var timeSec = 0f

    private class Star(
        val x: Float,
        val y: Float,
        val radius: Float,
        val baseAlpha: Int,
        val phase: Float,
        val speed: Float,
    )

    private class Nebula(
        val cx: Float,
        val cy: Float,
        val radius: Float,
        val color: Int,
        val drift: Float,
        val orbit: Float,
    )

    private class Meteor(
        var x: Float = 0f,
        var y: Float = 0f,
        var vx: Float = 0f,
        var vy: Float = 0f,
        var life: Float = 0f,
        var maxLife: Float = 1f,
        var len: Float = 0f,
    )

    private val random = Random(20261109)
    private val stars = ArrayList<Star>(260)
    private val nebulae = ArrayList<Nebula>(7)
    private val meteors = ArrayList<Meteor>(4)
    private var nextMeteorAt = 4f

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        buildScene()
    }

    fun setNight(value: Boolean) {
        night = value
        buildScene()
        invalidate()
    }

    fun setWeather(text: String?) {
        weather = text.orEmpty()
        invalidate()
    }

    fun start() {
        if (running) return
        running = true
        lastFrameNs = 0L
        postInvalidateOnAnimation()
    }

    fun stop() {
        running = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (running) postInvalidateOnAnimation()
    }

    override fun onDetachedFromWindow() {
        running = false
        super.onDetachedFromWindow()
    }

    private fun buildScene() {
        stars.clear()
        val count = if (night) 240 else 140
        repeat(count) {
            stars.add(
                Star(
                    x = random.nextFloat(),
                    y = random.nextFloat(),
                    radius = 0.6f + random.nextFloat() * 1.6f,
                    baseAlpha = if (night) 120 + random.nextInt(120) else 60 + random.nextInt(80),
                    phase = random.nextFloat() * 6.28f,
                    speed = 0.6f + random.nextFloat() * 1.6f,
                )
            )
        }
        nebulae.clear()
        val palette = if (night) intArrayOf(
            Color.rgb(96, 72, 200), Color.rgb(52, 120, 196), Color.rgb(180, 72, 156),
            Color.rgb(40, 96, 150), Color.rgb(120, 60, 180)
        ) else intArrayOf(
            Color.rgb(150, 132, 210), Color.rgb(120, 170, 220), Color.rgb(210, 150, 190),
            Color.rgb(130, 170, 210), Color.rgb(170, 140, 210)
        )
        repeat(7) { i ->
            nebulae.add(
                Nebula(
                    cx = 0.08f + random.nextFloat() * 0.84f,
                    cy = 0.10f + random.nextFloat() * 0.55f,
                    radius = 0.16f + random.nextFloat() * 0.30f,
                    color = palette[i % palette.size],
                    drift = 0.004f + random.nextFloat() * 0.010f,
                    orbit = random.nextFloat() * 6.28f,
                )
            )
        }
        meteors.clear()
        nextMeteorAt = 3f + random.nextFloat() * 6f
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val now = SystemClock.elapsedRealtime()
        val dt = if (lastFrameNs == 0L) 0f else ((now - lastFrameNs) / 1000f).coerceIn(0f, 80f)
        lastFrameNs = now
        timeSec += dt * 0.001f

        drawSky(canvas, w, h)
        drawNebulae(canvas, w, h)
        drawDustBand(canvas, w, h)
        drawStars(canvas, w, h)
        drawMeteors(canvas, w, h, dt * 0.001f)
        drawWeatherVeil(canvas, w, h)

        if (running) postInvalidateOnAnimation()
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float) {
        val top = if (night) Color.rgb(8, 10, 28) else Color.rgb(22, 28, 58)
        val mid = if (night) Color.rgb(18, 20, 52) else Color.rgb(40, 48, 86)
        val bottom = if (night) Color.rgb(10, 12, 30) else Color.rgb(26, 32, 60)
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(top, mid, bottom),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun drawNebulae(canvas: Canvas, w: Float, h: Float) {
        nebulae.forEachIndexed { index, n ->
            val cx = (n.cx + sin(timeSec * n.drift * 6f + n.orbit) * 0.02f) * w
            val cy = (n.cy + cos(timeSec * n.drift * 4f + n.orbit) * 0.015f) * h
            val radius = n.radius * w * (0.9f + 0.1f * sin(timeSec * 0.2f + index))
            val alpha = if (night) 70 else 46
            cloudPaint.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(
                    Color.argb(alpha, Color.red(n.color), Color.green(n.color), Color.blue(n.color)),
                    Color.argb(alpha / 3, Color.red(n.color), Color.green(n.color), Color.blue(n.color)),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, radius, cloudPaint)
        }
        cloudPaint.shader = null
        // 中心高光：星云核心，避免画面只有散雾
        paint.shader = RadialGradient(
            w * 0.62f, h * 0.34f, w * 0.28f,
            intArrayOf(0x33FFFFFF, 0x0AFFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(w * 0.62f, h * 0.34f, w * 0.28f, paint)
        paint.shader = null
    }

    private fun drawDustBand(canvas: Canvas, w: Float, h: Float) {
        // 斜向尘埃带：两条细长光带 + 少量颗粒，制造纵深
        paint.strokeWidth = h * 0.045f
        paint.style = Paint.Style.STROKE
        paint.color = if (night) 0x22B9A8FF else 0x1AB9C8FF
        canvas.drawLine(-w * 0.1f, h * 0.72f, w * 1.15f, h * 0.28f, paint)
        paint.strokeWidth = h * 0.018f
        paint.color = if (night) 0x33E6D8FF else 0x22E6EEFF
        canvas.drawLine(w * 0.05f, h * 0.80f, w * 1.05f, h * 0.38f, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float) {
        starPaint.color = Color.WHITE
        stars.forEach { s ->
            val twinkle = 0.65f + 0.35f * sin(timeSec * s.speed + s.phase)
            starPaint.color = Color.argb((s.baseAlpha * twinkle).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawCircle(s.x * w, s.y * h, s.radius, starPaint)
        }
        // 几颗带光晕的亮星
        repeat(5) { i ->
            val x = ((i * 0.21f + 0.08f) % 1f) * w
            val y = ((i * 0.17f + 0.12f) % 0.6f) * h
            val r = 2.2f + (i % 3)
            starPaint.color = 0x66FFFFFF
            canvas.drawCircle(x, y, r * 3.2f, starPaint)
            starPaint.color = Color.WHITE
            canvas.drawCircle(x, y, r, starPaint)
        }
    }

    private fun drawMeteors(canvas: Canvas, w: Float, h: Float, dt: Float) {
        nextMeteorAt -= dt
        if (nextMeteorAt <= 0f && meteors.size < 3) {
            nextMeteorAt = 4f + random.nextFloat() * 8f
            meteors.add(
                Meteor(
                    x = w * (0.15f + random.nextFloat() * 0.65f),
                    y = h * (0.05f + random.nextFloat() * 0.25f),
                    vx = -w * (0.12f + random.nextFloat() * 0.10f),
                    vy = h * (0.10f + random.nextFloat() * 0.08f),
                    maxLife = 0.8f + random.nextFloat() * 0.6f,
                    len = 40f + random.nextFloat() * 70f,
                )
            )
        }
        val iterator = meteors.iterator()
        while (iterator.hasNext()) {
            val m = iterator.next()
            m.life += dt
            m.x += m.vx * dt
            m.y += m.vy * dt
            if (m.life >= m.maxLife) {
                iterator.remove()
                continue
            }
            val fade = (1f - m.life / m.maxLife).coerceIn(0f, 1f)
            meteorPaint.strokeWidth = 2f + fade * 2f
            meteorPaint.color = Color.argb((fade * 200).toInt(), 220, 232, 255)
            val nx = m.x - m.vx * 0.06f
            val ny = m.y - m.vy * 0.06f
            canvas.drawLine(m.x, m.y, nx, ny, meteorPaint)
        }
    }

    private fun drawWeatherVeil(canvas: Canvas, w: Float, h: Float) {
        val rainy = weather.contains("雨") || weather.contains("雷")
        val snowy = weather.contains("雪")
        val foggy = weather.contains("雾") || weather.contains("霾")
        if (rainy) {
            paint.color = 0x2A6E8FB5
            val rnd = Random(weather.hashCode())
            paint.strokeWidth = 1.4f
            repeat(90) {
                val x = rnd.nextFloat() * w
                val y = rnd.nextFloat() * h
                canvas.drawLine(x, y, x + 6f, y + 22f, paint)
            }
        }
        if (snowy) {
            paint.color = 0x88FFFFFF.toInt()
            val rnd = Random(weather.hashCode() + 7)
            repeat(70) {
                canvas.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, 1.4f + rnd.nextFloat() * 1.6f, paint)
            }
        }
        if (foggy) {
            paint.color = 0x22C8D4E4
            canvas.drawRect(0f, 0f, w, h, paint)
        }
        // 顶部/底部压暗，保证状态栏与卡片文字可读
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0x33000000, 0x00000000, 0x00000000, 0x44000000),
            floatArrayOf(0f, 0.18f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }
}
