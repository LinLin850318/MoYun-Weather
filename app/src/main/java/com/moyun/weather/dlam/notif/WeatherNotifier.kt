package com.moyun.weather.dlam.notif

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.alert.AlertRepository
import com.moyun.weather.dlam.data.alert.EmergencyAlert
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.ui.alert.AlertDetailActivity

object WeatherNotifier {

    private const val NID_WEATHER = 1001
    private const val NID_ALERT_BASE = 2000
    private const val NID_ISLAND_BASE = 3000

    fun postWeather(context: Context, data: WeatherData) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val now = data.now ?: return

        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = "${data.city}  ${now.temp ?: "--"}℃  ${now.text}"
        val text = buildString {
            append("体感 ${now.feelsLike ?: "--"}℃ · ${now.windDir ?: ""}${now.windScale ?: ""}")
            now.humidity?.let { append(" · 湿度 $it%") }
            data.air?.category?.takeIf { it.isNotBlank() }?.let {
                append(" · 空气$it")
            }
        }

        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_WEATHER)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .setAutoCancel(false)
            .build()
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(NID_WEATHER, n)
    }

    /**
     * 常规气象预警：蓝/黄走普通高优先级渠道；橙/红（或上岛开启时）走「紧急上岛」渠道。
     */
    fun postAlerts(context: Context, data: WeatherData) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val list = AlertRepository.fromWeatherAlerts(data.alerts)
        list.take(3).forEachIndexed { index, alert ->
            val urgent = isUrgent(alert.level) || MoyunApp.prefs.islandEnabled
            if (urgent) {
                postIslandAlert(context, alert, NID_ALERT_BASE + index)
            } else {
                val nm = ContextCompat.getSystemService(context, NotificationManager::class.java)
                val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_ALERT)
                    .setSmallIcon(R.drawable.ic_warning)
                    .setContentTitle(alert.title.ifBlank { "气象预警" })
                    .setContentText(alert.content.ifBlank { alert.level })
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText(alert.content.ifBlank { alert.level })
                    )
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .build()
                nm?.notify(NID_ALERT_BASE + index, n)
            }
        }
    }

    /**
     * 「上岛」高紧急通知：高重要性专属渠道 + Heads-up 横幅 + 锁屏可见 + 全屏意图。
     * 对齐「实况通知」APK 的做法：官方 Notification API，无厂商私域 SDK。
     */
    fun postIslandAlert(context: Context, alert: EmergencyAlert, notifyId: Int) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ContextCompat.getSystemService(context, NotificationManager::class.java) ?: return

        // 点击 / 全屏意图均跳到预警详情，PendingIntent 不可变（Android 12+ 强制）
        val detailIntent = Intent(context, AlertDetailActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlertDetailActivity.EXTRA_ALERT_ID, alert.id)
            putExtra(AlertDetailActivity.EXTRA_TITLE, alert.title)
            putExtra(AlertDetailActivity.EXTRA_LEVEL, alert.level)
            putExtra(AlertDetailActivity.EXTRA_TYPE, alert.type)
            putExtra(AlertDetailActivity.EXTRA_CONTENT, alert.content)
            putExtra(AlertDetailActivity.EXTRA_REGION, alert.region)
            putExtra(AlertDetailActivity.EXTRA_PUBLISH, alert.publishTime)
            putExtra(AlertDetailActivity.EXTRA_EXPIRE, alert.expireTime)
        }
        val contentPi = PendingIntent.getActivity(
            context, notifyId, detailIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        // 锁屏全屏唤起：用户抬手即见详情
        val fullScreenPi = PendingIntent.getActivity(
            context, notifyId + 10000, detailIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val channel = if (MoyunApp.prefs.islandEnabled) {
            MoyunApp.CHANNEL_ALERT_ISLAND
        } else {
            MoyunApp.CHANNEL_ALERT
        }

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(alert.title.ifBlank { "紧急预警" })
            .setContentText(alert.content.ifBlank { alert.level })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("【${alert.level}】${alert.region}\n${alert.content}")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(contentPi)
            .setFullScreenIntent(fullScreenPi, true)
            .setAutoCancel(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }
        nm.notify(notifyId, builder.build())
    }

    fun postIslandAlert(context: Context, alert: EmergencyAlert) {
        postIslandAlert(context, alert, NID_ISLAND_BASE + alert.id.hashCode() and 0xffff)
    }

    private fun isUrgent(level: String): Boolean =
        level.contains("红") || level.contains("橙") ||
            level.contains("I") || level.contains("II") || level.contains("地震")

    fun cancel(context: Context) {
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.cancel(NID_WEATHER)
    }
}
