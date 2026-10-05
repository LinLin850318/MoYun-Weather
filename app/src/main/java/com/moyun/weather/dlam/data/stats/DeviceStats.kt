package com.moyun.weather.dlam.data.stats

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.oppo.AIConfidentialComputingHelper
import com.moyun.weather.dlam.util.AppLogger
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 设备统计上报（强制、每次启动上报一次）。
 *
 * 向 MoYun 统计服务（MoYun-UpdateService/stats）上报以下匿名设备信息：
 * 设备标识符(Android ID)、设备型号、手机厂商、手机系统(Android)、系统版本号、安卓版本、APP 版本。
 * 服务端契约见 MoYun-UpdateService/stats/contract.json（app key = moyun-weather）。
 *
 * 采集项已在应用内隐私政策与首启告知中披露；按产品需求不提供关闭开关、每次启动上报一次。
 */
object DeviceStats {

    private const val TAG = "DeviceStats"

    /**
     * 统计收集端点（MoYun-UpdateService/stats 反代后的公网地址）。
     * 若该地址与你的实际部署域名不一致，请在应用内设置 statsEndpoint 或在此修改。
     */
    private const val DEFAULT_ENDPOINT = "https://api.moyun.weather/moyun/stats/collect"

    /**
     * 每次应用启动调用一次（onCreate）：强制上报，不受开关约束。
     */
    fun reportOnLaunch() {
        try {
            val prefs = MoyunApp.prefs
            val endpoint = prefs.statsEndpoint.trim().ifBlank { DEFAULT_ENDPOINT }
            val payload = buildPayload()
            post(endpoint, payload)
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "统计初始化失败", e)
        }
    }

    private fun buildPayload(): JSONObject {
        val ctx = MoyunApp.instance
        val abi = runCatching { Build.SUPPORTED_ABIS.firstOrNull() ?: Build.CPU_ABI }.getOrDefault("unknown")
        val androidId = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        }.getOrDefault("")

        return JSONObject().apply {
            // 一级必填
            put("app", "moyun-weather")
            put("installId",
                AIConfidentialComputingHelper.hashData(MoyunApp.prefs.installId).take(32)
                    .ifBlank { MoyunApp.prefs.installId })
            put("version", BuildConfig.VERSION_NAME)
            put("model", Build.MODEL)
            // 二级建议
            put("deviceName", Build.DEVICE)
            put("osRelease", Build.VERSION.RELEASE)
            put("osBuild", Build.DISPLAY)
            put("abi", abi)
            // 三级可选
            put("deviceId", androidId)            // 设备标识符
            put("brand", Build.BRAND)             // 手机品牌
            put("manufacturer", Build.MANUFACTURER) // 手机厂商
            put("osType", "Android")              // 手机系统
            put("sdkInt", Build.VERSION.SDK_INT)  // 安卓版本（API 级别）
            put("sdkName", Build.VERSION.CODENAME)
            put("pkg", BuildConfig.APPLICATION_ID)
            put("channel", "official")
            put("versionCode", BuildConfig.VERSION_CODE)
            put("note", "cold-start")
            put("time", System.currentTimeMillis())
        }
    }

    private fun post(endpoint: String, payload: JSONObject) {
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
                // 必须读响应体：4xx 可能是被服务端拒收（缺字段/未知 app），与网络不通要区分。
                val body = runCatching { conn.inputStream?.bufferedReader()?.readText() }.getOrNull()
                    ?: runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull()
                conn.disconnect()
                AppLogger.logUserAction(TAG, "统计上报 code=$code body=$body")
            } catch (e: Exception) {
                AppLogger.logErrorWithStack(TAG, "统计上报失败", e)
            }
        }.start()
    }
}
