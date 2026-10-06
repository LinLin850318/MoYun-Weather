package com.moyun.weather.dlam.ui.widget

import android.content.Context
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.model.WeatherData

/** 小组件共享数据读取：主界面刷新后写入 PrefsManager 快照 */
object WidgetData {

    /**
     * 把一次 [WeatherData] 写入小组件快照 prefs。
     * 主界面（WeatherFragment.render）与后台「切换城市」刷新共用同一份映射，避免逻辑漂移。
     */
    fun writeSnapshot(context: Context, data: WeatherData) {
        val prefs = MoyunApp.prefs
        val n = data.now
        val d0 = data.daily.firstOrNull()
        prefs.widgetCity = data.city.ifBlank { "当前位置" }
        prefs.widgetTemp = n?.temp?.toString().orEmpty()
        prefs.widgetText = n?.text.orEmpty()
        prefs.widgetRange = if (d0 != null) "${d0.tempMin}° ~ ${d0.tempMax}°" else ""
        prefs.widgetAqi = data.air?.aqi?.toString().orEmpty()
        prefs.widgetAqiCategory = data.air?.category.orEmpty()
        prefs.widgetHourly = data.hourly.take(6).joinToString("|") { h ->
            "${h.time},${h.temp},${h.text}"
        }
        prefs.widgetDaily = data.daily.take(5).joinToString("|") { d ->
            "${d.date},${d.week},${d.dayText},${d.tempMin}°/${d.tempMax}°"
        }
        prefs.widgetSunrise = data.astronomy?.sunrise.orEmpty()
        prefs.widgetSunset = data.astronomy?.sunset.orEmpty()
        val uv = n?.uvIndex ?: d0?.uvIndex
        prefs.widgetUv = uv?.let { Math.round(it).toString() }.orEmpty()
        prefs.widgetUvLevel = when {
            (uv ?: 0.0) >= 11 -> "极强"
            (uv ?: 0.0) >= 8 -> "很强"
            (uv ?: 0.0) >= 6 -> "强"
            (uv ?: 0.0) >= 3 -> "中等"
            else -> "很弱"
        }
        val alert = data.alerts.firstOrNull()
        if (alert != null) {
            prefs.widgetAlertTitle = alert.title
            prefs.widgetAlertContent = alert.content
            prefs.widgetAlertLevel = alert.level
            prefs.widgetAlertTime = alert.time
            prefs.widgetAlertRegion = data.city
        } else {
            prefs.widgetAlertTitle = ""
        }
    }
    data class Snapshot(
        val city: String,
        val temp: String,
        val text: String,
        val range: String,
        val aqi: String,
        val aqiCategory: String,
        val hourly: List<HourItem>,
        val daily: List<DayItem>,
        val sunrise: String,
        val sunset: String,
        val uv: String,
        val uvLevel: String
    )
    data class HourItem(val time: String, val temp: String, val icon: String)
    data class DayItem(val date: String, val day: String, val icon: String, val range: String)

    /** 双城对比小组件：单侧快照 */
    data class CompareSide(val city: String, val temp: String, val text: String)

    /** 双城对比小组件：读缓存快照；未写过返回 null */
    fun compareSnapshot(context: Context): Pair<CompareSide, CompareSide>? {
        val km = compareKv(context) ?: return null
        val c1 = km.decodeString(KEY_CMP_CITY1, "").orEmpty()
        if (c1.isBlank()) return null
        val s1 = CompareSide(
            city = c1,
            temp = km.decodeString(KEY_CMP_TEMP1, "--").orEmpty().ifBlank { "--" },
            text = km.decodeString(KEY_CMP_TEXT1, "").orEmpty().ifBlank { "--" }
        )
        val s2 = CompareSide(
            city = km.decodeString(KEY_CMP_CITY2, "").orEmpty().ifBlank { "—" },
            temp = km.decodeString(KEY_CMP_TEMP2, "--").orEmpty().ifBlank { "--" },
            text = km.decodeString(KEY_CMP_TEXT2, "").orEmpty().ifBlank { "--" }
        )
        return s1 to s2
    }

    /** 双城对比小组件：写入缓存快照（跨进程共享，用 MMKV 单例保证多进程一致） */
    fun saveCompareSnapshot(
        context: Context,
        temp1: String, text1: String, city1: String,
        temp2: String, text2: String, city2: String
    ) {
        val km = compareKv(context) ?: return
        runCatching {
            km.encode(KEY_CMP_CITY1, city1)
            km.encode(KEY_CMP_TEMP1, temp1)
            km.encode(KEY_CMP_TEXT1, text1)
            km.encode(KEY_CMP_CITY2, city2)
            km.encode(KEY_CMP_TEMP2, temp2)
            km.encode(KEY_CMP_TEXT2, text2)
        }
    }

    /** 双城对比小组件动画：取两城文本里更显著的一个 */
    fun compareWeatherText(context: Context): String {
        val snap = compareSnapshot(context) ?: return "晴"
        val a = snap.first.text
        val b = snap.second.text
        fun score(t: String): Int = when {
            t.contains("雷") -> 9
            t.contains("雪") -> 8
            t.contains("雨") -> 7
            t.contains("雾") || t.contains("霾") -> 6
            t.contains("阴") -> 5
            t.contains("云") -> 4
            t.contains("晴") -> 3
            else -> 0
        }
        return if (score(a) >= score(b)) a else b
    }

    private fun compareKv(context: Context): com.tencent.mmkv.MMKV? = runCatching {
        com.tencent.mmkv.MMKV.mmkvWithID("moyun_widget_compare")
    }.getOrNull()

    private const val KEY_CMP_CITY1 = "cmp_city1"
    private const val KEY_CMP_TEMP1 = "cmp_temp1"
    private const val KEY_CMP_TEXT1 = "cmp_text1"
    private const val KEY_CMP_CITY2 = "cmp_city2"
    private const val KEY_CMP_TEMP2 = "cmp_temp2"
    private const val KEY_CMP_TEXT2 = "cmp_text2"

    fun snapshot(context: Context): Snapshot {
        val p = MoyunApp.prefs
        // 从 lastSummary 提取温度的多级正则（℃ / °C / ° / 首个数字）
        fun parseSummaryTemp(s: String): String {
            val patterns = listOf(
                """(-?\d{1,2})\s*℃""",
                """(-?\d{1,2})\s*°\s*C""",
                """(-?\d{1,2})\s*°"""
            )
            for (pat in patterns) {
                Regex(pat).find(s)?.groupValues?.get(1)?.let { return it }
            }
            // 兜底：城市名后的第一个数字
            Regex("""[\u4e00-\u9fa5A-Za-z]\s+(-?\d{1,2})""").find(s)
                ?.groupValues?.get(1)?.let { return it }
            return "--"
        }
        // 温度多级兜底：有效widgetTemp → 从lastSummary解析 → "--"
        val wt = p.widgetTemp.takeIf { it.isNotBlank() && it != "null" }
        val temp = when {
            wt != null -> wt
            p.lastSummary.isNotBlank() -> parseSummaryTemp(p.lastSummary)
            else -> "--"
        }
        // 城市兜底：widgetCity → lastSummary中的城市名 → "我的位置"
        val city = when {
            p.widgetCity.isNotBlank() -> p.widgetCity
            p.lastSummary.isNotBlank() -> p.lastSummary.substringBefore(" ").ifBlank { "我的位置" }
            else -> "我的位置"
        }
        // 天气文本兜底
        val text = when {
            p.widgetText.isNotBlank() -> p.widgetText
            p.lastSummary.isNotBlank() -> p.lastSummary.substringAfter("℃ ").ifBlank { "晴" }
            else -> "晴"
        }
        return Snapshot(
            city = city,
            temp = temp,
            text = text,
            range = p.widgetRange,
            aqi = p.widgetAqi,
            aqiCategory = p.widgetAqiCategory,
            hourly = parseHourly(p.widgetHourly),
            daily = parseDaily(p.widgetDaily),
            sunrise = p.widgetSunrise.ifBlank { "06:00" },
            sunset = p.widgetSunset.ifBlank { "18:00" },
            uv = p.widgetUv.ifBlank { "0" },
            uvLevel = p.widgetUvLevel.ifBlank { "很弱" }
        )
    }

    private fun parseHourly(raw: String): List<HourItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split("|").take(6).mapNotNull { seg ->
            val parts = seg.split(",")
            if (parts.size >= 3) HourItem(parts[0], parts[1], parts[2]) else null
        }
    }

    private fun parseDaily(raw: String): List<DayItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split("|").take(5).mapNotNull { seg ->
            val parts = seg.split(",")
            if (parts.size >= 4) DayItem(parts[0], parts[1], parts[2], parts[3]) else null
        }
    }

    /** 根据天气文本返回对应渐变背景色（上/下） */
    fun weatherGradient(text: String): Pair<Int, Int> = when {
        text.contains("雷") -> 0xFF1A237E.toInt() to 0xFF283593.toInt()
        text.contains("雪") -> 0xFFB3E5FC.toInt() to 0xFF81D4FA.toInt()
        text.contains("雨") -> 0xFF37474F.toInt() to 0xFF546E7A.toInt()
        text.contains("雾") || text.contains("霾") -> 0xFF78909C.toInt() to 0xFF90A4AE.toInt()
        text.contains("阴") -> 0xFF546E7A.toInt() to 0xFF78909C.toInt()
        text.contains("多云") || text.contains("云") -> 0xFF42A5F5.toInt() to 0xFF64B5F6.toInt()
        else -> 0xFF2196F3.toInt() to 0xFF42A5F5.toInt() // 晴
    }
}
