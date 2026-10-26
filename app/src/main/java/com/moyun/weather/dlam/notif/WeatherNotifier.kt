package com.moyun.weather.dlam.notif

import android.Manifest
import android.app.Notification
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
    private const val NID_FAVORITE_BASE = 4000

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
        // 安卓实时活动（Android 16+ Live Update / ProgressStyle）：在支持的设备上
        // 把天气通知升级为可实时更新的进度卡片（实时活动样式）。
        // 所有调用包裹在 try/catch：API<36 或 OEM 不支持时静默降级为普通通知。
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(NID_WEATHER, enrichLiveUpdate(n, context, R.drawable.w_cloudy, colorFor(now.text), 0.5f))
    }

    /**
     * 给通知附加安卓实时活动（Live Update / ProgressStyle）卡片样式。
     * 仅 Android 16(Baklava, API 36) 及以上生效；其余情况原样返回。
     * 采用反射构造 ProgressStyle（避免对高版本 API 的直接编译依赖，低版本不引用）。
     */
    private fun enrichLiveUpdate(
        base: Notification,
        context: Context,
        iconRes: Int,
        color: Int,
        fraction: Float
    ): Notification {
        if (Build.VERSION.SDK_INT < 36) return base
        return try {
            val clsN = Class.forName("android.app.Notification")
            val clsPS = Class.forName("android.app.Notification\$ProgressStyle")
            val clsSeg = Class.forName("android.app.Notification\$ProgressStyle\$Segment")
            val ps = clsPS.getDeclaredConstructor().newInstance()
            val icon = android.graphics.drawable.Icon.createWithResource(context, iconRes)
            clsPS.getMethod("setProgressTrackerIcon", android.graphics.drawable.Icon::class.java)
                .invoke(ps, icon)
            clsPS.getMethod("setColor", Int::class.javaPrimitiveType).invoke(ps, color)
            val segCtor = clsSeg.getDeclaredConstructor(Float::class.javaPrimitiveType)
            fun seg(frac: Float, c: Int): Any {
                val s = segCtor.newInstance(frac)
                clsSeg.getMethod("setColor", Int::class.javaPrimitiveType).invoke(s, c)
                return s
            }
            clsPS.getMethod("addSegment", clsSeg)
                .invoke(ps, seg(0.06f, color))
            clsPS.getMethod("addSegment", clsSeg)
                .invoke(ps, seg(fraction.coerceIn(0f, 0.94f), color))
            clsPS.getMethod("addSegment", clsSeg)
                .invoke(ps, seg(0.0f, 0x33000000))
            clsN.getField("style").set(base, ps)
            base
        } catch (_: Throwable) {
            base
        }
    }

    private fun colorFor(text: String?): Int {
        // 按天气类型给实时活动进度条一个主色（蓝/灰/黄等），与天气图标语义一致
        return when {
            text == null -> 0xFF1E88E5.toInt()
            text.contains("晴") -> 0xFFFDD835.toInt()
            text.contains("雨") || text.contains("雪") || text.contains("雷") -> 0xFF1E88E5.toInt()
            text.contains("雾") || text.contains("霾") || text.contains("阴") -> 0xFF9BA0A8.toInt()
            else -> 0xFF1E88E5.toInt()
        }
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
     * 特别关注城市的预警通知：独立通知 id 段（按城市名取模），避免与当前城市预警相互覆盖。
     * 标题前缀城市名，24 小时后自动消失。
     */
    fun postFavoriteAlert(
        context: Context,
        cityName: String,
        title: String,
        level: String,
        content: String
    ) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val nid = NID_FAVORITE_BASE + (cityName.hashCode() and 0x7FFFFFFF) % 200
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, nid, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val head = "【$cityName】${title.ifBlank { "气象预警" }}"
        val body = "$level ${content.ifBlank { "" }}".trim()
        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(head)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$head\n$body"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setTimeoutAfter(86400000L)
            .build()
        ContextCompat.getSystemService(context, NotificationManager::class.java)?.notify(nid, n)
    }

    /**
     * 「上岛」高紧急预警通知。
     *
     * 真实配置来自对 ColorOS 天气（com.coloros.weather2，WarnReminder / PushChannelManager /
     * NotificationUtils）的反编译，逐条对齐：
     *  - 渠道 importance=4(IMPORTANCE_HIGH)，setLockscreenVisibility(1)=PUBLIC；
     *    ColorOS 实际渠道名 "oppo.oplus.weather.remind_info" / WARN "oppo.oplus.weather.warnWeather"。
     *  - Notification.Builder(...).setCategory("msg")、setSmallIcon、标题="城市 预警标题"、
     *    .setAutoCancel(true)、.setTimeoutAfter(86400000L=24h)、BigTextStyle。
     *  - PendingIntent flag=201326592 = FLAG_IMMUTABLE|FLAG_UPDATE_CURRENT（与反编译一致）。
     *  - 去重：notify id 取 (标题+后缀).hashCode()，同日不重复弹。
     *
     * 本应用在其基础上的公开 API 增强（ColorOS 原版未做）：
     *  setColor(等级色)、setFullScreenIntent(锁屏全屏)、声音/振动。ColorOS 的「流体云/胶囊」
     *  由系统在高优先级 heads-up 通知到达时自动呈现，应用侧无公开 extras 可直接打开；
     *  它另发给系统的 com.coloros.remoteguardservice 私有广播（action
     *  rgs.intent.aciton.WEATHER_WARNING_NOTIFY，extras city_code/city_name/warning_msg）
     *  需系统签名，第三方应用无法发送，故不移植（见 sendWeatherWarningNotifyBroadcast）。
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
        val piFlags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT // =201326592 对齐 ColorOS
        val contentPi = PendingIntent.getActivity(
            context, notifyId, detailIntent, piFlags
        )
        // 锁屏全屏唤起（我们的增强；ColorOS 原版未用 fullScreenIntent）
        val fullScreenPi = PendingIntent.getActivity(
            context, notifyId + 10000, detailIntent, piFlags
        )

        val channel = if (MoyunApp.prefs.islandEnabled) {
            MoyunApp.CHANNEL_ALERT_ISLAND
        } else {
            MoyunApp.CHANNEL_ALERT
        }

        // 对齐 ColorOS：标题 = "区域 标题"
        val title = listOf(alert.region, alert.title).filter { it.isNotBlank() }
            .joinToString(" ").ifBlank { "紧急预警" }

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(title)
            .setContentText(alert.content.ifBlank { alert.level })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("【${alert.level}】${alert.region}\n${alert.content}")
            )
            // ColorOS 反编译用 setCategory("msg")，对齐之
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            // 我们的增强：按预警等级着色
            .setColor(levelColor(alert.level))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(contentPi)
            .setFullScreenIntent(fullScreenPi, true)
            .setAutoCancel(true)
            // 对齐 ColorOS：24 小时后自动移除
            .setTimeoutAfter(24 * 60 * 60 * 1000L)
            .setShowWhen(true)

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

    /** 预警等级配色（蓝/黄/橙/红），对齐气象预警信号色阶 */
    private fun levelColor(level: String): Int = when {
        level.contains("红") || level.contains("I") -> 0xFFE53935.toInt()
        level.contains("橙") || level.contains("II") -> 0xFFFB8C00.toInt()
        level.contains("黄") || level.contains("III") -> 0xFFF9A825.toInt()
        level.contains("紫") -> 0xFF8E24AA.toInt()
        else -> 0xFF1E88E5.toInt()
    }

    /**
     * 通过 Android Live Update 实时更新通道发送通知。
     * 支持高频次更新的持续通知，用于实时天气数据、灾害预警进展、台风路径等动态信息。
     *
     * 实现方式：
     * - ongoing=true 时通过 WeatherLiveUpdateService 前台服务维持（适配系统 Live Update/通知提升）
     * - ongoing=false 时直接发送高优先级通知
     *
     * @param notificationId 通知 ID（相同 ID 会更新而非新建）
     * @param ongoing 是否为持续通知（true 则不可滑动清除，走前台服务）
     */
    fun postLiveUpdate(
        context: Context,
        notificationId: Int,
        title: String,
        text: String,
        ongoing: Boolean = false
    ) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        if (ongoing) {
            // 持续通知走前台服务，适配 Android Live Update / 通知提升通道
            WeatherLiveUpdateService.start(context, title, text)
            return
        }
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(context, MoyunApp.CHANNEL_LIVE_UPDATE)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(notificationId, builder.build())
    }

    /** 停止 Live Update 前台服务 */
    fun stopLiveUpdate(context: Context) {
        WeatherLiveUpdateService.stop(context)
    }

    fun cancel(context: Context) {
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.cancel(NID_WEATHER)
    }

    // ==================== 墨迹天气风格通知 ====================

    private const val NID_DAILY_BRIEFING = 4001
    private const val NID_RAIN_REMINDER = 4002
    private const val NID_EARTHQUAKE_WARNING = 4003
    private const val NID_TEMP_CHANGE = 4004

    /**
     * 每日天气简报（墨迹风格）
     * 早晨推送：今日天气概览 + 穿衣建议 + 出行提醒
     */
    fun postDailyBriefing(context: Context, data: WeatherData) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val now = data.now ?: return
        val today = data.daily.firstOrNull()

        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = "${data.city}今日天气：${now.temp ?: "--"}℃ ${now.text}"
        val text = buildString {
            today?.let {
                append("${it.tempMin ?: "--"}°~${it.tempMax ?: "--"}°")
                append(" · ${it.dayText}转${it.nightText}")
            }
            now.feelsLike?.let { append(" · 体感${it}°") }
            data.air?.category?.takeIf { it.isNotBlank() }?.let { append(" · 空气$it") }
            data.minutely?.summary?.takeIf { it.isNotBlank() }?.let { append("\n$it") }
        }

        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_WEATHER)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(NID_DAILY_BRIEFING, n)
    }

    /**
     * 降雨/降雪提醒（墨迹风格）
     * 当分钟级降水或小时预报有雨时推送
     */
    fun postRainReminder(context: Context, data: WeatherData) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val minutely = data.minutely
        val hourlyRain = data.hourly.firstOrNull { it.precipProb ?: 0 >= 50 }

        val title: String
        val text: String
        if (minutely != null && minutely.intensity.any { it > 0 }) {
            title = "${data.city}即将下雨"
            text = minutely.description.ifBlank { minutely.summary.ifBlank { "未来两小时有降水，请携带雨具" } }
        } else if (hourlyRain != null) {
            title = "${data.city}${hourlyRain.time}有雨"
            text = "降水概率${hourlyRain.precipProb ?: 0}%，${hourlyRain.text}，建议携带雨具"
        } else {
            return
        }

        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_ALERT)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(NID_RAIN_REMINDER, n)
    }

    /**
     * 地震预警通知（墨迹风格）
     * 地震波到达前推送倒计时预警
     */
    fun postEarthquakeWarning(
        context: Context,
        city: String,
        magnitude: Double,
        distanceKm: Double,
        secondsToArrival: Int,
        epicenter: String
    ) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val fullScreenPi = PendingIntent.getActivity(
            context, 1, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = "🚨 地震预警：M$magnitude 地震"
        val text = "地震波${secondsToArrival}秒后到达${city}\n震中：$epicenter，距您${distanceKm.toInt()}km\n请立即避险！"

        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_EARTHQUAKE)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setFullScreenIntent(fullScreenPi, true)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFFE53935.toInt())
            .setTimeoutAfter(5 * 60 * 1000L)
            .build()
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(NID_EARTHQUAKE_WARNING, n)
    }

    /**
     * 气温变化提醒（墨迹风格）
     * 当今日气温与昨日差异较大时推送
     */
    fun postTemperatureChange(
        context: Context,
        city: String,
        todayMax: Int,
        yesterdayMax: Int,
        todayMin: Int,
        yesterdayMin: Int
    ) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val diff = todayMax - yesterdayMax
        if (kotlin.math.abs(diff) < 5) return

        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val direction = if (diff > 0) "升温" else "降温"
        val title = "${city}气温${direction}${kotlin.math.abs(diff)}°"
        val text = "今日${todayMin}°~${todayMax}°，昨日${yesterdayMin}°~${yesterdayMax}°\n请注意${if (diff > 0) "减衣" else "添衣"}"

        val n = NotificationCompat.Builder(context, MoyunApp.CHANNEL_WEATHER)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(NID_TEMP_CHANGE, n)
    }
}
