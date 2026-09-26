package com.moyun.weather.dlam.notif

import android.content.Context
import android.util.Log
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.earthquake.EarthquakeRepository
import com.moyun.weather.dlam.notify.IslandNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.log10

/**
 * 地震预警后台监控。
 *
 * 由 [KeepAliveTickReceiver]（约每 5 分钟）与 [WeatherKeepAliveService] 心跳调用：
 * 1. 拉取中国地震台网（wolfx 镜像）+ USGS 最新地震；
 * 2. 以 [com.moyun.weather.dlam.data.PrefsManager.eqBaselineTime] 为基线，只处理更新的地震，
 *    首次运行只建立基线、不回放历史地震；
 * 3. 结合用户缓存位置计算“本地影响烈度”，达到白天/夜晚阈值，或发生 6.5 级以上强震时，
 *    通过 [IslandNotificationHelper.sendEarthquake] 发送 上岛+普通+悬浮窗 三通道预警。
 */
object EarthquakeMonitor {

    private const val TAG = "EarthquakeMonitor"
    private val timeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    suspend fun checkOnce(context: Context) = withContext(Dispatchers.IO) {
        try {
            val app = context.applicationContext
            val prefs = MoyunApp.prefs
            if (!prefs.earthquakeEnabled) return@withContext

            val list = runCatching { EarthquakeRepository.fetchLatest(20) }.getOrNull()
            if (list.isNullOrEmpty()) return@withContext

            val withMs = list.map { it to parseTimeMs(it.time) }
                .filter { it.second > 0L }
                .sortedByDescending { it.second }
            if (withMs.isEmpty()) return@withContext

            val newestMs = withMs.first().second
            val baseline = prefs.eqBaselineTime
            if (baseline == 0L) {
                // 首次：仅建立基线，避免一开启就回放历史地震
                prefs.eqBaselineTime = newestMs
                Log.d(TAG, "建立地震基线: ${timeFmt.format(Date(newestMs))}")
                return@withContext
            }

            val fresh = withMs.filter { it.second > baseline }
            if (fresh.isEmpty()) {
                if (newestMs > baseline) prefs.eqBaselineTime = newestMs
                return@withContext
            }

            val lat = prefs.lastLat.toDouble()
            val lng = prefs.lastLng.toDouble()
            val hasLoc = lat != 0.0 || lng != 0.0
            val night = isNight()
            val threshold = if (night) prefs.earthquakeNightIntensity
            else prefs.earthquakeDayIntensity

            for ((eq, _) in fresh) {
                val dist = if (hasLoc)
                    EarthquakeRepository.distanceKm(lat, lng, eq.latitude, eq.longitude)
                else Double.MAX_VALUE

                // 本地影响烈度数值（与 repository 同公式）
                val depthFactor = if (eq.depthKm > 0) 0.8 * log10(eq.depthKm / 10.0) else 0.0
                val localIntVal = if (hasLoc)
                    eq.magnitude - depthFactor - 0.008 * dist - 1.5
                else Double.MIN_VALUE

                val nearReachesThreshold = hasLoc && dist < 800.0 && localIntVal >= threshold
                val majorAnywhere = eq.magnitude >= 6.5

                if (nearReachesThreshold || majorAnywhere) {
                    val distText = if (hasLoc) "距您约 ${dist.toInt()} km · 深度 ${eq.depthKm}km"
                    else "深度 ${eq.depthKm}km · ${eq.source}"
                    Log.i(TAG, "触发地震预警: ${eq.title} / $distText")
                    IslandNotificationHelper.sendEarthquake(
                        app,
                        eq.title,
                        distText,
                        "M${eq.magnitude}",
                        eq.place
                    )
                }
            }

            if (newestMs > baseline) prefs.eqBaselineTime = newestMs
        } catch (e: Exception) {
            Log.w(TAG, "地震监控失败: ${e.message}")
        }
    }

    private fun parseTimeMs(s: String): Long {
        if (s.isBlank()) return 0L
        return runCatching { timeFmt.parse(s.trim())?.time ?: 0L }.getOrDefault(0L)
    }

    private fun isNight(): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h < 7 || h >= 22
    }
}
