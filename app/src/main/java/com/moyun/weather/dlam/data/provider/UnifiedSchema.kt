package com.moyun.weather.dlam.data.provider

import com.moyun.weather.dlam.data.model.AirQuality
import com.moyun.weather.dlam.data.model.Astronomy
import com.moyun.weather.dlam.data.model.CurrentWeather
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.data.model.HourlyItem
import com.moyun.weather.dlam.data.model.LifeIndex
import com.moyun.weather.dlam.data.model.Minutely
import com.moyun.weather.dlam.data.model.WeatherAlert
import com.moyun.weather.dlam.data.model.WeatherData
import org.json.JSONObject

/**
 * 墨云统一天气 JSON 模式。
 * 墨迹天气（第三方/中转接口）与自定义服务返回此结构即可被完整解析：
 *
 * {
 *  "city":"东莞",
 *  "now":{"temp":27,"feelsLike":30,"text":"多云","humidity":78,
 *          "windDir":"西南风","windScale":"2级","windSpeed":8,
 *          "pressure":1008,"visibility":24,"cloud":80,
 *          "dewPoint":23,"uvIndex":3,"precip":0},
 *  "hourly":[{"time":"22时","temp":26,"text":"多云","pop":10,
 *             "windDir":"南风","windScale":"2级"}],
 *  "daily":[{"date":"2026-09-18","dayText":"多云","nightText":"晴",
 *            "tempMax":32,"tempMin":25,"windDir":"南风",
 *            "windScale":"2级","uvIndex":5,"pop":20}],
 *  "air":{"aqi":42,"category":"优","pm25":24,"pm10":40,
 *         "so2":5,"no2":18,"o3":90,"co":0.7},
 *  "indices":[{"name":"穿衣","category":"热","text":"..."}],
 *  "alerts":[{"title":"暴雨黄色预警","level":"黄色","type":"暴雨",
 *             "content":"...","sender":"...","time":""}],
 *  "minutely":{"summary":"未来两小时无降水","description":"...",
 *              "intensity":[0,0]},
 *  "astronomy":{"sunrise":"06:05","sunset":"18:25",
 *               "moonrise":"12:00","moonset":"23:00","moonPhase":"盈凸月"}
 * }
 */
object UnifiedSchema {

    fun parse(root: JSONObject, fallbackCity: String, providerName: String): WeatherData {
        val city = root.s("city") ?: fallbackCity

        var now: CurrentWeather? = null
        root.optJSONObject("now")?.let { n ->
            now = CurrentWeather(
                temp = n.d("temp")?.toInt(),
                feelsLike = n.d("feelsLike")?.toInt(),
                text = n.s("text").orEmpty(),
                humidity = n.d("humidity")?.toInt(),
                windDir = n.s("windDir"),
                windScale = n.s("windScale"),
                windSpeed = n.d("windSpeed"),
                pressure = n.d("pressure"),
                visibility = n.d("visibility"),
                cloud = n.d("cloud")?.toInt(),
                dewPoint = n.d("dewPoint")?.toInt(),
                uvIndex = n.d("uvIndex"),
                precipitation = n.d("precip") ?: n.d("precipitation")
            )
        }

        val hourly = ArrayList<HourlyItem>()
        root.optJSONArray("hourly").forEachObj { o ->
            hourly.add(
                HourlyItem(
                    time = o.s("time").orEmpty(),
                    temp = Math.round(o.d("temp") ?: 0.0).toInt(),
                    text = o.s("text").orEmpty(),
                    precipProb = o.d("pop")?.toInt(),
                    windDir = o.s("windDir"),
                    windScale = o.s("windScale")
                )
            )
        }

        val daily = ArrayList<DailyItem>()
        root.optJSONArray("daily").forEachObj { o ->
            val date = o.s("date").orEmpty()
            daily.add(
                DailyItem(
                    date = date,
                    week = com.moyun.weather.dlam.util.WeatherUtils.dateLabel(date).second,
                    dayText = o.s("dayText").orEmpty(),
                    nightText = o.s("nightText").orEmpty(),
                    tempMax = Math.round(o.d("tempMax") ?: 0.0).toInt(),
                    tempMin = Math.round(o.d("tempMin") ?: 0.0).toInt(),
                    windDir = o.s("windDir"),
                    windScale = o.s("windScale"),
                    uvIndex = o.d("uvIndex"),
                    precipProb = o.d("pop")?.toInt()
                )
            )
        }

        var air: AirQuality? = null
        root.optJSONObject("air")?.let { a ->
            air = AirQuality(
                aqi = a.d("aqi")?.toInt(),
                category = a.s("category").orEmpty(),
                pm25 = a.d("pm25"),
                pm10 = a.d("pm10"),
                so2 = a.d("so2"),
                no2 = a.d("no2"),
                o3 = a.d("o3"),
                co = a.d("co")
            )
        }

        val indices = ArrayList<LifeIndex>()
        root.optJSONArray("indices").forEachObj { o ->
            indices.add(
                LifeIndex(
                    name = o.s("name").orEmpty(),
                    category = o.s("category").orEmpty(),
                    text = o.s("text").orEmpty()
                )
            )
        }

        val alerts = ArrayList<WeatherAlert>()
        root.optJSONArray("alerts").forEachObj { o ->
            alerts.add(
                WeatherAlert(
                    title = o.s("title").orEmpty(),
                    level = o.s("level").orEmpty(),
                    type = o.s("type").orEmpty(),
                    content = o.s("content").orEmpty(),
                    sender = o.s("sender").orEmpty(),
                    time = o.s("time").orEmpty()
                )
            )
        }

        var minutely: Minutely? = null
        root.optJSONObject("minutely")?.let { m ->
            minutely = Minutely(
                summary = m.s("summary").orEmpty(),
                description = m.s("description").orEmpty(),
                intensity = m.optJSONArray("intensity").doubleList()
            )
        }

        var astronomy: Astronomy? = null
        root.optJSONObject("astronomy")?.let { a ->
            astronomy = Astronomy(
                sunrise = a.s("sunrise"),
                sunset = a.s("sunset"),
                moonrise = a.s("moonrise"),
                moonset = a.s("moonset"),
                moonPhase = a.s("moonPhase")
            )
        }

        return WeatherData(
            city = city,
            now = now,
            hourly = hourly,
            daily = daily,
            air = air,
            indices = indices,
            alerts = alerts,
            minutely = minutely,
            astronomy = astronomy,
            providerName = providerName
        )
    }

    /** 将用户填写的 URL 模板替换占位符；无占位符则追加查询参数 */
    fun buildUrl(base: String, key: String, user: String, lat: Double, lng: Double): String {
        var url = base.trim()
        if (url.contains("{lat}") || url.contains("{lng}") || url.contains("{key}") ||
            url.contains("{user}")
        ) {
            return url.replace("{lat}", lat.toString())
                .replace("{lng}", lng.toString())
                .replace("{key}", java.net.URLEncoder.encode(key, "UTF-8"))
                .replace("{user}", java.net.URLEncoder.encode(user, "UTF-8"))
        }
        val sep = if (url.contains("?")) "&" else "?"
        url += "$sep" + "lat=$lat&lng=$lng"
        if (key.isNotBlank()) url += "&key=" + java.net.URLEncoder.encode(key, "UTF-8")
        if (user.isNotBlank()) url += "&user=" + java.net.URLEncoder.encode(user, "UTF-8")
        return url
    }
}
