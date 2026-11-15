package com.moyun.weather.dlam.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.util.WeatherUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 生成「天气分享」卡片位图（仿 OPPO ColorOS 天气分享卡）。
 * 支持两种样式：
 *  - [PrefsManager.DAILY_VIEW_CURVE] 曲线：多日预报为温度曲线；
 *  - [PrefsManager.DAILY_VIEW_LIST]  列表：多日预报为行列表。
 */
object WeatherShareCard {

    fun build(
        context: Context,
        data: WeatherData,
        style: String,
        width: Int = 720,
        bgBitmap: Bitmap? = null,
        vivoIconFrame: Bitmap? = null
    ): Bitmap {
        val height = (width * 1.66f).toInt()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val scale = width / 720f
        c.scale(scale, scale)

        val isNight = isNight(data)
        val (topColor, bottomColor) = skyColors(data, isNight)

        // 1. 背景：优先使用主界面动态天气背景的真实截屏（与用户所见完全一致）；
        //    截屏不可用时才回退到主题渐变 + 云层合成，绝不留黑边。
        val cardH = height / scale
        c.drawRect(0f, 0f, 720f, cardH, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, cardH,
                intArrayOf(topColor, bottomColor), null, android.graphics.Shader.TileMode.CLAMP)
        })
        val artMode = MoyunApp.prefs.shareBgMode == PrefsManager.SHARE_BG_ART
        if (!artMode && bgBitmap != null && !bgBitmap.isRecycled) {
            drawCenterCrop(c, bgBitmap, 720f, cardH)
            // 截屏顶部可能包含状态栏区域，用同源渐变轻微压暗顶部，保证文字可读
            c.drawRect(0f, 0f, 720f, cardH * 0.48f, Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, cardH * 0.48f,
                    intArrayOf(0x66000000, 0x00000000), null,
                    android.graphics.Shader.TileMode.CLAMP)
            })
        } else {
            // 实时天气背景：ColorOS 动态引擎主题下直接取随包资源生成的当前天气画面，
            // 其余主题走同一套大气引擎；两者都使用“此刻真实天气 + 当前小时 + 昼夜”。
            val weatherText = data.now?.text.orEmpty()
            val style = runCatching { MoyunApp.prefs.dynamicBgStyle }.getOrDefault("coloros17")
            val coloros = style == "coloros17" || style == "oppo"
            val live = if (coloros) {
                com.moyun.weather.dlam.ui.widget.WidgetBackground.compose(
                    context, weatherText, isNight, 360, 600
                )
            } else null
            if (live != null && !live.isRecycled) {
                drawCenterCrop(c, live, 720f, cardH)
                live.recycle()
            } else {
                val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                val sky = com.moyun.weather.dlam.render.SkyAtmosphereRenderer.renderToBitmap(
                    720, cardH.toInt(), MoyunApp.prefs.theme,
                    weatherText, hour, isNight, 0f)
                drawCenterCrop(c, sky, 720f, cardH)
                sky.recycle()
            }
        }
        // 底部柔和压暗，保证曲线 / 列表区域白色文字清晰
        c.drawRect(0f, (height / scale) * 0.42f, 720f, height / scale, Paint().apply {
            shader = LinearGradient(0f, (height / scale) * 0.42f, 0f, height / scale,
                intArrayOf(0x00000000, 0x73000000.toInt()), null,
                android.graphics.Shader.TileMode.CLAMP)
        })

        // 2. 城市 / 时间
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        drawText(c, data.city.ifBlank { "当前位置" }, 40f, 86f, 42f, bold = true)
        val timeStr = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(data.updateTime))
        drawText(c, timeStr, 40f, 132f, 22f, color = 0xCCFFFFFF.toInt())

        // 3. 天气天体
        if (vivoIconFrame != null && !vivoIconFrame.isRecycled) {
            c.drawBitmap(vivoIconFrame, null,
                Rect(95, 157, 245, 307), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val iconRes = WeatherUtils.iconFor(data.now?.text, !isNight)
            drawDrawableCentered(context, c, iconRes, 170f, 232f, 150f, tint = true)
        }

        // 4. 大温度
        val now = data.now
        val tempStr = now?.temp?.let { "$it°" } ?: "--"
        drawText(c, tempStr, 40f, 400f, 108f, bold = true)
        val d0 = data.daily.firstOrNull()
        val cond = buildString {
            append(now?.text ?: "")
            if (d0 != null) append("  ${d0.tempMin}° / ${d0.tempMax}°")
            data.air?.aqi?.let { append("  优 $it") }
        }
        drawText(c, cond, 42f, 452f, 26f, color = 0xF2FFFFFF.toInt())

        // 5. 分隔线
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF.toInt(); strokeWidth = 1.5f
        }
        c.drawLine(40f, 490f, 680f, 490f, line)

        // 6. 多日预报
        if (style == PrefsManager.DAILY_VIEW_LIST) {
            drawList(context, c, data, 520f)
        } else {
            drawCurve(context, c, data, 520f, 560f)
        }

        // 7. 底部品牌
        drawText(c, "墨云天气", 360f, height / scale - 34f, 24f,
            color = 0x99FFFFFF.toInt(), alignCenter = true)

        return bmp
    }

    // ---- 曲线 ----
    private fun drawCurve(context: Context, c: Canvas, data: WeatherData,
                          top: Float, blockH: Float) {
        val days = data.daily.take(5)
        if (days.isEmpty()) return
        val max = days.maxOf { it.tempMax }
        val min = days.minOf { it.tempMin }
        val span = (max - min).coerceAtLeast(1).toFloat()

        fun x(i: Int) = 60f + i * 150f
        fun y(temp: Int) = top + 150f - (temp - min) / span * 120f

        val maxPts = days.mapIndexed { i, d -> x(i) to y(d.tempMax) }
        val minPts = days.mapIndexed { i, d -> x(i) to y(d.tempMin) }

        val maxPath = Path().apply {
            moveTo(maxPts.first().first, maxPts.first().second)
            smooth(maxPts)
        }
        val minPath = Path().apply {
            moveTo(minPts.first().first, minPts.first().second)
            smooth(minPts)
        }
        val pMax = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFB74D.toInt(); strokeWidth = 4f; style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val pMin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF81D4FA.toInt(); strokeWidth = 4f; style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        c.drawPath(maxPath, pMax)
        c.drawPath(minPath, pMin)

        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        days.forEachIndexed { i, d ->
            c.drawCircle(maxPts[i].first, maxPts[i].second, 6f, dot)
            c.drawCircle(minPts[i].first, minPts[i].second, 6f, dot)
            drawText(c, "${d.tempMax}°", maxPts[i].first, maxPts[i].second - 16f,
                22f, color = 0xFFFFE0B2.toInt(), alignCenter = true)
            drawText(c, "${d.tempMin}°", minPts[i].first, minPts[i].second + 34f,
                22f, color = 0xFFB3E5FC.toInt(), alignCenter = true)
            drawDrawableCentered(context, c, WeatherUtils.iconFor(d.dayText, true),
                x(i), top + 210f, 54f, tint = false)
            val label = WeatherUtils.dayColumnLabel(i, d.date, d.week)
            drawText(c, label, x(i), top + 285f, 21f, color = 0xF2FFFFFF.toInt(), alignCenter = true)
        }
    }

    // ---- 列表 ----
    private fun drawList(context: Context, c: Canvas, data: WeatherData, top: Float) {
        val days = data.daily.take(5)
        days.forEachIndexed { i, d ->
            val y = top + i * 108f
            val label = WeatherUtils.dayColumnLabel(i, d.date, d.week)
            drawText(c, label, 50f, y, 26f, color = Color.WHITE)
            drawDrawableCentered(context, c, WeatherUtils.iconFor(d.dayText, true),
                250f, y - 10f, 52f, tint = false)
            drawText(c, d.dayText, 310f, y, 22f, color = 0xCCFFFFFF.toInt())
            drawText(c, "${d.tempMin}° / ${d.tempMax}°", 670f, y, 26f,
                color = Color.WHITE, alignRight = true)
            if (i != days.lastIndex)
                c.drawLine(40f, y + 34f, 680f, y + 34f,
                    Paint().apply { color = 0x22FFFFFF.toInt(); strokeWidth = 1f })
        }
    }

    /** 把位图按 centerCrop（等比放大铺满、居中裁剪）绘制到目标矩形 */
    private fun drawCenterCrop(c: Canvas, bmp: Bitmap, vw: Float, vh: Float) {
        val s = maxOf(vw / bmp.width, vh / bmp.height)
        val dw = bmp.width * s; val dh = bmp.height * s
        val dx = (vw - dw) / 2f; val dy = (vh - dh) / 2f
        c.drawBitmap(bmp, null, android.graphics.RectF(dx, dy, dx + dw, dy + dh),
            Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawSoftClouds(c: Canvas, isNight: Boolean) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (if (isNight) 0x26FFFFFF else 0x40FFFFFF).toInt()
        }
        c.drawOval(380f, 60f, 820f, 220f, p)
        c.drawOval(-120f, 150f, 260f, 300f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (if (isNight) 0x18FFFFFF else 0x30FFFFFF).toInt()
        })
    }

    private fun isNight(data: WeatherData): Boolean {
        val text = data.now?.text.orEmpty()
        if (text.contains("夜")) return true
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h < 6 || h >= 19
    }

    private fun skyColors(data: WeatherData, isNight: Boolean): Pair<Int, Int> {
        val text = data.now?.text.orEmpty()
        return when {
            text.contains("雷") -> 0xFF26314F.toInt() to 0xFF121725.toInt()
            text.contains("雨") -> 0xFF2C3E57.toInt() to 0xFF17202C.toInt()
            text.contains("雪") -> 0xFF41556B.toInt() to 0xFF243040.toInt()
            text.contains("雾") || text.contains("霾") -> 0xFF3A4555.toInt() to 0xFF202835.toInt()
            isNight -> 0xFF0F203F.toInt() to 0xFF060D1C.toInt()
            else -> {
                val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                if (h in 6..8 || h in 17..19) 0xFF2E4B7F.toInt() to 0xFFE8937A.toInt()
                else 0xFF2E63C4.toInt() to 0xFF6FA8E8.toInt()
            }
        }
    }

    private fun drawText(
        c: Canvas, text: String, x: Float, y: Float, size: Float,
        color: Int = Color.WHITE, bold: Boolean = false,
        alignCenter: Boolean = false, alignRight: Boolean = false
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        var tx = x
        if (alignRight) {
            p.textAlign = Paint.Align.RIGHT
        } else if (alignCenter) {
            p.textAlign = Paint.Align.CENTER
        }
        c.drawText(text, tx, y, p)
    }

    private fun drawDrawableCentered(
        context: Context, c: Canvas, res: Int, cx: Float, cy: Float, size: Float,
        tint: Boolean
    ) {
        val original: Drawable = ContextCompat.getDrawable(context, res) ?: return
        val dr: Drawable = if (tint) {
            DrawableCompat.wrap(original).also { DrawableCompat.setTint(it, Color.WHITE) }
        } else original
        val half = size / 2f
        dr.setBounds((cx - half).toInt(), (cy - half).toInt(),
            (cx + half).toInt(), (cy + half).toInt())
        dr.draw(c)
    }

    private fun Path.smooth(pts: List<Pair<Float, Float>>) {
        for (i in 0 until pts.lastIndex) {
            val p0 = pts[(i - 1).coerceAtLeast(0)]
            val p1 = pts[i]
            val p2 = pts[i + 1]
            val p3 = pts[(i + 2).coerceAtMost(pts.lastIndex)]
            cubicTo(
                p1.first + (p2.first - p0.first) / 6f,
                p1.second + (p2.second - p0.second) / 6f,
                p2.first - (p3.first - p1.first) / 6f,
                p2.second - (p3.second - p1.second) / 6f,
                p2.first, p2.second
            )
        }
    }
}
