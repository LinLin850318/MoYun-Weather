package com.moyun.weather.dlam.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.moyun.weather.dlam.data.WeatherRepository
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 小组件交互接收器。
 *
 * 处理三类事件：
 * 1. 兜底刷新闹钟 [WidgetRefresher.ACTION_ALARM_REFRESH]（每 20 分钟，绕开系统 `updatePeriodMillis` 裁剪）
 * 2. 小组件上的「刷新」按钮 [WidgetRefresher.ACTION_BUTTON_REFRESH]
 * 3. 小组件上的「切换城市」[WidgetRefresher.ACTION_SWITCH_CITY] 与「切换样式」[WidgetRefresher.ACTION_SWITCH_STYLE]
 *
 * 切换城市：先本地循环选中城市并立即刷新（城市名秒变），再在后台拉取该城市真实天气写回快照后二次刷新。
 */
class WidgetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            // 计划兜底刷新 / 小组件「刷新」按钮
            WidgetRefresher.ACTION_ALARM_REFRESH,
            WidgetRefresher.ACTION_BUTTON_REFRESH -> WidgetRefresher.refreshAll(context)

            // 小组件「切换样式」按钮：循环组件皮肤并立即刷新
            WidgetRefresher.ACTION_SWITCH_STYLE -> {
                runCatching { WidgetRefresher.cycleStyle() }
                WidgetRefresher.refreshAll(context)
            }

            // 小组件「切换城市」按钮
            WidgetRefresher.ACTION_SWITCH_CITY -> {
                // 1) 立即切换选中城市 + 刷新（界面即时反馈，不依赖网络）
                runCatching { WidgetRefresher.cycleCity() }
                WidgetRefresher.refreshAll(context)
                // 2) 后台拉取新城市真实天气 → 写快照 → 二次刷新
                fetchAndRefresh(context, goAsync())
            }
        }
    }

    /**
     * 后台拉取当前选中城市的天气并写回小组件快照。
     * 用 [goAsync] 延长接收器生命周期，网络异常时静默降级（保留已切换的城市名）。
     */
    private fun fetchAndRefresh(context: Context, pending: PendingResult?) {
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val data = WeatherRepository.load(appCtx)
                WidgetData.writeSnapshot(appCtx, data)
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("WidgetAlarmReceiver", "切换城市后拉取天气失败", e)
            } finally {
                withContext(Dispatchers.Main) {
                    runCatching { WidgetRefresher.refreshAll(appCtx) }
                }
                runCatching { pending?.finish() }
            }
        }
    }
}
