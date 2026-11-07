package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.util.WeatherUtils

/**
 * 多日天气「曲线」视图（仿 OPPO ColorOS 天气）。
 *
 *  - 上方为最高气温平滑曲线（暖色），下方为最低气温平滑曲线（冷色）；
 *  - 每列：日期 / 天气图标 / 最高·最低温；
 *  - 曲线采用 Catmull-Rom 转三次贝塞尔，平滑过渡；
 *  - 每日列等宽，支持 5~10 天任意数量。
 */
class DailyCurveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var items: List<DailyItem> = emptyList()
    private var textColor: Int = Color.WHITE
    private var isNightCol: Boolean = true
    /** >0 时每列使用固定宽度，整图可横向滚动，避免 15 天数据挤压重叠。 */
    private var columnWidthPx: Int = 0

    private val maxLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2.4f).toFloat()
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        setShadowLayer(dp(3f).toFloat(), 0f, 0f, Color.argb(0x66, 0xFF, 0xB7, 0x4D))
    }
    private val minLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2.4f).toFloat()
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        setShadowLayer(dp(3f).toFloat(), 0f, 0f, Color.argb(0x66, 0x64, 0xB5, 0xF6))
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        // 注意：切勿写成 0x88FFFFFF 之类的裸十六进制字面量。
        // Kotlin 对超出 Int 范围（> 0x7FFFFFFF）的整数字面量会推断为 Long，
        // 从而命中 API 29+ 的 setShadowLayer(FFFI)/(FFFJ) 中的 @ColorLong 重载，
        // 把 2281701375 当色彩长整型解析 → 低 12 位全 1 → ColorSpace 非法 ID 63
        // → IllegalArgumentException 直接崩进程（OPPO 机型实测必崩）。
        // 用 Color.argb() 得到确定 Int，稳定命中 @ColorInt 重载。
        setShadowLayer(dp(3f).toFloat(), 0f, 0f, Color.argb(0x88, 0xFF, 0xFF, 0xFF))
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    private fun dp(v: Float): Int =
        (v * resources.displayMetrics.density + 0.5f).toInt()

    fun setData(data: List<DailyItem>, textColor: Int, isNight: Boolean) {
        this.items = data
        this.textColor = textColor
        this.isNightCol = isNight
        contentDescription = "多日天气曲线"
        requestLayout()
        invalidate()
    }

    /** 固定列宽模式：多日数据超过一屏时启用，配合外层 HorizontalScrollView。 */
    fun setColumnWidth(px: Int) {
        columnWidthPx = px.coerceAtLeast(0)
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredH = dp(208f)
        val width = if (columnWidthPx > 0 && items.isNotEmpty())
            columnWidthPx * items.size
        else
            MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, resolveSize(desiredH, heightMeasureSpec))
    }

    private fun colX(i: Int, w: Float): Float {
        val n = items.size.coerceAtLeast(1)
        return w * (i + 0.5f) / n
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (items.isEmpty()) return
        val w = width.toFloat()
        val h = height.toFloat()

        val overallMax = items.maxOf { it.tempMax }
        val overallMin = items.minOf { it.tempMin }
        val span = (overallMax - overallMin).coerceAtLeast(1).toFloat()

        val topPad = dp(26f).toFloat()
        val bottomPad = dp(26f).toFloat()
        val bandTop = h * 0.24f
        val bandBottom = h * 0.66f

        fun yFor(temp: Int): Float {
            val frac = (temp - overallMin) / span
            return bandBottom - frac * (bandBottom - bandTop)
        }

        val maxPts = items.mapIndexed { i, d -> colX(i, w) to yFor(d.tempMax) }
        val minPts = items.mapIndexed { i, d -> colX(i, w) to yFor(d.tempMin) }

        // 两曲线之间的半透明填充
        val fillPath = Path().apply {
            moveTo(maxPts.first().first, maxPts.first().second)
            smoothThrough(maxPts)
            for (i in minPts.lastIndex downTo 0) lineTo(minPts[i].first, minPts[i].second)
            close()
        }
        fillPaint.color = if (isNightCol) 0x14FFFFFF else 0x12000000
        canvas.drawPath(fillPath, fillPaint)

        // 最高 / 最低 曲线
        val maxPath = Path().apply {
            moveTo(maxPts.first().first, maxPts.first().second)
            smoothThrough(maxPts)
        }
        val minPath = Path().apply {
            moveTo(minPts.first().first, minPts.first().second)
            smoothThrough(minPts)
        }
        maxLinePaint.color = 0xFFFFB74D.toInt()
        minLinePaint.color = 0xFF81D4FA.toInt()
        canvas.drawPath(maxPath, maxLinePaint)
        canvas.drawPath(minPath, minLinePaint)

        // 数据点 + 温度
        labelPaint.textSize = dp(12.5f).toFloat()
        pointPaint.color = Color.WHITE
        items.forEachIndexed { i, d ->
            val (xMax, yMax) = maxPts[i]
            val (xMin, yMin) = minPts[i]
            canvas.drawCircle(xMax, yMax, dp(3.2f).toFloat(), pointPaint)
            canvas.drawCircle(xMin, yMin, dp(3.2f).toFloat(), pointPaint)
            labelPaint.color = 0xFFFFE0B2.toInt()
            canvas.drawText("${d.tempMax}°", xMax, yMax - dp(9f), labelPaint)
            labelPaint.color = 0xFFB3E5FC.toInt()
            canvas.drawText("${d.tempMin}°", xMin, yMin + dp(18f), labelPaint)
        }

        // 天气图标（两线之间）
        val iconSize = dp(30f)
        items.forEachIndexed { i, d ->
            val x = colX(i, w)
            val midY = (maxPts[i].second + minPts[i].second) / 2f
            val iconRes = WeatherUtils.iconFor(d.dayText, true)
            val dr: Drawable? = ContextCompat.getDrawable(context, iconRes)
            dr?.setBounds((x - iconSize / 2).toInt(), (midY - iconSize / 2).toInt(),
                (x + iconSize / 2).toInt(), (midY + iconSize / 2).toInt())
            dr?.draw(canvas)
        }

        // 日期
        datePaint.textSize = dp(11.5f).toFloat()
        datePaint.color = textColor
        items.forEachIndexed { i, d ->
            val x = colX(i, w)
            val label = WeatherUtils.dayColumnLabel(i, d.date, d.week)
            canvas.drawText(label, x, h - dp(8f).toFloat(), datePaint)
        }
        @Suppress("UNUSED_PARAMETER")
        val pad = topPad to bottomPad
    }

    /** 在当前 Path 上以 Catmull-Rom 转三次贝塞尔，平滑穿过所有点（首个点需已 moveTo）。 */
    private fun Path.smoothThrough(pts: List<Pair<Float, Float>>) {
        if (pts.size < 3) {
            pts.drop(1).forEach { (x, y) -> lineTo(x, y) }
            return
        }
        for (i in 0 until pts.lastIndex) {
            val p0 = pts[(i - 1).coerceAtLeast(0)]
            val p1 = pts[i]
            val p2 = pts[i + 1]
            val p3 = pts[(i + 2).coerceAtMost(pts.lastIndex)]
            val c1x = p1.first + (p2.first - p0.first) / 6f
            val c1y = p1.second + (p2.second - p0.second) / 6f
            val c2x = p2.first - (p3.first - p1.first) / 6f
            val c2y = p2.second - (p3.second - p1.second) / 6f
            cubicTo(c1x, c1y, c2x, c2y, p2.first, p2.second)
        }
    }
}
