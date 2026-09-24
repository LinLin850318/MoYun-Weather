package com.moyun.weather.dlam.data.alert

import android.util.Log
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.model.WeatherAlert
import com.moyun.weather.dlam.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 紧急预警聚合仓库。
 *
 * 已真实接入（联网拉取，失败安全降级，绝不伪造）：
 *  - 中央气象台 / 国家预警（www.nmc.cn 官方 findAlarm）：
 *      气象预警信号 + 省级地质灾害、山洪灾害等联合预警。
 *  - 中国地震台网中心正式目录（经 wolfx 公开镜像 cenc_eqlist，字段源自 CENC）。
 *  - 各天气 provider 解析出的城市级气象预警 WeatherAlert。
 *
 * 未接入（无公开免鉴权结构化接口）：
 *  - 四川高新减灾研究所 ICL 实时地震预警（商用 SDK / 私有推送），仅保留模型与展示位。
 *  - 应急管理部 / 自然资源部 / 水利部 / 海洋预报台：无统一公开 JSON，相关地质/山洪预警
 *    已由中央气象台省级联合预警覆盖；海洋/海事预报暂无公开瓦片或 JSON，未接入。
 */
object AlertRepository {

    private const val TAG = "AlertRepository"
    private const val NMC_BASE = "https://www.nmc.cn"
    private const val NMC_URL =
        NMC_BASE + "/rest/findAlarm?pageNo=1&pageSize=40&signaltype=&signallevel=&departmentid="
    private const val CENC_URL = "https://api.wolfx.jp/cenc_eqlist.json"

    private val LEVELS = listOf("蓝色", "黄色", "橙色", "红色", "白色")

    /** 把天气 provider 解析出的气象预警信号转成统一模型 */
    fun fromWeatherAlerts(raw: List<WeatherAlert>): List<EmergencyAlert> =
        raw.mapIndexed { i, a ->
            EmergencyAlert(
                id = "wx-$i-${a.title.hashCode()}",
                source = EmergencyAlert.Source.CMA_CITY,
                title = a.title.ifBlank { "气象预警" },
                level = a.level.ifBlank { "蓝色" },
                type = a.type.ifBlank { a.title.take(2) },
                content = a.content.ifBlank { a.level },
                region = a.sender.ifBlank { "当地气象台" },
                publishTime = a.time.ifBlank { now() },
                expireTime = "以官方解除为准"
            )
        }

    /**
     * 中央气象台官方预警：聚合 中央 / 省 / 市 / 县(区) 四级气象台发布的预警信号，
     * 另含省级地质灾害、山洪灾害等联合发布产品。翻多页拉取以扩大市/县覆盖。
     */
    suspend fun fetchNmc(): List<EmergencyAlert> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, EmergencyAlert>()
        try {
            // 1~3 页全国最新预警（每页 50 条），含大量市 / 县(区)台站
            for (pg in 1..3) {
                val url = NMC_BASE +
                    "/rest/findAlarm?pageNo=$pg&pageSize=50&signaltype=&signallevel=&departmentid="
                val body = runCatching { Http.get(url) }.getOrNull() ?: continue
                val root = runCatching { JSONObject(body) }.getOrNull() ?: continue
                if (root.optInt("code", -1) != 0) continue
                val data = root.optJSONObject("data") ?: continue
                data.optJSONObject("page")?.optJSONArray("list")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { o ->
                            out[o.optString("alertid")] = nmcItem(o)
                        }
                    }
                }
                // 省级预警含地质灾害、山洪灾害等联合发布产品
                data.optJSONArray("provinceAlarms")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { o ->
                            out[o.optString("alertid")] = nmcItem(o, forcedLevel = "省级")
                        }
                    }
                }
            }
            // 排序：中央 > 省 > 市 > 县(区)，同级按发布时间倒序（接口本身近似时间倒序）
            out.values.sortedWith(
                compareByDescending<EmergencyAlert> { levelRank(it.stationLevel) }
                    .thenByDescending { it.publishTime }
            ).take(150)
        } catch (e: Exception) {
            Log.w(TAG, "NMC 预警拉取失败: ${e.message}")
            out.values.toList()
        }
    }

    /** 依据标题发布单位判定台站级别：中央 / 省级 / 市级 / 县(区)级 */
    fun stationLevelOf(title: String): String {
        val issuer = title.substringBefore("发布", title)
        return when {
            issuer.startsWith("中央气象台") || issuer.contains("中央气象台") -> "中央"
            issuer.contains("自治州") || issuer.contains("地区") || issuer.contains("盟") -> "市级"
            issuer.contains("县") || issuer.contains("区") -> "县(区)级"
            issuer.contains("市") -> "市级"
            issuer.contains("省") || issuer.contains("自治区") -> "省级"
            else -> "其他"
        }
    }

    private fun levelRank(l: String): Int = when (l) {
        "中央" -> 4; "省级" -> 3; "市级" -> 2; "县(区)级" -> 1; else -> 0
    }

    private fun nmcItem(o: JSONObject, forcedLevel: String? = null): EmergencyAlert {
        val title = o.optString("title")
        val level = LEVELS.firstOrNull { title.contains(it) } ?: "预警"
        val region = title.substringBefore("发布", title).ifBlank { "当地气象台" }
        val stationLevel = forcedLevel ?: stationLevelOf(title)
        val type = Regex("发布(.+?)[蓝黄橙红白]色预警").find(title)?.groupValues?.get(1)
            ?: "气象预警"
        val time = o.optString("issuetime").replace("/", "-")
        val rel = o.optString("url")
        return EmergencyAlert(
            id = "nmc-${o.optString("alertid")}",
            source = EmergencyAlert.Source.NMC,
            title = title,
            level = level,
            type = type,
            content = title,
            region = region,
            publishTime = time,
            expireTime = "以官方解除为准",
            detailUrl = if (rel.isNotBlank()) NMC_BASE + rel else null,
            iconUrl = o.optString("pic").ifBlank { null },
            stationLevel = stationLevel
        )
    }

    /** 地震速报：CENC 正式目录（wolfx 公开镜像） */
    suspend fun fetchEarthquake(): List<EmergencyAlert> = withContext(Dispatchers.IO) {
        try {
            val body = Http.get(CENC_URL)
            val obj = JSONObject(body)
            val keys = obj.keys().asSequence().filter { it.startsWith("No") }.toList()
            keys.mapNotNull { k ->
                val o = obj.optJSONObject(k) ?: return@mapNotNull null
                val loc = o.optString("location").ifBlank { o.optString("placeName") }
                val mag = o.optString("magnitude").toDoubleOrNull() ?: return@mapNotNull null
                EmergencyAlert(
                    id = "cenc-${o.optString("EventID", k)}",
                    source = EmergencyAlert.Source.CEA,
                    title = "%s 发生 M%s 地震".format(loc, o.optString("magnitude")),
                    level = "M" + o.optString("magnitude"),
                    type = "地震速报",
                    content = "据中国地震台网正式目录：%s，%s（%.2f, %.2f）发生 %s 级地震，"
                        .format(o.optString("time"), loc,
                            o.optString("latitude").toDoubleOrNull() ?: 0.0,
                            o.optString("longitude").toDoubleOrNull() ?: 0.0,
                            o.optString("magnitude")) +
                        "震源深度 %s 千米，最大烈度 %s 度。".format(
                            o.optString("depth"), o.optString("intensity")),
                    region = loc,
                    publishTime = o.optString("time"),
                    expireTime = "—",
                    latitude = o.optString("latitude").toDoubleOrNull(),
                    longitude = o.optString("longitude").toDoubleOrNull(),
                    magnitude = mag,
                    depthKm = o.optString("depth").toDoubleOrNull(),
                    detailUrl = "https://www.ceic.ac.cn/"
                )
            }.take(20)
        } catch (e: Exception) {
            Log.w(TAG, "CENC 地震目录拉取失败: ${e.message}")
            emptyList()
        }
    }


    // ---- 分类 / 区域 / 12 小时过期 ----

    const val CAT_ALL = "all"; const val CAT_METEO = "meteo"; const val CAT_GEO = "geo"
    const val CAT_OCEAN = "ocean"; const val CAT_EQ = "eq"
    private const val MAX_AGE_MS = 12L * 60 * 60 * 1000

    fun categoryOf(a: EmergencyAlert): String = when (a.source) {
        EmergencyAlert.Source.CEA, EmergencyAlert.Source.ICL -> CAT_EQ
        else -> {
            val t = a.title
            when {
                listOf("海区","海域","海上","近海","渔场","风暴潮","海浪","海雾").any { t.contains(it) } -> CAT_OCEAN
                listOf("地质","山洪","滑坡","泥石流","森林火险","城市内涝","洪水","渍涝","中小河流","渍水","内涝").any { t.contains(it) } -> CAT_GEO
                else -> CAT_METEO
            }
        }
    }

    private fun parseTime(text: String): Long {
        val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm")
        for (pat in patterns) {
            try {
                val sdf = SimpleDateFormat(pat, Locale.getDefault())
                sdf.isLenient = false
                return sdf.parse(text.trim())?.time ?: continue
            } catch (_: Exception) { }
        }
        return 0L
    }

    fun isExpired(a: EmergencyAlert, nowMs: Long = System.currentTimeMillis()): Boolean {
        val t = parseTime(a.publishTime)
        return t > 0 && nowMs - t > MAX_AGE_MS
    }

    /** 当前定位城市 + 多城关注城市的匹配关键字 */
    fun regionKeywords(): List<String> {
        val out = LinkedHashSet<String>()
        val prefs = MoyunApp.prefs
        prefs.manualCity.takeIf { it.isNotBlank() }?.let { out += it }
        prefs.lastCity.takeIf { it.isNotBlank() }?.let { out += it }
        CityManager.selected()?.name?.let { out += it }
        CityManager.cities().forEach { out += it.name }
        // 去掉行政后缀，补 2 字短名，提升命中率
        val short = out.map { it.replace(Regex("(省|市|县|区|自治州|自治区|地区|盟)$"), "") }
            .filter { it.length >= 2 }
        out.addAll(short)
        return out.toList()
    }

    fun matchesRegion(a: EmergencyAlert, kws: List<String>): Boolean {
        if (kws.isEmpty()) return true
        val hay = a.title + " " + a.region + " " + (a.detailUrl ?: "")
        return kws.any { kw -> hay.contains(kw) || (kw.length >= 3 && hay.contains(kw.take(2))) }
    }

    /** 统一过滤：分类 + 区域 + 12 小时自动失效 */
    fun applyFilter(
        list: List<EmergencyAlert>,
        category: String,
        regionOnly: Boolean,
        kws: List<String> = regionKeywords()
    ): List<EmergencyAlert> {
        val now = System.currentTimeMillis()
        return list.filter { !isExpired(it, now) }
            .filter { category == CAT_ALL || categoryOf(it) == category }
            .filter { !regionOnly || it.source == EmergencyAlert.Source.ICL || matchesRegion(it, kws) }
    }

    /** 暂未接入数据源的说明（明确标注，非真实数据） */
    fun reservedPlaceholders(): List<EmergencyAlert> = listOf(
        EmergencyAlert(
            id = "res-icl",
            source = EmergencyAlert.Source.ICL,
            title = "四川高新减灾所 · 实时地震预警（暂未接入）",
            level = "预留",
            type = "地震预警",
            content = "秒级实时地震预警需商用 SDK / 私有推送通道，墨云已完成数据模型与上岛展示 UI，" +
                "待取得授权后自动启用。当前地震信息来自中国地震台网正式目录（数分钟级）。",
            region = "全国 / 四川为主",
            publishTime = "—",
            expireTime = "—"
        )
    )

    private fun now(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
}
