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
        val action = intent.action
        // 支持标准开机、厂商快速开机、直接启动(锁屏前)、应用更新后重启
        val valid = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        if (!valid) return
        // 启动小组件后台更新服务（服务组件格式）
        try {
            context.startService(Intent(context, com.moyun.weather.dlam.ui.widget.WidgetUpdateService::class.java))
        } catch (e: Exception) {
            // 忽略启动失败
        }
        // 应用升级/开机后直接重绘现有组件：OPPO 等 ROM 可能拦截后台 Service 启动，
        // 仅依赖服务会留下旧版 RemoteViews（旧排版、底部标题、底图不一致）。
        runCatching { com.moyun.weather.dlam.ui.widget.WidgetRefresher.refreshAll(context) }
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
