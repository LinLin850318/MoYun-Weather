package com.moyun.weather.dlam.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 小组件兜底刷新闹钟接收器。
 * 由 [WidgetRefresher.schedule] 注册（setExactAndAllowWhileIdle），每 15 分钟触发一次全量刷新，
 * 绕开系统 `updatePeriodMillis`（最小 30 分钟且常被厂商裁剪）与 Doze 的限制。
 * 因 `setExactAndAllowWhileIdle` 为一次性，每次触发后再次调用 [WidgetRefresher.schedule] 自循环排定下一次。
 */
class WidgetAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == WidgetRefresher.ACTION_ALARM_REFRESH) {
            WidgetRefresher.refreshAll(context)
            WidgetRefresher.schedule(context)
        }
    }
}
