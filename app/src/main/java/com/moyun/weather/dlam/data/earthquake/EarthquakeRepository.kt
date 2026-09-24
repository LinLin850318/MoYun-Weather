package com.moyun.weather.dlam.data.earthquake

import android.util.Log
import com.moyun.weather.dlam.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 地震预警数据仓库（墨迹天气风格增强版）。
 *
 * 数据源：
 *  - 中国地震台网中心（CENC）正式目录：wolfx 公开镜像
 *  - 美国地质调查局（USGS）：全球地震数据（补充）
 *
 * 功能：
 *  - 最新地震速报
 *  - 历史地震查询（按时间范围）
 *  - 震中距/影响范围估算
 *  - 地震烈度估算
 *  - 避难指南
 */
object EarthquakeRepository {

    private const val TAG = "EarthquakeRepo"
    private const val CENC_URL = "https://api.wolfx.jp/cenc_eqlist.json"
    private const val USGS_URL = "https://earthquake.usgs.gov/fdsnws/event/1/query"

    data class Earthquake(
        val id: String,
        val title: String,
        val magnitude: Double,
        val place: String,
        val time: String,
        val depthKm: Double,
        val latitude: Double,
        val longitude: Double,
        val intensity: String = "",
        val source: String = "CENC"
    )

    /** 获取最新地震列表（默认20条） */
    suspend fun fetchLatest(limit: Int = 20): List<Earthquake> = withContext(Dispatchers.IO) {
        val out = mutableListOf<Earthquake>()
        // CENC 数据
        runCatching {
            val body = Http.get(CENC_URL)
            val obj = JSONObject(body)
            val keys = obj.keys().asSequence().filter { it.startsWith("No") }.toList()
            keys.take(limit).forEach { k ->
                val o = obj.optJSONObject(k) ?: return@forEach
                val loc = o.optString("location").ifBlank { o.optString("placeName") }
                val mag = o.optString("magnitude").toDoubleOrNull() ?: return@forEach
                val lat = o.optString("latitude").toDoubleOrNull() ?: 0.0
                val lng = o.optString("longitude").toDoubleOrNull() ?: 0.0
                val depth = o.optString("depth").toDoubleOrNull() ?: 0.0
                out.add(
                    Earthquake(
                        id = "cenc-${o.optString("EventID", k)}",
                        title = "%s 发生 M%s 地震".format(loc, o.optString("magnitude")),
                        magnitude = mag,
                        place = loc,
                        time = o.optString("time"),
                        depthKm = depth,
                        latitude = lat,
                        longitude = lng,
                        intensity = estimateIntensity(mag, depth),
                        source = "中国地震台网"
                    )
                )
            }
        }.onFailure { Log.w(TAG, "CENC 地震数据拉取失败: ${it.message}") }

        // 如果 CENC 数据不足，补充 USGS 全球数据
        if (out.size < 5) {
            runCatching {
                val url = "$USGS_URL?format=geojson&limit=${limit - out.size}&minmagnitude=4.0&orderby=time"
                val body = Http.get(url)
                val obj = JSONObject(body)
                val features = obj.optJSONArray("features")
                for (i in 0 until (features?.length() ?: 0)) {
                    val f = features?.optJSONObject(i) ?: continue
                    val props = f.optJSONObject("properties") ?: continue
                    val geom = f.optJSONObject("geometry") ?: continue
                    val coords = geom.optJSONArray("coordinates") ?: continue
                    val mag = props.optDouble("mag", 0.0)
                    if (mag < 4.0) continue
                    val timeMs = props.optLong("time", 0L)
                    val timeStr = if (timeMs > 0) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timeMs))
                    } else ""
                    out.add(
                        Earthquake(
                            id = "usgs-${f.optString("id")}",
                            title = props.optString("place", "未知地点"),
                            magnitude = mag,
                            place = props.optString("place", ""),
                            time = timeStr,
                            depthKm = coords.optDouble(2, 0.0),
                            latitude = coords.optDouble(1, 0.0),
                            longitude = coords.optDouble(0, 0.0),
                            intensity = estimateIntensity(mag, coords.optDouble(2, 0.0)),
                            source = "USGS"
                        )
                    )
                }
            }.onFailure { Log.w(TAG, "USGS 地震数据拉取失败: ${it.message}") }
        }

        out.sortedByDescending { it.time }.take(limit)
    }

    /**
     * 估算震中烈度（简化版，基于震级和震源深度）。
     * 实际烈度受地质构造、震源机制等影响，此处为估算值。
     */
    fun estimateIntensity(magnitude: Double, depthKm: Double): String {
        // 简化公式：烈度 ≈ 震级 - 0.8 * log10(深度/10) - 1.5
        val depthFactor = if (depthKm > 0) 0.8 * kotlin.math.log10(depthKm / 10.0) else 0.0
        val intensity = magnitude - depthFactor - 1.5
        return when {
            intensity >= 9.0 -> "IX度（惨烈）"
            intensity >= 8.0 -> "VIII度（毁坏）"
            intensity >= 7.0 -> "VII度（损坏）"
            intensity >= 6.0 -> "VI度（损坏）"
            intensity >= 5.0 -> "V度（中等）"
            intensity >= 4.0 -> "IV度（轻微）"
            intensity >= 3.0 -> "III度（轻微）"
            else -> "I-II度（微感）"
        }
    }

    /** 计算两点间距离（公里） */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = kotlin.math.sin(dLat / 2).pow(2) +
                kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
                kotlin.math.sin(dLng / 2).pow(2)
        val c = 2 * kotlin.math.atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * 估算地震对指定位置的影响烈度。
     * 基于震级、震源深度、震中距的简化估算。
     */
    fun estimateLocalIntensity(eq: Earthquake, userLat: Double, userLng: Double): String {
        val dist = distanceKm(eq.latitude, eq.longitude, userLat, userLng)
        // 简化公式：局部烈度 ≈ 震级 - 0.8*log10(深度/10) - 0.008*距离 - 1.5
        val depthFactor = if (eq.depthKm > 0) 0.8 * kotlin.math.log10(eq.depthKm / 10.0) else 0.0
        val distFactor = 0.008 * dist
        val intensity = eq.magnitude - depthFactor - distFactor - 1.5
        return when {
            intensity >= 9.0 -> "IX度（惨烈）"
            intensity >= 8.0 -> "VIII度（毁坏）"
            intensity >= 7.0 -> "VII度（损坏）"
            intensity >= 6.0 -> "VI度（损坏）"
            intensity >= 5.0 -> "V度（中等）"
            intensity >= 4.0 -> "IV度（轻微）"
            intensity >= 3.0 -> "III度（轻微）"
            intensity >= 2.0 -> "II度（微感）"
            else -> "I度（无感）"
        }
    }

    /** 地震等级描述 */
    fun magnitudeDesc(mag: Double): String = when {
        mag >= 8.0 -> "巨大地震"
        mag >= 7.0 -> "大地震"
        mag >= 6.0 -> "强震"
        mag >= 5.0 -> "中强震"
        mag >= 4.0 -> "有感地震"
        mag >= 3.0 -> "弱震"
        else -> "微震"
    }

    /** 地震避难指南 */
    val evacuationGuide = listOf(
        "室内避震" to "立即蹲下、掩护、抓牢。躲在坚固桌子下，远离窗户、镜子和外墙。用枕头或软垫保护头部。",
        "室外避震" to "远离建筑物、大树、电线杆和广告牌。到空旷地带蹲下，保护头部。",
        "公共场所" to "保持冷静，就地蹲下，用随身物品保护头部。不要乘坐电梯，不要拥挤出口。",
        "驾车时" to "立即减速靠边停车，打开双闪。不要停在桥下、隧道或电线杆旁。地震后谨慎驾驶，注意路面裂缝。",
        "震后行动" to "检查自身和家人伤情。关闭燃气、电源。余震时继续躲避。通过官方渠道获取信息，不信谣不传谣。",
        "应急物品" to "建议准备：水（每人每天3升）、食品（3天量）、手电筒、收音机、急救包、口哨、备用电池、重要证件复印件。"
    )

    /** 地震预警等级（用于推送通知） */
    fun warningLevel(mag: Double, distanceKm: Double): String = when {
        mag >= 7.0 && distanceKm < 200 -> "紧急"
        mag >= 6.0 && distanceKm < 100 -> "严重"
        mag >= 5.0 && distanceKm < 50 -> "注意"
        else -> "信息"
    }
}
