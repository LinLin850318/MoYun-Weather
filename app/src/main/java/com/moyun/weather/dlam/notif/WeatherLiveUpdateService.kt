package com.moyun.weather.dlam.notif

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.notify.IslandNotificationHelper

/**
 * Android Live Update 实时更新前台服务。
 *
 * 参考实况通知/ LiveLyric 的实现：
 * - POST_PROMOTED_NOTIFICATIONS 权限 + FOREGROUND_SERVICE_SPECIAL_USE
 * - foregroundServiceType="specialUse" + PROPERTY_SPECIAL_USE_FGS_SUBTYPE
 * - 通知渠道 IMPORTANCE_HIGH + ongoing + onlyAlertOnce
 * - 用户需在系统设置中开启「通知提升」(APP_NOTIFICATION_PROMOTION_SETTINGS)
 *
 * 该服务维持实时天气/预警通知，支持高频次更新内容（Live Update 通道）。
 */
class WeatherLiveUpdateService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 5001
        private const val ACTION_START = "com.moyun.weather.dlam.START_LIVE_UPDATE"
        private const val ACTION_STOP = "com.moyun.weather.dlam.STOP_LIVE_UPDATE"
        private const val ACTION_UPDATE = "com.moyun.weather.dlam.UPDATE_LIVE_UPDATE"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TEXT = "text"

        /** 启动 Live Update 前台服务并显示初始通知 */
        fun start(context: Context, title: String, text: String) {
            val intent = Intent(context, WeatherLiveUpdateService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_TEXT, text)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** 更新当前 Live Update 通知内容 */
        fun update(context: Context, title: String, text: String) {
            val intent = Intent(context, WeatherLiveUpdateService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_TEXT, text)
            }
            context.startService(intent)
        }

        /** 停止 Live Update 前台服务 */
        fun stop(context: Context) {
            val intent = Intent(context, WeatherLiveUpdateService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        /** 检查是否已开启通知提升权限（Live Update 必需） */
        fun isPromotionEnabled(context: Context): Boolean {
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                return true // Android 14 以下无此限制
            }
            val nm = context.getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
            return nm.areNotificationsPaused().not() &&
                    (context.checkSelfPermission("android.permission.POST_PROMOTED_NOTIFICATIONS") ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED)
        }

        /** 打开系统「通知提升」设置页 */
        fun openPromotionSettings(context: Context) {
            runCatching {
                val intent = Intent("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS").apply {
                    putExtra("android.provider.extra.APP_PACKAGE", context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.getOrElse {
                // 回退到应用通知设置
                val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "墨云天气"
                val text = intent.getStringExtra(EXTRA_TEXT) ?: "实时天气更新中…"
                startForeground(NOTIFICATION_ID, buildNotification(title, text))
            }
            ACTION_UPDATE -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "墨云天气"
                val text = intent.getStringExtra(EXTRA_TEXT) ?: "实时天气更新中…"
                val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification(title, text))
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun buildNotification(title: String, text: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(this, MoyunApp.CHANNEL_LIVE_UPDATE)
            .setSmallIcon(R.drawable.w_cloudy)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .setAutoCancel(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        // ===== 天气卡片（上岛/通知栏富卡片）：图标 + 城市 + 温度 + 天气 + 区间 + AQI =====
        runCatching {
            val snap = com.moyun.weather.dlam.ui.widget.WidgetData.snapshot(this)
            val card = RemoteViews(packageName, R.layout.notif_weather_card)
            card.setTextViewText(R.id.n_city, snap.city.ifBlank { "我的位置" })
            card.setTextViewText(R.id.n_temp, "${snap.temp}°")
            card.setTextViewText(R.id.n_text, snap.text)
            card.setTextViewText(R.id.n_range, snap.range.ifBlank { "--" })
            card.setTextViewText(
                R.id.n_aqi,
                if (snap.aqi.isNotBlank()) "AQI ${snap.aqi}" else ""
            )
            card.setImageViewResource(
                R.id.n_icon,
                when {
                    snap.text.contains("雷") -> R.drawable.w_thunder
                    snap.text.contains("雪") -> R.drawable.w_snow
                    snap.text.contains("雨") -> R.drawable.w_rain
                    snap.text.contains("雾") || snap.text.contains("霾") -> R.drawable.w_fog
                    snap.text.contains("阴") -> R.drawable.w_overcast
                    snap.text.contains("云") -> R.drawable.w_cloudy
                    else -> R.drawable.w_clear
                }
            )
            builder.setCustomContentView(card)
            builder.setCustomBigContentView(card)
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
        }.onFailure { /* 快照缺失时回退文本样式，不阻断通知 */ }

        // ===== 全厂商 Live Update / 实时活动 元数据 =====
        // 标准Android Live Update (Android 14+)
        builder.extras.putBoolean("android.liveUpdate", true)
        builder.extras.putString("android.liveUpdate.type", "weather")

        // OPPO/一加/真我/ColorOS 流体云/实时通知
        builder.extras.putString("com.oplus.liveupdate.type", "weather")
        builder.extras.putBoolean("com.oplus.liveupdate.enable", true)

        // vivo/iQOO/OriginOS 原子通知
        builder.extras.putString("com.vivo.atomnotification.type", "weather")
        builder.extras.putBoolean("com.vivo.liveupdate.enable", true)

        // 小米/红米/澎湃OS 实时活动/通知
        builder.extras.putString("com.miui.liveupdate.type", "weather")
        builder.extras.putBoolean("com.miui.liveupdate.enable", true)

        // 荣耀/MagicOS 实时通知
        builder.extras.putString("com.hihonor.liveupdate.type", "weather")
        builder.extras.putBoolean("com.hihonor.liveupdate.enable", true)

        // 华为/EMUI 实时通知
        builder.extras.putString("com.huawei.liveupdate.type", "weather")
        builder.extras.putBoolean("com.huawei.liveupdate.enable", true)

        // 三星/One UI 实时通知
        builder.extras.putString("com.samsung.liveupdate.type", "weather")
        builder.extras.putBoolean("com.samsung.liveupdate.enable", true)

        // 谷歌/Pixel Live Update
        builder.extras.putString("com.google.liveupdate.type", "weather")

        // 【修复"有通道无上岛卡片"】：实时更新通知此前只写了上面的通用回退键，
        // 缺 ColorOS 流体云真正读取的 oplus_fluidcloud_*、小米 miui_superisland_*、
        // vivo vivo_atomnotification_*、荣耀 honor_capsule_*、华为 huawei_dynamicisland_*、
        // 三星 samsung_island_* 等字段，被厂商服务判为字段不全而直接丢弃 → 有通知无卡片。
        // 统一复用 IslandNotificationHelper 的全量厂商上岛元数据，确保卡片资格。
        IslandNotificationHelper.applyIslandExtras(builder, title, text, "weather")

        return builder.build()
    }
}
