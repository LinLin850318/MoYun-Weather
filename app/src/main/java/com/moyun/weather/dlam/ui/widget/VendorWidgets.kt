package com.moyun.weather.dlam.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.widget.RemoteViews
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import kotlin.math.min

/**
 * 新一代桌面小组件绘制：不沿用旧 RemoteViews 卡片结构，
 * 每个组件按实际尺寸合成一张整卡位图，背景只取随包的厂商天气底图。
 */
enum class VendorWidgetKind { TINY, SMALL, MEDIUM, LARGE, DAILY, SUNRISE, UV, ALERT, TYPHOON, COMPARE, CARD }

object VendorWidgets {
    private const val TAG = "VendorWidget"
    private lateinit var appContext: Context

    fun update(context: Context, manager: AppWidgetManager, ids: IntArray, kind: VendorWidgetKind) {
        val s = runCatching { WidgetData.snapshot(context) }.getOrElse { empty() }
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        for (id in ids) {
            runCatching {
                val opts = manager.getAppWidgetOptions(id)
                val wDp = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                    ?.takeIf { it > 0 }
                    ?: opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)?.takeIf { it > 0 }
                    ?: 160
                val hDp = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                    ?.takeIf { it > 0 }
                    ?: opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)?.takeIf { it > 0 }
                    ?: wDp.coerceAtLeast(160)
                val views = RemoteViews(context.packageName, R.layout.widget_vendor_frame)
                // RemoteViews 走 Binder 传位图，单次事务超过约 1MB 就会整块丢弃（桌面表现为纯黑卡）。
                // 先按目标比例渲染，再压到安全像素预算，避免 4x4 大卡直接黑掉。
                val card = shrinkForRemoteViews(render(context, kind, s, wDp, hDp))
                views.setImageViewBitmap(R.id.widget_vendor_image, card)
                views.setOnClickPendingIntent(R.id.widget_vendor_image, pi)
                manager.updateAppWidget(id, views)
            }.onFailure { android.util.Log.w(TAG, "update $kind failed", it) }
        }
    }

    private fun empty() = WidgetData.Snapshot(
        city = "我的位置", temp = "--", text = "晴", range = "",
        aqi = "", aqiCategory = "", hourly = emptyList(), daily = emptyList(),
        sunrise = "--", sunset = "--", uv = "", uvLevel = ""
    )

    /** RemoteViews 安全预算：ARGB_8888 约 0.9MB 上限，避免 Binder 事务超限导致整卡黑屏。 */
    private fun shrinkForRemoteViews(src: Bitmap): Bitmap {
        val maxSide = 640
        val maxPixels = 230_000
        val sideScale = minOf(1f, maxSide.toFloat() / maxOf(src.width, src.height).coerceAtLeast(1))
        val pxScale = minOf(1f, kotlin.math.sqrt(maxPixels.toFloat() /
            (src.width.toLong() * src.height).coerceAtLeast(1L)))
        val scale = minOf(sideScale, pxScale)
        if (scale >= 0.999f) return src
        val w = (src.width * scale).toInt().coerceAtLeast(1)
        val h = (src.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        if (scaled !== src) src.recycle()
        return scaled
    }

    fun render(context: Context, kind: VendorWidgetKind, s: WidgetData.Snapshot, wDp: Int, hDp: Int): Bitmap {
        appContext = context.applicationContext
        val density = context.resources.displayMetrics.density
        val w = (wDp * density).toInt().coerceIn(180, 1800)
        val h = (hDp * density).toInt().coerceIn(120, 1200)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val night = runCatching { isNightNow(s.sunrise, s.sunset) }.getOrDefault(false)
        val radius = min(w, h) * 0.075f
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, Path.Direction.CW) }
        c.clipPath(clip)
        val mode = runCatching { MoyunApp.prefs.widgetCardMode }
            .getOrDefault(com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_VENDOR)
        val style = runCatching { MoyunApp.prefs.dynamicBgStyle }.getOrDefault("coloros17")
        // 厂商整卡资源本身已经包含天气天空、光影与暗色托底；再叠天气粒子/压暗层会变成
        // “黑卡 + 重影”。只有自研动态天空才需要补特效层。
        val vendorCard = mode == com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_VENDOR ||
            ((style == "coloros17" || style == "oppo") &&
                mode != com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_SKY)
        drawBackground(context, c, w, h, s.text, night, wDp, hDp)
        if (!vendorCard) {
            drawWeatherFx(c, w, h, s.text, night)
            drawShade(c, w, h)
        }
        when (kind) {
            VendorWidgetKind.TINY -> drawTiny(c, w, h, s)
            VendorWidgetKind.SMALL -> drawSmall(c, w, h, s)
            VendorWidgetKind.MEDIUM -> drawMedium(c, w, h, s, false)
            VendorWidgetKind.LARGE -> drawLarge(c, w, h, s)
            // 通用 4x4 卡默认 4x3（ratio 1.39），但用户可拉到 2x4/1x4 竖卡。
            // 竖卡继续走 medium 会把逐时预报压到中间、下半张全空，改为按实际宽高比切到 large 布局。
            VendorWidgetKind.CARD ->
                if (h > w * 1.12f) drawLarge(c, w, h, s) else drawMedium(c, w, h, s, true)
            VendorWidgetKind.DAILY -> drawDaily(c, w, h, s)
            VendorWidgetKind.SUNRISE -> drawSunrise(c, w, h, s)
            VendorWidgetKind.UV -> drawUv(c, w, h, s)
            VendorWidgetKind.ALERT -> drawAlert(c, w, h)
            VendorWidgetKind.TYPHOON -> drawTyphoon(c, w, h)
            VendorWidgetKind.COMPARE -> drawCompare(c, w, h, s)
        }
        return bmp
    }

    private fun drawBackground(context: Context, c: Canvas, w: Int, h: Int, text: String, night: Boolean, wDp: Int, hDp: Int) {
        // 双主题：sky=历史动态天色（WidgetSceneEngine 逐层合成），vendor=随包系统整卡。
        val mode = runCatching { MoyunApp.prefs.widgetCardMode }
            .getOrDefault(com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_VENDOR)
        // ColorOS/OPPO 动态引擎主题：组件卡一律使用随包 OPPO 资源，
        // 不允许再走自研天色，否则桌面卡与主界面主题不是同一套资源。
        val style = runCatching { MoyunApp.prefs.dynamicBgStyle }.getOrDefault("coloros17")
        val forceVendor = (style == "coloros17" || style == "oppo") &&
            mode != com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_SKY
        if (mode == com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_SKY) {
            val sky = runCatching { WidgetBackground.compose(context, text, night, wDp, hDp) }.getOrNull()
            if (sky != null && !sky.isRecycled) {
                c.drawBitmap(sky, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), null)
                if (sky !== null) sky.recycle()
                return
            }
        }
        // ColorOS/OPPO 主题必须使用随包 OPPO 原始整卡背景（OppoCardBg），
        // 不能再落到 NewWidgets 的 dark_* 深色变体：后者会把晴天画成黑卡，
        // 与 OPPO 天气的云层整卡明显不一致，也会出现“晴却配深色底”的错配。
        if (forceVendor) {
            val oppo = runCatching { OppoCardBg.compose(context, text, night, wDp, hDp) }.getOrNull()
            if (oppo != null && !oppo.isRecycled) {
                c.drawBitmap(oppo, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), null)
                oppo.recycle()
                return
            }
        }
        val res = runCatching { cardBgResSized(text, night, wDp, hDp) }.getOrDefault(R.drawable.widget_bg_sunny)
        // 厂商底图大量是 layer-list 渐变而不是位图；BitmapFactory 解不出来会落成纯色渐变。
        // 先按 Drawable 直接铺满，保留真实的底色、圆角和暗色托底。
        val drawable = runCatching { context.getDrawable(res) }.getOrNull()
        if (drawable != null && drawable !is android.graphics.drawable.BitmapDrawable) {
            drawable.setBounds(0, 0, w, h)
            drawable.draw(c)
            return
        }
        val b = runCatching { BitmapFactory.decodeResource(context.resources, res) }.getOrNull()
        if (b == null) {
            val p = Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFF23405A.toInt(), 0xFF4E7690.toInt(), 0xFF94A9B8.toInt()),
                floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP) }
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            return
        }
        // 组件可任意拉伸。比例接近时 center-crop 保画质；比例差得远时直接铺满目标矩形，
        // 避免把 4x1 / 2x3 这类非标准比例裁掉主体云层。
        val srcRatio = b.width.toFloat() / b.height.toFloat()
        val dstRatio = w.toFloat() / h.toFloat()
        val filter = Paint(Paint.FILTER_BITMAP_FLAG).apply { isDither = true }
        if (kotlin.math.abs(srcRatio - dstRatio) > 0.35f) {
            c.drawBitmap(b, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), filter)
        } else {
            val scale = maxOf(w.toFloat() / b.width, h.toFloat() / b.height)
            val sw = (w / scale).toInt().coerceAtMost(b.width)
            val sh = (h / scale).toInt().coerceAtMost(b.height)
            val sx = (b.width - sw) / 2
            val sy = (b.height - sh) / 2
            c.drawBitmap(b, Rect(sx, sy, sx + sw, sy + sh), Rect(0, 0, w, h), filter)
        }
        b.recycle()
    }

    /**
     * 组件卡天气效果层：与资源包背景同一套天气族，按组件实际比例绘制。
     * 雾/霾只铺整屏连续径向柔光，禁止横向条带；雨/雪按宽高自适应数量。
     */
    private fun drawWeatherFx(c: Canvas, w: Int, h: Int, text: String, night: Boolean) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { isDither = true }
        when {
            text.contains("雾") || text.contains("霾") || text.contains("烟") -> {
                p.shader = android.graphics.RadialGradient(
                    w * 0.5f, h * 0.64f, maxOf(w, h) * 0.78f,
                    intArrayOf(0x33FFFFFF, 0x18FFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
                p.shader = null
            }
            text.contains("雨") || text.contains("雷") || text.contains("冰雹") -> {
                p.color = if (night) 0x33D8E6F5 else 0x40FFFFFF
                p.strokeWidth = maxOf(1f, w * 0.004f)
                val n = (w / 26).coerceIn(10, 48)
                val rnd = java.util.Random((w * 31 + h * 17).toLong())
                repeat(n) {
                    val x = rnd.nextFloat() * w
                    val y = rnd.nextFloat() * h
                    val len = h * (0.035f + rnd.nextFloat() * 0.055f)
                    c.drawLine(x, y, x - len * 0.28f, y + len, p)
                }
            }
            text.contains("雪") || text.contains("霜") -> {
                p.color = 0x66FFFFFF
                val n = (w / 34).coerceIn(8, 36)
                val rnd = java.util.Random((w * 13 + h * 7).toLong())
                repeat(n) {
                    c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h,
                        maxOf(1.2f, w * (0.003f + rnd.nextFloat() * 0.006f)), p)
                }
            }
            text.contains("晴") -> {
                p.shader = android.graphics.RadialGradient(
                    w * 0.78f, h * 0.08f, maxOf(w, h) * 0.55f,
                    intArrayOf(0x2EFFE7A8, 0x10FFE7A8, 0x00FFE7A8),
                    floatArrayOf(0f, 0.42f, 1f), Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
                p.shader = null
            }
        }
    }

    private fun drawShade(c: Canvas, w: Int, h: Int) {
        val p = Paint().apply { isDither = true }
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
            intArrayOf(0x14000000, 0x2E000000, 0x76000000),
            floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        p.color = 0x18FFFFFF
        c.drawRect(0f, 0f, w.toFloat(), h * .012f, p)
    }

    private fun textPaint(size: Float, bold: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
            setShadowLayer(size * .18f, 0f, size * .05f, 0x66000000)
        }

    private fun drawIcon(c: Canvas, context: Context, text: String, cx: Float, cy: Float, size: Float) {
        val res = weatherRes(text)
        val b = runCatching { BitmapFactory.decodeResource(context.resources, res) }.getOrNull() ?: return
        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 235; isDither = true }
        val half = size / 2f
        c.drawBitmap(b, null, RectF(cx - half, cy - half, cx + half, cy + half), p)
        b.recycle()
    }

    private fun drawTiny(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot) {
        val p = textPaint(w * .17f, true)
        c.drawText(s.temp + "°", w * .09f, h * .58f, p)
        val small = textPaint(w * .075f)
        c.drawText(ellipsize(s.city, small, w * .55f), w * .09f, h * .82f, small)
        drawIcon(c, appContext, s.text, w * .78f, h * .40f, w * .30f)
    }

    private fun drawSmall(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot) {
        val city = textPaint(w * .068f)
        c.drawText(ellipsize(s.city, city, w * .55f), w * .08f, h * .13f, city)
        drawIcon(c, appContext, s.text, w * .80f, h * .29f, w * .22f)
        val temp = textPaint(w * .20f, true)
        c.drawText(s.temp + "°", w * .08f, h * .58f, temp)
        val desc = textPaint(w * .072f)
        c.drawText("${s.text}  ${s.range}", w * .08f, h * .70f, desc)
        val aqi = if (s.aqi.isNotBlank()) "AQI ${s.aqi}  ${s.aqiCategory}" else "AQI --"
        c.drawText(aqi, w * .08f, h * .88f, textPaint(w * .060f))
    }

    private fun drawMedium(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot, wide: Boolean) {
        val city = textPaint(w * .060f)
        c.drawText(ellipsize(s.city, city, w * .55f), w * .07f, h * .13f, city)
        val tempSize = if (wide) w * .14f else w * .15f
        c.drawText(s.temp + "°", w * .07f, h * .42f, textPaint(tempSize, true))
        val desc = textPaint(w * .058f)
        c.drawText("${s.text}  ${s.range}", w * .07f, h * .52f, desc)
        drawIcon(c, appContext, s.text, w * .86f, h * .27f, w * .15f)
        val hours = s.hourly.ifEmpty { WidgetData.hourPlaceholders(5) }.take(5)
        val top = h * .62f
        val col = w / (hours.size.coerceAtLeast(1))
        hours.forEachIndexed { i, hour ->
            val cx = col * (i + .5f)
            c.drawText(if (i == 0) "现在" else WidgetData.widgetHourLabel(hour.time),
                cx, top, textPaint(w * .042f).apply { textAlign = Paint.Align.CENTER })
            drawIcon(c, appContext, hour.icon, cx, top + h * .16f, w * .075f)
            c.drawText(hour.temp + "°", cx, top + h * .36f,
                textPaint(w * .048f, true).apply { textAlign = Paint.Align.CENTER })
        }
    }

    private fun drawLarge(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot) {
        // 旧实现把 drawMedium 画进上方 62% 区域，再在全卡 66% 起画逐日行，
        // 逐时温度与逐日首行会在 62%–66% 之间叠在一起。这里重排为独立三块：
        // 头部（城市/温度/天气）——分隔线——逐日预报。
        val city = textPaint(w * .056f)
        c.drawText(ellipsize(s.city, city, w * .55f), w * .07f, h * .10f, city)
        c.drawText(s.temp + "°", w * .07f, h * .28f, textPaint(w * .15f, true))
        c.drawText("${s.text}  ${s.range}", w * .07f, h * .36f, textPaint(w * .052f))
        drawIcon(c, appContext, s.text, w * .84f, h * .22f, w * .14f)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF }
        c.drawRect(w * .07f, h * .41f, w * .93f, h * .414f, line)
        val days = s.daily.ifEmpty {
            listOf("今天", "明天", "后天").map { WidgetData.DayItem(it, "", "晴", "--/--") }
        }.take(3)
        val top = h * .44f
        val rowH = (h * .92f - top) / days.size.coerceAtLeast(1)
        days.forEachIndexed { i, d ->
            val y = top + rowH * (i + .58f)
            c.drawText(d.day.ifBlank { "今天" }, w * .07f, y, textPaint(w * .050f))
            c.drawText(d.date, w * .30f, y, textPaint(w * .040f))
            drawIcon(c, appContext, d.icon, w * .60f, y - rowH * .16f, w * .060f)
            c.drawText(d.range, w * .93f, y, textPaint(w * .048f).apply { textAlign = Paint.Align.RIGHT })
        }
    }

    private fun drawDaily(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot) {
        val city = textPaint(w * .060f)
        c.drawText(ellipsize(s.city, city, w * .55f), w * .07f, h * .10f, city)
        c.drawText(s.temp + "°  ${s.text}", w * .07f, h * .22f, textPaint(w * .085f, true))
        val days = s.daily.ifEmpty {
            listOf("今天", "明天", "后天", "周四", "周五").map { WidgetData.DayItem(it, "", "晴", "--/--") }
        }.take(5)
        val top = h * .30f
        val rowH = (h - top) / days.size.coerceAtLeast(1)
        days.forEachIndexed { i, d ->
            val y = top + rowH * (i + .55f)
            c.drawText(d.day.ifBlank { "今天" }, w * .07f, y, textPaint(w * .046f))
            c.drawText(d.date, w * .28f, y, textPaint(w * .038f))
            drawIcon(c, appContext, d.icon, w * .58f, y - rowH * .18f, w * .060f)
            c.drawText(d.range, w * .93f, y, textPaint(w * .044f).apply { textAlign = Paint.Align.RIGHT })
        }
    }

    private fun drawSunrise(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFD9A0 }
        c.drawCircle(w * .5f, h * .68f, w * .22f, p)
        p.color = 0xFFFFD9A0.toInt()
        c.drawCircle(w * .5f, h * .68f, w * .045f, p)
        p.color = 0x66FFFFFF; p.strokeWidth = w * .006f; p.style = Paint.Style.STROKE
        c.drawLine(w * .12f, h * .68f, w * .88f, h * .68f, p)
        c.drawText("日出 ${s.sunrise}", w * .08f, h * .24f, textPaint(w * .065f, true))
        c.drawText("日落 ${s.sunset}", w * .08f, h * .90f, textPaint(w * .055f))
    }

    private fun drawUv(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot) {
        c.drawText(s.uv.ifBlank { "--" }, w * .08f, h * .46f, textPaint(w * .24f, true))
        c.drawText("紫外线  ${s.uvLevel}", w * .08f, h * .58f, textPaint(w * .060f))
        val bar = RectF(w * .08f, h * .72f, w * .92f, h * .80f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
        c.drawRoundRect(bar, bar.height() / 2, bar.height() / 2, p)
        val value = s.uv.toIntOrNull() ?: 0
        val r = (value / 11f).coerceIn(0f, 1f)
        p.color = 0xFFFFC46B.toInt()
        c.drawRoundRect(RectF(bar.left, bar.top, bar.left + bar.width() * r, bar.bottom),
            bar.height() / 2, bar.height() / 2, p)
    }

    private fun drawAlert(c: Canvas, w: Int, h: Int) {
        val title = MoyunApp.prefs.widgetAlertTitle
        val content = MoyunApp.prefs.widgetAlertContent
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFC04D.toInt() }
        c.drawCircle(w * .12f, h * .22f, w * .060f, p)
        c.drawText("!", w * .105f, h * .255f, textPaint(w * .075f, true).apply { color = 0xFF3A2A00.toInt() })
        c.drawText(ellipsize(title.ifBlank { "天气预警" }, textPaint(w * .070f, true), w * .72f),
            w * .22f, h * .24f, textPaint(w * .070f, true))
        val body = textPaint(w * .046f)
        var y = h * .43f
        val lines = wrap(content.ifBlank { "当前无生效预警" }, body, w * .84f).take(4)
        lines.forEach { c.drawText(it, w * .08f, y, body); y += h * .105f }
    }

    private fun drawTyphoon(c: Canvas, w: Int, h: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99FFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = w * .012f }
        for (i in 0..2) {
            val r = w * (.08f + i * .035f)
            c.drawArc(RectF(w * .5f - r, h * .38f - r, w * .5f + r, h * .38f + r),
                i * 120f, 260f, false, p)
        }
        c.drawText("台风路径", w * .5f, h * .68f, textPaint(w * .075f, true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("暂无活跃台风", w * .5f, h * .80f, textPaint(w * .050f).apply { textAlign = Paint.Align.CENTER })
    }

    private fun drawCompare(c: Canvas, w: Int, h: Int, s: WidgetData.Snapshot) {
        c.drawText(s.city, w * .08f, h * .16f, textPaint(w * .060f, true))
        c.drawText(s.temp + "°", w * .08f, h * .42f, textPaint(w * .16f, true))
        c.drawText(s.text, w * .08f, h * .54f, textPaint(w * .052f))
        c.drawText("对比", w * .55f, h * .16f, textPaint(w * .060f, true))
        c.drawText(s.range, w * .55f, h * .34f, textPaint(w * .075f, true))
        c.drawText("AQI ${s.aqi.ifBlank { "--" }}", w * .55f, h * .48f, textPaint(w * .052f))
        val days = s.daily.take(3)
        days.forEachIndexed { i, d ->
            c.drawText("${d.day} ${d.range}", w * .55f, h * (.64f + i * .11f), textPaint(w * .044f))
        }
    }

    private fun weatherRes(text: String): Int = when {
        text.contains("冰雹") -> R.drawable.w_thunder
        text.contains("雷") -> R.drawable.w_thunder
        text.contains("雪") -> R.drawable.w_snow
        text.contains("雨") -> R.drawable.w_rain
        text.contains("雾") || text.contains("霾") -> R.drawable.w_fog
        text.contains("阴") -> R.drawable.w_overcast
        text.contains("多云") || text.contains("云") -> R.drawable.w_cloudy
        else -> R.drawable.w_clear
    }

    private fun ellipsize(text: String, paint: Paint, max: Float): String =
        TextUtils.ellipsize(text, TextPaint(paint), max, TextUtils.TruncateAt.END).toString()

    private fun wrap(text: String, paint: Paint, max: Float): List<String> {
        val out = mutableListOf<String>()
        var line = ""
        for (ch in text) {
            val next = line + ch
            if (paint.measureText(next) > max && line.isNotEmpty()) {
                out.add(line); line = ch.toString()
            } else line = next
        }
        if (line.isNotEmpty()) out.add(line)
        return out
    }
}

/** 新组件共用：把任意尺寸的组件直接交给整卡绘制。 */
private fun refreshVendor(context: Context, cls: Class<*>) {
    runCatching {
        val mgr = AppWidgetManager.getInstance(context)
        val cn = ComponentName(context, cls)
        val ids = mgr.getAppWidgetIds(cn)
        if (ids.isNotEmpty()) {
            context.sendBroadcast(Intent(context, cls).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
    }
}

class RealtimeTinyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.TINY)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.TINY)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, RealtimeTinyWidget::class.java) }
}

class RealtimeSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.SMALL)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.SMALL)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, RealtimeSmallWidget::class.java) }
}

class RealtimeMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.MEDIUM)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.MEDIUM)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, RealtimeMediumWidget::class.java) }
}

class RealtimeLargeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.LARGE)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.LARGE)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, RealtimeLargeWidget::class.java) }
}

class DailyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.DAILY)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.DAILY)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, DailyWidget::class.java) }
}

class SunriseMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.SUNRISE)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.SUNRISE)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, SunriseMediumWidget::class.java) }
}

class SunriseSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.SUNRISE)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.SUNRISE)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, SunriseSmallWidget::class.java) }
}

class UvWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.UV)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.UV)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, UvWidget::class.java) }
}

class AlertWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.ALERT)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.ALERT)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, AlertWidget::class.java) }
}

class TyphoonWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.TYPHOON)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.TYPHOON)
    }
    companion object { fun refreshAll(c: Context) = refreshVendor(c, TyphoonWidget::class.java) }
}
