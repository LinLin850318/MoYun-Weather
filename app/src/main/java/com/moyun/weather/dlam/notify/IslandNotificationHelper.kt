package com.moyun.weather.dlam.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

/**
 * 各厂商通知上岛辅助类
 * 支持：OPPO流体云、小米超级岛、vivo原子通知、荣耀胶囊、华为灵动岛、三星通知岛
 * 天气预警和天气预报通知自动适配各厂商上岛样式
 */
object IslandNotificationHelper {

    const val CHANNEL_WEATHER_ALERT = "weather_alert"
    const val CHANNEL_WEATHER_DAILY = "weather_daily"
    const val CHANNEL_WEATHER_LIVE = "weather_live"
    const val CHANNEL_EARTHQUAKE = "moyun_earthquake_v3"

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 天气预警通道（高优先级，支持上岛）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alertChannel = NotificationChannel(
                CHANNEL_WEATHER_ALERT, "天气预警", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "气象灾害预警通知，支持各厂商灵动岛/流体云显示"
                enableVibration(true)
                enableLights(true)
            }
            nm.createNotificationChannel(alertChannel)

            // 每日天气通道
            val dailyChannel = NotificationChannel(
                CHANNEL_WEATHER_DAILY, "每日天气", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "每日天气预报通知"
                enableVibration(false)
            }
            nm.createNotificationChannel(dailyChannel)

            // 实况天气通道（低优先级）
            val liveChannel = NotificationChannel(
                CHANNEL_WEATHER_LIVE, "实况天气", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "实时天气实况通知"
            }
            nm.createNotificationChannel(liveChannel)

            // 地震预警专用通道（最高优先级：警报音 + 振动 + 绕过勿扰 + 锁屏公开）
            val eqChannel = NotificationChannel(
                CHANNEL_EARTHQUAKE, "地震预警", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "地震预警，最高优先级，含警报音、振动与全屏提醒"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 900)
                enableLights(true)
                lightColor = 0xFFFF0000.toInt()
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                // 显式使用系统警报音，避免默认通知音在勿扰/静音下不响
                runCatching {
                    val alarmUri = android.media.RingtoneManager.getDefaultUri(
                        android.media.RingtoneManager.TYPE_ALARM
                    )
                    if (alarmUri != null) setSound(
                        alarmUri,
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                // 绕过勿扰，确保紧急地震预警在静音/勿扰下仍可提醒
                runCatching { setBypassDnd(true) }
            }
            nm.createNotificationChannel(eqChannel)
        }
        initialized = true
    }

    /**
     * 构建支持上岛的天气预警通知
     */
    fun buildAlertNotification(
        context: Context,
        title: String,
        content: String,
        alertLevel: String = "蓝色"
    ): Notification {
        init(context)
        val color = when (alertLevel) {
            "红色" -> 0xFFE53935.toInt()
            "橙色" -> 0xFFFB8C00.toInt()
            "黄色" -> 0xFFFDD835.toInt()
            "蓝色" -> 0xFF1E88E5.toInt()
            else -> 0xFF1E88E5.toInt()
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_WEATHER_ALERT)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(content)
            // 【修复"仅有接口无卡片不能上岛"】厂商流体云/灵动岛只对"信息完整的通知卡片"生效：
            // 只塞 extras 而没有富内容卡片时，厂商服务会直接丢弃。这里补齐：
            // BigTextStyle 长文本卡片 + 点击内容意图 + 高优先级全屏意图，让卡片具备上岛资格。
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(content).setBigContentTitle(title))
            .setContentIntent(android.app.PendingIntent.getActivity(
                context, 2001,
                android.content.Intent(context,
                    com.moyun.weather.dlam.MainActivity::class.java)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
            ))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(color)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_SOUND)

        // 应用各厂商上岛Extras
        applyIslandExtras(builder, title, content, "alert")

        return builder.build()
    }

    /**
     * 构建支持上岛的每日天气通知
     */
    fun buildDailyNotification(
        context: Context,
        city: String,
        weather: String,
        temp: String,
        tip: String
    ): Notification {
        init(context)
        val title = "$city · $weather $temp"
        val builder = NotificationCompat.Builder(context, CHANNEL_WEATHER_DAILY)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle(title)
            .setContentText(tip)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)

        applyIslandExtras(builder, title, tip, "daily")
        return builder.build()
    }

    /**
     * 应用各厂商上岛Extras
     */
    private fun applyIslandExtras(
        builder: NotificationCompat.Builder,
        title: String,
        content: String,
        type: String
    ) {
        val brand = Build.BRAND.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()

        when {
            // OPPO/一加/真我 流体云
            brand.contains("oppo") || brand.contains("oneplus") || brand.contains("realme") -> {
                builder.extras.putString("oplus_fluidcloud_title", title)
                builder.extras.putString("oplus_fluidcloud_content", content)
                builder.extras.putString("oplus_fluidcloud_type", type)
                builder.extras.putBoolean("oplus_fluidcloud_enable", true)
            }
            // 小米/红米/POCO 超级岛
            brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") -> {
                builder.extras.putString("miui_superisland_title", title)
                builder.extras.putString("miui_superisland_content", content)
                builder.extras.putString("miui_superisland_category", "weather")
                builder.extras.putBoolean("miui_superisland_enable", true)
            }
            // vivo/iQOO 原子通知
            brand.contains("vivo") || brand.contains("iqoo") -> {
                builder.extras.putString("vivo_atomnotification_title", title)
                builder.extras.putString("vivo_atomnotification_content", content)
                builder.extras.putBoolean("vivo_atomnotification_enable", true)
            }
            // 荣耀 胶囊通知
            brand.contains("honor") || brand.contains("hihonor") -> {
                builder.extras.putString("honor_capsule_title", title)
                builder.extras.putString("honor_capsule_content", content)
                builder.extras.putBoolean("honor_capsule_enable", true)
            }
            // 华为 灵动岛
            brand.contains("huawei") -> {
                builder.extras.putString("huawei_dynamicisland_title", title)
                builder.extras.putString("huawei_dynamicisland_content", content)
                builder.extras.putBoolean("huawei_dynamicisland_enable", true)
            }
            // 三星 通知岛
            brand.contains("samsung") -> {
                builder.extras.putString("samsung_island_title", title)
                builder.extras.putString("samsung_island_content", content)
                builder.extras.putBoolean("samsung_island_enable", true)
            }
        }
    }

    /** 发送天气预警通知（上岛+普通双通道推送） */
    fun sendAlert(context: Context, title: String, content: String, level: String = "蓝色", id: Int = 1001) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 通道1：上岛通知（带各厂商Extras）
        nm.notify(id, buildAlertNotification(context, title, content, level))
        // 通道2：普通通知（无上岛Extras，确保通知栏必显示）
        val normalBuilder = NotificationCompat.Builder(context, CHANNEL_WEATHER_ALERT)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(when (level) {
                "红色" -> 0xFFE53935.toInt()
                "橙色" -> 0xFFFB8C00.toInt()
                "黄色" -> 0xFFFDD835.toInt()
                else -> 0xFF1E88E5.toInt()
            })
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_SOUND)
        nm.notify(id + 10000, normalBuilder.build())
    }

    /** 发送每日天气通知（上岛+普通双通道推送） */
    fun sendDaily(context: Context, city: String, weather: String, temp: String, tip: String, id: Int = 1002) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 通道1：上岛通知
        nm.notify(id, buildDailyNotification(context, city, weather, temp, tip))
        // 通道2：普通通知
        val title = "$city · $weather $temp"
        val normalBuilder = NotificationCompat.Builder(context, CHANNEL_WEATHER_DAILY)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle(title)
            .setContentText(tip)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
        nm.notify(id + 10000, normalBuilder.build())
    }

    /** 发送地震预警通知（上岛+普通+悬浮窗三通道） */
    fun sendEarthquake(context: Context, title: String, content: String, magnitude: String, location: String, id: Int = 2001) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 通道1：上岛通知（地震专用通道）
        val islandBuilder = NotificationCompat.Builder(context, CHANNEL_EARTHQUAKE)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(0xFFE53935.toInt())
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_SOUND)
            .setFullScreenIntent(
                android.app.PendingIntent.getActivity(context, 0,
                    android.content.Intent(context, com.moyun.weather.dlam.MainActivity::class.java),
                    android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
                ), true
            )
        applyIslandExtras(islandBuilder, title, content, "earthquake")
        nm.notify(id, islandBuilder.build())
        // 通道2：普通通知（地震专用通道，确保通知栏必显示）
        val normalBuilder = NotificationCompat.Builder(context, CHANNEL_EARTHQUAKE)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(0xFFE53935.toInt())
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_SOUND)
        nm.notify(id + 10000, normalBuilder.build())
        // 通道3：悬浮窗通知
        EarthquakeFloatingWindow.show(context, title, content, magnitude, location)
    }
}
