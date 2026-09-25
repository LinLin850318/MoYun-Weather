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
        private const val NID_KEEPALIVE = 5001
        const val ACTION_START = "com.moyun.weather.dlam.START_KEEPALIVE"
        const val ACTION_STOP = "com.moyun.weather.dlam.STOP_KEEPALIVE"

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
            } catch (_: Exception) {}
        }

        fun stop(context: android.content.Context) {
            try {
                val intent = Intent(context, WeatherKeepAliveService::class.java).apply {
                    action = ACTION_STOP
                }
                context.stopService(intent)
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
        // START_STICKY 会自动重启服务，无需额外广播
    }
}
