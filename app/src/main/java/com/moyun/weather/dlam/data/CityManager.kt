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
    val region: String = "",
    val type: CityType = CityType.DEFAULT
) {
    fun geo(): GeoPoint = GeoPoint(lat = lat, lng = lng, city = name, district = region)
    val display: String
        get() {
            val typeLabel = when (type) {
                CityType.PROVINCE -> "省"
                CityType.STREET -> "街道"
                CityType.LANDMARK -> "地标"
                CityType.TOWNSHIP -> "乡镇"
                CityType.COUNTY -> "区县"
                CityType.CITY -> ""
                CityType.DEFAULT -> ""
            }
            val nameWithType = when (type) {
                CityType.PROVINCE -> if (name.endsWith("省") || name.endsWith("市") || name.contains("自治区")) name else "${name}省"
                CityType.STREET -> if (name.endsWith("街道")) name else "${name}街道"
                CityType.LANDMARK -> "${name}(地标)"
                CityType.TOWNSHIP -> when {
                    name.endsWith("镇") -> name
                    name.endsWith("乡") -> name
                    name.endsWith("村") -> name
                    name.endsWith("屯") -> name
                    else -> "${name}乡镇"
                }
                CityType.COUNTY -> if (name.endsWith("区") || name.endsWith("县") || name.endsWith("市")) "$name($typeLabel)" else name
                else -> name
            }
            return if (region.isNotBlank() && region != name) "$nameWithType · $region" else nameWithType
        }
}

/** 城市搜索结果类型 */
enum class CityType {
    DEFAULT,    // 默认/未知
    COUNTRY,    // 国家
    PROVINCE,   // 省/直辖市/自治区
    CITY,       // 城市/地级市
    COUNTY,     // 区/县/县级市
    STREET,     // 街道
    TOWNSHIP,   // 乡镇
    VILLAGE,    // 村屯
    LANDMARK    // 地标/POI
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
     * @param source 数据源：auto=自动聚合(默认), cma=中国天气网, qweather=和风, caiyun=彩云, openmeteo=Open-Meteo, nominatim=Nominatim
     * 支持详细显示到街道/附近地标/乡镇/村屯(区/县)
     * 结果按类型分类：城市/区县(默认展开)、街道/乡镇/村屯(默认折叠)、地标/POI(默认折叠)
     */
    fun search(query: String, source: String = "auto"): List<SavedCity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        // 本地城市列表优先搜索（内置省市县数据，快速响应）
        val localResults = CityListManager.searchLocal(q)
        if (localResults.isNotEmpty() && source == "local") {
            return localResults
        }

        fun detectType(name: String, admin4: String = "", admin3: String = "", region: String = ""): CityType {
            // 合并所有可用于判断行政区划的文本
            val all = "$name $admin4 $admin3 $region"
            // POI/地标关键词：仅多字关键词，避免单字误判城市名（如唐山/珠海/黑河/青岛）
            val poiKeywords = listOf("广场", "公园", "大厦", "大楼", "中心", "医院", "学校", "大学",
                "学院", "车站", "机场", "港口", "码头", "景区", "景点", "寺庙", "教堂", "博物馆",
                "图书馆", "体育馆", "体育场", "商场", "超市", "酒店", "宾馆", "饭店", "餐厅",
                "工厂", "公司", "集团", "园区", "开发区", "高新区", "经开区", "保税区",
                "风景区", "度假区", "游乐园", "动物园", "植物园", "纪念馆", "美术馆",
                "火车站", "高铁站", "地铁站", "公交站", "客运站", "高速口", "服务区")
            val isPoi = poiKeywords.any { name.contains(it) }
            return when {
                // 省级：名称含省/自治区/特别行政区，或是直辖市名称
                name.contains("省") || name.contains("自治区") || name.contains("特别行政区")
                        || name in listOf("北京", "上海", "天津", "重庆", "北京市", "上海市", "天津市", "重庆市")
                        || name in listOf("内蒙古", "广西", "西藏", "宁夏", "新疆", "香港", "澳门") -> CityType.PROVINCE
                // 街道：名称或上级区域含"街道"
                all.contains("街道") -> CityType.STREET
                // 乡镇/村屯：名称或上级区域含"镇/乡/村/屯/嘎查"
                all.contains("镇") || all.contains("乡") || all.contains("村")
                        || all.contains("屯") || all.contains("嘎查") -> CityType.TOWNSHIP
                // 区县：名称或上级区域含"区/县/旗/自治县/林区"
                all.contains("区") || all.contains("县") || all.contains("旗")
                        || all.contains("林区") -> CityType.COUNTY
                // 城市：名称含"市"，或短名称且上级有市/州/盟信息
                name.contains("市") || (name.length <= 6 && (all.contains("市") || all.contains("州") || all.contains("盟"))) -> CityType.CITY
                // 地标：名称包含POI关键词且无行政区划信息
                isPoi && !all.contains("市") && !all.contains("区") && !all.contains("县") -> CityType.LANDMARK
                // 短名称 → 按城市处理（如吉林、大理、丽江、舒兰等县级市/城市名）
                name.length <= 6 -> CityType.CITY
                else -> CityType.DEFAULT
            }
        }

        // 按坐标去重：同一坐标只保留一条（类型最明确、region最详细的）
        val coordMap = HashMap<String, SavedCity>()
        fun typeScore(t: CityType): Int = when (t) {
            CityType.STREET -> 6
            CityType.LANDMARK -> 5
            CityType.TOWNSHIP -> 4
            CityType.COUNTY -> 3
            CityType.CITY -> 2
            CityType.PROVINCE -> 1
            CityType.DEFAULT -> 0
        }
        fun addCity(name: String, lat: Double, lng: Double, region: String, type: CityType = CityType.DEFAULT) {
            if (name.isBlank() || lat.isNaN() || lng.isNaN()) return
            val detected = if (type == CityType.DEFAULT) detectType(name, region = region) else type
            // 坐标精确到小数点后2位（约1km范围）作为去重key
            val coordKey = "${String.format("%.2f", lat)}|${String.format("%.2f", lng)}"
            val existing = coordMap[coordKey]
            if (existing != null) {
                // 已存在同坐标结果：保留类型更明确（非DEFAULT）、region更详细的
                val existingScore = typeScore(existing.type) + existing.region.length
                val newScore = typeScore(detected) + region.length
                if (newScore > existingScore) {
                    coordMap[coordKey] = SavedCity(name = name, lat = lat, lng = lng, region = region, type = detected)
                }
                return
            }
            coordMap[coordKey] = SavedCity(name = name, lat = lat, lng = lng, region = region, type = detected)
        }

        // 优先添加本地城市列表结果（内置省市县数据，坐标准确）
        localResults.forEach { city ->
            addCity(city.name, city.lat, city.lng, city.region, city.type)
        }

        val useCma = source == "auto" || source == "cma"
        val useQweather = source == "auto" || source == "qweather"
        val useCaiyun = source == "auto" || source == "caiyun"
        val useOpenMeteo = source == "auto" || source == "openmeteo"
        val useNominatim = source == "auto" || source == "nominatim"

        // 1. 和风天气(QWeather)城市搜索 — 中文城市结果最准确，优先
        if (useQweather) try {
            val qKey = "b65d4b0b15214314a7ceb6eeb61f8db5"
            val url = "https://geoapi.qweather.com/v2/city/lookup?location=" +
                URLEncoder.encode(q, "UTF-8") + "&key=$qKey&number=20&lang=zh"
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
                        val qType = detectType(name, admin3 = adm2, region = region)
                        addCity(name, lat, lng, region, qType)
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "和风天气搜索失败", e)
        }

        // 2. 中国天气网(中国气象台)城市搜索
        if (useCma) try {
            val url = "http://toy1.weather.com.cn/search?cityname=" +
                URLEncoder.encode(q, "UTF-8")
            val body = Http.get(url)
            if (body.isNotBlank() && body != "()" && body != "[]") {
                val arr = org.json.JSONArray(body)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").ifBlank { continue }
                    val ref = o.optString("ref", "")
                    val cityCode = ref.substringBefore("~").ifBlank { continue }
                    try {
                        val detailUrl = "http://www.weather.com.cn/weather1d/$cityCode.shtml"
                        val detailBody = Http.get(detailUrl)
                        val latMatch = Regex("""var\s+latitude\s*=\s*["']?([\d.]+)""").find(detailBody)
                        val lonMatch = Regex("""var\s+longitude\s*=\s*["']?([\d.]+)""").find(detailBody)
                        val lat = latMatch?.groupValues?.get(1)?.toDoubleOrNull()
                        val lng = lonMatch?.groupValues?.get(1)?.toDoubleOrNull()
                        if (lat != null && lng != null) {
                            addCity(name, lat, lng, "中国天气网", CityType.CITY)
                        }
                    } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "中国天气网搜索失败", e)
        }

        // 3. Open-Meteo 地理编码：过滤台湾地区结果，优先中国大陆
        if (useOpenMeteo) try {
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=" +
                URLEncoder.encode(q, "UTF-8") + "&count=20&language=zh&format=json"
            val body = Http.get(url)
            val arr = org.json.JSONObject(body).optJSONArray("results")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val name = o.optString("name").ifBlank { continue }
                    val lat = o.optDouble("latitude", Double.NaN)
                    val lng = o.optDouble("longitude", Double.NaN)
                    val admin1 = o.optString("admin1", "")
                    val admin4 = o.optString("admin4")
                    val admin3 = o.optString("admin3")
                    // 过滤台湾地区结果（避免"吉林里"等台湾村庄排在吉林市前面）
                    if (admin1.contains("臺北") || admin1.contains("台湾") || admin1.contains("臺灣")
                        || admin1.contains("高雄") || admin1.contains("台中") || admin1.contains("臺中")) {
                        continue
                    }
                    val admin = listOf(
                        admin4, admin3,
                        o.optString("admin2"),
                        admin1,
                        o.optString("country")
                    ).filter { it.isNotBlank() && it != name }.distinct().joinToString(" ")
                    val omType = detectType(name, admin4, admin3, admin)
                    addCity(name, lat, lng, admin, omType)
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Open-Meteo搜索失败", e)
        }

        // 4. 彩云天气(Caiyun)城市搜索
        if (useCaiyun) try {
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
                            addCity(name, lat, lng, addr, CityType.LANDMARK)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "彩云天气搜索失败", e)
        }

        // 5. Nominatim (OpenStreetMap) 搜索：支持街道/地标/乡镇/村屯等POI级详细地址
        if (useNominatim) try {
            val nUrl = "https://nominatim.openstreetmap.org/search?format=json&limit=15&accept-language=zh-CN&q=" +
                URLEncoder.encode(q, "UTF-8")
            val nBody = Http.get(nUrl, headers = mapOf("User-Agent" to "MoYunWeather/1.0"))
            val nArr = org.json.JSONArray(nBody)
            for (i in 0 until nArr.length()) {
                val o = nArr.getJSONObject(i)
                val lat = o.optString("lat", "").toDoubleOrNull() ?: continue
                val lng = o.optString("lon", "").toDoubleOrNull() ?: continue
                val displayName = o.optString("display_name", "")
                val osmType = o.optString("type", "")
                val parts = displayName.split(",").map { it.trim() }
                val name = parts.firstOrNull()?.ifBlank { continue } ?: continue
                val detail = parts.drop(1).filter {
                    it.isNotBlank() && it != name && it.length <= 20
                }.take(4).joinToString(" ")
                // 根据Nominatim类型判断
                val nType = when (osmType) {
                    "city", "town" -> CityType.CITY
                    "village", "hamlet" -> CityType.TOWNSHIP
                    "suburb", "neighbourhood", "quarter" -> CityType.COUNTY
                    "road", "street" -> CityType.STREET
                    "attraction", "museum", "park", "hotel", "restaurant", "shop", "school", "hospital", "station", "airport" -> CityType.LANDMARK
                    else -> detectType(name, region = detail)
                }
                addCity(name, lat, lng, detail, nType)
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Nominatim搜索失败", e)
        }

        // 排序：城市/区县优先，然后乡镇/村屯，然后街道，最后地标
        // 同类型内按名称匹配度排序
        return coordMap.values.sortedWith(compareByDescending<SavedCity> { city ->
            val typeOrder = when (city.type) {
                CityType.PROVINCE -> 5
                CityType.CITY -> 4
                CityType.COUNTY -> 3
                CityType.TOWNSHIP -> 2
                CityType.STREET -> 1
                CityType.LANDMARK -> 0
                CityType.DEFAULT -> 1
            }
            var score = typeOrder * 100
            if (city.name == q) score += 50
            else if (city.name.startsWith(q)) score += 30
            else if (city.name.contains(q)) score += 10
            if (city.region.contains(q)) score += 5
            score
        })
    }
}
