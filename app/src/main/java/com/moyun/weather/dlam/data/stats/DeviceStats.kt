package com.moyun.weather.dlam.data.stats

import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.util.AppLogger
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 设备统计上报（匿名、可关闭）。
 *
 * 采集：随机安装 ID（非 IMEI/Android ID 等敏感标识）、设备品牌/厂商/型号、
 * 系统版本、App 版本/渠道。仅在用户未关闭且配置了服务端地址时上报，默认每日一次。
 * 配套服务端见 MoYun-UpdateService/stats/（含反代与 QQ 机器人 webhook 转发）。
 */
object DeviceStats {

    private const val TAG = "DeviceStats"
    private const val MIN_INTERVAL_MS = 20L * 60 * 60 * 1000 // 20h

    fun reportDaily(force: Boolean = false) {
        try {
            val prefs = MoyunApp.prefs
            if (!prefs.statsEnabled) return
            val endpoint = prefs.statsEndpoint.trim()
            if (endpoint.isBlank()) return  // 未部署服务端，不上报
            val sp = MoyunApp.instance.getSharedPreferences("moyun_stats", 0)
            val last = sp.getLong("last_report", 0L)
            val now = System.currentTimeMillis()
            if (!force && now - last < MIN_INTERVAL_MS) return

            val payload = JSONObject().apply {
                put("app", "moyun")
                put("pkg", BuildConfig.APPLICATION_ID)
                put("versionName", BuildConfig.VERSION_NAME)
                put("versionCode", BuildConfig.VERSION_CODE)
                put("channel", "official")
                // AI 机密计算：对安装 ID 做 SHA-256 后再上报，避免明文关联
                put("installId",
                    com.moyun.weather.dlam.oppo.AIConfidentialComputingHelper
                        .hashData(prefs.installId).take(32)
                        .ifBlank { prefs.installId })
                put("brand", android.os.Build.BRAND)
                put("manufacturer", android.os.Build.MANUFACTURER)
                put("model", android.os.Build.MODEL)
                put("device", android.os.Build.DEVICE)
                put("androidRelease", android.os.Build.VERSION.RELEASE)
                put("sdkInt", android.os.Build.VERSION.SDK_INT)
                put("time", now)
            }

            Thread {
                try {
                    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 8000
                        readTimeout = 8000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    }
                    conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    runCatching { conn.inputStream?.close() }
                    conn.disconnect()
                    if (code in 200..299) {
                        sp.edit().putLong("last_report", now).apply()
                        AppLogger.logUserAction(TAG, "统计上报成功 code=$code")
                    }
                } catch (e: Exception) {
                    AppLogger.logErrorWithStack(TAG, "统计上报失败", e)
                }
            }.start()
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "统计初始化失败", e)
        }
    }
}
