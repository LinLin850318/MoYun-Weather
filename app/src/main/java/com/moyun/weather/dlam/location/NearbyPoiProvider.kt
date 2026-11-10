package com.moyun.weather.dlam.location

import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** 附近地标点 */
data class NearbyItem(
    val name: String,
    val kindLabel: String,   // 分类中文名
    val distanceMeters: Int
)

/**
 * 附近地标 / 道路解析：
 *  - 道路：Nominatim reverse 取最近道路，按 ref（G/S/X/Y）判定国道/省道/县道/乡道；
 *  - POI：Overpass (OSM) 查询半径内的学校/医院/公安/消防/政府/水库/小区等，按距离排序。
 *
 * 全部为免费源、失败静默（返回已取得部分），不阻塞天气主流程。
 */
object NearbyPoiProvider {

    private const val NOMINATIM = "https://nominatim.openstreetmap.org/reverse"
    private const val OVERPASS = "https://overpass-api.de/api/interpreter"
    private const val RADIUS = 1300

    /** 同一坐标 30 分钟内复用结果：页面每次重绘都会请求，不缓存会反复打 OSM 造成超时与日志噪音。 */
    private data class CacheEntry(val at: Long, val lat: Double, val lng: Double, val items: List<NearbyItem>)
    @Volatile private var cache: CacheEntry? = null
    private const val CACHE_TTL_MS = 30 * 60 * 1000L

    /**
     * 周边检索全部走 IO：OSM 的两个接口都是同步阻塞调用，
     * 之前直接在 lifecycleScope(Main) 里执行会抛 NetworkOnMainThreadException。
     */
    suspend fun fetch(lat: Double, lng: Double): List<NearbyItem> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cache?.let {
            if (now - it.at < CACHE_TTL_MS &&
                kotlin.math.abs(it.lat - lat) < 0.01 && kotlin.math.abs(it.lng - lng) < 0.01
            ) return@withContext it.items
        }
        val items = ArrayList<NearbyItem>()
        // 1. 最近道路
        try {
            val url = "$NOMINATIM?format=jsonv2&zoom=18&accept-language=zh-CN" +
                "&lat=$lat&lon=$lng"
            val body = Http.get(url, headers = mapOf("User-Agent" to "MoYunWeather/1.0"))
            val obj = org.json.JSONObject(body)
            val addr = obj.optJSONObject("address")
            val road = addr?.optString("road").orEmpty().ifBlank {
                addr?.optString("neighbourhood").orEmpty()
            }
            if (road.isNotBlank()) {
                val ref = addr?.optString("ref").orEmpty()
                items.add(NearbyItem(road, roadGrade(ref), 0))
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("Nearby", "道路解析失败", e)
        }
        // 2. 附近 POI（Overpass）
        try {
            val ql = "[out:json][timeout:14];(" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=school];" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=college];" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=university];" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=hospital];" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=clinic];" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=police];" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=fire_station];" +
                "nwr(around:$RADIUS,$lat,$lng)[amenity=townhall];" +
                "nwr(around:$RADIUS,$lat,$lng)[natural=water][water=reservoir];" +
                "nwr(around:$RADIUS,$lat,$lng)[leisure=residential];" +
                "nwr(around:$RADIUS,$lat,$lng)[landuse=residential][name];" +
                ");out%20center%2040;"
            val body = Http.get(
                "$OVERPASS?data=${URLEncoder.encode(ql, "UTF-8")}",
                headers = mapOf("User-Agent" to "MoYunWeather/1.0")
            )
            val arr = org.json.JSONObject(body).optJSONArray("elements")
            if (arr != null) for (i in 0 until arr.length()) {
                val el = arr.optJSONObject(i) ?: continue
                val tags = el.optJSONObject("tags") ?: continue
                val name = tags.optString("name").ifBlank { continue }
                val (plat, plng) = elementCoord(el)
                val dist = haversine(lat, lng, plat, plng)
                val kind = poiKind(tags)
                items.add(NearbyItem(name, kind, dist))
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("Nearby", "POI解析失败", e)
        }
        // 道路置顶，其余按距离；同名去重
        val result = items
            .distinctBy { it.name }
            .sortedWith(compareBy({ if (it.distanceMeters == 0) 0 else 1 }, { it.distanceMeters }))
            .take(9)
        cache = CacheEntry(now, lat, lng, result)
        result
    }

    private fun elementCoord(el: org.json.JSONObject): Pair<Double, Double> {
        if (el.has("lat") && el.has("lon"))
            return el.optDouble("lat") to el.optDouble("lon")
        val c = el.optJSONObject("center")
        if (c != null) return c.optDouble("lat") to c.optDouble("lon")
        return Double.NaN to Double.NaN
    }

    private fun roadGrade(ref: String): String {
        val r = ref.trim().uppercase()
        return when {
            r.startsWith("G") -> "国道"
            r.startsWith("S") -> "省道"
            r.startsWith("X") -> "县道"
            r.startsWith("Y") -> "乡道"
            else -> "附近道路"
        }
    }

    private fun poiKind(tags: org.json.JSONObject): String {
        return when {
            tags.optString("amenity") in listOf("school", "college", "university") -> "学校"
            tags.optString("amenity") in listOf("hospital", "clinic") -> "医院"
            tags.optString("amenity") == "police" -> "公安"
            tags.optString("amenity") == "fire_station" -> "消防站"
            tags.optString("amenity") == "townhall" -> "政府机关"
            tags.optString("water") == "reservoir" -> "水库"
            tags.optString("landuse") == "residential" ||
                tags.optString("leisure") == "residential" -> "小区"
            else -> "附近地标"
        }
    }

    private fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        if (lat2.isNaN() || lng2.isNaN()) return Int.MAX_VALUE
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c).toInt()
    }
}
