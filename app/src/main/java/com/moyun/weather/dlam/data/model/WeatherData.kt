package com.moyun.weather.dlam.data.model

data class GeoPoint(
    val lat: Double,
    val lng: Double,
    val city: String = "",
    val district: String = ""
)

/** 功能开关：控制向服务商请求哪些数据模块 */
data class FeatureFlags(
    val realtime: Boolean = true,
    val hourly: Boolean = true,
    val daily: Boolean = true,
    val air: Boolean = true,
    val indices: Boolean = true,
    val alert: Boolean = true,
    val minutely: Boolean = true,
    val notification: Boolean = false,
    val astronomy: Boolean = true
)

data class WeatherData(
    val city: String = "",
    val updateTime: Long = System.currentTimeMillis(),
    val now: CurrentWeather? = null,
    val hourly: List<HourlyItem> = emptyList(),
    val daily: List<DailyItem> = emptyList(),
    val air: AirQuality? = null,
    val indices: List<LifeIndex> = emptyList(),
    val alerts: List<WeatherAlert> = emptyList(),
    val minutely: Minutely? = null,
    val astronomy: Astronomy? = null,
    val sunGlow: SunGlow? = null,
    val providerName: String = ""
) {
    val isEmpty: Boolean get() = now == null && hourly.isEmpty() && daily.isEmpty()
}

data class CurrentWeather(
    val temp: Int?,
    val feelsLike: Int?,
    val text: String,
    val humidity: Int?,
    val windDir: String?,
    val windScale: String?,
    val windSpeed: Double?,
    val pressure: Double?,
    val visibility: Double?,
    val cloud: Int?,
    val dewPoint: Int?,
    val uvIndex: Double?,
    val precipitation: Double?,
    val isDay: Boolean = true
)

data class HourlyItem(
    val time: String,
    val temp: Int,
    val text: String,
    val precipProb: Int?,
    val windDir: String?,
    val windScale: String?
)

data class DailyItem(
    val date: String,
    val week: String,
    val dayText: String,
    val nightText: String,
    val tempMax: Int,
    val tempMin: Int,
    val windDir: String?,
    val windScale: String?,
    val uvIndex: Double?,
    val precipProb: Int?
)

data class AirQuality(
    val aqi: Int?,
    val category: String,
    val pm25: Double?,
    val pm10: Double?,
    val so2: Double?,
    val no2: Double?,
    val o3: Double?,
    val co: Double?
)

data class LifeIndex(
    val name: String,
    val category: String,
    val text: String
)

data class WeatherAlert(
    val title: String,
    val level: String,
    val type: String,
    val content: String,
    val sender: String,
    val time: String
)

data class Minutely(
    val summary: String,
    val description: String,
    val intensity: List<Double>
)

data class Astronomy(
    val sunrise: String?,
    val sunset: String?,
    val moonrise: String?,
    val moonset: String?,
    val moonPhase: String?
)

/**
 * 朝霞 / 晚霞预告：基于日出日落前后中低云量的经验模型。
 * type：sunset=晚霞、sunrise=朝霞；eventTime 为日出/日落时刻（HH:mm）；
 * probability 为观赏概率（0-100）。
 */
data class SunGlow(
    val type: String,
    val eventTime: String,
    val probability: Int,
    val level: String,
    val tip: String
)
