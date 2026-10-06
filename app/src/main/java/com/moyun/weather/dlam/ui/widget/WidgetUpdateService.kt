package com.moyun.weather.dlam.ui.widget

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 小组件后台更新服务（服务组件格式）
 *
 * 为全部12个小组件提供实时数据更新能力，支持：
 * - OPPO/ColorOS 服务卡片（AppCard）实时更新
 * - 小米/澎湃OS 万能小组件实时更新
 * - vivo/OriginOS 原子组件实时更新
 * - 标准 Android AppWidget 更新
 *
 * 服务在以下情况启动：
 * - APPWIDGET_UPDATE 广播
 * - 天气数据刷新完成
 * - 定时更新（30分钟）
 * - 系统启动后
 */
class WidgetUpdateService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var updateJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        AppLogger.info("WidgetUpdateService", "onStartCommand action=$action")

        when (action) {
            ACTION_REFRESH_ALL -> refreshAllWidgets()
            ACTION_SCHEDULED -> refreshAllWidgets()
            else -> refreshAllWidgets()
        }

        // 注册 AlarmManager 兜底刷新（比 in-service 定时更可靠，服务被杀也能继续）
        WidgetRefresher.schedule(this)

        // 启动定时更新循环（如果尚未启动）
        if (updateJob == null || updateJob?.isActive != true) {
            startScheduledUpdates()
        }

        return START_STICKY
    }

    /**
     * 刷新全部小组件（先取数落快照，再统一重绘）。
     *
     * 旧实现只调`WidgetRefresher.refreshAll`（纯重绘），数据永远停留在上次 App 打开时的快照，
     * 这正是「小组件显示和实际天气不对等」的成因之一。
     * 现在统一走 [WidgetData.ensureFreshSnapshot]：快照过期才取数，失败则沿用旧快照，
     * 保证组件始终呈现一份**内部自洽**的数据。
     */
    private fun refreshAllWidgets() {
        scope.launch {
            try {
                AppLogger.info("WidgetUpdateService", "开始刷新全部小组件")
                val fetched = WidgetData.ensureFreshSnapshot(this@WidgetUpdateService)
                WidgetRefresher.refreshAll(this@WidgetUpdateService)
                AppLogger.info("WidgetUpdateService", "全部小组件刷新完成（重新取数=$fetched）")
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("WidgetUpdateService", "刷新小组件异常", e)
            }
        }
    }

    /**
     * 启动定时更新循环（每30分钟）
     */
    private fun startScheduledUpdates() {
        updateJob = scope.launch {
            while (true) {
                delay(30 * 60 * 1000L) // 30分钟
                refreshAllWidgets()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        updateJob?.cancel()
        scope.cancel()
        AppLogger.info("WidgetUpdateService", "服务已销毁")
    }

    companion object {
        const val ACTION_REFRESH_ALL = "com.moyun.weather.dlam.widget.REFRESH_ALL"
        const val ACTION_SCHEDULED = "com.moyun.weather.dlam.widget.SCHEDULED"

        /**
         * 启动服务并刷新全部小组件
         */
        fun refresh(context: Context) {
            try {
                val intent = Intent(context, WidgetUpdateService::class.java).apply {
                    action = ACTION_REFRESH_ALL
                }
                context.startService(intent)
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("WidgetUpdateService", "启动服务失败", e)
            }
        }
    }
}
