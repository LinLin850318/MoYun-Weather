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
            ).apply { description = "极端天气与气象灾害预警" }
            nm.createNotificationChannels(listOf(ch, alert))
        }
    }

    companion object {
        const val CHANNEL_WEATHER = "moyun_weather"
        const val CHANNEL_ALERT = "moyun_alert"

        lateinit var instance: MoyunApp
            private set
        lateinit var prefs: PrefsManager
            private set
    }
}
