package com.moyun.weather.dlam.notif

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.model.WeatherData

/**
 * 天气变化检测器：在天气数据刷新时对比上一次状态，
 * 当雨势开始/停止、降雪开始、天气显著转变或气温骤变时，
 * 通过「天气变化提醒」通道推送流体云/上岛通知。
 */
object WeatherChangeDetector {

    private const val NID_RAIN = 7101
    private const val NID_CHANGE = 7102
    private const val NID_TEMP = 7103

    // 天气分类
    private const val CAT_CLEAR = "clear"
    private const val CAT_CLOUD = "cloud"
    private const val CAT_RAIN = "rain"
    private const val CAT_SNOW = "snow"
    private const val CAT_FOG = "fog"
    private const val CAT_THUNDER = "thunder"
    private const val CAT_UNKNOWN = "unknown"

    private fun classify(text: String): String {
        val t = text.lowercase()
        return when {
            t.contains("雷") -> CAT_THUNDER
            t.contains("雪") || t.contains("冰粒") || t.contains("霰") -> CAT_SNOW
            t.contains("雨") -> CAT_RAIN
            t.contains("雾") || t.contains("霾") || t.contains("沙") || t.contains("尘") -> CAT_FOG
            t.contains("阴") || t.contains("云") -> CAT_CLOUD
            t.contains("晴") -> CAT_CLEAR
            else -> CAT_UNKNOWN
        }
    }

    /**
     * 检测天气变化并按需推送。应在每次天气数据成功刷新后调用。
     * 静默期：同类变化 60 分钟内不重复推送。
     */
    fun detect(context: Context, data: WeatherData) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val prefs = MoyunApp.prefs
        if (!prefs.featureFlags().notification) return

        val now = data.now ?: return
        val text = now.text
        if (text.isBlank()) return
        val newCat = classify(text)
        val temp = now.temp
        val city = data.city.ifBlank { "当前位置" }

        val lastCat = prefs.lastWeatherCat
        val lastTemp = prefs.lastWeatherTemp
        val lastNotifyMs = prefs.lastChangeNotifyMs
        val nowMs = System.currentTimeMillis()
        val coolDown = 60 * 60 * 1000L  // 60分钟

        // 首次记录，不推送
        if (lastCat.isBlank()) {
            saveState(prefs, newCat, temp)
            return
        }

        var notified = false

        // 1. 雨势开始/停止
        if (newCat == CAT_RAIN && lastCat != CAT_RAIN && lastCat != CAT_THUNDER) {
            if (nowMs - lastNotifyMs > coolDown) {
                WeatherNotifier.postRainReminder(context, data)
                notified = true
            }
        }

        // 2. 降雪开始
        if (newCat == CAT_SNOW && lastCat != CAT_SNOW) {
            if (nowMs - lastNotifyMs > coolDown) {
                postSimple(
                    context, NID_CHANGE,
                    "❄️ 降雪提醒 · $city",
                    "$city 开始降雪，请注意保暖和出行安全。",
                    true
                )
                notified = true
            }
        }

        // 3. 雷暴开始
        if (newCat == CAT_THUNDER && lastCat != CAT_THUNDER) {
            if (nowMs - lastNotifyMs > coolDown) {
                postSimple(
                    context, NID_CHANGE,
                    "⛈️ 雷暴提醒 · $city",
                    "$city 出现雷暴天气，请尽量避免户外活动，注意防雷。",
                    true
                )
                notified = true
            }
        }

        // 4. 天气转晴（从降水/雷暴转晴）
        if (newCat == CAT_CLEAR && (lastCat == CAT_RAIN || lastCat == CAT_SNOW || lastCat == CAT_THUNDER)) {
            if (nowMs - lastNotifyMs > coolDown) {
                postSimple(
                    context, NID_CHANGE,
                    "🌤️ 天气转晴 · $city",
                    "$city 降水已结束，天气转晴。",
                    false
                )
                notified = true
            }
        }

        // 5. 气温骤变（≥8℃）
        if (temp != null && lastTemp != Int.MIN_VALUE) {
            val diff = temp - lastTemp
            if (kotlin.math.abs(diff) >= 8) {
                if (nowMs - lastNotifyMs > coolDown) {
                    val dir = if (diff > 0) "回升" else "下降"
                    postSimple(
                        context, NID_TEMP,
                        "🌡️ 气温骤变 · $city",
                        "$city 气温${dir}约${kotlin.math.abs(diff)}℃，当前${temp}℃，请注意增减衣物。",
                        false
                    )
                    notified = true
                }
            }
        }

        if (notified) prefs.lastChangeNotifyMs = nowMs
        saveState(prefs, newCat, temp)
    }

    private fun saveState(prefs: com.moyun.weather.dlam.data.PrefsManager, cat: String, temp: Int?) {
        prefs.lastWeatherCat = cat
        prefs.lastWeatherTemp = temp ?: Int.MIN_VALUE
    }

    private fun postSimple(
        context: Context, nid: Int,
        title: String, text: String, high: Boolean
    ) {
        val pi = android.app.PendingIntent.getActivity(
            context, 0,
            android.content.Intent(context, com.moyun.weather.dlam.MainActivity::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )
        val channel = if (high) MoyunApp.CHANNEL_ALERT_ISLAND else MoyunApp.CHANNEL_WEATHER_CHANGE
        val builder = androidx.core.app.NotificationCompat.Builder(context, channel)
            .setSmallIcon(com.moyun.weather.dlam.R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
        if (high) {
            builder.setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            builder.setDefaults(
                androidx.core.app.NotificationCompat.DEFAULT_SOUND or
                    androidx.core.app.NotificationCompat.DEFAULT_VIBRATE
            )
        }
        ContextCompat.getSystemService(context, android.app.NotificationManager::class.java)
            ?.notify(nid, builder.build())
    }
}
