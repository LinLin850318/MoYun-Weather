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
        /** 把气象条件翻译成一条可执行的建议。 */
    private fun actionAdvice(weather: String?, max: String?, min: String?): String {
        val w = weather.orEmpty()
        val hi = max?.toIntOrNull()
        val lo = min?.toIntOrNull()
        return when {
            w.contains("雨") || w.contains("雷") -> "带伞，尽量避免露天长时停留"
            w.contains("雪") -> "路面易滑，穿防滑鞋并提前出门"
            w.contains("雾") || w.contains("霾") -> "能见度低，骑行与驾驶都放慢"
            w.contains("沙") || w.contains("尘") -> "关窗，外出戴口罩"
            hi != null && hi >= 33 -> "高温，避开正午户外活动，多补水"
            lo != null && lo <= 2 -> "低温，注意手脚保暖"
            hi != null && hi >= 26 -> "穿轻薄透气衣物，注意防晒"
            else -> "温差适中，按日常节奏安排"
        }
    }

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
                temp?.let { "${it}°" } ?: "", tip, NID_DAILY,
                headline(context, weatherText, city)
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
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 10 -> "早安"
            hour < 14 -> "午间"
            hour < 19 -> "下午"
            else -> "晚间"
        }
        // 文案按天轮换：同一天内保持稳定，不同天不重复；天气/城市相同也有差异
        val tips = arrayOf(
            "记得看一次天空，今天的光线值得停一秒",
            "出门前留三分钟，检查雨具与外套",
            "把今天最要紧的一件事安排在精力最好的时段",
            "午后若闷热，优先补水而不是冰饮",
            "回家路上抬头看看，晚霞常常藏在云缝里",
            "睡前看一眼明天的天气，提前决定穿着",
            "桌面可以换成今天的天空颜色，换个心情"
        )
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val tip = tips[dayIndex % tips.size]
        val action = actionAdvice(weather, tempMax, tempMin)
        val title = "$greeting · " + headline(context, weather, city) +
            if (temp != null) " · $city ${temp}℃" else " · $city"
        val glow = glowAdvice(context, weather)
        val text = buildString {
            if (tempMax != null && tempMin != null) {
                append("今日 $tempMin°~$tempMax°")
            }
            if (action.isNotBlank()) {
                append(" · ").append(action)
            }
            glow?.let {
                append(" · 朝霞 ${it.morningWindow} ${it.morningScore}%")
                append(" · 晚霞 ${it.eveningWindow} ${it.eveningScore}%")
            }
            append(" · ").append(tip)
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
