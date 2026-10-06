package com.moyun.weather.dlam.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 小组件交互接收器。
 *
 * 处理三类事件：
 * 1. 兜底刷新闹钟 [WidgetRefresher.ACTION_ALARM_REFRESH]（每 20 分钟，绕开系统 `updatePeriodMillis` 裁剪）
 * 2. 小组件上的「刷新」按钮 [WidgetRefresher.ACTION_BUTTON_REFRESH]
 * 3. 小组件上的「切换样式」[WidgetRefresher.ACTION_SWITCH_STYLE]
 *
 * 另保留 [WidgetRefresher.ACTION_SWITCH_CITY] 分支：桌面上「切换城市」按钮已按产品需求移除，
 * 该分支当前无 UI 入口，但作为换城市能力（循环城市 → 拉取真实天气 → 二次刷新）保留复用。
 *
 * ## 一致性保证
 * 所有事件统一「先落快照、再重绘」：由 [WidgetData.ensureFreshSnapshot] 负责取数与写入，
 * [WidgetRefresher.refreshAll] 只负责重绘。这样杜绝了旧实现里
 * 「只发广播重绘、数据仍是N 小时前」导致组件与 App 内实际天气不符的问题。
 */
class WidgetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            // 计划兜底刷新 / 小组件「刷新」按钮：强制重新取数后重绘
            WidgetRefresher.ACTION_ALARM_REFRESH,
            WidgetRefresher.ACTION_BUTTON_REFRESH -> refreshAndRedraw(context, goAsync(), force = true)

            // 小组件「切换样式」按钮：循环组件皮肤并立即重绘（与数据无关，无需取数）
            WidgetRefresher.ACTION_SWITCH_STYLE -> {
                runCatching { WidgetRefresher.cycleStyle() }
                WidgetRefresher.refreshAll(context)
            }

            // 「切换城市」：桌面按钮已移除，此分支为保留的复用能力（详见 WidgetRefresher.cycleCity 注释）
            WidgetRefresher.ACTION_SWITCH_CITY -> {
                // 1) 仅登记待切换城市（不写 city，避免"新城市名 + 旧城市数据"）
                runCatching { WidgetRefresher.cycleCity() }
                // 2) 强制取该城市真实数据 → 落快照 → 一次性重绘
                refreshAndRedraw(context, goAsync(), force = true)
            }
        }
    }

    /**
     * 取数（失败则沿用旧快照）→ 重绘全部组件 → 释放 [PendingResult]。
     *
     * 用 [goAsync] 延长接收器生命周期；[WidgetData.ensureFreshSnapshot] 内部已try/catch，
     * 网络异常时静默降级（保留上一份自洽快照），不会让组件停在半新半旧状态。
     *
     * `goAsync()` 的PendingResult 预算约 10s，超时未finish 会被系统判定为 receiver 泄漏。
     * 因此这里加 `withTimeoutOrNull` 兜底：即便网络极慢也一定在预算内 finish，
     * 此时组件保持上一份自洽快照（可接受），而不会触发 ANR / 组件不刷新。
     */
    private fun refreshAndRedraw(context: Context, pending: PendingResult?, force: Boolean) {
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(FRESH_BUDGET_MS) {
                    WidgetData.ensureFreshSnapshot(appCtx, force)
                } ?: AppLogger.logErrorWithStack(
                    "WidgetAlarmReceiver",
                    "小组件取数超时（${FRESH_BUDGET_MS}ms），沿用旧快照",
                    null
                )
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("WidgetAlarmReceiver", "刷新小组件快照失败", e)
            } finally {
                // 重绘不依赖主线程（sendBroadcast / updateAppWidget 均为跨进程调用）
                runCatching { WidgetRefresher.refreshAll(appCtx) }
                runCatching { pending?.finish() }
            }
        }
    }

    /** goAsync 预算内完成取数；留出余量给 finish 与重绘。 */
    private val FRESH_BUDGET_MS = 8_000L
}
