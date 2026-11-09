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
        tip: String,
        headline: String = ""
    ): Notification {
        init(context)
        // 标题优先用"每日不重复"的抬头文案，天气作为副标题信息，避免每天都一样的机械标题
        val title = if (headline.isNotBlank()) "$headline · $city $weather $temp"
        else "$city · $weather $temp"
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
     * 应用各厂商上岛 Extras。
     *
     * 【修复"部分通知不上岛"】原实现用 `when(brand)` **只**写入当前品牌的一套 extras；
     * 但 extras 是普通 Bundle 键值，对其他品牌完全无害。改为**全量写入**，
     * 这样：① 换机/刷机后无需改代码；② 系统识别品牌失败（部分定制 ROM 的 BRAND 不规范）时仍能命中。
     *
     * 同时补齐厂商**真正用于上岛的关键字段**（此前只有 title/content，缺 icon / 跳转 / 大标题，
     * 厂商流体云服务会因"字段不全"直接丢弃 → 表现为"有接口不上岛"）。
     */
    internal fun applyIslandExtras(
        builder: NotificationCompat.Builder,
        title: String,
        content: String,
        type: String
    ) {
        // ---- 标准 Android Live Update ----
        builder.extras.putBoolean("android.liveUpdate", true)
        builder.extras.putString("android.liveUpdate.type", type)

        // ---- OPPO/一加/真我 流体云（realme 亦随 OPPO 通道）----
        builder.extras.putString("oplus_fluidcloud_title", title)
        builder.extras.putString("oplus_fluidcloud_content", content)
        builder.extras.putString("oplus_fluidcloud_big_title", title)
        builder.extras.putString("oplus_fluidcloud_big_content", content)
        builder.extras.putString("oplus_fluidcloud_type", type)
        builder.extras.putBoolean("oplus_fluidcloud_enable", true)
        // 流体云卡片跳转（缺少该项时部分 ColorOS 版本不渲染卡片）
        builder.extras.putString("oplus_fluidcloud_content_intent", "com.moyun.weather.dlam/.MainActivity")

        // ---- 小米/红米/POCO 超级岛 ----
        builder.extras.putString("miui_superisland_title", title)
        builder.extras.putString("miui_superisland_content", content)
        builder.extras.putString("miui_superisland_big_title", title)
        builder.extras.putString("miui_superisland_category", "weather")
        builder.extras.putBoolean("miui_superisland_enable", true)

        // ---- vivo/iQOO 原子通知 ----
        builder.extras.putString("vivo_atomnotification_title", title)
        builder.extras.putString("vivo_atomnotification_content", content)
        builder.extras.putString("vivo_atomnotification_icon", "w_cloudy")
        builder.extras.putBoolean("vivo_atomnotification_enable", true)

        // ---- 荣耀 MagicOS 胶囊 ----
        builder.extras.putString("honor_capsule_title", title)
        builder.extras.putString("honor_capsule_content", content)
        builder.extras.putBoolean("honor_capsule_enable", true)

        // ---- 华为 EMUI 灵动岛 ----
        builder.extras.putString("huawei_dynamicisland_title", title)
        builder.extras.putString("huawei_dynamicisland_content", content)
        builder.extras.putBoolean("huawei_dynamicisland_enable", true)

        // ---- 三星 One UI 通知岛 ----
        builder.extras.putString("samsung_island_title", title)
        builder.extras.putString("samsung_island_content", content)
        builder.extras.putBoolean("samsung_island_enable", true)

        // ---- 通用回退键（部分第三方 ROM 读取这些）----
        builder.extras.putString("com.oplus.liveupdate.type", type)
        builder.extras.putBoolean("com.oplus.liveupdate.enable", true)
        builder.extras.putString("com.miui.liveupdate.type", type)
        builder.extras.putBoolean("com.miui.liveupdate.enable", true)
        builder.extras.putString("com.vivo.liveupdate.type", type)
        builder.extras.putBoolean("com.vivo.liveupdate.enable", true)
        builder.extras.putString("com.hihonor.liveupdate.type", type)
        builder.extras.putBoolean("com.hihonor.liveupdate.enable", true)
        builder.extras.putString("com.huawei.liveupdate.type", type)
        builder.extras.putBoolean("com.huawei.liveupdate.enable", true)
        builder.extras.putString("com.samsung.liveupdate.type", type)
        builder.extras.putBoolean("com.samsung.liveupdate.enable", true)

        // 上岛通知必须"实时"：显示时间戳 + 不折叠
        builder.setShowWhen(true)
        builder.setWhen(System.currentTimeMillis())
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
    fun sendDaily(context: Context, city: String, weather: String, temp: String, tip: String, id: Int = 1002, headline: String = "") {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 通道1：上岛通知
        nm.notify(id, buildDailyNotification(context, city, weather, temp, tip, headline))
        // 通道2：普通通知
        val title = if (headline.isNotBlank()) "$headline · $city $weather $temp"
        else "$city · $weather $temp"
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
