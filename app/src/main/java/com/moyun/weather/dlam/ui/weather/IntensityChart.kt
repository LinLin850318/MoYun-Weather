package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.Palette

class IntensityChart @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var values: List<Double> = emptyList()
    private lateinit var p: Palette
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        val h = UiKit.dp(56f)
        layoutParams = android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT, h
        ).apply { topMargin = UiKit.dp(10f) }
    }

    fun setData(values: List<Double>, p: Palette) {
        this.values = values
        this.p = p
        barPaint.color = p.accentColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (values.isEmpty() || !::p.isInitialized) return
        val n = values.size
        val gap = UiKit.dp(2f).toFloat()
        val bw = (width - gap * (n - 1)) / n.toFloat()
        val maxV = (values.maxOrNull() ?: 0.0).coerceAtLeast(0.1)
        values.forEachIndexed { i, v ->
            val bh = (v / maxV * height).toFloat().coerceAtLeast(UiKit.dp(2f).toFloat())
            val left = i * (bw + gap)
            canvas.drawRoundRect(
                left, height - bh, left + bw, height.toFloat(),
                UiKit.dp(2f).toFloat(), UiKit.dp(2f).toFloat(), barPaint
            )
        }
    }
}
