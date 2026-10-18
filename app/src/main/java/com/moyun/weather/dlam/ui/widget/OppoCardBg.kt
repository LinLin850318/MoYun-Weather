package com.moyun.weather.dlam.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import com.moyun.weather.dlam.R

/**
 * OPPO 炫彩小组件背景真实渲染方案（v1.9.65 逐字移植）
 *
 * 依据 OPPO 天气 APK 反编译：
 * - 资源：CardBackgroundRes.WeatherCardBg 各天气类的 getCardBg / getCardDarkBg / getCardNightBg
 *   —— 主题背景位图按「尺寸 small/middle/big + 时段 morning/evening + dark 深色版 + night 夜间版」命名。
 * - 渲染：CardBackgroundImageView.handleBitmap ——
 *   1) 主题背景位图（porterDuffDstOver 绘制）
 *   2) LinearGradient(StartColor→EndColor 垂直, CLAMP) 以 DST_OVER 补全透明区
 *   3) 夜间/dark 模式再以 SRC_OVER 盖 darkCoverColor（半透明深色，如 #990A314D）
 *   4) 右上角 30x30 LottieAnimationView 叠加天气动画（RemoteViews 无法播 Lottie，图标层保留静态）
 * 色值逐字提取自 CardBackgroundRes.java。
 */
object OppoCardBg {

    /** OPPO 各天气族的渐变罩色板（getCardBgStartColor/EndColor/darkCoverColor） */
    data class Palette(val start: Int, val end: Int, val darkCover: Int)

    val CLOUDY = Palette(Color.parseColor("#096ECC"), Color.parseColor("#62A2DB"), Color.parseColor("#990A314D"))
    val SUNNY = Palette(Color.parseColor("#295AD9"), Color.parseColor("#698CE7"), Color.parseColor("#990B1465"))
    val OVERCAST = Palette(Color.parseColor("#495262"), Color.parseColor("#6B7788"), Color.parseColor("#99222E3F"))
    val RAIN = Palette(Color.parseColor("#303A4D"), Color.parseColor("#6A7788"), Color.parseColor("#99222E3F"))
    // Snow/Thunder 的 Start/End 与 Sunny 同族（反编译确认），darkCover 与 Rain 同族

    /** 天气文本 → 色板（与 OPPO WeatherCardBg 类一一对应） */
    fun paletteFor(text: String): Palette = when {
        text.contains("雷") -> RAIN          // Thunder 未 override 色值 → 默认族
        text.contains("冰雹") -> RAIN
        text.contains("雨") || text.contains("毛毛雨") -> RAIN
        text.contains("雪") || text.contains("霜") || text.contains("雨夹雪") -> SUNNY // Snow 族
        text.contains("雾") -> OVERCAST      // Fog 族（与 Overcast 同色）
        text.contains("霾") || text.contains("烟") || text.contains("沙") -> OVERCAST
        text.contains("阴") -> OVERCAST
        text.contains("多云") || text.contains("云") -> CLOUDY
        else -> SUNNY                        // Sunny 族
    }

    /** OPPO 原版主题背景资源名前缀（keyForBg → OPPO 资源 type 名） */
    private fun oppoType(text: String): String = when {
        text.contains("雷") -> "thunder"
        text.contains("冰雹") -> "thunder"
        text.contains("雨夹雪") || text.contains("冻雨") -> "sleeting"
        text.contains("雪") || text.contains("霜") -> "snow"
        text.contains("暴雨") || text.contains("大雨") || text.contains("风暴") -> "storm"
        text.contains("雨") || text.contains("毛毛雨") -> "rain"
        text.contains("沙") || text.contains("尘") -> "sand_dust"
        text.contains("霾") || text.contains("烟") -> "smog"
        text.contains("雾") -> "fog"
        text.contains("风") -> "wind"
        text.contains("阴") -> "overcast"
        text.contains("多云") || text.contains("云") -> "cloudy"
        else -> "sunny"
    }

    private fun resName(type: String, size: String, period: String, dark: Boolean, night: Boolean): String? {
        // OPPO getCardNightBg：{type}_{size}_night_bg
        if (night) return "weather_quick_card_${type}_${size}_night_bg"
        // OPPO getCardDarkBg：morning/evening 用 _dark 变体，普通时段回退普通版
        if (dark) {
            return when (period) {
                "morning" -> "weather_quick_card_${type}_morning_${size}_dark_bg"
                "evening" -> "weather_quick_card_${type}_evening_${size}_dark_bg"
                else -> "weather_quick_card_${type}_${size}_bg"
            }
        }
        // OPPO getCardBg：period 0=morning / 2=evening 专用变体，其余普通版
        return when (period) {
            "morning" -> "weather_quick_card_${type}_morning_${size}_bg"
            "evening" -> "weather_quick_card_${type}_evening_${size}_bg"
            else -> "weather_quick_card_${type}_${size}_bg"
        }
    }

    /** 反射取资源 id，命中返回 */
    private fun tryRes(name: String): Int? {
        val v = runCatching { R.drawable::class.java.getField(name).getInt(null) }.getOrNull()
        return if (v != null && v != 0) v else null
    }

    /** 时段：morning 5-8 / evening 17-19 / 其余普通 */
    private fun periodNow(): String {
        val h = runCatching { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }.getOrDefault(12)
        return when {
            h in 5..8 -> "morning"
            h in 17..19 -> "evening"
            else -> "daytime"
        }
    }

    /** 按真实宽高选 OPPO 卡型（2x2→small / 横卡→middle / 4x4→big） */
    fun cardSize(minW: Int, minH: Int): String {
        val isBig = minW >= 240 && minH >= 240
        val isMiddle = !isBig && minW >= 240
        return when { isBig -> "big"; isMiddle -> "middle"; else -> "small" }
    }

    /**
     * 选 OPPO 原版主题背景（含 dark/夜间回退链）。
     * 夜间优先 _night_bg，无则 _dark_bg 兜底；白天 dark 优先 _dark_bg，无则普通版。
     */
    fun oppoBgRes(text: String, isNight: Boolean, minW: Int, minH: Int): Int? {
        val type = oppoType(text)
        val size = cardSize(minW, minH)
        val period = periodNow()
        val cand = mutableListOf<String>()
        if (isNight) {
            cand.add("weather_quick_card_${type}_${size}_night_bg")
            cand.add("weather_quick_card_${type}_${size}_dark_bg")
            cand.add("weather_quick_card_${type}_${size}_bg")
        } else {
            for (dark in listOf(true, false)) {
                resName(type, size, period, dark, false)?.let { cand.add(it) }
            }
        }
        for (n in cand.distinct()) { tryRes(n)?.let { return it } }
        // 最后兜底：经典全彩不透明渐变（绝不透壁纸）
        return cardBgResSized(text, isNight, minW, minH)
    }

    /**
     * 忠实移植 OPPO handleBitmap：主题背景位图 + LinearGradient(DST_OVER 补透明区)
     * + 夜间 darkCoverColor(SRC_OVER 半透明深色罩)。返回合成位图（RemoteViews.setImageViewBitmap 使用）。
     */
    fun compose(context: Context, text: String, isNight: Boolean, minW: Int, minH: Int): Bitmap? {
        val resId = oppoBgRes(text, isNight, minW, minH) ?: return null
        return runCatching {
            val source = android.graphics.BitmapFactory.decodeResource(context.resources, resId) ?: return null
            val palette = paletteFor(text)
            val w = source.width
            val h = source.height
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint().apply { isAntiAlias = true }
            val porter = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            val saved = canvas.saveLayer(null, null)
            paint.xfermode = porter
            canvas.drawBitmap(source, 0f, 0f, paint)
            // LinearGradient 补透明区（与 OPPO 一致：DST_OVER）
            paint.alpha = 255
            paint.isFilterBitmap = true
            paint.isDither = true
            paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), palette.start, palette.end, Shader.TileMode.CLAMP)
            canvas.drawRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
            // 夜间 darkCoverColor（SRC_OVER 半透明深色罩，白字清晰）
            if (isNight) {
                paint.shader = null
                paint.style = Paint.Style.FILL_AND_STROKE
                paint.color = palette.darkCover
                paint.alpha = Color.alpha(palette.darkCover)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                canvas.drawRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
            }
            paint.xfermode = null
            canvas.restoreToCount(saved)
            out
        }.getOrNull()
    }

    /** 便捷：OPPO 合成背景 → RemoteViews.setImageViewBitmap */
    fun composeInto(context: Context, views: android.widget.RemoteViews, viewId: Int, text: String, isNight: Boolean, minW: Int, minH: Int) {
        val bmp = compose(context, text, isNight, minW, minH)
        if (bmp != null) {
            runCatching { views.setImageViewBitmap(viewId, bmp) }
        } else {
            runCatching { views.setImageViewResource(viewId, cardBgResSized(text, isNight, minW, minH)) }
        }
    }
}
