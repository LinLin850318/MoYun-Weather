package com.moyun.weather.dlam.data.astro

import java.util.Calendar

/**
 * 太阳位置与晨昏时刻计算（NOAA 简化算法，纯本地计算）。
 *
 * 用途：朝霞/晚霞观景时机推荐、每日抬头推送、昼夜判定。
 * 误差在 ±2 分钟内，足够天气类应用使用。
 */
object SolarCalculator {

    data class Times(
        val sunriseHour: Int,
        val sunriseMinute: Int,
        val sunsetHour: Int,
        val sunsetMinute: Int,
        val solarNoonHour: Int,
        val solarNoonMinute: Int,
        val dayLengthMinutes: Int,
    )

    /** 计算指定日期/经纬度的日出日落（本地时区）。 */
    fun times(date: Calendar, latitude: Double, longitude: Double): Times {
        val dayOfYear = date.get(Calendar.DAY_OF_YEAR)
        val g = 2.0 * Math.PI / 365.0 * (dayOfYear - 1)
        // 均时差与太阳赤纬
        val eqTime = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g)
            - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g))
        val decl = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g)
            - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g)
            - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g)
        val latRad = Math.toRadians(latitude)

        fun ha(altitudeDeg: Double): Double {
            val alt = Math.toRadians(altitudeDeg)
            val cosHa = (Math.sin(alt) - Math.sin(latRad) * Math.sin(decl)) /
                (Math.cos(latRad) * Math.cos(decl))
            return if (cosHa > 1.0 || cosHa < -1.0) Double.NaN
            else Math.toDegrees(Math.acos(cosHa))
        }

        val haSunrise = ha(-0.833)
        val timezoneOffsetMinutes = date.get(Calendar.ZONE_OFFSET) / 60000 +
            date.get(Calendar.DST_OFFSET) / 60000
        val noonUtc = 720 - 4 * longitude - eqTime
        val noonLocal = noonUtc + timezoneOffsetMinutes
        val sunriseLocal = noonLocal - 4 * haSunrise
        val sunsetLocal = noonLocal + 4 * haSunrise

        fun hhmm(min: Double): Pair<Int, Int> {
            val total = ((min % 1440.0) + 1440.0) % 1440.0
            return (total / 60.0).toInt().coerceIn(0, 23) to
                (total - (total / 60.0).toInt() * 60).toInt().coerceIn(0, 59)
        }

        val sr = hhmm(sunriseLocal)
        val ss = hhmm(sunsetLocal)
        val noon = hhmm(noonLocal)
        return Times(
            sunriseHour = sr.first, sunriseMinute = sr.second,
            sunsetHour = ss.first, sunsetMinute = ss.second,
            solarNoonHour = noon.first, solarNoonMinute = noon.second,
            dayLengthMinutes = (sunsetLocal - sunriseLocal).toInt().coerceIn(0, 1440),
        )
    }

    fun currentTimes(latitude: Double, longitude: Double): Times =
        times(Calendar.getInstance(), latitude, longitude)
}
