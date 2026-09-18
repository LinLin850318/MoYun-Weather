package com.moyun.weather.dlam.data.provider

import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.net.Http

/**
 * 自定义天气服务：支持接入 OpenWeatherMap、AccuWeather、WeatherAPI、
 * Open-Meteo、高德天气、百度天气等任意国内外主流服务商的兼容网关。
 *
 * URL 支持占位符 {lat} {lng} {key} {user}，不写占位符则自动追加查询参数。
 * 返回数据需为「墨云统一 JSON 模式」。
 */
object CustomProvider : WeatherProvider {

    override val id = "custom"
    override val displayName = "自定义服务"
    override val needsKey = false

    override suspend fun fetch(
        geo: GeoPoint,
        flags: FeatureFlags,
        cred: Credentials
    ): WeatherData {
        if (cred.baseUrl.isBlank()) {
            throw RuntimeException("请先在数据源管理中填写自定义接口地址")
        }
        val url = UnifiedSchema.buildUrl(cred.baseUrl, cred.key, cred.user, geo.lat, geo.lng)
        val root = org.json.JSONTokener(Http.get(url)).nextValue() as org.json.JSONObject
        val fallback = geo.city.ifBlank { geo.district.ifBlank { "当前位置" } }
        val name = cred.customName.ifBlank { displayName }
        return UnifiedSchema.parse(root, fallback, name)
    }
}
