package com.moyun.weather.dlam.util

import androidx.annotation.ColorInt
import com.moyun.weather.dlam.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object WeatherUtils {

    /** 根据天气描述文字与昼夜返回矢量图标（OPPO天气风格） */
    fun iconFor(text: String?, isDay: Boolean = true): Int {
        val t = text.orEmpty()
        return when {
            t.contains("雷暴") || t.contains("雷阵雨") -> if (t.contains("冰雹")) R.drawable.oppo_ic_hour_thundershowers_with_hail else R.drawable.oppo_ic_hour_thunderstorm
            t.contains("雷") -> R.drawable.oppo_ic_hour_thundershower
            t.contains("暴雪") -> R.drawable.oppo_ic_hour_snow_storm
            t.contains("大雪") -> R.drawable.oppo_ic_hour_snow_heavy
            t.contains("小雪") || t.contains("阵雪") -> R.drawable.oppo_ic_hour_snow_light
            t.contains("雪") || t.contains("冰粒") -> R.drawable.oppo_ic_hour_snow_light
            t.contains("冻雨") -> R.drawable.oppo_ic_hour_freez_rain
            t.contains("雨夹雪") -> R.drawable.oppo_ic_hour_sleet
            t.contains("冰雹") -> R.drawable.oppo_ic_hour_hail
            t.contains("雾") -> R.drawable.oppo_ic_hour_fog
            t.contains("霾") -> R.drawable.oppo_ic_hour_haze
            t.contains("浮尘") -> R.drawable.oppo_ic_hour_floating_dust
            t.contains("扬沙") -> R.drawable.oppo_ic_hour_sand_dust
            t.contains("沙尘暴") -> R.drawable.oppo_ic_hour_sand_storm
            t.contains("龙卷风") -> R.drawable.oppo_ic_hour_tornado
            t.contains("台风") || t.contains("飓风") -> R.drawable.oppo_ic_hour_typhoon
            t.contains("大风") || t.contains("风") -> R.drawable.oppo_ic_hour_wind
            t.contains("暴雨") || t.contains("特大暴雨") -> R.drawable.oppo_ic_hour_rain_storm
            t.contains("大雨") -> R.drawable.oppo_ic_hour_rain_heavy
            t.contains("中雨") -> R.drawable.oppo_ic_hour_rain_moderate
            t.contains("小雨") || t.contains("阵雨") || t.contains("毛毛雨") || t.contains("降水") -> R.drawable.oppo_ic_hour_rain_showers
            t.contains("雨") -> R.drawable.oppo_ic_hour_rain_showers
            t.contains("多云") -> if (isDay) R.drawable.oppo_ic_hour_cloudy_day else R.drawable.oppo_ic_hour_cloudy_night
            t.contains("阴") -> R.drawable.oppo_ic_hour_overcast
            t.contains("晴") -> if (isDay) R.drawable.oppo_ic_hour_sunny_day else R.drawable.oppo_ic_hour_sunny_night
            t.contains("少云") -> if (isDay) R.drawable.oppo_ic_hour_cloudy_day else R.drawable.oppo_ic_hour_cloudy_night
            else -> if (isDay) R.drawable.oppo_ic_hour_sunny_day else R.drawable.oppo_ic_hour_sunny_night
        }
    }

    fun aqiInfo(aqi: Int?): Pair<String, Int> {
        if (aqi == null) return "—" to 0xFF9BA0A8.toInt()
        return when {
            aqi <= 50 -> "优" to 0xFF00E400.toInt()
            aqi <= 100 -> "良" to 0xFFFFD400.toInt()
            aqi <= 150 -> "轻度污染" to 0xFFFF7E00.toInt()
            aqi <= 200 -> "中度污染" to 0xFFFF3B30.toInt()
            aqi <= 300 -> "重度污染" to 0xFFAF52DE.toInt()
            else -> "严重污染" to 0xFF7A1FA2.toInt()
        }
    }

    fun windScale(speedKmh: Double?): String {
        if (speedKmh == null) return ""
        return when {
            speedKmh < 1 -> "0级"
            speedKmh < 6 -> "1级"
            speedKmh < 12 -> "2级"
            speedKmh < 20 -> "3级"
            speedKmh < 29 -> "4级"
            speedKmh < 39 -> "5级"
            speedKmh < 50 -> "6级"
            speedKmh < 62 -> "7级"
            speedKmh < 75 -> "8级"
            speedKmh < 89 -> "9级"
            speedKmh < 103 -> "10级"
            speedKmh < 117 -> "11级"
            else -> "12级"
        }
    }

    fun hourLabel(isoOrHH: String): String {
        // 支持 "2026-09-18T14:00+08:00" / "14:00"
        return if (isoOrHH.contains("T")) {
            isoOrHH.substringAfter("T").take(2) + "时"
        } else if (isoOrHH.contains(":")) {
            isoOrHH.take(2) + "时"
        } else isoOrHH
    }

    fun dateLabel(date: String): Pair<String, String> {
        // 输入 yyyy-MM-dd，返回 (MM/dd, 周x)
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
            val d = sdf.parse(date) ?: return date to ""
            val out = SimpleDateFormat("MM/dd", Locale.CHINA).format(d)
            val cal = Calendar.getInstance().apply { time = d }
            val week = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "周一"
                Calendar.TUESDAY -> "周二"
                Calendar.WEDNESDAY -> "周三"
                Calendar.THURSDAY -> "周四"
                Calendar.FRIDAY -> "周五"
                Calendar.SATURDAY -> "周六"
                else -> "周日"
            }
            out to week
        } catch (e: Exception) {
            date to ""
        }
    }

    /**
     * 归一化星期标签：
     *  - "星期一"~"星期日/星期天" → "周一"~"周日"；
     *  - CMA 等源可能只回 "星期" 或异常残串 → 返回空串，交由调用方按日期兜底；
     *  - 已经是 "周X" 形式原样返回；其它无法识别的内容一律按空处理，避免直接画出乱码。
     */
    fun normalizeWeek(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return ""
        if (t.startsWith("星期")) {
            val ch = t.removePrefix("星期").trim()
            return when (ch) {
                "一" -> "周一"; "二" -> "周二"; "三" -> "周三"; "四" -> "周四"
                "五" -> "周五"; "六" -> "周六"; "天", "日" -> "周日"
                else -> ""
            }
        }
        // 已是规范的 周X
        if (t.length >= 2 && t[0] == '周') return t
        return ""
    }

    /**
     * 多日预报列统一日期标签：
     *  idx=0 → 今天；idx=1 → 明天；其余 → 归一化后的周X，
     *  归一化失败时按日期推导周X，再兜底 MM/dd。
     *  全 App（折线卡 / 列表卡 / 分享卡）共用，杜绝各源 week 字段不一致导致的错乱。
     */
    fun dayColumnLabel(idx: Int, date: String, rawWeek: String): String {
        if (idx == 0) return "今天"
        if (idx == 1) return "明天"
        normalizeWeek(rawWeek).let { if (it.isNotBlank()) return it }
        val derived = dateLabel(date).second
        if (derived.isNotBlank()) return derived
        // 最后兜底：MM/dd
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
            val d = sdf.parse(date)
            SimpleDateFormat("MM/dd", Locale.CHINA).format(d ?: return date.takeLast(2))
        } catch (e: Exception) {
            date.takeLast(2)
        }
    }

    fun nowTime(): String =
        SimpleDateFormat("HH:mm", Locale.CHINA).format(Date())

    fun isoToHHmm(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return try {
            val clean = iso.replace("[^0-9:+T -]".toRegex(), "")
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mmXXX", Locale.CHINA)
            val d = sdf.parse(clean) ?: return iso.takeLast(5)
            SimpleDateFormat("HH:mm", Locale.CHINA).format(d)
        } catch (e: Exception) {
            iso.takeLast(5)
        }
    }

    fun moonPhaseFromValue(v: Double?): String {
        if (v == null) return ""
        return when {
            v < 0.06 || v >= 0.94 -> "新月"
            v < 0.20 -> "蛾眉月"
            v < 0.30 -> "上弦月"
            v < 0.44 -> "盈凸月"
            v < 0.56 -> "满月"
            v < 0.70 -> "亏凸月"
            v < 0.80 -> "下弦月"
            else -> "残月"
        }
    }

    fun withAlpha(@ColorInt color: Int, alpha01: Float): Int {
        val a = (alpha01.coerceIn(0f, 1f) * 255).toInt()
        return (a shl 24) or (color and 0x00FFFFFF)
    }
}
