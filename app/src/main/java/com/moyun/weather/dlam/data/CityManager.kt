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
     * 城市名搜索（Open-Meteo geocoding，免 Key，中文）。
     * 文档 https://open-meteo.com/en/docs/geocoding-api
     */
    fun search(query: String): List<SavedCity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        return try {
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=" +
                URLEncoder.encode(q, "UTF-8") + "&count=20&language=zh&format=json"
            val body = Http.get(url)
            val arr = org.json.JSONObject(body).optJSONArray("results") ?: return emptyList()
            val out = ArrayList<SavedCity>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.optString("name").ifBlank { continue }
                val admin = listOf(
                    o.optString("admin1"),
                    o.optString("country")
                ).filter { it.isNotBlank() && it != name }.distinct().joinToString(" ")
                out.add(
                    SavedCity(
                        name = name,
                        lat = o.getDouble("latitude"),
                        lng = o.getDouble("longitude"),
                        region = admin
                    )
                )
            }
            out
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "城市搜索失败", e)
            emptyList()
        }
    }
}
