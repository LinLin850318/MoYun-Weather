package com.moyun.weather.dlam.data.provider

import com.moyun.weather.dlam.data.model.AirQuality
import com.moyun.weather.dlam.data.model.Astronomy
import com.moyun.weather.dlam.data.model.CurrentWeather
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.HourlyItem
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.WeatherUtils
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Open-Meteo 开源天气数据源（无需 API Key，全球可用）。
 * 文档：https://open-meteo.com/en/docs
 * - 预报：api.open-meteo.com（实况 / 逐小时 / 逐日 / 日出日落 / 紫外线）
 * - 空气质量：air-quality-api.open-meteo.com（PM2.5/PM10/O3/NO2/SO2/CO/AQI）
 */
object OpenMeteoProvider : WeatherProvider {

    override val id = "openmeteo"
    override val displayName = "Open-Meteo（免费免Key）"
    override val needsKey = false

    private const val BASE = "https://api.open-meteo.com/v1/forecast"
    private const val AIR = "https://air-quality-api.open-meteo.com/v1/air-quality"

    /** WMO 天气代码 → 中文文案 */
    fun wmoText(code: Int): String = when (code) {
        0 -> "晴"
        1 -> "大部晴朗"
        2 -> "多云"
        3 -> "阴"
        45, 48 -> "雾"
        51, 56 -> "小毛毛雨"
        53, 57 -> "毛毛雨"
        55 -> "浓毛毛雨"
        61, 80 -> "小雨"
        63, 81 -> "中雨"
        65, 82 -> "大雨"
        66 -> "冻雨"
        67 -> "强冻雨"
        71, 85 -> "小雪"
        73 -> "中雪"
        75, 86 -> "大雪"
        77 -> "雪粒"
        95 -> "雷阵雨"
        96, 99 -> "雷阵雨伴冰雹"
        else -> "多云"
    }

    /** km/h → 蒲福风级文字 */
    private fun beaufort(kmh: Double): String {
        val limits = doubleArrayOf(1.0, 6.0, 12.0, 20.0, 29.0, 39.0, 50.0,
            62.0, 75.0, 89.0, 103.0, 118.0)
        var lvl = 12
        for (i in limits.indices) if (kmh < limits[i]) { lvl = i; break }
        return "${lvl}级"
    }

    override suspend fun fetch(
        geo: GeoPoint,
        flags: FeatureFlags,
        cred: Credentials
    ): WeatherData {
        val cur = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day," +
            "precipitation,weather_code,cloud_cover,surface_pressure,wind_speed_10m," +
            "wind_direction_10m"
        val hourly = "temperature_2m,weather_code,precipitation_probability," +
            "wind_speed_10m,wind_direction_10m"
        val daily = "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset," +
            "uv_index_max,precipitation_probability_max"
        val url = "$BASE?latitude=${geo.lat}&longitude=${geo.lng}" +
            "&current=${enc(cur)}&hourly=${enc(hourly)}&daily=${enc(daily)}" +
            "&timezone=auto&forecast_days=7&wind_speed_unit=kmh"
        val root = JSONObject(Http.get(url))

        val city = geo.city.ifBlank { "当前位置" }

        // ---- 实况 ----
        var now: CurrentWeather? = null
        root.optJSONObject("current")?.let { c ->
            val windDeg = c.d("wind_direction_10m")
            val windKmh = c.d("wind_speed_10m")
            now = CurrentWeather(
                temp = c.i("temperature_2m"),
                feelsLike = c.i("apparent_temperature"),
                text = wmoText(c.d("weather_code")?.toInt() ?: 2),
                humidity = c.i("relative_humidity_2m"),
                windDir = windDirFromDeg(windDeg),
                windScale = windKmh?.let { beaufort(it) },
                windSpeed = windKmh,
                pressure = c.d("surface_pressure"),
                visibility = null,
                cloud = c.i("cloud_cover"),
                dewPoint = null,
                uvIndex = null,
                precipitation = c.d("precipitation"),
                isDay = (c.d("is_day")?.toInt() ?: 1) == 1
            )
        }

        // ---- 逐小时（取未来 24 小时）----
        val hourlyList = ArrayList<HourlyItem>()
        if (flags.hourly) {
            val h = root.optJSONObject("hourly")
            val times = h?.optJSONArray("time")
            val temps = h?.optJSONArray("temperature_2m")
            val codes = h?.optJSONArray("weather_code")
            val pops = h?.optJSONArray("precipitation_probability")
            val wdirs = h?.optJSONArray("wind_direction_10m")
            val n = minOf(times?.length() ?: 0, 24)
            for (i in 0 until n) {
                val t = times?.optString(i).orEmpty()
                val hh = t.substringAfter("T").take(2)
                hourlyList.add(
                    HourlyItem(
                        time = "${hh}时",
                        temp = Math.round(temps?.optDouble(i) ?: 0.0).toInt(),
                        text = wmoText(codes?.optInt(i) ?: 2),
                        precipProb = pops?.let { if (it.isNull(i)) null else it.optInt(i) },
                        windDir = windDirFromDeg(wdirs?.optDouble(i)),
                        windScale = null
                    )
                )
            }
        }

        // ---- 逐日 ----
        val dailyList = ArrayList<DailyItem>()
        var astronomy: Astronomy? = null
        if (flags.daily || flags.astronomy) {
            val d = root.optJSONObject("daily")
            val dTimes = d?.optJSONArray("time")
            val dCodes = d?.optJSONArray("weather_code")
            val tmax = d?.optJSONArray("temperature_2m_max")
            val tmin = d?.optJSONArray("temperature_2m_min")
            val uv = d?.optJSONArray("uv_index_max")
            val pop = d?.optJSONArray("precipitation_probability_max")
            val sunrise = d?.optJSONArray("sunrise")
            val sunset = d?.optJSONArray("sunset")
            val n = dTimes?.length() ?: 0
            for (i in 0 until n) {
                val date = dTimes?.optString(i).orEmpty()
                val code = dCodes?.optInt(i) ?: 2
                if (flags.daily) {
                    dailyList.add(
                        DailyItem(
                            date = date,
                            week = WeatherUtils.dateLabel(date).second,
                            dayText = wmoText(code),
                            nightText = wmoText(code),
                            tempMax = Math.round(tmax?.optDouble(i) ?: 0.0).toInt(),
                            tempMin = Math.round(tmin?.optDouble(i) ?: 0.0).toInt(),
                            windDir = null,
                            windScale = null,
                            uvIndex = uv?.optDouble(i),
                            precipProb = pop?.let { if (it.isNull(i)) null else it.optInt(i) }
                        )
                    )
                }
                if (flags.astronomy && i == 0) {
                    astronomy = Astronomy(
                        sunrise = sunrise?.optString(i)?.substringAfter("T"),
                        sunset = sunset?.optString(i)?.substringAfter("T"),
                        moonrise = null, moonset = null, moonPhase = null
                    )
                }
            }
        }

        // ---- 空气质量（独立接口，失败不影响主流程）----
        var air: AirQuality? = null
        if (flags.air) {
            air = runCatching {
                val aurl = "$AIR?latitude=${geo.lat}&longitude=${geo.lng}" +
                    "&current=pm10,pm2_5,carbon_monoxide,nitrogen_dioxide," +
                    "sulphur_dioxide,ozone,us_aqi&timezone=auto"
                val a = JSONObject(Http.get(aurl)).optJSONObject("current")
                val aqi = a?.i("us_aqi")
                if (aqi != null) AirQuality(
                    aqi = aqi,
                    category = WeatherUtils.aqiInfo(aqi).first,
                    pm25 = a.d("pm2_5"),
                    pm10 = a.d("pm10"),
                    so2 = a.d("sulphur_dioxide"),
                    no2 = a.d("nitrogen_dioxide"),
                    o3 = a.d("ozone"),
                    co = a.d("carbon_monoxide")
                ) else null
            }.getOrNull()
        }

        return WeatherData(
            city = city,
            now = now,
            hourly = hourlyList,
            daily = dailyList,
            air = air,
            astronomy = astronomy,
            providerName = displayName
        )
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
}
