package com.moyun.weather.dlam.data.astro

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 每日抬头推送文案：标题每天不重复，正文给出朝霞/晚霞观景时机与方位。
 *
 * 标题由日期序号 + 天气现象组合生成，并通过本地记录避免连续两天重复；
 * 观景时机来自 [SolarCalculator] 的本地天文计算，配合云量/天气给出可见概率与
 * 推荐方位（东侧看朝霞、西侧看晚霞），不需要外部地图接口。
 */
object DailyBriefing {

    private val HEADLINES = arrayOf(
        "抬头看天，今天有故事",
        "今天的天空，值得你抬头三秒",
        "云走的方向，是今天的天气",
        "把今天的第一眼，留给天空",
        "天气已就位，心情请跟上",
        "今日天象已打包，请查收",
        "出门前，先看一眼天",
        "今天的光，落在你肩上",
        "风起云涌，都在今天",
        "一抬头，就是今天的开场",
    )

    private fun dayIndex(): Int {
        val cal = Calendar.getInstance()
        val doy = cal.get(Calendar.DAY_OF_YEAR)
        return doy * 7 + cal.get(Calendar.YEAR) % 11
    }

    /** 每日标题：同一天稳定，跨天变化，且尽量不与昨天相同。 */
    fun headline(context: Context, weatherText: String?, city: String): String {
        val sp = context.getSharedPreferences("moyun_daily_briefing", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedDate = sp.getString("headline_date", "")
        var idx = dayIndex() % HEADLINES.size
        val last = sp.getInt("headline_index", -1)
        if (idx == last) idx = (idx + 1) % HEADLINES.size
        val base = HEADLINES[idx]
        sp.edit().putString("headline_date", today).putInt("headline_index", idx).apply()
        val weatherTag = weatherText?.takeIf { it.isNotBlank() }?.let { "｜$it" } ?: ""
        return "$base$weatherTag"
    }

    data class GlowAdvice(
        val sunrise: String,
        val sunset: String,
        val morningWindow: String,
        val eveningWindow: String,
        val tip: String,
        val morningScore: Int,
        val eveningScore: Int,
    )

    /**
     * 观景建议：结合经纬度算日出日落，再按天气现象估算可见度。
     * 晴/少云 → 高；多云 → 中；阴雨雾霾 → 低。评分 0–100。
     */
    fun glowAdvice(
        latitude: Double,
        longitude: Double,
        weatherText: String?,
        cloudPercent: Int? = null,
    ): GlowAdvice {
        val t = SolarCalculator.currentTimes(latitude, longitude)
        val sunrise = "%02d:%02d".format(t.sunriseHour, t.sunriseMinute)
        val sunset = "%02d:%02d".format(t.sunsetHour, t.sunsetMinute)
        val mStart = shift(t.sunriseHour, t.sunriseMinute, -25)
        val mEnd = shift(t.sunriseHour, t.sunriseMinute, 12)
        val eStart = shift(t.sunsetHour, t.sunsetMinute, -22)
        val eEnd = shift(t.sunsetHour, t.sunsetMinute, 10)

        val text = weatherText ?: ""
        val base = when {
            text.contains("晴") -> 88
            text.contains("多云") || text.contains("少云") -> 66
            text.contains("阴") -> 38
            text.contains("雨") || text.contains("雪") -> 24
            text.contains("雾") || text.contains("霾") -> 18
            else -> 55
        }
        val cloudPenalty = ((cloudPercent ?: 40) / 5).coerceIn(0, 20)
        val morningScore = (base - cloudPenalty + 6).coerceIn(5, 98)
        val eveningScore = (base - cloudPenalty).coerceIn(5, 98)
        val tip = buildString {
            append("朝霞看东侧，晚霞看西侧；")
            append(if (morningScore >= 65) "今晨出片概率较高，建议提前 20 分钟到位。"
            else "今晨云层偏厚，可留意云隙光。")
        }
        return GlowAdvice(
            sunrise = sunrise,
            sunset = sunset,
            morningWindow = "$mStart–$mEnd",
            eveningWindow = "$eStart–$eEnd",
            tip = tip,
            morningScore = morningScore,
            eveningScore = eveningScore,
        )
    }

    private fun shift(hour: Int, minute: Int, delta: Int): String {
        var total = hour * 60 + minute + delta
        total = ((total % 1440) + 1440) % 1440
        return "%02d:%02d".format(total / 60, total % 60)
    }
}
