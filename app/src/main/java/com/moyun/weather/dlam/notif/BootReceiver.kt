package com.moyun.weather.dlam.notif

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        // 启动小组件后台更新服务（服务组件格式）
        try {
            context.startService(Intent(context, com.moyun.weather.dlam.ui.widget.WidgetUpdateService::class.java))
        } catch (e: Exception) {
            // 忽略启动失败
        }
        val prefs = MoyunApp.prefs
        // 开机启动保活服务
        if (prefs.keepAlive) {
            WeatherKeepAliveService.start(context)
        }
        // 开机重新调度每日7点天气推送
        DailyWeatherReceiver.schedule(context)
        if (!prefs.featureFlags().notification) return
        val summary = prefs.lastSummary
        if (summary.isBlank()) return
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, com.moyun.weather.dlam.MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_WEATHER)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(summary)
            .setContentText("墨云天气")
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(1001, n)
    }
}
