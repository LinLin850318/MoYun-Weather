package com.moyun.weather.dlam.data

import android.content.Context
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.provider.Credentials
import com.moyun.weather.dlam.data.provider.ProviderFactory
import com.moyun.weather.dlam.location.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WeatherRepository {

    suspend fun load(context: Context): WeatherData = withContext(Dispatchers.IO) {
        val prefs = MoyunApp.prefs
        val providerId = prefs.providerId
        if (providerId.isBlank()) {
            throw IllegalStateException("尚未选择天气服务，请先在引导页或「数据源管理」中配置")
        }
        val provider = ProviderFactory.get(providerId)

        var geo = resolveGeo(context)
            ?: throw IllegalStateException("无法获取位置，请检查定位权限或稍后重试")

        // 手动城市名称作为兜底显示
        if (geo.city.isBlank() && prefs.manualCity.isNotBlank()) {
            geo = geo.copy(city = prefs.manualCity)
        }

        val cred = Credentials(
            key = prefs.apiKey,
            baseUrl = prefs.baseUrl,
            user = prefs.apiUser,
            customName = prefs.customName
        )
        if (provider.needsKey && cred.key.isBlank() && cred.baseUrl.isBlank()) {
            throw IllegalStateException("请先填写 ${provider.displayName} 的 API Key")
        }

        val data = provider.fetch(geo, prefs.featureFlags(), cred)

        // 缓存
        prefs.lastLat = geo.lat.toFloat()
        prefs.lastLng = geo.lng.toFloat()
        if (data.city.isNotBlank()) prefs.lastCity = data.city
        data.now?.let {
            prefs.lastSummary = "${data.city} ${it.temp ?: "--"}℃ ${it.text}"
        }
        data
    }

    private suspend fun resolveGeo(context: Context): GeoPoint? {
        LocationHelper.current(context)?.let { return it }
        // 使用缓存坐标
        val prefs = MoyunApp.prefs
        if (prefs.lastLat != 0f || prefs.lastLng != 0f) {
            return GeoPoint(
                lat = prefs.lastLat.toDouble(),
                lng = prefs.lastLng.toDouble(),
                city = prefs.lastCity
            )
        }
        return null
    }
}
