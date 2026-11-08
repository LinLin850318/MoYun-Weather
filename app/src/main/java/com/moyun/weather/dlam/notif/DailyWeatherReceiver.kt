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
import com.moyun.weather.dlam.notify.IslandNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 每日7点天气推送接收器
 * 参考OPPO天气的每日早安天气播报。
 *
 * 可靠性策略：
 *  - 主闹钟使用 [AlarmManager.setAlarmClock]：无需 SCHEDULE_EXACT_ALARM 授权，
 *    在 Doze/待机及各厂商 ROM 上均为最高优先级、准点触发；
 *  - 保活心跳（[KeepAliveTickReceiver]）每 5 分钟调用 [checkAndSendIfDue] 补触发，
 *    防止极端情况下闹钟被厂商清理而漏发；
 *  - 以 lastDailyPushDate 去重，每天仅推送一次。
 */
class DailyWeatherReceiver : BroadcastReceiver() {

    companion object {
        private const val NID_DAILY = 6001
        private const val REQUEST_CODE = 7001
        private const val ACTION = "com.moyun.weather.dlam.DAILY_WEATHER"
        private const val TARGET_HOUR = 7

        private fun dateTag(ts: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts))

        private fun alarmIntent(context: Context): PendingIntent {
            val intent = Intent(context, DailyWeatherReceiver::class.java).apply { action = ACTION }
            return PendingIntent.getBroadcast(
                context, REQUEST_CODE, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        /** 今日/次日 7:00 的触发时间 */
        private fun nextTrigger(): Long {
            val c = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, TARGET_HOUR)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            return c.timeInMillis
        }

        /** 调度每日7点提醒（setAlarmClock，最可靠） */
        fun schedule(context: Context) {
            val prefs = MoyunApp.prefs
            if (!prefs.dailyNotify) {
                cancel(context)
                return
            }
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = alarmIntent(context)
            val triggerAt = nextTrigger()
            val showPi = PendingIntent.getActivity(
                context, 7002,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            try {
                // setAlarmClock 无需精确闹钟权限，Doze 下准点、优先级最高
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
            } catch (_: Exception) {
                try {
                    if (am.canScheduleExactAlarms()) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    } else {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    }
                } catch (_: Exception) {
                    am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            }
        }

        /** 取消每日提醒 */
        fun cancel(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(alarmIntent(context))
        }

        /**
         * 补触发：保活心跳定期调用。
         * 若已过当日 7:00 且今日尚未推送，则立即补发。
         */
        fun checkAndSendIfDue(context: Context) {
            val prefs = MoyunApp.prefs
            if (!prefs.dailyNotify) return
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val today = dateTag()
            if (hour >= TARGET_HOUR && prefs.lastDailyPushDate != today) {
                sendNow(context)
            }
            schedule(context)
        }

        /** 组装并发送每日天气通知（上岛+普通双通道） */
        private fun postDailyWeather(
            context: Context, city: String,
            temp: String?, weatherText: String?,
            maxTemp: String?, minTemp: String?
        ) {
            val rangePart = if (maxTemp != null && minTemp != null) "今日 $minTemp°~$maxTemp°" else ""
            val curPart = temp?.let { "当前 $it°" } ?: ""
            val glow = glowAdvice(context, weatherText)
            val tip = listOf(curPart, rangePart).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { "点击查看今日天气详情" } +
                "\n" + (glow?.let { "朝霞 ${it.morningWindow}（${it.morningScore}%）· 晚霞 ${it.eveningWindow}（${it.eveningScore}%）" } ?: "")
            IslandNotificationHelper.sendDaily(
                context, city, weatherText ?: "",
                temp?.let { "${it}°" } ?: "", tip, NID_DAILY
            )
        }

        private fun glowAdvice(context: Context, weather: String?): com.moyun.weather.dlam.data.astro.DailyBriefing.GlowAdvice? =
            runCatching {
                val point = com.moyun.weather.dlam.location.LocationHelper.lastPoint(context)
                com.moyun.weather.dlam.data.astro.DailyBriefing.glowAdvice(
                    point?.lat ?: 45.0, point?.lng ?: 126.6, weather
                )
            }.getOrNull()

        private fun headline(context: Context, weather: String?, city: String): String =
            com.moyun.weather.dlam.data.astro.DailyBriefing.headline(context, weather, city)

        /** 立即执行一次推送（异步） */
        private fun sendNow(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                var posted = false
                try {
                    val data = WeatherRepository.load(appContext)
                    val now = data.now
                    val city = data.city.ifBlank { "当前位置" }
                    val today = data.daily.firstOrNull()
                    postDailyWeather(
                        appContext, city,
                        now?.temp?.toString(), now?.text ?: "",
                        today?.tempMax?.toString(), today?.tempMin?.toString()
                    )
                    posted = true
                } catch (_: Exception) {
                    val summary = MoyunApp.prefs.lastSummary
                    if (summary.isNotBlank()) {
                        postDailyWeather(appContext, summary, null, null, null, null)
                        posted = true
                    }
                }
                if (posted) MoyunApp.prefs.lastDailyPushDate = dateTag()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = MoyunApp.prefs
        if (!prefs.dailyNotify) {
            schedule(context)
            return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = WeatherRepository.load(context)
                val now = data.now
                val city = data.city.ifBlank { "当前位置" }
                val today = data.daily.firstOrNull()
                postDailyWeather(
                    context, city,
                    now?.temp?.toString(), now?.text ?: "",
                    today?.tempMax?.toString(), today?.tempMin?.toString()
                )
                MoyunApp.prefs.lastDailyPushDate = dateTag()
            } catch (_: Exception) {
                val summary = prefs.lastSummary
                if (summary.isNotBlank()) {
                    postDailyWeather(context, summary, null, null, null, null)
                    MoyunApp.prefs.lastDailyPushDate = dateTag()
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
        val title = headline(context, weather, city) +
            if (temp != null) " · $city ${temp}℃" else " · $city"
        val glow = glowAdvice(context, weather)
        val text = buildString {
            if (tempMax != null && tempMin != null) {
                append("今日 $tempMin°~$tempMax°")
            }
            glow?.let {
                append(" · 朝霞 ${it.morningWindow} ${it.morningScore}%")
                append(" · 晚霞 ${it.eveningWindow} ${it.eveningScore}%")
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
