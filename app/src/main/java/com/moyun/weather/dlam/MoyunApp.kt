package com.moyun.weather.dlam

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.util.ActivityLifecycleLogger
import com.moyun.weather.dlam.util.AppLogger

class MoyunApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = PrefsManager(this)

        // 日志系统（移植自 xin-liu-notebook）
        AppLogger.init(this)
        registerActivityLifecycleCallbacks(ActivityLifecycleLogger())
        installCrashHandler()
        AppLogger.logAppStart()

        createChannels()
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLogger.logCrash(
                "未捕获异常，线程: ${thread.name}",
                throwable
            )
            // 等待日志落盘（AppLogger 使用单线程后台写入）
            AppLogger.flushAndWait()
            previous?.uncaughtException(thread, throwable)
        }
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
