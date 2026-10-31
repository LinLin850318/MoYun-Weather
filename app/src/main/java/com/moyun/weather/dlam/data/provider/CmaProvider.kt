package com.moyun.weather.dlam.data.provider

import com.moyun.weather.dlam.data.model.AirQuality
import com.moyun.weather.dlam.data.model.Astronomy
import com.moyun.weather.dlam.data.model.CurrentWeather
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.LifeIndex
import com.moyun.weather.dlam.data.model.WeatherAlert
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.net.Http
import org.json.JSONArray
import org.json.JSONObject

object CmaProvider : WeatherProvider {

    override val id = "cma"
    override val displayName = "中国气象局"
    override val needsKey = false

    private const val UA =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"
    private val HEADERS = mapOf("User-Agent" to UA, "Referer" to "https://www.weather.com.cn/")

    private val CODE_MAP = mapOf(
        "00" to "晴", "01" to "多云", "02" to "阴", "03" to "阵雨",
        "04" to "雷阵雨", "05" to "雷阵雨伴冰雹", "06" to "雨夹雪",
        "07" to "小雨", "08" to "中雨", "09" to "大雨", "10" to "暴雨",
        "11" to "大暴雨", "12" to "特大暴雨", "13" to "阵雪",
        "14" to "小雪", "15" to "中雪", "16" to "大雪", "17" to "暴雪",
        "18" to "雾", "19" to "冻雨", "20" to "沙尘暴",
        "21" to "小到中雨", "22" to "中到大雨", "23" to "大到暴雨",
        "24" to "暴雨到大暴雨", "25" to "大暴雨到特大暴雨",
        "26" to "小到中雪", "27" to "中到大雪", "28" to "大到暴雪",
        "29" to "浮尘", "30" to "扬沙", "31" to "强沙尘暴",
        "53" to "霾", "99" to "无"
    )

    override suspend fun fetch(
        geo: GeoPoint,
        flags: FeatureFlags,
        cred: Credentials
    ): WeatherData {
        // 1) 经纬度 → weather.com.cn 站点 ID
        val params = """{"method":"stationinfo","lat":${geo.lat},"lng":${geo.lng},"callback":"getData"}"""
        val stationJs = Http.get(
            "https://d4.weather.com.cn/geong/v1/api?params=" +
                java.net.URLEncoder.encode(params, "UTF-8"),
            HEADERS
        )
        val po = extractJsonp(stationJs)
        val station = po?.obj("data", "station")
            ?: throw RuntimeException("无法解析中国气象局站点")
        val areaid = station.s("areaid") ?: throw RuntimeException("缺少站点ID")
        val cityName = station.s("namecn") ?: geo.city.ifBlank { "当前位置" }

        // 2) 实况 + 今日预报 + 预警（同一 JS 中）
        val indexJs = Http.get(
            "https://d1.weather.com.cn/weather_index/$areaid.html",
            HEADERS
        )
        val sk = extractJsonObject(indexJs, "dataSK")
        val dz = extractJsonObject(indexJs, "cityDZ")
        val alarm = extractJsonObject(indexJs, "alarmDZ")

        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val isDay = hour in 6..18

        var now: CurrentWeather? = null
        if (flags.realtime && sk != null) {
            now = CurrentWeather(
                temp = sk.d("temp")?.toInt(),
                feelsLike = null,
                text = sk.s("weather") ?: dz?.s("weather").orEmpty(),
                humidity = sk.s("SD")?.replace("%", "")?.toIntOrNull(),
                windDir = sk.s("WD"),
                windScale = sk.s("WS"),
                windSpeed = sk.s("wse")?.replace("km/h", "")?.trim()?.toDoubleOrNull(),
                pressure = sk.d("qy"),
                visibility = sk.s("njd")?.replace("km", "")?.trim()?.toDoubleOrNull(),
                cloud = null,
                dewPoint = null,
                uvIndex = null,
                precipitation = sk.d("rain"),
                isDay = isDay
            )
        }

        // 3) 40 天预报（取 7 天）+ 天文
        val daily = ArrayList<DailyItem>()
        var astronomy: Astronomy? = null
        if (flags.daily || flags.astronomy) {
            val fcJs = Http.get("https://d1.weather.com.cn/wap_40d/$areaid.html", HEADERS)
            val arr = extractJsonArray(fcJs, "fc40")
            var firstSun: Pair<String?, String?>? = null
            arr?.let {
                // wap_40d 实测返回 40 天，前 15 天含完整天气码/高低温/日出日落/星期，
                // 直接取 15 天官方预报（比用境外源补充更准）。
                for (idx in 0 until minOf(it.length(), 15)) {
                    val o = it.optJSONObject(idx) ?: continue
                    val ymd = o.s("009").orEmpty()
                    val date = if (ymd.length == 8)
                        "${ymd.substring(0, 4)}-${ymd.substring(4, 6)}-${ymd.substring(6, 8)}"
                    else ymd
                    val dayText = CODE_MAP[o.s("001")] ?: "多云"
                    val nightText = CODE_MAP[o.s("002")] ?: "晴"
                    if (idx == 0) firstSun = o.s("014") to o.s("015")
                    if (flags.daily) {
                        // 016 字段实测可能只回 "星期" 残串或缺字段，导致多日卡星期列渲染错乱；
                        // 统一改为按日期推导 "周X"（与其它 provider 一致）。
                        daily.add(
                            DailyItem(
                                date = date,
                                week = com.moyun.weather.dlam.util.WeatherUtils.dateLabel(date).second,
                                dayText = dayText,
                                nightText = nightText,
                                tempMax = Math.round(o.d("003") ?: 0.0).toInt(),
                                tempMin = Math.round(o.d("004") ?: 0.0).toInt(),
                                windDir = null,
                                windScale = null,
                                uvIndex = null,
                                precipProb = null
                            )
                        )
                    }
                }
            }
            if (flags.astronomy && firstSun != null) {
                astronomy = Astronomy(
                    sunrise = firstSun!!.first,
                    sunset = firstSun!!.second,
                    moonrise = null,
                    moonset = null,
                    moonPhase = null
                )
            }
        }

        // 4) 空气质量（仅有 AQI 数值）
        var air: AirQuality? = null
        if (flags.air && sk != null) {
            val aqi = sk.d("aqi")?.toInt()
            if (aqi != null) {
                air = AirQuality(
                    aqi = aqi,
                    category = com.moyun.weather.dlam.util.WeatherUtils.aqiInfo(aqi).first,
                    pm25 = sk.d("aqi_pm25"),
                    pm10 = null, so2 = null, no2 = null, o3 = null, co = null
                )
            }
        }

        // 5) 预警
        val alerts = ArrayList<WeatherAlert>()
        if (flags.alert) {
            val w = alarm?.optJSONArray("w")
            w.forEachObj { o ->
                alerts.add(
                    WeatherAlert(
                        title = o.s("w7").orEmpty(),
                        level = o.s("w9").orEmpty(),
                        type = o.s("w2").orEmpty(),
                        content = o.s("w5").orEmpty(),
                        sender = o.s("w3").orEmpty(),
                        time = o.s("w4").orEmpty()
                    )
                )
            }
        }

        // 6) 生活指数：dataZS.zs 内每项为 {前缀}_name / _hint / _des_s
        val indices = ArrayList<LifeIndex>()
        if (flags.indices) {
            val zs = extractJsonObject(indexJs, "dataZS")?.optJSONObject("zs")
            if (zs != null) {
                val itKeys = zs.keys()
                val handled = HashSet<String>()
                while (itKeys.hasNext()) {
                    val key = itKeys.next()
                    if (!key.endsWith("_name")) continue
                    val prefix = key.removeSuffix("_name")
                    if (!handled.add(prefix)) continue
                    val name = zs.optString(key)
                    val category = zs.optString("${prefix}_hint")
                    val desc = zs.optString("${prefix}_des_s")
                    if (name.isNotBlank()) {
                        indices.add(
                            LifeIndex(
                                name = name,
                                category = category,
                                text = desc
                            )
                        )
                    }
                }
            }
        }

        // 7) 体感温度：weather_index 无独立体感字段，用温度近似（供详情页非空展示）
        val nowSnapshot = now
        if (nowSnapshot != null && nowSnapshot.feelsLike == null) {
            now = nowSnapshot.copy(feelsLike = nowSnapshot.temp)
        }

        return WeatherData(
            city = cityName,
            now = now,
            daily = daily,
            air = air,
            indices = indices,
            alerts = alerts,
            astronomy = astronomy,
            providerName = displayName
        )
    }

    // ---- JS 变量解析 ----

    private fun extractJsonp(text: String): JSONObject? {
        val s = text.indexOf('(')
        val e = text.lastIndexOf(')')
        if (s < 0 || e <= s) return null
        return try {
            JSONObject(text.substring(s + 1, e))
        } catch (e: Exception) {
            null
        }
    }

    private fun matchBalanced(text: String, from: Int, open: Char, close: Char): String? {
        var depth = 0
        var inStr = false
        var escape = false
        for (i in from until text.length) {
            val c = text[i]
            if (inStr) {
                if (escape) escape = false
                else if (c == '\\') escape = true
                else if (c == '"') inStr = false
                continue
            }
            when (c) {
                '"' -> inStr = true
                open -> depth++
                close -> {
                    depth--
                    if (depth == 0) return text.substring(from, i + 1)
                }
            }
        }
        return null
    }

    private fun extractJsonObject(text: String, varName: String): JSONObject? {
        val marker = "var $varName"
        val m = text.indexOf(marker)
        if (m < 0) return null
        val start = text.indexOf('{', m)
        if (start < 0) return null
        return try {
            matchBalanced(text, start, '{', '}')?.let { JSONObject(it) }
        } catch (e: Exception) {
            null
        }
    }

    private fun extractJsonArray(text: String, varName: String): JSONArray? {
        val marker = "var $varName"
        val m = text.indexOf(marker)
        if (m < 0) return null
        val start = text.indexOf('[', m)
        if (start < 0) return null
        return try {
            matchBalanced(text, start, '[', ']')?.let { JSONArray(it) }
        } catch (e: Exception) {
            null
        }
    }
}
