package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.Palette
import kotlin.math.max
import kotlin.math.min

/**
 * 多日温度折线（v1.9.15，参考 ColorOS「多日天气预报·折线」）。
 *
 * 每天一列：高温暖色折线 + 低温冷色折线，圆点节点，
 * 高温值标注在点上侧、低温值标注在下侧。首尾留白避免标签被裁切。
 */
class DailyTempCurveView(context: Context) : View(context) {

    private var days: List<DailyItem> = emptyList()
    private var p: Palette? = null

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    fun setData(days: List<DailyItem>, p: Palette) {
        this.days = days
        this.p = p
        contentDescription = "每日温度折线"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val palette = p ?: return
        if (days.size < 2) return
        val w = width.toFloat()
        val h = height.toFloat()
        val labelH = UiKit.dp(16f).toFloat()
        val padX = UiKit.dp(18f).toFloat()
        val topPad = labelH + UiKit.dp(6f)
        val botPad = labelH + UiKit.dp(6f)

        var lo = Int.MAX_VALUE
        var hi = Int.MIN_VALUE
        days.forEach {
            lo = min(lo, min(it.tempMin, it.tempMax))
            hi = max(hi, max(it.tempMin, it.tempMax))
        }
        if (lo == Int.MAX_VALUE) return
        val range = (hi - lo).coerceAtLeast(1)
        val plotTop = topPad
        val plotBottom = h - botPad
        fun yOf(t: Int): Float =
            plotBottom - (t - lo).toFloat() / range * (plotBottom - plotTop)

        val n = days.size
        val step = if (n == 1) 0f else (w - padX * 2) / (n - 1)
        fun xOf(i: Int): Float = padX + step * i

        // ---- 折线 ----
        fun drawCurve(getter: (DailyItem) -> Int, color: Int) {
            linePaint.color = color
            linePaint.strokeWidth = UiKit.dp(2.2f).toFloat()
            val path = Path()
            days.forEachIndexed { i, d ->
                val x = xOf(i); val y = yOf(getter(d))
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, linePaint)
            // 圆点 + 数值标签
            textPaint.color = palette.textColor
            textPaint.textSize = UiKit.dp(11f).toFloat()
            days.forEachIndexed { i, d ->
                val x = xOf(i); val y = yOf(getter(d))
                dotPaint.color = color
                canvas.drawCircle(x, y, UiKit.dp(2.6f).toFloat(), dotPaint)
            }
        }
        drawCurve({ it.tempMax }, 0xFFFF8A65.toInt())
        drawCurve({ it.tempMin }, 0xFF64B5F6.toInt())

        // ---- 数值标签（高温在上，低温在下）----
        textPaint.color = palette.textColor
        textPaint.textSize = UiKit.dp(11f).toFloat()
        days.forEachIndexed { i, d ->
            val x = xOf(i)
            canvas.drawText("${d.tempMax}°", x, yOf(d.tempMax) - UiKit.dp(7f), textPaint)
            canvas.drawText("${d.tempMin}°", x, yOf(d.tempMin) + UiKit.dp(15f), textPaint)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = UiKit.dp(112f)
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
        )
    }
}
