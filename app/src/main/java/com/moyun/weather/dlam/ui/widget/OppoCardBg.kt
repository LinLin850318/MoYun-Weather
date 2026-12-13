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
 * OPPO 炫彩小组件背景真实渲染方案（v1.9.66 对齐 ColorOS16/17 OOS 路径）
 *
 * 依据 OPPO 天气 APK 反编译（com.oplus.weather.quickcard）：
 * - OOS（ColorOS16/17）小组件走 CardBackgroundRes.WeatherCardBg 的 OOS 子类：
 *   SunnyBackgroundResOOS / CloudyBackgroundResOOS / OvercastBackgroundResOOS /
 *   RainBackgroundResOOS / SnowBackgroundResOOS / ThunderBackgroundResOOS /
 *   FogBackgroundResOOS / HazeBackgroundResOOS / SandStormBackgroundResOOS /
 *   SleetBackgroundResOOS / WindBackgroundResOOS / StormsBackgroundResOOS /
 *   HailstoneBackgroundResOOS —— 各尺寸×天气×时段选择「云层整卡」：
 *   weather_quick_card_{type}[_dark]_{period}_{size}（period∈morning/evening/daytime，
 *   size∈2x2/2x4/4x4，夜间另用 _night_{size}）。
 * - OOS 子类仅 override getCardBg/getCardDarkBg/getCardNightBg/getWeatherType，
 *   继承 WeatherCardBg 默认（getCardBgNeedCover=false / StartEnd=-1 / DarkCover=-1），
 *   因此 ColorOS16/17 渲染 = 云层整卡直接使用（图内已含天空+云层+光影），无需再合成。
 * - 回退链：本实现仍保留 15UI 的 _bg 合成路径（半透明底图 + LinearGradient +
 *   darkCoverColor SRC_OVER 罩）作为兜底，保证资源缺失时绝不出纯色/透壁纸。
 */
object OppoCardBg {

    /** OPPO 各天气族的渐变罩色板（15UI 兜底路径用，值逐字提取自 CardBackgroundRes.java） */
    data class Palette(val start: Int, val end: Int, val darkCover: Int)

    val CLOUDY = Palette(Color.parseColor("#096ECC"), Color.parseColor("#62A2DB"), Color.parseColor("#990A314D"))
    val SUNNY = Palette(Color.parseColor("#295AD9"), Color.parseColor("#698CE7"), Color.parseColor("#990B1465"))
    val OVERCAST = Palette(Color.parseColor("#495262"), Color.parseColor("#6B7788"), Color.parseColor("#99222E3F"))
    val RAIN = Palette(Color.parseColor("#303A4D"), Color.parseColor("#6A7788"), Color.parseColor("#99222E3F"))

    /** 天气文本 → 15UI 色板 */
    fun paletteFor(text: String): Palette = when {
        text.contains("雷") -> RAIN
        text.contains("冰雹") -> RAIN
        text.contains("雨") || text.contains("毛毛雨") -> RAIN
        text.contains("雪") || text.contains("霜") || text.contains("雨夹雪") -> SUNNY
        text.contains("雾") -> OVERCAST
        text.contains("霾") || text.contains("烟") || text.contains("沙") -> OVERCAST
        text.contains("阴") -> OVERCAST
        text.contains("多云") || text.contains("云") -> CLOUDY
        else -> SUNNY
    }

    /** 墨云天气文本 → OPPO OOS 云层资源族名（对齐 OPPO OOS 子类实际映射：Rain 族=drizzle 等） */
    private fun oppoType(text: String): String = when {
        text.contains("雷") -> "thunder"
        text.contains("冰雹") -> "hailstone"
        text.contains("大雨") || text.contains("暴雨") || text.contains("风暴") || text.contains("狂风") -> "storms"
        text.contains("雨夹雪") || text.contains("冻雨") -> "sleet"
        text.contains("雪") || text.contains("霜") -> "snow"
        text.contains("雨") || text.contains("毛毛雨") -> "drizzle"
        text.contains("沙") || text.contains("尘") || text.contains("浮尘") || text.contains("扬沙") -> "sandstorm"
        text.contains("霾") || text.contains("烟") -> "haze"
        text.contains("雾") -> "fog"
        text.contains("风") -> "wind"
        text.contains("阴") -> "overcast"
        text.contains("多云") || text.contains("云") -> "cloudy"
        else -> "sunny"
    }

    /** 时段：OPPO period 0=morning(5-8) / 2=evening(17-19) / 其余 daytime */
    private fun periodNow(): String {
        val h = runCatching { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }.getOrDefault(12)
        return when {
            h in 5..8 -> "morning"
            h in 17..19 -> "evening"
            else -> "daytime"
        }
    }

    /** 是否系统深色模式（uiMode & 48 == 32），对应 OPPO getCardDarkBg 的 darkMode 参数 */
    private fun systemDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES

    /**
     * 按真实宽高比选 OPPO OOS 卡型，而不是只看 dp 阈值。
     * 桌面组件可任意拉伸：比例 1.4~2.6 用 2x4 横卡，接近方形用 2x2/4x4，
     * 极端扁长或竖长也选最接近的一档，再由绘制层按目标矩形拉伸铺满。
     */
    fun cardSize(minW: Int, minH: Int): String {
        if (minW <= 0 || minH <= 0) return "2x2"
        val ratio = minW.toFloat() / minH.toFloat()
        val big = minW >= 200 && minH >= 200
        return when {
            ratio >= 1.38f -> "2x4"
            ratio <= 0.78f -> "4x4"
            big -> "4x4"
            else -> "2x2"
        }
    }

    /** 反射取资源 id，命中返回 */
    private fun tryRes(name: String): Int? {
        val v = runCatching { R.drawable::class.java.getField(name).getInt(null) }.getOrNull()
        return if (v != null && v != 0) v else null
    }

    /**
     * OOS 云层整卡资源名。
     * night：{type}_night_{size}；dark：{type}_dark_{period}_{size}；普通：{type}_{period}_{size}。
     */
    private fun oosResName(type: String, period: String, dark: Boolean, night: Boolean, size: String): String? {
        if (night) return "weather_quick_card_${type}_night_${size}"
        if (dark) return "weather_quick_card_${type}_dark_${period}_${size}"
        return "weather_quick_card_${type}_${period}_${size}"
    }

    /**
     * OOS 优先选云层整卡（不同尺寸×天气×时段×深色自动切换 = OPPO「云层叠加动态调整」），
     * 含完整回退链：night→dark→daytime→尺寸降级→15UI _bg 合成。
     */
    fun oosBgRes(context: Context, text: String, isNight: Boolean, minW: Int, minH: Int): Int? {
        val type = oppoType(text)
        val size = cardSize(minW, minH)
        val period = periodNow()
        val dark = systemDark(context)
        val cand = mutableListOf<String>()
        val sizeChain = if (size == "4x4") listOf("4x4", "2x4", "2x2")
        else if (size == "2x4") listOf("2x4", "2x2", "4x4")
        else listOf("2x2", "2x4", "4x4")
        val periodChain = if (period == "morning") listOf("morning", "daytime", "evening")
        else if (period == "evening") listOf("evening", "daytime", "morning")
        else listOf("daytime", "morning", "evening")
        for (s in sizeChain) {
            for (p in periodChain) {
                cand.add("weather_quick_card_${type}_night_${s}")
                if (dark) cand.add("weather_quick_card_${type}_dark_${p}_${s}")
                cand.add("weather_quick_card_${type}_${p}_${s}")
            }
        }
        for (n in cand.distinct()) { tryRes(n)?.let { return it } }
        // 兜底：15UI _bg 合成路径
        return cardBgResSized(text, isNight, minW, minH)
    }

    /** OPPO 15UI 主题背景资源名（_bg 系列，含 dark/夜间回退链） */
    private fun resName(type: String, size: String, period: String, dark: Boolean, night: Boolean): String? {
        if (night) return "weather_quick_card_${type}_${size}_night_bg"
        if (dark) {
            return when (period) {
                "morning" -> "weather_quick_card_${type}_morning_${size}_dark_bg"
                "evening" -> "weather_quick_card_${type}_evening_${size}_dark_bg"
                else -> "weather_quick_card_${type}_${size}_bg"
            }
        }
        return when (period) {
            "morning" -> "weather_quick_card_${type}_morning_${size}_bg"
            "evening" -> "weather_quick_card_${type}_evening_${size}_bg"
            else -> "weather_quick_card_${type}_${size}_bg"
        }
    }

    /** 15UI 兜底：_bg 资源选择 */
    fun oppoBgRes(text: String, isNight: Boolean, minW: Int, minH: Int): Int? {
        val type = oppoType(text)
        val size = when (cardSize(minW, minH)) { "4x4" -> "big"; "2x4" -> "middle"; else -> "small" }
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
        return cardBgResSized(text, isNight, minW, minH)
    }

    /**
     * 合成入口：OOS 云层整卡为不透明 RGB 图，直接返回（无需合成）；
     * 仅当回退到 15UI _bg 半透明底图时才执行 handleBitmap 合成（渐变 DST_OVER + 夜间罩 SRC_OVER）。
     */
    fun compose(context: Context, text: String, isNight: Boolean, minW: Int, minH: Int): Bitmap? {
        val oos = oosBgRes(context, text, isNight, minW, minH) ?: return null
        val bmp = runCatching { android.graphics.BitmapFactory.decodeResource(context.resources, oos) }.getOrNull()
            ?: return null
        // OOS 云层整卡（资源名无 _bg 后缀）直接使用；只有 _bg 半透明底图才需要合成
        val entry = runCatching { context.resources.getResourceEntryName(oos) }.getOrNull() ?: ""
        val isOosCard = !entry.endsWith("_bg")
        if (isOosCard) return bmp
        // 15UI 合成：先铺不透明渐变兜底，再把 _bg 云层按 SRC_OVER 叠上去。
        // 旧实现用 DST_OVER 直接往透明画布上叠半透明底图，晴天云层透明处会留下
        // 透明像素，桌面便透出壁纸，同时又被夜间罩压成“黑卡”。这里保证底色始终
        // 不透明，只有云层自身参与透明混合。
        return runCatching {
            val palette = paletteFor(text)
            val w = bmp.width
            val h = bmp.height
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                isDither = true
            }
            // 1) 不透明天空渐变打底，任何情况下都不露壁纸
            paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                palette.start, palette.end, Shader.TileMode.CLAMP)
            canvas.drawRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
            paint.shader = null
            // 2) OPPO _bg 云层半透明叠层
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            canvas.drawBitmap(bmp, 0f, 0f, paint)
            // 3) 夜间罩；夜间专用底图本身已压暗，避免二次罩成死黑
            val nightEntry = runCatching { context.resources.getResourceEntryName(oos) }.getOrNull().orEmpty()
            if (isNight && !nightEntry.contains("night")) {
                paint.color = palette.darkCover
                paint.alpha = Color.alpha(palette.darkCover)
                canvas.drawRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
            }
            paint.xfermode = null
            out
        }.getOrNull() ?: bmp
    }

    /** 便捷：合成背景 → RemoteViews.setImageViewBitmap（失败回退资源） */
    fun composeInto(context: Context, views: android.widget.RemoteViews, viewId: Int, text: String, isNight: Boolean, minW: Int, minH: Int) {
        val bmp = compose(context, text, isNight, minW, minH)
        if (bmp != null) {
            runCatching { views.setImageViewBitmap(viewId, bmp) }
        } else {
            runCatching { views.setImageViewResource(viewId, cardBgResSized(text, isNight, minW, minH)) }
        }
    }

    /** 兜底：经典全彩不透明渐变（绝不透壁纸） */
    fun cardBgResSized(text: String, isNight: Boolean, minW: Int, minH: Int): Int {
        // _bg 系列命名用 big/middle/small
        val size = when (cardSize(minW, minH)) { "4x4" -> "big"; "2x4" -> "middle"; else -> "small" }
        val type = oppoType(text)
        val cand = mutableListOf<String>()
        // 夜间优先取真正的 night 底图；旧顺序先取日间 _bg，夜间只能靠深色罩硬压，
        // 既会发黑也会把云层细节全部盖死。
        if (isNight) {
            cand.add("weather_quick_card_${type}_${size}_night_bg")
            cand.add("weather_quick_card_${type}_${size}_dark_bg")
        }
        cand.add("weather_quick_card_${type}_${size}_bg")
        cand.add("weather_quick_card_${type}_night_${size}")
        cand.add("weather_quick_card_${type}_daytime_${size}")
        for (n in cand.distinct()) { tryRes(n)?.let { return it } }
        return R.drawable.weather_quick_card_cloudy_daytime_2x2
    }
}
