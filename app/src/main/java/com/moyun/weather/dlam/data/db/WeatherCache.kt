package com.moyun.weather.dlam.data.db

import org.litepal.crud.LitePalSupport

/**
 * 天气数据离线缓存表（LitePal ORM）
 *
 * 始终只保留一行（id = 1）最近一次成功拉取的天气数据，
 * payload 为 WeatherData 的 JSON 序列化结果。
 */
class WeatherCache : LitePalSupport() {
    var id: Long = 1
    var city: String? = null
    var provider: String? = null
    var payload: String? = null
    var updatedAt: Long = 0L
}
