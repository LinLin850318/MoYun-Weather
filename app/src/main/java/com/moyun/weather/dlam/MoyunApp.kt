package com.moyun.weather.dlam

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.appcompat.app.AppCompatDelegate
import android.os.Build
import com.blankj.utilcode.util.Utils
import com.drake.net.NetConfig
import com.moyun.weather.dlam.crash.LocalCrashSenderFactory
import com.moyun.weather.dlam.data.CityListManager
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.util.ActivityLifecycleLogger
import com.moyun.weather.dlam.util.AppLogger
import com.tencent.mmkv.MMKV
import org.acra.ACRA
import org.acra.config.CoreConfigurationBuilder
import org.acra.data.StringFormat
import org.acra.plugins.SimplePluginLoader
import android.content.Intent
import com.moyun.weather.dlam.util.SecurityCheck
import java.util.concurrent.TimeUnit

class MoyunApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        // 原生渲染库探针：后台线程安全加载，失败只记录，不影响启动
        runCatching {
            Thread {
                com.moyun.weather.dlam.engine.NativeEngines.probe()
            }.start()
        }

        // 签名校检：非官方签名（被重打包 / 篡改）直接拦截，跳转警告页并退出
        if (!SecurityCheck.isOfficialSignature(this)) {
            android.util.Log.w("MoyunApp", "签名校检失败：非官方签名，拒绝启动")
            startActivity(
                Intent(this, com.moyun.weather.dlam.ui.TamperActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }

        // 应用使用自有的多套调色板（含深色「实况通知」主题），
        // 禁止跟随系统暗色翻转 Material 默认字色，修复暗色模式下硬编码/默认字体不可读
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        // MMKV 高性能键值存储（必须先于偏好初始化）
        MMKV.initialize(this)
        prefs = PrefsManager(this)
        NoticeFlowStats.report(this, BuildConfig.VERSION_NAME, "weather", "com.moyun.weather.dlam")

        // GL 天气渲染自愈：若上次启动在 GL 首帧前崩溃（含原生 GPU fault，ACRA 抓不到），
        // 本次启动强制降级 Canvas，保证 APP 至少能正常打开；首帧成功后会自动恢复。
        if (prefs.glCrashedLastTime) {
            prefs.weatherGlBroken = true
            prefs.glCrashedLastTime = false
            android.util.Log.w("MoyunApp", "检测到上次 GL 渲染在首帧前崩溃，本次降级 Canvas")
        }

        // 本地城市列表初始化（内置省市县数据，支持在线更新）
        CityListManager.init(this)

        // AndroidUtilCode 工具集初始化
        Utils.init(this)

        // Net 协程网络框架初始化：统一配置 OkHttp 客户端
        NetConfig.initialize("https://api.moyun.weather/", this) {
            connectTimeout(12, TimeUnit.SECONDS)
            readTimeout(18, TimeUnit.SECONDS)
            writeTimeout(18, TimeUnit.SECONDS)
            retryOnConnectionFailure(true)
            // 证书绑定兜底：对更新/下发通道 gitee.com 固定证书（与 networkSecurityConfig 双重保险）
            certificatePinner(
                okhttp3.CertificatePinner.Builder()
                    .add("gitee.com", "sha256/X4AGLwdqSLcL//rYNWWFtfT1CnCt94N7jSHB6cabFBU=")
                    .add("gitee.com", "sha256/HY/J7mB1nM9MXNCTm0ZcAF/QkS8r0nuhHdxJ7DVQve4=")
                    .build()
            )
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

        // 全局崩溃看门狗：须在 ACRA.init 之后安装（否则会被 ACRA 的处理器覆盖）。
        // 捕获渲染线程（GLThread/RenderThread）上的未捕获异常，置 weatherGlBroken，
        // 下次启动降级 Canvas，避免反复秒退；并委托给 ACRA 继续收集报告。
        installRenderCrashWatchdog()

        createChannels()

        // 设备统计：每次启动强制上报一次（无开关，采集项已在隐私政策与首启告知中披露）
        com.moyun.weather.dlam.data.stats.DeviceStats.reportOnLaunch()

        // 实时活动桥：绑定外部实况通知宿主并启动心跳；
        // 宿主未安装/未放行时静默回落到系统通知通道，不影响启动。
        com.moyun.weather.dlam.notif.LiveActivityBridge.attach(this)
        com.moyun.weather.dlam.notif.LiveActivityBridge.show(
            this,
            sessionId = packageName,
            title = "墨云天气",
            text = "已接入实时活动通道",
        )
    }

    /**
     * 系统内存紧张回调：交给 Tidal 潮汐资源调度器分级回收天气资源缓存。
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        com.moyun.weather.dlam.engine.TidalScheduler.trim(level)
    }

    /** 内存极低：清空全部可回收资源缓存 */
    override fun onLowMemory() {
        super.onLowMemory()
        com.moyun.weather.dlam.engine.TidalScheduler.clear()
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
            // Android Live Update 实时更新通道：支持高频次更新的持续通知，
            // 用于实时天气数据、灾害预警进展、台风路径等动态信息推送。
            // 对齐 Android 14+ Live Update 规范：IMPORTANCE_HIGH + 允许全屏意图 + 振动。
            val liveUpdate = NotificationChannel(
                CHANNEL_LIVE_UPDATE,
                "实时更新 Live Update",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "实时天气数据与灾害预警动态更新（支持 Live Update 通道）"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
            }
            // 流体云专用通道：与实时更新分离，便于系统按通道识别持续卡片。
            val fluid = NotificationChannel(
                CHANNEL_FLUID_CLOUD,
                "流体云实时卡片",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "天气实况持续卡片（流体云 / 超级岛 / 原子通知）"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannels(listOf(ch, alert, island, liveUpdate, fluid))

            // 地震预警专用通道（新ID，显式提示音+振动，解决旧通道无声音问题）
            val earthquake = NotificationChannel(
                CHANNEL_EARTHQUAKE,
                "地震预警",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "地震预警通知，含提示音和振动"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                enableLights(true)
                lightColor = 0xFFFF0000.toInt()
                setBypassDnd(true)
                setShowBadge(true)
                // 声音 URI 多级兜底：系统警报 → 通知 → 铃声，杜绝无声音
                val soundUri = android.media.RingtoneManager.getActualDefaultRingtoneUri(
                    this@MoyunApp, android.media.RingtoneManager.TYPE_ALARM
                ) ?: android.media.RingtoneManager.getActualDefaultRingtoneUri(
                    this@MoyunApp, android.media.RingtoneManager.TYPE_NOTIFICATION
                ) ?: android.media.RingtoneManager.getActualDefaultRingtoneUri(
                    this@MoyunApp, android.media.RingtoneManager.TYPE_RINGTONE
                )
                if (soundUri != null) {
                    setSound(
                        soundUri,
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            }
            nm.createNotificationChannel(earthquake)

            // 天气变化提醒通道（雨势提醒、天气转变上岛）
            val weatherChange = NotificationChannel(
                CHANNEL_WEATHER_CHANGE,
                "天气变化提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "雨势提醒、天气转变、气温变化等通知"
                enableVibration(true)
                setShowBadge(true)
                setSound(
                    android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION),
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            nm.createNotificationChannel(weatherChange)
        }
    }

    /**
     * 全局渲染崩溃看门狗
     *
     * 必须在 [ACRA.init] 之后安装：ACRA 会设置默认未捕获异常处理器，
     * 我们读取它作为「原始处理器」包裹一层，保证 ACRA 仍能收集报告。
     *
     * 作用：当未捕获异常发生在 GL 渲染线程（"GLThread" / "RenderThread"，
     * 由 GLSurfaceView 或系统渲染线程池创建）时，把 [PrefsManager.weatherGlBroken]
     * 与 [PrefsManager.useGLRenderer] 持久化为 false→降级，使**下次启动**直接走 Canvas，
     * 避免反复秒退。
     *
     * 重要边界：原生 GPU fault（SIGSEGV）是信号级崩溃，Java 层任何 handler 都抓不到，
     * 只能靠 [GLWeatherView] 中 [PrefsManager.glCrashedLastTime] 标记 +
     * 本次 [onCreate] 开头的自愈判断来兜底（进程被信号杀掉后，标记残留为 true，
     * 下次启动据此降级）。本看门狗负责的是「Java 层能感知到的渲染线程异常」。
     */
    private fun installRenderCrashWatchdog() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val tname = thread.name ?: ""
            val isRenderThread = tname.contains("GLThread", ignoreCase = true)
                || tname.contains("RenderThread", ignoreCase = true)
            if (isRenderThread) {
                try {
                    android.util.Log.w("MoyunApp", "渲染线程未捕获异常，持久化降级 GL，下次启动走 Canvas", throwable)
                    prefs.weatherGlBroken = true
                    prefs.useGLRenderer = false
                } catch (_: Exception) {
                    // 持久化失败不应阻断后续崩溃上报
                }
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        const val CHANNEL_WEATHER = "moyun_weather"
        const val CHANNEL_ALERT = "moyun_alert"
        const val CHANNEL_ALERT_ISLAND = "moyun_alert_island"
        const val CHANNEL_LIVE_UPDATE = "moyun_live_update"
        const val CHANNEL_FLUID_CLOUD = "moyun_fluid_cloud"
        const val CHANNEL_EARTHQUAKE = "moyun_earthquake_v2"
        const val CHANNEL_WEATHER_CHANGE = "moyun_weather_change"

        lateinit var instance: MoyunApp
            private set
        lateinit var prefs: PrefsManager
            private set

        /** 供引擎等无 Context 处获取 Application */
        fun get(): MoyunApp = instance
    }
}
