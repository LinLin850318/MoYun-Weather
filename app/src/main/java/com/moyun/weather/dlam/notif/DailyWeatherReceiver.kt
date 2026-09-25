package com.moyun.weather.dlam.notif

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.WeatherRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * 每日7点天气推送接收器
 * 参考OPPO天气的每日早安天气播报
 */
class DailyWeatherReceiver : BroadcastReceiver() {

    companion object {
        private const val NID_DAILY = 6001
        private const val REQUEST_CODE = 7001

        /** 调度每日7点提醒 */
        fun schedule(context: Context) {
            val prefs = MoyunApp.prefs
            if (!prefs.dailyNotify) {
                cancel(context)
                return
            }
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyWeatherReceiver::class.java).apply {
                action = "com.moyun.weather.dlam.DAILY_WEATHER"
            }
            val pi = PendingIntent.getBroadcast(
                context, REQUEST_CODE, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            // 设置为每天7点
            val calendar = Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis()
                set(Calendar.HOUR_OF_DAY, 7)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                // 如果今天7点已过，设为明天
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    am.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pi
                    )
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pi)
                }
            } catch (_: Exception) {
                am.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pi)
            }
        }

        /** 取消每日提醒 */
        fun cancel(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyWeatherReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context, REQUEST_CODE, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            am.cancel(pi)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = MoyunApp.prefs
        if (!prefs.dailyNotify) {
            schedule(context)
            return
        }

        // 使用 goAsync 保证异步操作完成前进程不被杀死
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = WeatherRepository.load(context)
                val now = data.now
                val city = data.city.ifBlank { "当前位置" }
                val temp = now?.temp
                val weather = now?.text ?: ""
                val today = data.daily.firstOrNull()
                postDailyWeather(
                    context, city,
                    temp?.toString(), weather,
                    today?.tempMax?.toString(),
                    today?.tempMin?.toString()
                )
            } catch (_: Exception) {
                // 获取失败，使用缓存
                val summary = prefs.lastSummary
                if (summary.isNotBlank()) {
                    postDailyWeather(context, summary, null, null, null, null)
                }
            } finally {
                pending.finish()
            }
        }

        // 重新调度下一天
        schedule(context)
    }

    private fun postDailyWeather(
        context: Context,
        city: String,
        temp: String?,
        weather: String?,
        tempMax: String?,
        tempMin: String?
    ) {
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = if (temp != null) {
            "早安 · $city ${temp}℃ $weather"
        } else {
            "早安 · $city"
        }
        val text = buildString {
            if (tempMax != null && tempMin != null) {
                append("今日 $tempMin°~$tempMax°")
            }
            append(" · 点击查看详情")
        }
        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_WEATHER)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(NID_DAILY, n)
    }
}
