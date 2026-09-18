package com.moyun.weather.dlam.data.provider

import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.net.Http

/**
 * 墨迹天气：墨迹官方未提供面向个人的开放 API。
 * 用户需自行填写可用的墨迹数据中转 / 第三方接口地址与凭据，
 * 接口需返回「墨云统一 JSON 模式」（见 UnifiedSchema 注释）。
 */
class MojiProvider : WeatherProvider {

    override val id = "moji"
    override val displayName = "墨迹天气"
    override val needsKey = true

    override suspend fun fetch(
        geo: GeoPoint,
        flags: FeatureFlags,
        cred: Credentials
    ): WeatherData {
        if (cred.baseUrl.isBlank()) {
            throw RuntimeException("墨迹天气无公开接口，请在数据源管理中填写接口地址")
        }
        val url = UnifiedSchema.buildUrl(cred.baseUrl, cred.key, cred.user, geo.lat, geo.lng)
        val root = org.json.JSONTokener(Http.get(url)).nextValue() as org.json.JSONObject
        val fallback = geo.city.ifBlank { geo.district.ifBlank { "当前位置" } }
        return UnifiedSchema.parse(root, fallback, displayName)
    }
}
