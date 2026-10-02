package com.moyun.weather.dlam.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 系统时间/时区变化、用户解锁亮屏时刷新全部桌面小组件。
 *
 * 修复“背景随时间变化不实时”的关键一环：
 * - [Intent.ACTION_TIME_CHANGED]（用户在设置里改时间）→ 时段（晨/昼/暮/夜）可能切换，需重绘天空背景；
 * - [Intent.ACTION_TIMEZONE_CHANGED]（跨时区）→ 同上；
 * - [Intent.ACTION_USER_PRESENT]（解锁亮屏）→ 用户回到桌面，立即呈现最新实况。
 *
 * 接收到后走统一入口 [WidgetRefresher]，覆盖全部 Provider + 厂商服务卡片，
 * 并重新排定兜底刷新闹钟（[WidgetRefresher.schedule]）。
 */
class WidgetTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_USER_PRESENT -> {
                WidgetRefresher.refreshAll(context)
                WidgetRefresher.schedule(context)
            }
        }
    }
}
