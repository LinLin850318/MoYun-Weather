package com.moyun.weather.dlam.ui.widget

import com.moyun.weather.dlam.R

/**
 * OPPO 1:1 卡片背景（card_* 整卡背景，随天气 + 昼夜切换）。
 * 完整复制自 OPPO 天气 APK 的 26 张背景；夜间优先使用 *_night 变体，缺省回退日间版。
 */
fun cardBgResSized(text: String, isNight: Boolean, minW: Int, minH: Int): Int {
    val k = keyForBg(text)
    // 按真实宽高比匹配 OPPO 原版背景，避免错用比例导致拉伸变形：
    //  4x4 大方卡(≈250x250, 比1.0)        -> 4x4(0.94)
    //  4x2 扁横条(≈250x110, 比2.3)        -> middle 专用(2.14)
    //  4x3 横卡  (≈250x180, 比1.39)       -> 标准 2x4(1.87)
    //  2x2 小方卡(≈110x110, 比1.0)        -> 2x2(0.94)
    val ratio = if (minW > 0 && minH > 0) minW.toFloat() / minH.toFloat() else 1f
    val isBig = ratio <= 0.82f || (minW >= 240 && minH >= 240 && ratio in 0.82f..1.28f)
    val isMiddle = ratio >= 1.90f                           // 很扁的横条，2x4/4x2
    val isWide = !isBig && !isMiddle && ratio >= 1.30f       // 普通横卡
    val size = when { isBig -> "4x4"; (isWide || isMiddle) -> "2x4"; else -> "2x2" }
    val period = if (isNight) "night" else periodOfDay()
    val dayFallbacks = when (period) {
        "morning" -> listOf("morning", "daytime")
        "evening" -> listOf("evening", "daytime")
        else -> listOf("daytime")
    }

    // 反射取资源，命中即返回
    fun tryRes(name: String): Int? {
        val v = runCatching { R.drawable::class.java.getField(name).getInt(null) }.getOrNull()
        return if (v != null && v != 0) v else null
    }

    // ① 宽卡（4x2 实况/小时卡）：优先 OPPO middle 专用完整背景（图1同款紫色天空，944x444，整卡深色不透壁纸）
    if (isMiddle) {
        // 仅很扁的 4x2 横条才用 OPPO middle 专用背景（比例 2.14）；
        // 4x3 横卡若误用会被纵向拉长，故只在此处走 middle
        middleDarkRes(k, period)?.let { n -> tryRes(n)?.let { return it } }
    }

    // ② 按尺寸 + dark（白天深色版，白字清晰）→ night 夜间普通版（本身深色）→ 普通版
    val cand = mutableListOf<String>()
    if (isNight) {
        cand.add("weather_quick_card_${k}_night_${size}")
        cand.add("weather_quick_card_${k}_dark_daytime_${size}")
    } else {
        for (tm in dayFallbacks) cand.add("weather_quick_card_${k}_dark_${tm}_${size}")
        for (tm in dayFallbacks) cand.add("weather_quick_card_${k}_${tm}_${size}")
        cand.add("weather_quick_card_${k}_night_${size}")
    }
    for (n in cand) { tryRes(n)?.let { return it } }

    // ③ 兜底：经典全彩不透明渐变（绝不透壁纸）
    return when (k) {
        "thunder", "storms", "hailstone" -> R.drawable.widget_bg_thunder
        "snow", "sleet" -> R.drawable.widget_bg_snow
        "drizzle" -> R.drawable.widget_bg_drizzle
        "fog" -> R.drawable.widget_bg_fog
        "haze" -> R.drawable.widget_bg_haze
        "sandstorm" -> R.drawable.widget_bg_sandstorm
        "wind" -> R.drawable.widget_bg_wind
        "overcast" -> R.drawable.widget_bg_overcast
        "cloudy" -> R.drawable.widget_bg_cloudy
        "night" -> R.drawable.widget_bg_night
        else -> R.drawable.widget_bg_sunny
    }
}

/** 宽卡 middle 专用完整背景（OPPO 4x2 小时/实况卡，特殊命名），无此资源返回 null */
private fun middleDarkRes(k: String, period: String): String? = when (k) {
    "sunny" -> if (period == "evening" || period == "morning")
        "weather_quick_card_sunning_evening_middle_dark_bg" else null
    "cloudy" -> when (period) {
        "evening" -> "weather_quick_card_cloudy_evening_middle_dark_bg"
        "morning" -> "weather_quick_card_cloudy_morning_middle_dark_bg"
        else -> "weather_quick_card_cloudy_evening_middle_dark_bg"
    }
    "fog" -> "weather_quick_card_fog_middle_dark_bg"
    "snow", "sleet" -> "weather_quick_card_snow_middle_dark_bg"
    "thunder", "storms", "hailstone" -> "weather_quick_card_thunder_middle_dark_bg"
    else -> null
}

fun cardBgRes(text: String, isNight: Boolean): Int {
    val night = if (isNight) "_night" else ""
    return when {
        text.contains("冰雹") -> if (isNight) R.drawable.card_hail else R.drawable.card_hail
        text.contains("雷") -> if (isNight) R.drawable.card_thunder_storm else R.drawable.card_thunder_shower
        text.contains("雪") -> when {
            text.contains("暴雪") -> R.drawable.card_heavy_snow
            text.contains("大雪") -> R.drawable.card_heavy_snow
            text.contains("中雪") -> R.drawable.card_middle_snow
            else -> if (isNight) R.drawable.card_light_snow else R.drawable.card_light_snow
        }
        text.contains("雨") -> when {
            text.contains("暴雨") || text.contains("大雨") -> R.drawable.card_heavy_rain
            text.contains("中雨") -> R.drawable.card_middle_rain
            text.contains("冻雨") -> R.drawable.card_freezing_rain
            text.contains("雨夹雪") -> R.drawable.card_sleet
            else -> if (isNight) R.drawable.card_light_rain else R.drawable.card_light_rain
        }
        text.contains("霾") -> R.drawable.card_smog
        text.contains("沙") || text.contains("尘") || text.contains("浮尘") -> R.drawable.card_sand_dust
        text.contains("雾") -> R.drawable.card_fog
        text.contains("阴") -> if (isNight) R.drawable.card_overcast else R.drawable.card_overcast
        text.contains("多云") -> if (isNight) R.drawable.card_cloudy_night else R.drawable.card_cloudy
        text.contains("风") -> R.drawable.card_wind
        text.contains("晴") || text.contains("云") -> if (isNight) R.drawable.card_sunny_night else R.drawable.card_sunny
        else -> if (isNight) R.drawable.card_sunny_night else R.drawable.card_sunny
    }
}

/** 由快照的 sunrise/sunset（HH:mm）判断当前是否为夜间；缺数据按日出6点/日落18点兜底。 */
fun isNightNow(sunrise: String, sunset: String): Boolean {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    fun parse(s: String, def: Int): Int = runCatching { s.split(":").first().toInt() }.getOrDefault(def)
    val sh = parse(sunrise, 6); val eh = parse(sunset, 18)
    return if (sh >= eh) hour >= sh || hour < eh else hour < sh || hour >= eh
}
private fun keyForBg(text: String): String = when {
    text.contains("雷") -> "thunder"
    text.contains("冰雹") -> "hailstone"
    text.contains("雨夹雪") || text.contains("冻雨") -> "sleet"
    text.contains("雪") || text.contains("霜") -> "snow"
    text.contains("暴雨") || text.contains("大雨") || text.contains("风暴") -> "storms"
    text.contains("雨") || text.contains("毛毛雨") -> "drizzle"
    text.contains("沙") || text.contains("尘") -> "sandstorm"
    text.contains("霾") || text.contains("烟") -> "haze"
    text.contains("雾") -> "fog"
    text.contains("风") -> "wind"
    text.contains("阴") -> "overcast"
    text.contains("多云") || text.contains("云") -> "cloudy"
    else -> "sunny"
}

/** 当前时段：morning/evening/daytime */
private fun periodOfDay(): String {
    val h = runCatching { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }.getOrDefault(12)
    return when {
        h in 5..8 -> "morning"
        h in 17..19 -> "evening"
        else -> "daytime"
    }
}