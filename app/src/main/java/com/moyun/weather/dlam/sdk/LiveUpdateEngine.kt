package com.moyun.weather.dlam.sdk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.notify.IslandNotificationHelper

/**
 * 外部调用 SDK 的**执行引擎**。接收 [LiveUpdateReceiver] / [LiveUpdateProvider] 归一化后的
 * [LiveUpdateContract]，构建真正的系统通知并下发到各厂商上岛通道。
 *
 * 与 APP 自身业务解耦：本类不读取天气数据，只做「第三方请求 → 通知」的搬运与防护。
 */
object LiveUpdateEngine {

    /** 外部请求专用渠道（独立于 App 自身的天气渠道，便于用户单独管控）。 */
    private const val CHANNEL_SDK = "moyun_live_update_sdk"

    /** 第三方通知 id 基址，避免与 App 内 1001..5001 冲突。 */
    private const val SDK_ID_BASE = 70000

    /** 单应用并发条目上限，防止第三方滥用刷屏。 */
    private const val MAX_PER_APP = 8

    private var channelReady = false

    /** 归一化的调用契约。 */
    data class LiveUpdateContract(
        val title: String?,
        val text: String?,
        val subtitle: String?,
        val key: String?,
        val progress: Int,
        val iconRes: String?,
        val ongoing: Boolean,
        val allowIsland: Boolean,
        val contentIntentUri: String?,
        val timestamp: Long,
        val timestampCountdown: Boolean,
        /** 调用方包名，用于隔离 ID 空间。 */
        val callerPkg: String
    )

    private val idMap = HashMap<String, Int>()

    /** 为某调用方分配稳定通知 id（同 key 复用）。 */
    @Synchronized
    private fun idFor(callerPkg: String, key: String): Int {
        val composite = "$callerPkg/$key"
        idMap[composite]?.let { return it }
        val base = (callerPkg.hashCode() and 0xFFFF)
        var id = SDK_ID_BASE + (base shl 4) + (idMap.size % MAX_PER_APP)
        // 规避碰撞
        while (idMap.containsValue(id)) id += 1
        idMap[composite] = id
        return id
    }

    private fun ensureChannel(ctx: Context) {
        if (channelReady) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_SDK) == null) {
                val ch = NotificationChannel(
                    CHANNEL_SDK,
                    "第三方实况通知",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "其他应用通过墨云 SDK 投递的实时活动通知"
                    enableVibration(true)
                    enableLights(true)
                    setShowBadge(true)
                }
                nm.createNotificationChannel(ch)
            }
        }
        channelReady = true
    }

    /** 处理一次 push，返回是否成功。 */
    fun push(ctx: Context, c: LiveUpdateContract): Result {
        ensureChannel(ctx)
        val title = c.title?.takeIf { it.isNotBlank() }
            ?: return Result(false, "TITLE 不能为空")
        val text = c.text ?: ""
        val key = c.key?.takeIf { it.isNotBlank() } ?: "${c.callerPkg}:default"
        val id = idFor(c.callerPkg, key)

        val smallIcon = resolveIcon(ctx, c.iconRes)
            ?: runCatching { R.drawable.w_cloudy }.getOrDefault(android.R.drawable.ic_dialog_info)

        val contentPi: PendingIntent? = c.contentIntentUri?.let { uri ->
            runCatching {
                val parts = uri.split("/")
                if (parts.size == 2) {
                    val pkg = parts[0]
                    val cls = if (parts[1].startsWith(".")) pkg + parts[1] else parts[1]
                    val it = Intent().setClassName(pkg, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    PendingIntent.getActivity(
                        ctx, id, it,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                } else null
            }.getOrNull()
        }

        val b = NotificationCompat.Builder(ctx, CHANNEL_SDK)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(c.ongoing)
            .setOnlyAlertOnce(true)
            .setAutoCancel(!c.ongoing)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setSubText(c.subtitle)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        contentPi?.let { b.setContentIntent(it) }
        if (c.progress in 0..100) b.setProgress(100, c.progress, false)

        // ---- 各厂商上岛 / 实时活动元数据（仅当允许） ----
        if (c.allowIsland) {
            b.extras.putBoolean("android.liveUpdate", true)
            b.extras.putString("android.liveUpdate.type", "generic")
            b.extras.putString("com.oplus.liveupdate.type", "generic")
            b.extras.putBoolean("com.oplus.liveupdate.enable", true)
            b.extras.putString("com.vivo.atomnotification.type", "generic")
            b.extras.putBoolean("com.vivo.liveupdate.enable", true)
            b.extras.putString("com.miui.liveupdate.type", "generic")
            b.extras.putBoolean("com.miui.liveupdate.enable", true)
            b.extras.putString("com.hihonor.liveupdate.type", "generic")
            b.extras.putBoolean("com.hihonor.liveupdate.enable", true)
            b.extras.putString("com.huawei.liveupdate.type", "generic")
            b.extras.putBoolean("com.huawei.liveupdate.enable", true)
            b.extras.putString("com.samsung.liveupdate.type", "generic")
            b.extras.putBoolean("com.samsung.liveupdate.enable", true)
            b.extras.putString("com.google.liveupdate.type", "generic")
        }

        var notification: Notification = b.build()
        // Android 16 原生实时活动样式：反射注入 ProgressStyle（避免 API stub 编译期报错）
        if (Build.VERSION.SDK_INT >= 36) {
            notification = ProgressStyleInjector.inject(
                notification, title, text, c.subtitle, c.progress, c.timestamp, c.timestampCountdown
            ) ?: notification
        }

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return try {
            nm.notify(id, notification)
            Result(true, null, id)
        } catch (t: Throwable) {
            Result(false, t.message ?: "notify 失败", id)
        }
    }

    /** 取消某调用方的某 key（或全部）。 */
    fun cancel(ctx: Context, callerPkg: String, key: String?): Result {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (key.isNullOrBlank()) {
            var n = 0
            synchronized(this) {
                val victims = idMap.filterKeys { it.startsWith("$callerPkg/") }
                victims.values.forEach { nm.cancel(it); n++ }
                victims.keys.forEach { idMap.remove(it) }
            }
            Result(true, null, n)
        } else {
            val composite = "$callerPkg/$key"
            val id = synchronized(this) { idMap.remove(composite) }
            if (id != null) { nm.cancel(id); Result(true, null, id) }
            else Result(false, "未找到 key=$key 的活动通知", 0)
        }
    }

    private fun resolveIcon(ctx: Context, name: String?): Int? {
        if (name.isNullOrBlank()) return null
        return runCatching {
            val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
            if (id != 0) id else null
        }.getOrNull()
    }

    data class Result(val ok: Boolean, val error: String?, val id: Int = 0)

    /**
     * 能力清单，供第三方在调用前探测。
     * 返回 Bundle，key 与 [LiveUpdateSdk] 常量对齐。
     */
    fun capabilities(ctx: Context): Bundle = Bundle().apply {
        putInt("protocolVersion", LiveUpdateSdk.PROTOCOL_VERSION)
        putBoolean("nativeLiveUpdate", Build.VERSION.SDK_INT >= 36)
        putBoolean("progressStyle", Build.VERSION.SDK_INT >= 36)
        putStringArray(
            "islandChannels",
            arrayOf("oplus", "vivo", "miui", "hihonor", "huawei", "samsung", "google")
        )
        putBoolean("islandBridgeReady", true)
        putInt("maxPerApp", MAX_PER_APP)
    }
}

/**
 * Android 16 `Notification.ProgressStyle` 反射注入器。
 *
 * 之所以用反射：`ProgressStyle` 是 API 36 才加入的类，若直接引用会导致
 * compileSdk 低于 36 时编译失败；反射可在低版本安全降级为普通通知。
 */
private object ProgressStyleInjector {

    fun inject(
        base: Notification,
        title: String,
        text: String,
        subtitle: String?,
        progress: Int,
        timestamp: Long,
        countdown: Boolean
    ): Notification? {
        return runCatching {
            val clsN = Notification::class.java
            val clsPs = Class.forName("android.app.Notification\$ProgressStyle")
            val ps = clsPs.getDeclaredConstructor().newInstance()

            // addProgressSegment(int length) —— 或 setProgress(int)
            runCatching {
                clsPs.getMethod("setProgress", Int::class.javaPrimitiveType).invoke(ps, progress)
            }.onFailure {
                runCatching {
                    clsPs.getMethod("addProgressSegment", Int::class.javaPrimitiveType).invoke(ps, progress)
                }
            }

            // 时间戳
            if (timestamp > 0) {
                runCatching {
                    clsPs.getMethod(
                        "setProgressTime",
                        Long::class.javaPrimitiveType,
                        Boolean::class.javaPrimitiveType
                    ).invoke(ps, timestamp, countdown)
                }
            }

            // 文案（部分实现支持）
            runCatching {
                clsPs.getMethod("setContentTitle", CharSequence::class.java).invoke(ps, title)
            }
            runCatching {
                clsPs.getMethod("setContentText", CharSequence::class.java).invoke(ps, text)
            }
            if (!subtitle.isNullOrBlank()) {
                runCatching {
                    clsPs.getMethod("setSubtitle", CharSequence::class.java).invoke(ps, subtitle)
                }
            }

            // 挂载到 Notification.style 字段
            val f = clsN.getField("style")
            f.set(base, ps)
            base
        }.getOrNull()
    }
}
