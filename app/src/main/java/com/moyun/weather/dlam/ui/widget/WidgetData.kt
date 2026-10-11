package com.moyun.weather.dlam.ui.widget

import android.content.Context
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.WeatherRepository
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 小组件共享数据读取：主界面刷新后写入 PrefsManager 快照。
 *
 * ## 唯一写入口（重要）
 * 历史上本文件与 `WeatherFragment.render()` 各自维护了一份**字段几乎相同但会漂移**的
 * 写入逻辑：主界面那份负责常规刷新，本文件那份只在「小组件切换城市」时触发。
 * 两份逻辑对 `alert`（预警）、`range`（温度区间）等字段的处理并不一致，
 * 于是组件之间会同时出现"新温度 + 旧 AQI""新城市名 + 旧天气"等半新半旧状态。
 *
 * 现在**所有写入都必须经过 [writeSnapshot]**，保证：
 * 1. 字段语义唯一（温度恒为 `now.temp`，AQI 恒为 `air.aqi`，缺数据写空串而不是 0）；
 * 2. 每次写入同步刷新 [PrefsManager.widgetSnapshotAt]，读方据此判断新鲜度；
 * 3. 写入成功后清空「待切换城市」标记，保证城市名与数据同源同刻。
 */
object WidgetData {

    /** 快照有效期：超过 [PrefsManager.widgetSnapshotAt] 的年龄即视为陈旧，需重新取数。 */
    const val SNAPSHOT_TTL_MS = 30 * 60 * 1000L

    /**
     * 把一次 [WeatherData] 写入小组件快照 prefs。
     * 主界面（WeatherFragment.render）、后台「切换城市」、兜底闹钟三条路径共用这一份映射，避免逻辑漂移。
     */
    fun writeSnapshot(context: Context, data: WeatherData) {
        val prefs = MoyunApp.prefs
        val n = data.now
        val d0 = data.daily.firstOrNull()
        prefs.widgetCity = data.city.ifBlank { "当前位置" }
        // 温度：恒取实况 now.temp。缺数据写空串（读方会显示 "--"），
        // 绝不能写 0 或沿用上一次的值，否则组件会显示一个"看似合理的假温度"。
        prefs.widgetTemp = n?.temp?.toString()?.takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        prefs.widgetText = n?.text.orEmpty()
        // 区间：min在前 max在后，与 App 内展示顺序一致；缺 daily 时写空串
        prefs.widgetRange = if (d0 != null) "${d0.tempMin}° ~ ${d0.tempMax}°" else ""
        // AQI：null 一律写空串（读方显示 "--"），不写 0，避免"0 表示无污染"的误读
        prefs.widgetAqi = data.air?.aqi?.takeIf { it > 0 }?.toString().orEmpty()
        prefs.widgetAqiCategory = if (prefs.widgetAqi.isBlank()) "" else data.air?.category.orEmpty()
        // 逐时：从「当前小时」起取未来 6 项，不能直接 take(6)
        // （OpenMeteo 等逐时数组从当天 00:00 开始，take(6) 会取成凌晨时段）
        val curHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        fun hourOf(t: String): Int? =
            Regex("\\d{1,2}").find(t)?.value?.toIntOrNull()?.takeIf { it in 0..23 }
        val startIdx = data.hourly.indexOfFirst { hourOf(it.time) == curHour }.let { exact ->
            if (exact >= 0) exact
            else data.hourly.indexOfFirst { (hourOf(it.time) ?: -1) >= curHour }
                    .takeIf { it >= 0 } ?: 0
        }
        val hourly6 = if (data.hourly.isEmpty()) emptyList()
            else data.hourly.drop(startIdx).take(6)
        prefs.widgetHourly = hourly6.joinToString("|") { h ->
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
            // 必须整体清空：只清 title 会让 AlertWidget 在有title 时仍读到上一次的
            // content/level/time/region，形成"新标题 + 旧正文"的错配。
            prefs.widgetAlertTitle = ""
            prefs.widgetAlertContent = ""
            prefs.widgetAlertLevel = ""
            prefs.widgetAlertTime = ""
            prefs.widgetAlertRegion = ""
        }
        // 标记新鲜度 + 城市名与数据同源（清掉待切换标记）
        prefs.widgetSnapshotAt = System.currentTimeMillis()
        prefs.widgetPendingCity = ""
    }

    /** 快照年龄（毫秒）；从未写入时返回 [Long.MAX_VALUE]，即"永远视为陈旧"。 */
    fun snapshotAgeMs(): Long {
        val at = MoyunApp.prefs.widgetSnapshotAt
        return if (at <= 0L) Long.MAX_VALUE else System.currentTimeMillis() - at
    }

    /** 快照是否已过期（需要重新取数）。 */
    fun isSnapshotStale(): Boolean = snapshotAgeMs() > SNAPSHOT_TTL_MS

    /**
     * 统一取数入口：过期（或 [force]）时重新向 [WeatherRepository] 取数并写入快照。
     *
     * 由兜底闹钟 / 组件「刷新」按钮 / 「切换城市」共用，确保**任何一次组件刷新都先落快照再重绘**，
     * 杜绝"重绘了但数据还是旧的"以及"只重绘不取数"两种不一致。
     *
     * @return 是否真的重新取数并写入（false = 快照仍新鲜，或取数失败已保留旧快照）
     */
    suspend fun ensureFreshSnapshot(context: Context, force: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            if (!force && !isSnapshotStale()) return@withContext false
            val appCtx = context.applicationContext
            try {
                val data = WeatherRepository.load(appCtx)
                writeSnapshot(appCtx, data)
                AppLogger.info("WidgetData", "小组件快照已刷新：${data.city} ${data.now?.temp ?: "--"}℃")
                true
            } catch (e: Exception) {
                // 取数失败：保留旧快照（宁可显示稍旧但自洽的数据，也不显示半新半旧）
                AppLogger.logErrorWithStack("WidgetData", "小组件快照刷新失败，沿用旧快照", e)
                false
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

    /**
     * OPPO 组件卡逐时时间格式：第一列"现在"，其余转为绝对时间 "HH:00"
     * （"14时"→"14:00"、"14:00"→"14:00"、已是"现在"→"现在"、其余原样）。
     */
    fun widgetHourLabel(time: String): String = when {
        time.isBlank() -> "--"
        time == "现在" -> "现在"
        time.contains("时") -> time.substringBefore("时").let { if (it.length == 1) "0$it" else it } + ":00"
        time.contains(":") -> time.take(5)
        time.length == 2 && time.all { it.isDigit() } -> time + ":00"
        else -> time
    }

    /** 当前小时 "HH:00"（用于无逐时数据时的真实时间占位） */
    fun currentHourLabel(): String {
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return (if (h < 10) "0$h" else "$h") + ":00"
    }

    /** 无逐时数据时的占位：第一列"现在"，其后为当前小时起的真实时刻 HH:00 */
    fun hourPlaceholders(count: Int): List<HourItem> {
        val base = currentHourLabel().substringBefore(":").toInt()
        return List(count) { i ->
            if (i == 0) HourItem("现在", "--", "晴")
            else {
                val h = (base + i) % 24
                HourItem((if (h < 10) "0$h" else "$h") + ":00", "--", "晴")
            }
        }
    }
    data class DayItem(val date: String, val day: String, val icon: String, val range: String)

    /**
     * 统一把逐时数据补齐/截断到 [count] 列。
     *
     * 早期兜底只在快照 hourly「完全为空」时才补 6 项；当快照里只有 1 项（如仅"现在"）时，
     * 横向容器里只剩一个 weight=1 的条目占满整行并居中，表现为"逐时只显示中间一列"。
     * 这里无论已有几项都补齐：已有条目原样保留，不足部分用主温度 + 当日高低温插值补全，
     * 保证桌面组件逐时行永远是完整的 count 列。
     */
    fun ensureHours(s: Snapshot, count: Int): List<HourItem> {
        val out = ArrayList<HourItem>()
        for (i in 0 until count) {
            if (i < s.hourly.size) out.add(s.hourly[i]) else break
        }
        if (out.size >= count) return out
        val mainTemp = s.temp.toIntOrNull()
        val rangeNums = Regex("-?\\d+").findAll(s.range)
            .map { it.value.toIntOrNull() }.filterNotNull().toList()
        val rLow = rangeNums.getOrNull(0)
        val rHigh = rangeNums.getOrNull(1)
        val hourNow = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        for (idx in out.size until count) {
            val hh = (hourNow + idx) % 24
            val timeLabel = (if (hh < 10) "0$hh" else "$hh") + ":00"
            val fallbackTemp = when {
                mainTemp != null && rLow != null && rHigh != null -> {
                    val ratio = idx.toDouble() / (count - 1).coerceAtLeast(1)
                    // 下午/傍晚向当日低温收敛，上午向当日高温收敛
                    val target = if (hourNow >= 15) rLow else rHigh
                    Math.round(mainTemp + (target - mainTemp) * ratio).toString()
                }
                mainTemp != null -> (mainTemp - idx).toString()
                else -> "--"
            }
            out.add(HourItem(timeLabel, fallbackTemp, s.text))
        }
        return out
    }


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

    /**
     * 读取小组件快照。
     *
     * ## 为什么必须"整份同源"
     * 旧实现对 city / temp / text **逐字段独立兜底**：温度缺失时从 `lastSummary` 解析、
     * 城市缺失时也从 `lastSummary` 取。于是当 `lastSummary`（某次 load 的产物）与
     * `widget*` 快照（另一次 load 的产物）时刻不同时，组件会拼出
     * 「新城市名 + 旧温度 + 旧天气」这种现实中不存在的组合——
     * 这正是用户看到「同一地点两个组件温度/天气/AQI 各不相同」的直接原因。
     *
     * 现在改为**整份同源**：`widget*` 快照三字段齐全才用主源，否则整体回退到
     * `lastSummary` 解析出的完整三元组，绝不跨源拼装单个字段。
     */
    fun snapshot(context: Context): Snapshot {
        val pref = MoyunApp.prefs

        /** 把 "城市 温度℃ 天气" 形式的 lastSummary 解析为一个自洽的三元组 */
        fun parseSummary(s: String): Triple<String, String, String>? {
            if (s.isBlank()) return null
            val m = Regex("""(-?\d{1,2})\s*℃""").find(s) ?: return null
            val t = m.groupValues[1]
            val c = s.substring(0, m.range.first).trim()
            val w = s.substring(m.range.last + 1).trim().ifBlank { "晴" }
            if (c.isBlank()) return null
            return Triple(c, t, w)
        }

        // ---- 主源：widget* 快照（city/temp/text 三字段齐全才可用，保证自洽）----
        val snapTemp = pref.widgetTemp.trim().takeIf { it.isNotEmpty() && it != "null" }
        val snapCity = pref.widgetCity.trim()
        val snapText = pref.widgetText.trim()
        val usePrimary = snapTemp != null && snapCity.isNotEmpty() && snapText.isNotEmpty()

        val city: String
        val temp: String
        val text: String
        if (usePrimary) {
            city = snapCity
            temp = snapTemp!!
            text = snapText
        } else {
            // ---- 兜底源：lastSummary 整体解析（三字段同源，缺一不取）----
            val fb = parseSummary(pref.lastSummary)
            city = fb?.first ?: snapCity.ifBlank { "我的位置" }
            temp = fb?.second ?: "--"
            text = fb?.third ?: "晴"
            AppLogger.info(
                "WidgetData",
                "小组件快照字段缺失（temp=$snapTemp city=$snapCity text=$snapText），回退 lastSummary"
            )
        }

        return Snapshot(
            city = city,
            temp = temp,
            text = text,
            // 以下字段不做跨源兜底：宁可留空让组件显示 "--"，也不拼接别处的旧值
            range = pref.widgetRange,
            aqi = pref.widgetAqi,
            aqiCategory = pref.widgetAqiCategory,
            hourly = parseHourly(pref.widgetHourly),
            daily = parseDaily(pref.widgetDaily),
            // 日出日落无权威兜底源（旧实现硬编码 06:00/18:00 属于伪造数据），缺数据就显示 "--"
            sunrise = pref.widgetSunrise.ifBlank { "--" },
            sunset = pref.widgetSunset.ifBlank { "--" },
            uv = pref.widgetUv,
            uvLevel = pref.widgetUvLevel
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
