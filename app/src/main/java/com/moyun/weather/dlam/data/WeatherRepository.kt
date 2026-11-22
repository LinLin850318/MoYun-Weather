package com.moyun.weather.dlam.data

import android.content.Context
import com.blankj.utilcode.util.NetworkUtils
import com.google.gson.Gson
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.db.WeatherCacheStore
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.provider.Credentials
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.data.provider.OpenMeteoProvider
import com.moyun.weather.dlam.data.provider.ProviderFactory
import com.moyun.weather.dlam.location.LocationHelper
import com.moyun.weather.dlam.util.AppLogger
import com.moyun.weather.dlam.util.rxSingleIo
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WeatherRepository {

    private val gson = Gson()

    suspend fun load(context: Context): WeatherData = withContext(Dispatchers.IO) {
        val prefs = MoyunApp.prefs
        // 未配置数据源时：内置和风凭据可用就默认走和风（首启零配置），
        // 失败时下面会回退到免 Key 的中国气象局，保证开箱即用。
        val providerId = prefs.providerId.ifBlank {
            if (PrefsManager.BUILTIN_QWEATHER_KEY.isNotBlank()) PrefsManager.PROVIDER_QWEATHER
            else PrefsManager.PROVIDER_CMA
        }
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

        val flags = prefs.featureFlags()
        val data = try {
            val primary = provider.fetch(geo, flags, cred).also { fresh ->
                // 成功拉取：写入 LitePal 离线缓存
                WeatherCacheStore.save(fresh.city.ifBlank { geo.city }, providerId, gson.toJson(fresh))
            }
            // 多源聚合：免 Key 的 Open-Meteo 补全逐小时与中长期（未来 15 日）预报
            enrichFromOpenMeteo(primary, geo, flags, providerId)
        } catch (e: Exception) {
            // 网络异常：尝试恢复 LitePal 中最近一次缓存
            val cached = WeatherCacheStore.latest()
            if (cached?.payload.isNullOrBlank()) {
                // 内置令牌请求失败且无缓存：静默回退免 Key 的中国气象局，首启也不会白屏。
                if (providerId == PrefsManager.PROVIDER_QWEATHER) {
                    AppLogger.logDataLoad("和风不可用，回退中国气象局")
                    ProviderFactory.get(PrefsManager.PROVIDER_CMA)
                        .fetch(geo, flags, Credentials(key = "", baseUrl = "", user = ""))
                } else throw e
            } else {
                AppLogger.logDataLoad("LitePal 离线缓存恢复")
                gson.fromJson(cached.payload, WeatherData::class.java)
            }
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

    /** 天气加载响应式入口（RxJava3，IO 执行 / 主线程回调）。 */
    fun loadRx(context: Context): Single<WeatherData> = rxSingleIo { load(context) }

    /**
     * 按指定坐标拉取天气（用于「特别关注城市」预警巡检）：
     * 不经过当前选中城市解析、不写主缓存、不更新偏好；任何异常都返回 null。
     */
    suspend fun loadForGeo(geo: GeoPoint): WeatherData? = withContext(Dispatchers.IO) {
        runCatching {
            if (!NetworkUtils.isAvailable()) return@runCatching null
            val prefs = MoyunApp.prefs
            val providerId = prefs.providerId.ifBlank { PrefsManager.PROVIDER_CMA }
            val provider = ProviderFactory.get(providerId)
            val effectiveKey = if (providerId == PrefsManager.PROVIDER_QWEATHER &&
                prefs.apiKey.isBlank()
            ) {
                PrefsManager.BUILTIN_QWEATHER_KEY
            } else {
                prefs.apiKey
            }
            val cred = Credentials(effectiveKey, prefs.baseUrl, prefs.apiUser, prefs.customName)
            if (provider.needsKey && cred.key.isBlank() && cred.baseUrl.isBlank()) {
                return@runCatching null
            }
            val flags = prefs.featureFlags()
            val primary = provider.fetch(geo, flags, cred)
            enrichFromOpenMeteo(primary, geo, flags, providerId)
        }.getOrNull()
    }

    /**
     * 多源聚合（免 Key 的 Open-Meteo 作为补充源）：
     *  - 主源缺逐小时数据时（如中国气象局仅有实况与逐日）补全未来 24 小时；
     *  - 主源逐日不足 15 天时，按日期合并补齐为「未来 15 日预报」。
     * 主源数据始终优先，任何异常都静默回退，绝不影响主数据。
     */
    private suspend fun enrichFromOpenMeteo(
        primary: WeatherData,
        geo: GeoPoint,
        flags: FeatureFlags,
        providerId: String
    ): WeatherData {
        val needHourly = flags.hourly && primary.hourly.isEmpty()
        val needDaily = flags.daily && primary.daily.size < 15
        if ((!needHourly && !needDaily) || providerId == PrefsManager.PROVIDER_OPENMETEO) {
            return primary
        }
        return runCatching {
            val slim = flags.copy(
                realtime = false, air = false, indices = false,
                alert = false, minutely = false, astronomy = false,
                // 即便主源已凑齐 15 天也带 daily：朝霞/晚霞需要日出日落时刻
                hourly = needHourly, daily = true
            )
            val om = OpenMeteoProvider.fetch(geo, slim, Credentials("", "", ""))
            var merged = primary
            if (needHourly && om.hourly.isNotEmpty()) {
                AppLogger.logDataLoad("逐小时预报由 Open-Meteo 聚合补全")
                merged = merged.copy(hourly = om.hourly)
            }
            if (needDaily && om.daily.size > primary.daily.size) {
                // 按日期合并：主源优先，缺失日期用 Open-Meteo 补齐，按日期排序，最多 15 天
                val byDate = LinkedHashMap<String, DailyItem>()
                primary.daily.forEach { byDate[it.date] = it }
                om.daily.forEach { if (!byDate.containsKey(it.date)) byDate[it.date] = it }
                val combined = byDate.values.sortedBy { it.date }.take(15)
                if (combined.size > primary.daily.size) {
                    AppLogger.logDataLoad("中长期预报由 Open-Meteo 扩展至 ${combined.size} 天")
                    merged = merged.copy(daily = combined)
                }
            }
            // 朝霞/晚霞预告（Open-Meteo 按日出日落与云量计算）
            if (merged.sunGlow == null && om.sunGlow != null) {
                merged = merged.copy(sunGlow = om.sunGlow)
            }
            if (merged != primary) {
                WeatherCacheStore.save(
                    merged.city.ifBlank { geo.city }, providerId, gson.toJson(merged)
                )
            }
            merged
        }.getOrDefault(primary)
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
