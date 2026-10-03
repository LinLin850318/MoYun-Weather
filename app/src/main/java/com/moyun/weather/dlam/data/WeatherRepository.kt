package com.moyun.weather.dlam.data

import android.content.Context
import com.blankj.utilcode.util.NetworkUtils
import com.google.gson.Gson
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.db.WeatherCacheStore
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.provider.Credentials
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.data.provider.ProviderFactory
import com.moyun.weather.dlam.location.LocationHelper
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WeatherRepository {

    private val gson = Gson()

    /**
     * v1.9.18：同步读取最近一次缓存天气（不触发网络）。
     * 用于冷启动「先显示缓存，再后台刷新」——避免打开 App 时白屏 Loading 直到网络返回。
     */
    fun peekCache(): WeatherData? = runCatching {
        val c = WeatherCacheStore.latest() ?: return@runCatching null
        if (c.payload.isNullOrBlank()) null else gson.fromJson(c.payload, WeatherData::class.java)
    }.getOrNull()

    suspend fun load(context: Context): WeatherData = withContext(Dispatchers.IO) {
        val prefs = MoyunApp.prefs
        // 未配置数据源时默认使用免 Key 的 Open-Meteo，保证开箱即用
        val providerId = prefs.providerId.ifBlank { PrefsManager.PROVIDER_OPENMETEO }
        val provider = ProviderFactory.get(providerId)

        var geo = resolveGeo(context)
            ?: throw IllegalStateException("无法获取位置，请检查定位权限或稍后重试")

        // 手动城市名称作为兜底显示
        if (geo.city.isBlank() && prefs.manualCity.isNotBlank()) {
            geo = geo.copy(city = prefs.manualCity)
        }

        // 和风天气内置开发者 Key：用户未填时兜底（数据接口可用；地图瓦片需企业版不在此列）
        val effectiveKey = if (providerId == PrefsManager.PROVIDER_QWEATHER && prefs.apiKey.isBlank())
            PrefsManager.BUILTIN_QWEATHER_KEY else prefs.apiKey
        val cred = Credentials(
            key = effectiveKey,
            baseUrl = prefs.baseUrl,
            user = prefs.apiUser,
            customName = prefs.customName
        )
        if (provider.needsKey && cred.key.isBlank() && cred.baseUrl.isBlank()) {
            throw IllegalStateException("请先填写 ${provider.displayName} 的 API Key")
        }

        // 无网络时直接尝试 LitePal 离线缓存，避免无意义等待连接超时
        if (!NetworkUtils.isAvailable()) {
            val offline = WeatherCacheStore.latest()
            if (!offline?.payload.isNullOrBlank()) {
                AppLogger.logDataLoad("无网络，恢复 LitePal 离线缓存")
                return@withContext gson.fromJson(offline.payload, WeatherData::class.java)
            }
            throw IllegalStateException("当前无网络连接，且暂无可用的离线缓存")
        }

        val data = try {
            provider.fetch(geo, prefs.featureFlags(), cred).also { fresh ->
                // 成功拉取：写入 LitePal 离线缓存
                WeatherCacheStore.save(fresh.city.ifBlank { geo.city }, providerId, gson.toJson(fresh))
            }
        } catch (e: Exception) {
            // 网络异常：尝试恢复 LitePal 中最近一次缓存
            val cached = WeatherCacheStore.latest()
            if (cached?.payload.isNullOrBlank()) throw e
            AppLogger.logDataLoad("LitePal 离线缓存恢复")
            gson.fromJson(cached.payload, WeatherData::class.java)
        }

        // 偏好缓存
        prefs.lastLat = geo.lat.toFloat()
        prefs.lastLng = geo.lng.toFloat()
        if (data.city.isNotBlank()) prefs.lastCity = data.city
        data.now?.let {
            prefs.lastSummary = "${data.city} ${it.temp ?: "--"}℃ ${it.text}"
        }
        data
    }

    private suspend fun resolveGeo(context: Context): GeoPoint? {
        // 多城管理中显式选中的城市优先
        CityManager.selected()?.let { return it.geo() }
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
