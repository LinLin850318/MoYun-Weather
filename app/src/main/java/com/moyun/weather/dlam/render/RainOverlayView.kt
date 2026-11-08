package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

/**
 * 全屏雨滴覆盖层（沉浸感增强）。
 *
 * 与背景里的雨不同，这一层绘制在**内容之上**：雨丝下落、打在卡片/标题区时
 * 溅起水花与短暂涟漪，触摸事件全部穿透，不影响任何交互。
 * 仅在下雨/雷暴/冰雹天气启用，其它天气自动停止绘制以省电。
 */
class RainOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private data class Drop(
        var x: Float = 0f,
        var y: Float = 0f,
        var len: Float = 0f,
        var speed: Float = 0f,
        var wind: Float = 0f,
    )

    private data class Ripple(
        var x: Float = 0f,
        var y: Float = 0f,
        var life: Float = 0f,
        var maxLife: Float = 0.55f,
    )

    private val drops = Array(110) { Drop() }
    private val ripples = mutableListOf<Ripple>()
    private val rng = Random(20261108)
    private val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 214, 232, 250)
        strokeWidth = 1.6f
    }
    private val wetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val splashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 232, 244, 255)
        style = Paint.Style.FILL
    }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        color = Color.argb(160, 200, 226, 248)
    }

    private var raining = false
    private var running = false
    private var lastNs = 0L
    private var intensity = 0.6f
    private var wind = 0.18f

    /** 卡片与标题的大致顶边，雨滴落到这些高度时溅水花。 */
    private val hitLines = mutableListOf<Float>()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            val dt = if (lastNs == 0L) 0f else (frameTimeNanos - lastNs) / 1_000_000_000f
            lastNs = frameTimeNanos
            advance(dt.coerceIn(0f, 0.05f))
            invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setWeather(isRain: Boolean, strength: Float, windStrength: Float) {
        raining = isRain
        intensity = strength.coerceIn(0f, 1f)
        wind = windStrength.coerceIn(0f, 1f)
        if (!raining) {
            ripples.clear()
        }
    }

    /** 由宿主在布局稳定后传入卡片顶边比例（0..1），用于让水花落在正确位置。 */
    fun setHitLines(lines: List<Float>) {
        hitLines.clear()
        hitLines.addAll(lines)
    }

    fun start() {
        if (running) return
        running = true
        lastNs = 0L
        resetDrops()
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun resetDrops() {
        val h = height.takeIf { it > 0 } ?: 1920
        val w = width.takeIf { it > 0 } ?: 1080
        drops.forEach { d ->
            d.x = rng.nextFloat() * w
            d.y = rng.nextFloat() * h
            d.len = 14f + rng.nextFloat() * 26f
            d.speed = 1.1f + rng.nextFloat() * 0.9f
            d.wind = (rng.nextFloat() - 0.35f) * 0.4f
        }
    }

    private fun advance(dt: Float) {
        if (!raining || dt <= 0f) return
        val w = width.toFloat()
        val h = height.toFloat()
        val active = (drops.size * (0.35f + intensity * 0.65f)).toInt().coerceAtLeast(24)
        for (i in 0 until active) {
            val d = drops[i]
            d.y += d.speed * dt * 900f
            d.x += (d.wind + wind) * dt * 240f
            if (d.y > h) {
                spawnRipple(d.x, h - 2f)
                d.y = -d.len - rng.nextFloat() * h * 0.3f
                d.x = rng.nextFloat() * w
            }
            // 打在卡片顶边：产生水花并让雨丝折断重生
            val line = nearestHitLine(d.x, d.y)
            if (line != null) {
                spawnRipple(d.x, line)
                d.y = -d.len
                d.x = rng.nextFloat() * w
            }
        }
        ripples.forEach { it.life += dt }
        ripples.removeAll { it.life >= it.maxLife }
        if (ripples.size > 80) {
            ripples.subList(0, ripples.size - 80).clear()
        }
    }

    private fun nearestHitLine(x: Float, y: Float): Float? {
        for (line in hitLines) {
            if (y in line..(line + 6f)) return line
        }
        return null
    }

    private fun spawnRipple(x: Float, y: Float) {
        if (ripples.size > 90) return
        ripples.add(Ripple(x = x, y = y, maxLife = 0.35f + rng.nextFloat() * 0.3f))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!raining) return
        val w = width.toFloat()
        val h = height.toFloat()
        val active = (drops.size * (0.35f + intensity * 0.65f)).toInt().coerceAtLeast(24)
        drops.forEachIndexed { index, d ->
            if (index >= active) return@forEachIndexed
            canvas.drawLine(d.x, d.y, d.x - (d.wind + wind) * d.len, d.y + d.len, dropPaint)
        }
        ripples.forEach { r ->
            val progress = r.life / r.maxLife
            val radius = 3f + progress * 16f
            val fade = (1f - progress)
            // 1) 水膜折射：撞击点上方一小段压暗+高光，模拟玻璃被雨滴打湿
            wetPaint.color = Color.argb((fade * 70).toInt().coerceIn(0, 255), 20, 40, 66)
            canvas.drawOval(android.graphics.RectF(
                r.x - radius * 0.55f, r.y - radius * 0.5f,
                r.x + radius * 0.55f, r.y + radius * 0.22f), wetPaint)
            wetPaint.color = Color.argb((fade * 120).toInt().coerceIn(0, 255), 235, 246, 255)
            canvas.drawArc(android.graphics.RectF(
                r.x - radius * 0.42f, r.y - radius * 0.55f,
                r.x + radius * 0.42f, r.y + radius * 0.1f), 200f, 120f, false, wetPaint)
            // 2) 涟漪：两圈不同速度的细环，避免单环看起来像“画圆”
            ripplePaint.alpha = (fade * 170f).toInt().coerceIn(0, 255)
            canvas.drawCircle(r.x, r.y, radius, ripplePaint)
            ripplePaint.alpha = (fade * 80f).toInt().coerceIn(0, 255)
            canvas.drawCircle(r.x, r.y, radius * 0.62f, ripplePaint)
            // 3) 溅起的小水珠：每颗涟漪固定 3 个方向，随进度抛射后落下
            val lift = (1f - progress) * (6f + radius * 0.5f)
            val spread = radius * 0.8f
            splashPaint.alpha = (fade * 200f).toInt().coerceIn(0, 255)
            for (k in -1..1) {
                val px = r.x + k * spread * 0.6f
                val py = r.y - lift * (0.4f + 0.12f * k)
                canvas.drawCircle(px, py, 1.2f + fade * 0.8f, splashPaint)
            }
        }
        // 夜景/雷暴的微弱冷光，让雨幕更立体
        dropPaint.color = Color.argb((90 + intensity * 60).toInt(), 210, 230, 250)
    }
}
