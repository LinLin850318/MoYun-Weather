package com.moyun.weather.dlam

import android.content.Context
import com.moyun.weather.dlam.notif.LiveActivityBridge

/**
 * 实况通知上岛桥接（兼容层）。
 *
 * 旧调用点入口；新代码请直接使用 [LiveActivityBridge]。
 * 本对象仅做转发，保留以避免改动既有调用方。
 */
@Deprecated("use LiveActivityBridge", replaceWith = ReplaceWith("LiveActivityBridge"))
object IslandPush {

    /** 把一段实况内容推到实时活动通道（Live Update / 超级岛 / 原子通知，由宿主按机型分流）。 */
    fun push(context: Context, sessionId: String, title: String, text: String) {
        LiveActivityBridge.show(context, sessionId, title, text)
    }

    /** 撤下本应用此前推的实时活动。 */
    fun dismiss(context: Context, sessionId: String) {
        LiveActivityBridge.hide(context, sessionId)
    }
}
