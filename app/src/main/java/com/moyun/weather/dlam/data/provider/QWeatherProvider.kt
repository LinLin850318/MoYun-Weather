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
import java.util.Calendar

object QWeatherProvider : WeatherProvider {

    override val id = "qweather"
    override val displayName = "和风天气"
    override val needsKey = true

    private const val DEFAULT_HOST = "https://devapi.qweather.com"

    override suspend fun fetch(
        geo: GeoPoint,
        flags: FeatureFlags,
        cred: Credentials
    ): WeatherData {
        val host = cred.baseUrl.ifBlank { DEFAULT_HOST }.trimEnd('/')
        val loc = "${geo.lng},${geo.lat}"

        fun call(path: String, extra: String = ""): JSONObject {
            val url = "$host$path?location=$loc&key=${cred.key}&$extra"
            val o = org.json.JSONTokener(Http.get(url)).nextValue() as JSONObject
            val code = o.optString("code")
            if (code != "200" && code != "204") throw RuntimeException("和风接口错误码 $code")
            return o
        }

        val cityName = geo.city.ifBlank { geo.district.ifBlank { "当前位置" } }

        // ---- 实况 ----
        var now: CurrentWeather? = null
        if (flags.realtime) {
            val n = call("/v7/weather/now").optJSONObject("now")
            if (n != null) {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val isDay = hour in 6..18
                now = CurrentWeather(
                    temp = n.d("temp")?.toInt(),
                    feelsLike = n.d("feelsLike")?.toInt(),
                    text = n.s("text").orEmpty(),
                    humidity = n.d("humidity")?.toInt(),
                    windDir = n.s("windDir"),
                    windScale = n.s("windScale")?.let { "${it}级" },
                    windSpeed = n.d("windSpeed"),
                    pressure = n.d("pressure"),
                    visibility = n.d("vis"),
                    cloud = n.d("cloud")?.toInt(),
                    dewPoint = n.d("dew")?.toInt(),
                    uvIndex = null,
                    precipitation = n.d("precip"),
                    isDay = isDay
                )
            }
        }

        // ---- 24 小时 ----
        val hourly = ArrayList<HourlyItem>()
        if (flags.hourly) {
            val arr = call("/v7/weather/24h").optJSONArray("hourly")
            arr.forEachObj { o ->
                hourly.add(
                    HourlyItem(
                        time = WeatherUtils.hourLabel(o.s("fxTime").orEmpty()),
                        temp = Math.round(o.d("temp") ?: 0.0).toInt(),
                        text = o.s("text").orEmpty(),
                        precipProb = o.d("pop")?.toInt(),
                        windDir = o.s("windDir"),
                        windScale = o.s("windScale")?.let { "${it}级" }
                    )
                )
            }
        }

        // ---- 7 天 + 天文 ----
        val daily = ArrayList<DailyItem>()
        var astronomy: Astronomy? = null
        if (flags.daily || flags.astronomy) {
            val arr = call("/v7/weather/7d").optJSONArray("daily")
            arr.forEachObj { o ->
                val date = o.s("fxDate").orEmpty()
                if (flags.daily) {
                    daily.add(
                        DailyItem(
                            date = date,
                            week = WeatherUtils.dateLabel(date).second,
                            dayText = o.s("textDay").orEmpty(),
                            nightText = o.s("textNight").orEmpty(),
                            tempMax = Math.round(o.d("tempMax") ?: 0.0).toInt(),
                            tempMin = Math.round(o.d("tempMin") ?: 0.0).toInt(),
                            windDir = o.s("windDirDay"),
                            windScale = o.s("windScaleDay")?.let { "${it}级" },
                            uvIndex = o.d("uvIndex"),
                            precipProb = null
                        )
                    )
                }
            }
            val first = arr?.optJSONObject(0)
            if (flags.astronomy && first != null) {
                astronomy = Astronomy(
                    sunrise = first.s("sunrise"),
                    sunset = first.s("sunset"),
                    moonrise = first.s("moonrise"),
                    moonset = first.s("moonset"),
                    moonPhase = first.s("moonPhase")
                )
            }
        }

        // ---- 空气质量 ----
        var air: AirQuality? = null
        if (flags.air) {
            val n = call("/v7/air/now").optJSONObject("now")
            if (n != null) {
                val aqi = n.d("aqi")?.toInt()
                air = AirQuality(
                    aqi = aqi,
                    category = n.s("category") ?: WeatherUtils.aqiInfo(aqi).first,
                    pm25 = n.d("pm2p5"),
                    pm10 = n.d("pm10"),
                    so2 = n.d("so2"),
                    no2 = n.d("no2"),
                    o3 = n.d("o3"),
                    co = n.d("co")
                )
            }
        }

        // ---- 生活指数 ----
        val indices = ArrayList<LifeIndex>()
        if (flags.indices) {
            val arr = call("/v7/indices/1d", "type=0").optJSONArray("daily")
            arr.forEachObj { o ->
                indices.add(
                    LifeIndex(
                        name = o.s("name").orEmpty(),
                        category = o.s("category").orEmpty(),
                        text = o.s("text").orEmpty()
                    )
                )
            }
        }

        // ---- 预警 ----
        val alerts = ArrayList<WeatherAlert>()
        if (flags.alert) {
            val arr = call("/v7/warning/now").optJSONArray("warning")
            arr.forEachObj { o ->
                alerts.add(
                    WeatherAlert(
                        title = o.s("title").orEmpty(),
                        level = o.s("level").orEmpty(),
                        type = o.s("typeName").orEmpty(),
                        content = o.s("text").orEmpty(),
                        sender = o.s("sender").orEmpty(),
                        time = o.s("pubTime").orEmpty()
                    )
                )
            }
        }

        // ---- 分钟降水（高级版接口，失败静默） ----
        var minutely: Minutely? = null
        if (flags.minutely) {
            try {
                val o = call("/v7/minutely/5m")
                val arr = o.optJSONArray("minutely")
                val values = ArrayList<Double>()
                arr.forEachObj { values.add(it.d("value") ?: 0.0) }
                minutely = Minutely(
                    summary = o.s("summary").orEmpty(),
                    description = o.s("summary").orEmpty(),
                    intensity = values
                )
            } catch (e: Exception) {
                // 免费订阅无此权限，忽略
            }
        }

        return WeatherData(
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
}
