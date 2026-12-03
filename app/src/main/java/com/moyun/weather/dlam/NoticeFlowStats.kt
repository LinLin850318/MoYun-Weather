package com.moyun.weather.dlam

import android.content.Context
import android.os.Build
import android.provider.Settings
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * 实况通知（NoticeFlow）统计上报，与各应用原有统计通道并行。
 * 静默失败，不影响主流程；同一设备 3 秒内只发一次。
 */
object NoticeFlowStats {
    /** 总开关：暂时关闭实况通知统计上报，改为 true 即可恢复。 */
    private const val NOTICE_FLOW_STATS_ENABLED = false

    private const val URL_STATS = "https://skcts.top/noticeflow-api/v1/stats/noticeflow"
    private const val PREFS = "moyun_stats"
    private const val KEY_DEVICE_ID = "noticeflow_device_id"
    private const val KEY_LAST = "noticeflow_last_report_at"
    private const val DEBOUNCE_MS = 3_000L
    private const val BROKEN_ANDROID_ID = "9774d56d682e549c"

    @Volatile private var lastReportAt = 0L

    fun report(context: Context, versionName: String, edition: String, app: String) {
        if (!NOTICE_FLOW_STATS_ENABLED) return
        val now = System.currentTimeMillis()
        if (now - lastReportAt < DEBOUNCE_MS) return
        lastReportAt = now
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val deviceId = prefs.getString(KEY_DEVICE_ID, null)?.takeIf { it.isNotBlank() } ?: run {
            val androidId = runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            }.getOrNull()
            val id = androidId?.takeIf { it.isNotBlank() && it != BROKEN_ANDROID_ID }
                ?: java.util.UUID.randomUUID().toString()
            prefs.edit().putString(KEY_DEVICE_ID, id).apply()
            id
        }
        Thread {
            runCatching { post(context, deviceId, versionName, edition, app) }
        }.start()
    }

    private fun post(context: Context, deviceId: String, versionName: String, edition: String, app: String): Boolean {
        val conn = (URL(URL_STATS).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", "MoYunApp/")
            doOutput = true
        }
        val brand = Build.BRAND?.takeIf { it.isNotBlank() } ?: Build.MANUFACTURER.orEmpty()
        val body = JSONObject().apply {
            put("device_id", deviceId)
            put("phone", brand)
            put("brand", brand)
            put("model", Build.MODEL.orEmpty())
            put("android_version", Build.VERSION.RELEASE.orEmpty().ifBlank { "API${Build.VERSION.SDK_INT}" })
            put("ver", "${versionName}_$edition")
            put("edition", edition)
            put("app", app)
            put("package", context.packageName)
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        val code = conn.responseCode
        if (code in 200..299) runCatching { conn.inputStream?.close() }
        conn.disconnect()
        return code in 200..299
    }
}
