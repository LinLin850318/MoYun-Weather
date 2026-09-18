package com.moyun.weather.dlam.notif

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.util.WeatherUtils

object WeatherNotifier {

    private const val NID_WEATHER = 1001
    private const val NID_ALERT_BASE = 2000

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

    fun postAlerts(context: Context, data: WeatherData) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ContextCompat.getSystemService(context, NotificationManager::class.java)
        data.alerts.take(3).forEachIndexed { index, alert ->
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

    fun cancel(context: Context) {
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.cancel(NID_WEATHER)
    }
}
