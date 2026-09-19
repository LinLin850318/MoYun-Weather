package com.moyun.weather.dlam.data.provider

import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.WeatherData

/** 用户配置的服务商凭据 */
data class Credentials(
    val key: String,
    val baseUrl: String,
    val user: String,
    val customName: String = ""
)

interface WeatherProvider {
    val id: String
    val displayName: String
    /** 是否必须填写 API Key（CMA 不需要） */
    val needsKey: Boolean

    suspend fun fetch(geo: GeoPoint, flags: FeatureFlags, cred: Credentials): WeatherData
}

object ProviderFactory {

    fun get(id: String): WeatherProvider = when (id) {
        PrefsManager.PROVIDER_CAIYUN -> CaiyunProvider
        PrefsManager.PROVIDER_QWEATHER -> QWeatherProvider
        PrefsManager.PROVIDER_MOJI -> MojiProvider()
        PrefsManager.PROVIDER_CMA -> CmaProvider
        PrefsManager.PROVIDER_CUSTOM -> CustomProvider
        PrefsManager.PROVIDER_OPENMETEO -> OpenMeteoProvider
        else -> OpenMeteoProvider
    }

    val all: List<WeatherProvider> = listOf(
        OpenMeteoProvider,
        CaiyunProvider,
        QWeatherProvider,
        MojiProvider(),
        CmaProvider,
        CustomProvider
    )

}
