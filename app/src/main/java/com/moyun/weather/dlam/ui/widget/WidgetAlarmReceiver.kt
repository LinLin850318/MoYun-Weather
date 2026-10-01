package com.moyun.weather.dlam.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 小组件兜底刷新闹钟接收器。
 * 由 [WidgetRefresher.schedule] 注册，每 20 分钟触发一次全量刷新，
 * 绕开系统 `updatePeriodMillis`（最小 30 分钟且常被厂商裁剪）的限制。
 */
class WidgetAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == WidgetRefresher.ACTION_ALARM_REFRESH) {
            WidgetRefresher.refreshAll(context)
        }
    }
}
