package com.moyun.weather.dlam.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import com.tencent.mmkv.MMKV
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地城市列表管理器：内置中国省市县城市列表 + 国外城市列表，支持在线更新
 * 数据来源：内置assets/cities.json(中文) + assets/foreign_cities.json(国外) + Gitee在线更新
 */
object CityListManager {

    private const val KEY_CITY_LIST = "local_city_list"
    private const val KEY_CITY_VERSION = "local_city_version"
    private const val UPDATE_URL = "https://gitee.com/Xie-2010/MoYun-UpdateService/raw/master/data/cities.json"
    private const val FOREIGN_CITIES_ASSET = "foreign_cities.json"
    private const val LOCAL_SEARCH_MAX = 30 // searchLocal 整体结果上限（中文+国外合并后截断）

    private val kv: MMKV by lazy { MMKV.mmkvWithID("moyun_city_list") }
    private val gson = Gson()
    private val listType = object : TypeToken<CityListData>() {}.type

    data class CityItem(
        val name: String,
        val province: String,
        val city: String? = null,
        val code: String,
        val lat: Double,
        val lng: Double,
        val level: String, // municipality, city, district
        val en: String? = null,       // 英文名（国外城市使用）
        val countryEn: String? = null // 英文国名（国外城市使用）
    )

    data class CityListData(
        val version: String,
        val update_url: String,
        val hot_cities: List<String>,
        val provinces: List<String>,
        val cities: List<CityItem>,
        val total: Int
    )

    private var cachedData: CityListData? = null
    // 国外城市列表：一次性从 assets/foreign_cities.json 载入（与中文列表解耦）
    private var foreignCities: List<CityItem> = emptyList()

    /** 初始化：从assets加载内置城市列表与国外城市列表 */
    fun init(context: Context) {
        try {
            // 优先从MMKV读取已更新的中文列表
            val cached = kv.decodeString(KEY_CITY_LIST, "")
            if (!cached.isNullOrBlank()) {
                cachedData = gson.fromJson(cached, listType)
                AppLogger.logUserAction("CityList", "从缓存加载城市列表 v${cachedData?.version}")
            } else {
                // 从assets加载内置中文列表
                val json = context.assets.open("cities.json").bufferedReader().use { it.readText() }
                cachedData = gson.fromJson(json, listType)
                kv.encode(KEY_CITY_LIST, json)
                kv.encode(KEY_CITY_VERSION, cachedData?.version ?: "1.0.0")
                AppLogger.logUserAction("CityList", "从assets加载城市列表 v${cachedData?.version}, 共${cachedData?.total}个")
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityList", "初始化城市列表失败", e)
        }
        // 国外城市列表单独载入（即便中文列表失败也不影响）
        foreignCities = loadForeignCities(context)
    }

    /** 从 assets/foreign_cities.json 解析国外城市，构造为 CityItem(level="city" -> CityType.CITY) */
    private fun loadForeignCities(context: Context): List<CityItem> {
        return try {
            val json = context.assets.open(FOREIGN_CITIES_ASSET).bufferedReader().use { it.readText() }
            val arr = JSONArray(json)
            val list = ArrayList<CityItem>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name", "").ifBlank { continue }
                val lat = o.optDouble("lat", Double.NaN)
                val lng = o.optDouble("lng", Double.NaN)
                if (lat.isNaN() || lng.isNaN()) continue
                list.add(CityItem(
                    name = name,
                    province = o.optString("country", ""),   // 中文国名
                    city = o.optString("admin", ""),         // 州/省/行政区(英文)
                    code = "",
                    lat = lat,
                    lng = lng,
                    level = "city",                          // -> CityType.CITY
                    en = o.optString("en", "").ifBlank { null },
                    countryEn = o.optString("countryEn", "").ifBlank { null }
                ))
            }
            AppLogger.logUserAction("CityList", "从assets加载国外城市列表, 共${list.size}个")
            list
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityList", "加载国外城市列表失败", e)
            emptyList()
        }
    }

    /** 获取城市列表数据 */
    fun getData(): CityListData? = cachedData

    /** 获取热门城市 */
    fun getHotCities(): List<String> = cachedData?.hot_cities ?: emptyList()

    /** 获取所有省份 */
    fun getProvinces(): List<String> = cachedData?.provinces ?: emptyList()

    /** 本地搜索城市（优先使用本地列表，并纳入国外城市列表） */
    fun searchLocal(query: String): List<SavedCity> {
        val data = cachedData ?: return emptyList()
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        val results = mutableListOf<SavedCity>()
        // 1) 中文城市（沿用既有匹配/排序逻辑，不做改动）
        for (item in data.cities) {
            // 名称匹配或省份匹配
            val matchName = item.name.contains(q) || item.name == q
            val matchProvince = item.province.contains(q) && q.length >= 2
            val matchCity = item.city?.contains(q) == true
            if (matchName || matchProvince || matchCity) {
                val type = when (item.level) {
                    "municipality" -> CityType.CITY
                    "city" -> CityType.CITY
                    "district" -> CityType.COUNTY
                    else -> CityType.DEFAULT
                }
                val region = if (item.city != null && item.city != item.name) {
                    "${item.city} ${item.province}"
                } else {
                    item.province
                }
                results.add(SavedCity(
                    name = item.name,
                    lat = item.lat,
                    lng = item.lng,
                    region = region,
                    type = type
                ))
            }
        }
        // 2) 国外城市：name / en(忽略大小写) / country(中文国名) / countryEn(英文国名) 匹配
        if (foreignCities.isNotEmpty()) {
            val ql = q.lowercase()
            for (item in foreignCities) {
                val matchName = item.name.contains(q)
                val matchEn = item.en?.contains(q, ignoreCase = true) == true
                val matchCountry = item.province.contains(q) && q.length >= 2
                val matchCountryEn = item.countryEn?.lowercase()?.contains(ql) == true
                if (matchName || matchEn || matchCountry || matchCountryEn) {
                    val region = if (item.city != null && item.city.isNotBlank() && item.city != item.name) {
                        "${item.city} ${item.province}"
                    } else {
                        item.province
                    }
                    results.add(SavedCity(
                        name = item.name,
                        lat = item.lat,
                        lng = item.lng,
                        region = region,
                        type = CityType.CITY
                    ))
                }
            }
        }
        // 按匹配度排序：完全匹配 > 前缀匹配 > 包含匹配；同名去重(保留最高分)；整体截断上限
        return results
            .sortedByDescending { city ->
                var score = 0
                if (city.name == q) score += 100
                else if (city.name.startsWith(q)) score += 50
                else if (city.name.contains(q)) score += 20
                if (city.region.contains(q)) score += 10
                score
            }
            .distinctBy { it.name }
            .take(LOCAL_SEARCH_MAX)
    }

    /** 检查并在线更新城市列表 */
    suspend fun checkUpdate(): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = Http.get(UPDATE_URL)
            val obj = JSONObject(body)
            val remoteVersion = obj.optString("version", "0")
            val localVersion = cachedData?.version ?: "1.0.0"
            if (remoteVersion > localVersion) {
                val newData = gson.fromJson<CityListData>(body, listType)
                cachedData = newData
                kv.encode(KEY_CITY_LIST, body)
                kv.encode(KEY_CITY_VERSION, remoteVersion)
                AppLogger.logUserAction("CityList", "城市列表已更新: $localVersion -> $remoteVersion, 共${newData.total}个")
                return@withContext true
            }
            AppLogger.logUserAction("CityList", "城市列表已是最新 v$localVersion")
            false
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityList", "在线更新城市列表失败", e)
            false
        }
    }

    /** 获取当前版本 */
    fun getVersion(): String = cachedData?.version ?: "1.0.0"
}
