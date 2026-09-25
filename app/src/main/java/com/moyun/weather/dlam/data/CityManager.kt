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
     * 城市名搜索：多数据源聚合搜索
     * 默认优先中国天气网(中国气象台)，其次和风天气、彩云天气、Open-Meteo、Nominatim
     * 支持详细显示到街道/附近地标/乡镇(区/县)
     */
    fun search(query: String): List<SavedCity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        val out = ArrayList<SavedCity>()
        val seen = HashSet<String>()

        fun addCity(name: String, lat: Double, lng: Double, region: String) {
            if (name.isBlank() || lat.isNaN() || lng.isNaN()) return
            val key = "$name|$region|${String.format("%.2f", lat)}|${String.format("%.2f", lng)}"
            if (seen.add(key)) {
                out.add(SavedCity(name = name, lat = lat, lng = lng, region = region))
            }
        }

        // 1. 中国天气网(中国气象台)城市搜索 — 默认优先
        try {
            val url = "http://toy1.weather.com.cn/search?cityname=" +
                URLEncoder.encode(q, "UTF-8")
            val body = Http.get(url)
            // 返回格式: JSON数组，每个元素含 ref(城市代码), pys(拼音), name(名称)
            // 需要通过城市代码反查经纬度，这里先用名称匹配其他源补全坐标
            val arr = org.json.JSONArray(body)
            val cmaNames = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name").ifBlank { continue }
                val ref = o.optString("ref", "")
                // ref格式: 101010100~北京~beijing
                val cityCode = ref.substringBefore("~").ifBlank { continue }
                cmaNames.add(name)
                // 中国天气网城市代码转经纬度（通过weather.com.cn的城市页面）
                try {
                    val detailUrl = "http://www.weather.com.cn/weather1d/$cityCode.shtml"
                    val detailBody = Http.get(detailUrl)
                    // 从页面中提取经纬度
                    val latMatch = Regex("""var\s+latitude\s*=\s*["']?([\d.]+)""").find(detailBody)
                    val lonMatch = Regex("""var\s+longitude\s*=\s*["']?([\d.]+)""").find(detailBody)
                    val lat = latMatch?.groupValues?.get(1)?.toDoubleOrNull()
                    val lng = lonMatch?.groupValues?.get(1)?.toDoubleOrNull()
                    if (lat != null && lng != null) {
                        addCity(name, lat, lng, "中国天气网")
                    }
                } catch (_: Exception) {}
            }
            // 如果中国天气网有结果但没拿到坐标，记录名称供后续源匹配
            AppLogger.logUserAction("CityManager", "中国天气网搜索到${cmaNames.size}个结果")
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "中国天气网搜索失败", e)
        }

        // 2. 和风天气(QWeather)城市搜索
        try {
            val qKey = "b65d4b0b15214314a7ceb6eeb61f8db5"
            val url = "https://geoapi.qweather.com/v2/city/lookup?location=" +
                URLEncoder.encode(q, "UTF-8") + "&key=$qKey&number=15&lang=zh"
            val body = Http.get(url)
            val obj = org.json.JSONObject(body)
            if (obj.optString("code") == "200") {
                val arr = obj.optJSONArray("location")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val name = o.optString("name").ifBlank { continue }
                        val lat = o.optString("lat", "").toDoubleOrNull() ?: continue
                        val lng = o.optString("lon", "").toDoubleOrNull() ?: continue
                        val adm1 = o.optString("adm1", "")
                        val adm2 = o.optString("adm2", "")
                        val region = listOf(adm2, adm1).filter { it.isNotBlank() && it != name }.joinToString(" ")
                        addCity(name, lat, lng, region)
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "和风天气搜索失败", e)
        }

        // 3. 彩云天气(Caiyun)城市搜索
        try {
            val url = "https://api.caiyunapp.com/v2/place?query=" +
                URLEncoder.encode(q, "UTF-8") + "&token=YOUR_TOKEN&lang=zh_CN"
            val body = Http.get(url)
            val obj = org.json.JSONObject(body)
            if (obj.optString("status") == "ok") {
                val arr = obj.optJSONArray("places")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val name = o.optString("name").ifBlank { continue }
                        val location = o.optJSONArray("location")
                        if (location != null && location.length() >= 2) {
                            val lng = location.optDouble(0, Double.NaN)
                            val lat = location.optDouble(1, Double.NaN)
                            val addr = o.optString("address", "")
                            addCity(name, lat, lng, addr)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "彩云天气搜索失败", e)
        }

        // 4. Open-Meteo 地理编码：支持 admin1~admin4 完整层级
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
                    val admin = listOf(
                        o.optString("admin4"),
                        o.optString("admin3"),
                        o.optString("admin2"),
                        o.optString("admin1"),
                        o.optString("country")
                    ).filter { it.isNotBlank() && it != name }.distinct().joinToString(" ")
                    addCity(name, lat, lng, admin)
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Open-Meteo搜索失败", e)
        }

        // 5. Nominatim (OpenStreetMap) 搜索：支持街道/地标/乡镇等POI级详细地址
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
                val parts = displayName.split(",").map { it.trim() }
                val name = parts.firstOrNull()?.ifBlank { continue } ?: continue
                val detail = parts.drop(1).filter {
                    it.isNotBlank() && it != name && it.length <= 20
                }.take(4).joinToString(" ")
                addCity(name, lat, lng, detail)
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
