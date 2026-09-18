package com.moyun.weather.dlam.data.provider

import com.moyun.weather.dlam.data.model.AirQuality
import com.moyun.weather.dlam.data.model.Astronomy
import com.moyun.weather.dlam.data.model.CurrentWeather
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.HourlyItem
import com.moyun.weather.dlam.data.model.LifeIndex
import com.moyun.weather.dlam.data.model.Minutely
import com.moyun.weather.dlam.data.model.WeatherAlert
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.WeatherUtils
import org.json.JSONObject

object CaiyunProvider : WeatherProvider {

    override val id = "caiyun"
    override val displayName = "彩云天气"
    override val needsKey = true

    private const val HOST = "https://api.caiyunapp.com/v2.6"

    override suspend fun fetch(
        geo: GeoPoint,
        flags: FeatureFlags,
        cred: Credentials
    ): WeatherData = with(org.json.JSONTokener(Http.get(buildUrl(geo, cred, flags))).nextValue() as JSONObject) {
        if (optString("status") != "ok") throw RuntimeException("彩云接口返回异常")
        val result = optJSONObject("result") ?: throw RuntimeException("彩云数据为空")

        val cityName = geo.city.ifBlank { geo.district.ifBlank { "当前位置" } }

        // ---- 实况 ----
        var now: CurrentWeather? = null
        if (flags.realtime) {
            val rt = result.optJSONObject("realtime")
            if (rt != null) {
                val (text, isDay) = caiyunSkyconText(rt.s("skycon"))
                val wind = rt.optJSONObject("wind")
                val aq = rt.optJSONObject("air_quality")
                val life = rt.obj("life_index", "ultraviolet")
                val precip = rt.obj("precipitation", "local")?.d("intensity")
                    ?: rt.optJSONObject("precipitation")?.d("local")
                now = CurrentWeather(
                    temp = rt.i("temperature"),
                    feelsLike = rt.i("apparent_temperature"),
                    text = text,
                    humidity = (rt.d("humidity")?.times(100))?.let { Math.round(it).toInt() },
                    windDir = windDirFromDeg(wind?.d("direction")),
                    windScale = WeatherUtils.windScale(wind?.d("speed")),
                    windSpeed = wind?.d("speed"),
                    pressure = rt.d("pressure")?.div(100.0),
                    visibility = rt.d("visibility"),
                    cloud = (rt.d("cloudrate")?.times(100))?.let { Math.round(it).toInt() },
                    dewPoint = null,
                    uvIndex = life?.d("index"),
                    precipitation = precip,
                    isDay = isDay
                )
            }
        }

        // ---- 24 小时 ----
        val hourly = ArrayList<HourlyItem>()
        if (flags.hourly) {
            val ho = result.optJSONObject("hourly")
            val temps = ho?.optJSONArray("temperature")
            val skycons = ho?.optJSONArray("skycon")
            val precips = ho?.optJSONArray("precipitation")
            val winds = ho?.optJSONArray("wind")
            if (temps != null) {
                for (idx in 0 until minOf(temps.length(), 24)) {
                    val dt = temps.optJSONObject(idx)?.s("datetime").orEmpty()
                    val sky = skycons?.optJSONObject(idx)?.s("value")
                    val (t) = caiyunSkyconText(sky)
                    val prob = precips?.optJSONObject(idx)?.d("prob")?.toInt()
                    val w = winds?.optJSONObject(idx)
                    hourly.add(
                        HourlyItem(
                            time = WeatherUtils.hourLabel(dt),
                            temp = Math.round(temps.optJSONObject(idx)?.d("value") ?: 0.0).toInt(),
                            text = t,
                            precipProb = prob,
                            windDir = windDirFromDeg(w?.d("direction")),
                            windScale = WeatherUtils.windScale(w?.d("speed"))
                        )
                    )
                }
            }
        }

        // ---- 7 天 ----
        val daily = ArrayList<DailyItem>()
        var astronomy: Astronomy? = null
        if (flags.daily || flags.astronomy) {
            val da = result.optJSONObject("daily")
            val temps = da?.optJSONArray("temperature")
            val skyDay = da?.optJSONArray("skycon08h_20h") ?: da?.optJSONArray("skycon")
            val skyNight = da?.optJSONArray("skycon20h_32h") ?: da?.optJSONArray("skycon")
            val winds = da?.optJSONArray("wind")
            val precips = da?.optJSONArray("precipitation")
            val uvs = da.obj("life_index", "ultraviolet")?.let { da.optJSONObject("life_index")?.optJSONArray("ultraviolet") }
            if (temps != null) {
                for (idx in 0 until minOf(temps.length(), 7)) {
                    val date = temps.optJSONObject(idx)?.s("date").orEmpty()
                    val dayText = caiyunSkyconText(skyDay?.optJSONObject(idx)?.s("value")).first
                    val nightText = caiyunSkyconText(skyNight?.optJSONObject(idx)?.s("value")).first
                    val w = winds?.optJSONObject(idx)?.optJSONObject("max")
                    val prob = precips?.optJSONObject(idx)?.d("prob")?.toInt()
                    if (flags.daily) {
                        daily.add(
                            DailyItem(
                                date = date,
                                week = WeatherUtils.dateLabel(date).second,
                                dayText = dayText,
                                nightText = nightText,
                                tempMax = Math.round(temps.optJSONObject(idx)?.d("max") ?: 0.0).toInt(),
                                tempMin = Math.round(temps.optJSONObject(idx)?.d("min") ?: 0.0).toInt(),
                                windDir = windDirFromDeg(w?.d("direction")),
                                windScale = WeatherUtils.windScale(w?.d("speed")),
                                uvIndex = uvs?.optJSONObject(idx)?.d("index"),
                                precipProb = prob
                            )
                        )
                    }
                }
            }
            if (flags.astronomy) {
                val astros = da?.optJSONArray("astro")
                val a0 = astros?.optJSONObject(0)
                astronomy = Astronomy(
                    sunrise = a0?.obj("sunrise")?.s("time"),
                    sunset = a0?.obj("sunset")?.s("time"),
                    moonrise = a0?.obj("moonrise")?.s("time"),
                    moonset = a0?.obj("moonset")?.s("time"),
                    moonPhase = null
                )
            }
        }

        // ---- 空气质量 ----
        var air: AirQuality? = null
        if (flags.air) {
            val aq = result.obj("realtime", "air_quality")
            if (aq != null) {
                val aqi = aq.obj("aqi")?.i("chn") ?: aq.i("aqi")
                val (cat) = WeatherUtils.aqiInfo(aqi)
                air = AirQuality(
                    aqi = aqi,
                    category = cat,
                    pm25 = aq.d("pm25"),
                    pm10 = aq.d("pm10"),
                    so2 = aq.d("so2"),
                    no2 = aq.d("no2"),
                    o3 = aq.d("o3"),
                    co = aq.d("co")
                )
            }
        }

        // ---- 生活指数 ----
        val indices = ArrayList<LifeIndex>()
        if (flags.indices) {
            val li = result.obj("daily", "life_index")
            val names = listOf(
                "ultraviolet" to "紫外线",
                "carWashing" to "洗车",
                "dressing" to "穿衣",
                "comfort" to "舒适度",
                "coldRisk" to "感冒"
            )
            for ((key, label) in names) {
                val arr = li?.optJSONArray(key) ?: continue
                val o = arr.optJSONObject(0) ?: continue
                indices.add(
                    LifeIndex(
                        name = label,
                        category = o.s("desc") ?: o.s("index").orEmpty(),
                        text = o.s("desc") ?: ""
                    )
                )
            }
        }

        // ---- 预警 ----
        val alerts = ArrayList<WeatherAlert>()
        if (flags.alert) {
            val contents = result.obj("alert")?.optJSONArray("content")
            contents.forEachObj { o ->
                alerts.add(
                    WeatherAlert(
                        title = o.s("title").orEmpty(),
                        level = o.s("level").orEmpty(),
                        type = o.s("code").orEmpty(),
                        content = o.s("description").orEmpty(),
                        sender = o.s("source").orEmpty(),
                        time = ""
                    )
                )
            }
        }

        // ---- 分钟降水 ----
        var minutely: Minutely? = null
        if (flags.minutely) {
            val m = result.optJSONObject("minutely")
            if (m != null) {
                val values = m.optJSONArray("precipitation_2h").doubleList()
                    .ifEmpty { m.optJSONArray("precipitation").doubleList() }
                minutely = Minutely(
                    summary = m.s("description_short").orEmpty(),
                    description = m.s("description").orEmpty(),
                    intensity = values
                )
            }
        }

        WeatherData(
            city = cityName,
            now = now,
            hourly = hourly,
            daily = daily,
            air = air,
            indices = indices,
            alerts = alerts,
            minutely = minutely,
            astronomy = astronomy,
            providerName = displayName
        )
    }

    private fun buildUrl(geo: GeoPoint, cred: Credentials, flags: FeatureFlags): String {
        val sb = StringBuilder(HOST)
        sb.append('/').append(cred.key)
        sb.append('/').append(geo.lng).append(',').append(geo.lat)
        sb.append("/weather?")
        sb.append("&dailysteps=").append(if (flags.daily || flags.astronomy) 7 else 1)
        sb.append("&hourlysteps=").append(if (flags.hourly) 24 else 1)
        sb.append("&alert=").append(flags.alert)
        return sb.toString()
    }
}
