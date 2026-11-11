package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.view.Choreographer
import android.view.View
import kotlin.math.sin

/**
 * 朝霞 / 晚霞光晕层（每个主题独立配色）。
 *
 * 在动态背景之上、内容卡片之下绘制一层低强度体积光：
 *  - 五套主题各自拥有独立的霞光色环与光带数量，避免"一套粉橘通吃"；
 *  - 只在日出前后 90 分钟、日落前后 90 分钟窗口内淡入，其余时段完全透明；
 *  - 光带使用正弦扰动模拟大气流动，不依赖任何贴图。
 */
class SunriseGlowView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private var intensity = 0f
    private var running = false
    private var lastNs = 0L
    private var theme = "classic"
    private var duskSide = false
    private var morningSky: Bitmap? = null
    private var eveningSky: Bitmap? = null

    private data class Palette(
        val core: Int,
        val edge: Int,
        val rayA: Int,
        val rayB: Int,
        val rays: Int,
    )

    private fun palette(): Palette = when (theme) {
        "classic" -> Palette(0xFFFFD9A0.toInt(), 0x00FFD9A0, 0x66FFE3B0, 0x00FFE3B0, 7)
        "nebula" -> Palette(0xFFCFA8FF.toInt(), 0x00CFA8FF, 0x55E0C4FF, 0x00D0B0FF, 5)
        "flow" -> Palette(0xFFFFB6C8.toInt(), 0x00FFB6C8, 0x66FFC7D6, 0x00FFC7D6, 9)
        "dawn" -> Palette(0xFFFFE6C0.toInt(), 0x00FFE6C0, 0x77FFF0D0, 0x00FFE0B0, 11)
        "dusk" -> Palette(0xFFE7D2C4.toInt(), 0x00E7D2C4, 0x55F0DED2, 0x00E0C8BC, 6)
        else -> Palette(0xFFFFD9A0.toInt(), 0x00FFD9A0, 0x55FFE8C0, 0x00FFE8C0, 7)
    }

    fun setTheme(key: String) {
        theme = key
        if (key == "flow") {
            if (morningSky == null) {
                morningSky = runCatching {
                    context.assets.open("vendor_ui/oppo/morning_sky.png").use {
                        BitmapFactory.decodeStream(it)
                    }
                }.getOrNull()
            }
            if (eveningSky == null) {
                eveningSky = runCatching {
                    context.assets.open("vendor_ui/oppo/evening_sky.png").use {
                        BitmapFactory.decodeStream(it)
                    }
                }.getOrNull()
            }
        }
        invalidate()
    }

    /** 0..1 光晕强度（由日升日落窗口计算），0 时完全不绘制。 */
    fun setIntensity(value: Float, dusk: Boolean) {
        intensity = value.coerceIn(0f, 1f)
        duskSide = dusk
        invalidate()
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            val dt = if (lastNs == 0L) 0f else (frameTimeNanos - lastNs) / 1_000_000_000f
            lastNs = frameTimeNanos
            phase += dt.coerceIn(0f, 0.05f) * 0.6f
            postInvalidateOnAnimation()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start() {
        if (running) return
        running = true
        lastNs = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || intensity <= 0.01f) return
        // 流光主题的朝霞底图直接用厂商随包原图，并做极缓慢的横向漂移与 1.06 倍呼吸缩放，
        // 让云层像真实朝霞一样流动；不再用自绘渐变替代。
        if (theme == "flow") {
            (if (duskSide) eveningSky else morningSky)?.let { bmp ->
                val zoom = 1.06f + sin(phase * 0.35f) * 0.012f
                val bw = bmp.width
                val bh = bmp.height
                val srcW = (bw / zoom).coerceAtMost(bw.toFloat())
                val srcH = (bh / zoom).coerceAtMost(bh.toFloat())
                val drift = sin(phase * 0.45f) * (bw - srcW) * 0.22f * if (duskSide) -1f else 1f
                val left = ((bw - srcW) / 2f + drift).coerceIn(0f, bw - srcW)
                val top = ((bh - srcH) / 2f).coerceIn(0f, bh - srcH)
                paint.shader = null
                paint.alpha = (150 * intensity).toInt().coerceIn(0, 255)
                canvas.drawBitmap(bmp, Rect(
                    left.toInt(), top.toInt(),
                    (left + srcW).toInt(), (top + srcH).toInt()
                ), android.graphics.RectF(0f, 0f, w, h), paint)
                paint.alpha = 255
            }
        }
        val p = palette()
        val cx = w * if (duskSide) 0.24f else 0.78f
        val cy = h * if (duskSide) 0.72f else 0.18f

        // 主体辉光
        paint.shader = RadialGradient(
            cx, cy, w * 0.95f,
            intArrayOf(alpha(p.core, (64 * intensity).toInt()), p.edge),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        // 光带：从地平线斜向发散的柔和体积光
        val rays = p.rays
        repeat(rays) { i ->
            val spread = (i - rays / 2f) / rays
            val startX = cx + spread * w * 0.55f
            val wobble = sin(phase + i * 1.3f) * w * 0.012f
            val path = Path()
            path.moveTo(startX, cy + h * 0.04f)
            path.lineTo(startX + w * 0.5f + wobble, h)
            path.lineTo(startX + w * 0.66f + wobble, h)
            path.lineTo(startX + w * 0.1f, cy + h * 0.02f)
            path.close()
            paint.shader = LinearGradient(
                startX, cy, startX + w * 0.4f, h,
                alpha(p.rayA, (22 * intensity).toInt()), p.rayB,
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(path, paint)
        }
        paint.shader = null
    }

    private fun alpha(color: Int, a: Int): Int =
        (color and 0x00FFFFFF) or ((a.coerceIn(0, 255)) shl 24)


}
