package com.moyun.weather.dlam.notif

import android.content.Context
import androidx.core.app.NotificationCompat
import com.moyun.weather.dlam.notify.IslandNotificationHelper

/**
 * 系统通道桥（SystemChannelBridge）。
 *
 * 直接走 Android 通知通道，把 [android.app.Notification] 注入系统级实时活动通道：
 * 由系统服务根据 extras 识别并渲染为流体云 / 超级岛 / 原子通知 / 胶囊 /
 * 灵动岛 / 通知岛等形态。本类不绑定具体品牌命名，仅暴露中性 API。
 *
 * 与 [LiveActivityBridge] 的关系：宿主 IPC 不可用时作为回退通道。
 */
object SystemChannelBridge {

    /**
     * 给通知 Builder 追加系统实时活动通道所需的 extras。
     * 实际字段集合由 [IslandNotificationHelper.applyIslandExtras] 维护。
     */
    @JvmStatic
    fun applyExtras(
        builder: NotificationCompat.Builder,
        title: String,
        content: String,
        type: String,
    ) {
        IslandNotificationHelper.applyIslandExtras(builder, title, content, type)
    }

    /** 通过前台服务维持一条持续的实时通知（系统 Live Update 通道）。 */
    @JvmStatic
    fun postLive(context: Context, title: String, text: String) {
        runCatching { WeatherLiveUpdateService.start(context, title, text) }
    }

    /** 更新持续实时通知内容。 */
    @JvmStatic
    fun updateLive(context: Context, title: String, text: String) {
        runCatching { WeatherLiveUpdateService.update(context, title, text) }
    }

    /** 停止持续实时通知。 */
    @JvmStatic
    fun stopLive(context: Context) {
        runCatching { WeatherLiveUpdateService.stop(context) }
    }
}
