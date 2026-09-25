package com.moyun.weather.dlam.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import com.tencent.mmkv.MMKV
import java.net.URLEncoder

/** 已保存城市 */
data class SavedCity(
    val name: String,
    val lat: Double,
    val lng: Double,
    val region: String = ""
) {
    fun geo(): GeoPoint = GeoPoint(lat = lat, lng = lng, city = name, district = region)
    val display: String get() = if (region.isNotBlank() && region != name) "$name · $region" else name
}

/**
 * 多城市管理：MMKV 持久化收藏城市、当前选中城市；
 * 城市搜索使用 Open-Meteo 地理编码接口（免费、无需 Key、支持中文）。
 * selectedIndex = -1 表示跟随设备定位。
 */
object CityManager {

    private val kv: MMKV by lazy { MMKV.mmkvWithID("moyun_cities") }
    private val gson = Gson()
    private val listType = object : TypeToken<MutableList<SavedCity>>() {}.type

    private const val KEY_CITIES = "saved_cities"
    private const val KEY_SELECTED = "selected_index"

    fun cities(): MutableList<SavedCity> {
        val raw = kv.decodeString(KEY_CITIES, "").orEmpty()
        if (raw.isBlank()) return mutableListOf()
        return runCatching {
            gson.fromJson<MutableList<SavedCity>>(raw, listType)
        }.getOrNull() ?: mutableListOf()
    }

    private fun persist(list: List<SavedCity>) {
        kv.encode(KEY_CITIES, gson.toJson(list))
    }

    /** 当前选中城市下标；-1 = 跟随定位。 */
    fun selectedIndex(): Int = kv.decodeInt(KEY_SELECTED, -1)

    fun setSelected(index: Int) {
        kv.encode(KEY_SELECTED, index)
    }

    /** 当前选中的城市；返回 null 表示跟随设备定位。 */
    fun selected(): SavedCity? {
        val list = cities()
        val idx = selectedIndex()
        return list.getOrNull(idx)
    }

    fun add(city: SavedCity): Int {
        val list = cities()
        val exist = list.indexOfFirst { it.name == city.name && kotlin.math.abs(it.lat - city.lat) < 0.05 }
        if (exist >= 0) return exist
        list.add(city)
        persist(list)
        return list.lastIndex
    }

    fun removeAt(index: Int) {
        val list = cities()
        if (index !in list.indices) return
        list.removeAt(index)
        // 校正选中下标
        val sel = selectedIndex()
        when {
            sel == index -> setSelected(-1)
            sel > index -> setSelected(sel - 1)
        }
        persist(list)
    }

    /**
     * 城市名搜索：Open-Meteo geocoding（省市区县乡镇层级）+ Nominatim POI/街道搜索
     * 支持详细显示到街道/附近地标/乡镇(区/县)
     */
    fun search(query: String): List<SavedCity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        val out = ArrayList<SavedCity>()
        val seen = HashSet<String>()

        // 1. Open-Meteo 地理编码：支持 admin1~admin4 完整层级
        try {
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=" +
                URLEncoder.encode(q, "UTF-8") + "&count=15&language=zh&format=json"
            val body = Http.get(url)
            val arr = org.json.JSONObject(body).optJSONArray("results")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val name = o.optString("name").ifBlank { continue }
                    val lat = o.optDouble("latitude", Double.NaN)
                    val lng = o.optDouble("longitude", Double.NaN)
                    if (lat.isNaN() || lng.isNaN()) continue
                    // 完整层级：admin4(乡镇/街道) > admin3(区县) > admin2(市) > admin1(省) > country
                    val admin = listOf(
                        o.optString("admin4"),
                        o.optString("admin3"),
                        o.optString("admin2"),
                        o.optString("admin1"),
                        o.optString("country")
                    ).filter { it.isNotBlank() && it != name }.distinct().joinToString(" ")
                    val key = "$name|$admin|${String.format("%.2f", lat)}|${String.format("%.2f", lng)}"
                    if (seen.add(key)) {
                        out.add(SavedCity(name = name, lat = lat, lng = lng, region = admin))
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Open-Meteo搜索失败", e)
        }

        // 2. Nominatim (OpenStreetMap) 搜索：支持街道/地标/乡镇等POI级详细地址
        try {
            val nUrl = "https://nominatim.openstreetmap.org/search?format=json&limit=10&accept-language=zh-CN&q=" +
                URLEncoder.encode(q, "UTF-8")
            val nBody = Http.get(nUrl, headers = mapOf("User-Agent" to "MoYunWeather/1.0"))
            val nArr = org.json.JSONArray(nBody)
            for (i in 0 until nArr.length()) {
                val o = nArr.getJSONObject(i)
                val lat = o.optString("lat", "").toDoubleOrNull() ?: continue
                val lng = o.optString("lon", "").toDoubleOrNull() ?: continue
                val displayName = o.optString("display_name", "")
                // 提取名称和详细地址
                val parts = displayName.split(",").map { it.trim() }
                val name = parts.firstOrNull()?.ifBlank { continue } ?: continue
                // 详细地址：去掉名称后的部分，保留省市区县街道
                val detail = parts.drop(1).filter {
                    it.isNotBlank() && it != name && it.length <= 20
                }.take(4).joinToString(" ")
                val key = "$name|$detail|${String.format("%.2f", lat)}|${String.format("%.2f", lng)}"
                if (seen.add(key)) {
                    out.add(SavedCity(name = name, lat = lat, lng = lng, region = detail))
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Nominatim搜索失败", e)
        }

        // 按名称与查询的匹配度排序：完全匹配 > 前缀匹配 > 包含匹配
        return out.sortedByDescending { city ->
            var score = 0
            if (city.name == q) score += 100
            else if (city.name.startsWith(q)) score += 50
            else if (city.name.contains(q)) score += 20
            if (city.region.contains(q)) score += 10
            score
        }
    }
}
