package com.moyun.weather.dlam.data.caiyun

import android.content.Context
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 彩云天气雷达图数据仓库
 *
 * 接入彩云天气 v1 雷达图 API：
 * - 实况雷达：GET http://api.caiyunapp.com/v1/radar/images
 * - 预报雷达：GET http://api.caiyunapp.com/v1/radar/forecast_images
 *
 * 文档：https://docs.caiyunapp.com/weather-api/v1/6-radar.html
 *
 * 注意：雷达图 API 属于增值服务，需企业套餐 token。
 */
object CaiyunRadarRepository {

    private const val TAG = "CaiyunRadar"
    private const val HOST = "http://api.caiyunapp.com/v1/radar"

    /**
     * 雷达帧数据
     * @param url 图片URL
     * @param timestamp 时间戳（秒）
     * @param bounds 图片边界 [southLat, westLng, northLat, eastLng]
     */
    data class RadarFrame(
        val url: String,
        val timestamp: Long,
        val southLat: Double,
        val westLng: Double,
        val northLat: Double,
        val eastLng: Double
    )

    /**
     * 雷达数据结果
     */
    data class RadarResult(
        val status: String,
        val station: String,
        val frames: List<RadarFrame>
    )

    /**
     * 获取实况雷达图
     *
     * @param token 彩云API token
     * @param lon 经度
     * @param lat 纬度
     * @param level 1=单站雷达，2=雷达拼图
     * @param worldMap level=2时设为true切换新版拼图
     */
    suspend fun fetchRealtime(
        token: String,
        lon: Double,
        lat: Double,
        level: Int = 2,
        worldMap: Boolean = true
    ): RadarResult? = withContext(Dispatchers.IO) {
        try {
            val url = "$HOST/images?token=$token&lon=$lon&lat=$lat&level=$level" +
                    if (level == 2 && worldMap) "&world_map=true" else ""
            AppLogger.info(TAG, "获取实况雷达: level=$level")
            parseResult(Http.get(url))
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "实况雷达获取失败", e)
            null
        }
    }

    /**
     * 获取预报雷达图（未来2小时）
     */
    suspend fun fetchForecast(
        token: String,
        lon: Double,
        lat: Double,
        level: Int = 2,
        worldMap: Boolean = true
    ): RadarResult? = withContext(Dispatchers.IO) {
        try {
            val url = "$HOST/forecast_images?token=$token&lon=$lon&lat=$lat&level=$level" +
                    if (level == 2 && worldMap) "&world_map=true" else ""
            AppLogger.info(TAG, "获取预报雷达: level=$level")
            parseResult(Http.get(url))
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "预报雷达获取失败", e)
            null
        }
    }

    /**
     * 同时获取实况+预报，合并为时间序列
     */
    suspend fun fetchCombined(
        token: String,
        lon: Double,
        lat: Double,
        level: Int = 2
    ): RadarResult? {
        val realtime = fetchRealtime(token, lon, lat, level)
        val forecast = fetchForecast(token, lon, lat, level)
        if (realtime == null && forecast == null) return null
        val frames = (realtime?.frames ?: emptyList()) + (forecast?.frames ?: emptyList())
        return RadarResult(
            status = "ok",
            station = realtime?.station ?: forecast?.station ?: "",
            frames = frames.sortedBy { it.timestamp }
        )
    }

    private fun parseResult(json: String): RadarResult? {
        val obj = JSONObject(json)
        if (obj.optString("status") != "ok") return null
        val station = obj.optString("station", "")
        val images = obj.optJSONArray("images") ?: return null
        val frames = mutableListOf<RadarFrame>()
        for (i in 0 until images.length()) {
            val arr = images.optJSONArray(i) ?: continue
            val url = arr.optString(0)
            val ts = arr.optLong(1)
            val bounds = arr.optJSONArray(2) ?: continue
            frames.add(
                RadarFrame(
                    url = url,
                    timestamp = ts,
                    southLat = bounds.optDouble(0),
                    westLng = bounds.optDouble(1),
                    northLat = bounds.optDouble(2),
                    eastLng = bounds.optDouble(3)
                )
            )
        }
        return RadarResult(status = "ok", station = station, frames = frames)
    }

    /**
     * 检查token是否有雷达API权限（通过尝试获取一帧）
     */
    suspend fun checkPermission(token: String, lon: Double = 116.4, lat: Double = 39.9): Boolean {
        return fetchRealtime(token, lon, lat, 1) != null
    }
}
