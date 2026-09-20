package com.moyun.weather.dlam

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.blankj.utilcode.util.Utils
import com.drake.net.NetConfig
import com.moyun.weather.dlam.crash.LocalCrashSenderFactory
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.util.ActivityLifecycleLogger
import com.moyun.weather.dlam.util.AppLogger
import com.tencent.mmkv.MMKV
import org.acra.ACRA
import org.acra.config.CoreConfigurationBuilder
import org.acra.data.StringFormat
import org.acra.plugins.SimplePluginLoader
import java.util.concurrent.TimeUnit

class MoyunApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this

        // MMKV 高性能键值存储（必须先于偏好初始化）
        MMKV.initialize(this)
        prefs = PrefsManager(this)
        applyFontScale()

        // AndroidUtilCode 工具集初始化
        Utils.init(this)

        // Net 协程网络框架初始化：统一配置 OkHttp 客户端
        NetConfig.initialize("https://api.moyun.weather/", this) {
            connectTimeout(12, TimeUnit.SECONDS)
            readTimeout(18, TimeUnit.SECONDS)
            writeTimeout(18, TimeUnit.SECONDS)
            retryOnConnectionFailure(true)
        }

        // 日志系统（移植自 xin-liu-notebook）
        AppLogger.init(this)
        registerActivityLifecycleCallbacks(ActivityLifecycleLogger())
        AppLogger.logAppStart()

        // ACRA 崩溃报告：本地收集，写入文件并同步应用日志
        val acraConfig = CoreConfigurationBuilder().apply {
            buildConfigClass = BuildConfig::class.java
            reportFormat = StringFormat.JSON
            pluginLoader = SimplePluginLoader(LocalCrashSenderFactory::class.java)
        }
        ACRA.init(this, acraConfig)

        createChannels()

        // 设备统计（匿名、可关闭、需配置服务端地址）
        com.moyun.weather.dlam.data.stats.DeviceStats.reportDaily()
    }

    /** 大字模式：在 Application Resources 层统一 fontScale，覆盖以 Application Context 创建的 UiKit 视图 */
    fun applyFontScale() {
        val scale = if (prefs.bigFont) BIG_FONT_SCALE else 1.0f
        val cfg = android.content.res.Configuration(resources.configuration)
        cfg.fontScale = scale
        @Suppress("DEPRECATION")
        resources.updateConfiguration(cfg, resources.displayMetrics)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                CHANNEL_WEATHER,
                "天气通知",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "墨云天气实况与预警通知"
                setShowBadge(false)
            }
            val alert = NotificationChannel(
                CHANNEL_ALERT,
                "气象预警",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "极端天气与气象灾害预警（横幅 heads-up）"
                // 锁屏可见 + 横幅弹出，对应「上岛」能力
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                setShowBadge(true)
            }
            // 专属「上岛」高优先级渠道：地震/红色预警等高紧急度事件走这里，
            // 允许全屏意图（setFullScreenIntent）直接在锁屏唤起详情。
            // 渠道参数对齐 ColorOS 天气反编译：IMPORTANCE_HIGH(4) + VISIBILITY_PUBLIC(1)
            // + enableVibration(true)（其 PushChannelManager.createPushChannel 同款）。
            val island = NotificationChannel(
                CHANNEL_ALERT_ISLAND,
                "紧急上岛",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "紧急天气 / 地震预警，横幅 + 锁屏 + 全屏意图（上岛）"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                setBypassDnd(true)
                setShowBadge(true)
            }
            nm.createNotificationChannels(listOf(ch, alert, island))
        }
    }

    companion object {
        const val CHANNEL_WEATHER = "moyun_weather"
        const val CHANNEL_ALERT = "moyun_alert"
        const val CHANNEL_ALERT_ISLAND = "moyun_alert_island"
        const val BIG_FONT_SCALE = 1.3f

        lateinit var instance: MoyunApp
            private set
        lateinit var prefs: PrefsManager
            private set
    }
}
