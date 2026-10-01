package com.moyun.weather.dlam.notif

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R

/**
 * 前台保活服务：保证应用在后台运行，通知正常推送
 * 参考OPPO天气的常驻通知机制
 */
class WeatherKeepAliveService : Service() {

    companion object {
        // 【修复】与 WeatherLiveUpdateService 的 5001 冲突：同 id 会导致两个前台服务互相覆盖，
        // 表现为「开着保活就上不了岛 / 上了岛保活通知消失」。保活服务改用独立 id 5101。
        private const val NID_KEEPALIVE = 5101
        const val ACTION_START = "com.moyun.weather.dlam.START_KEEPALIVE"
        const val ACTION_STOP = "com.moyun.weather.dlam.STOP_KEEPALIVE"
        @Volatile var isRunning = false
            private set

        /** 请求电池优化白名单 */
        fun requestBatteryOptimization(context: android.content.Context) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                    if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
                        val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                        intent.data = android.net.Uri.parse("package:${context.packageName}")
                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }
            } catch (_: Exception) {}
        }

        fun start(context: android.content.Context) {
            try {
                val intent = Intent(context, WeatherKeepAliveService::class.java).apply {
                    action = ACTION_START
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                // 调度保活闹钟（参考实况通知）
                KeepAliveTickReceiver.schedule(context)
            } catch (_: Exception) {}
        }

        fun stop(context: android.content.Context) {
            try {
                val intent = Intent(context, WeatherKeepAliveService::class.java).apply {
                    action = ACTION_STOP
                }
                context.stopService(intent)
                KeepAliveTickReceiver.cancel(context)
            } catch (_: Exception) {}
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
                stopSelf()
                return START_NOT_STICKY
            }
        }
        // 确保startForeground一定被调用，避免RemoteServiceException
        try {
            startForeground(NID_KEEPALIVE, buildNotification())
            isRunning = true
        } catch (e: Exception) {
            // 通知构建失败时使用最简通知
            try {
                val fallback = NotificationCompat.Builder(this, MoyunApp.CHANNEL_WEATHER)
                    .setSmallIcon(R.drawable.w_cloudy)
                    .setContentTitle("墨云天气")
                    .setContentText("天气服务运行中")
                    .setOngoing(true)
                    .build()
                startForeground(NID_KEEPALIVE, fallback)
            } catch (_: Exception) {}
        }
        // 服务被杀死后自动重启
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val prefs = MoyunApp.prefs
        val summary = prefs.lastSummary.ifBlank { "天气服务运行中" }
        return NotificationCompat.Builder(this, MoyunApp.CHANNEL_WEATHER)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle("墨云天气")
            .setContentText(summary)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        // START_STICKY 会自动重启服务，无需额外广播
    }
}
