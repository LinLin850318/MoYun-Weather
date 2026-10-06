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
        when (intent?.action) {
            // 计划兜底刷新
            WidgetRefresher.ACTION_ALARM_REFRESH,
            // 小组件上的「刷新 / 切换」按钮
            WidgetRefresher.ACTION_BUTTON_REFRESH
            -> WidgetRefresher.refreshAll(context)
        }
    }
}
