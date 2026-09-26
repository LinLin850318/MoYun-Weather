package com.moyun.weather.dlam.notif

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.moyun.weather.dlam.MoyunApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 保活闹钟唤醒接收器
 * 参考实况通知APP的KeepAliveTickReceiver方案
 * 定期唤醒检查前台服务和无障碍服务状态，被杀则重启
 */
class KeepAliveTickReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "KeepAliveTick"
        private const val ACTION_TICK = "com.moyun.weather.dlam.KEEPALIVE_TICK"
        private const val INTERVAL_MS = 5 * 60 * 1000L // 5分钟

        fun schedule(context: Context) {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intent = Intent(context, KeepAliveTickReceiver::class.java).apply {
                    action = ACTION_TICK
                }
                val pi = PendingIntent.getBroadcast(
                    context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val triggerAt = SystemClock.elapsedRealtime() + INTERVAL_MS
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                } else {
                    am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                }
                Log.d(TAG, "保活闹钟已调度，${INTERVAL_MS / 60000}分钟后触发")
            } catch (e: Exception) {
                Log.e(TAG, "调度保活闹钟失败", e)
            }
        }

        fun cancel(context: Context) {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intent = Intent(context, KeepAliveTickReceiver::class.java).apply {
                    action = ACTION_TICK
                }
                val pi = PendingIntent.getBroadcast(
                    context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.cancel(pi)
            } catch (_: Exception) {}
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TICK) return
        Log.d(TAG, "保活闹钟触发")
        val prefs = MoyunApp.prefs
        if (!prefs.keepAlive) {
            cancel(context)
            return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 检查前台服务是否存活，不存活则重启
                if (!WeatherKeepAliveService.isRunning) {
                    Log.d(TAG, "前台服务未运行，尝试重启")
                    WeatherKeepAliveService.start(context)
                }
                // 补触发每日7点天气推送（防止闹钟被厂商清理漏发）
                try { DailyWeatherReceiver.checkAndSendIfDue(context) } catch (_: Exception) {}
                // 地震预警后台监控（上岛+普通+悬浮窗）
                try { EarthquakeMonitor.checkOnce(context) } catch (_: Exception) {}
                // 重新调度下一次闹钟
                schedule(context)
            } catch (e: Exception) {
                Log.e(TAG, "保活闹钟处理失败", e)
            } finally {
                pending.finish()
            }
        }
    }
}
