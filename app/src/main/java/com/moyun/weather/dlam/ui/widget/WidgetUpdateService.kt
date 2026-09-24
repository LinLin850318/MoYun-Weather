package com.moyun.weather.dlam.ui.widget

import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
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

        // 启动定时更新循环（如果尚未启动）
        if (updateJob == null || updateJob?.isActive != true) {
            startScheduledUpdates()
        }

        return START_STICKY
    }

    /**
     * 刷新全部小组件
     */
    private fun refreshAllWidgets() {
        scope.launch {
            try {
                AppLogger.info("WidgetUpdateService", "开始刷新全部小组件")
                val context = this@WidgetUpdateService

                // 逐个触发每个widget的onUpdate
                val widgetClasses = listOf(
                    WeatherWidget::class.java,
                    CompareWidget::class.java,
                    RealtimeTinyWidget::class.java,
                    RealtimeSmallWidget::class.java,
                    RealtimeMediumWidget::class.java,
                    RealtimeLargeWidget::class.java,
                    DailyWidget::class.java,
                    SunriseMediumWidget::class.java,
                    SunriseSmallWidget::class.java,
                    UvWidget::class.java,
                    AlertWidget::class.java,
                    TyphoonWidget::class.java
                )

                val manager = AppWidgetManager.getInstance(context)
                widgetClasses.forEach { clazz ->
                    try {
                        val component = ComponentName(context, clazz)
                        val ids = manager.getAppWidgetIds(component)
                        if (ids.isNotEmpty()) {
                            val updateIntent = Intent(context, clazz).apply {
                                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                            }
                            context.sendBroadcast(updateIntent)
                            AppLogger.info("WidgetUpdateService", "刷新 ${clazz.simpleName} ids=${ids.size}")
                        }
                    } catch (e: Exception) {
                        AppLogger.logErrorWithStack("WidgetUpdateService", "刷新 ${clazz.simpleName} 失败", e)
                    }
                }

                // 同时发送OPPO服务卡片更新广播
                sendOppoCardUpdate(context)

                AppLogger.info("WidgetUpdateService", "全部小组件刷新完成")
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("WidgetUpdateService", "刷新小组件异常", e)
            }
        }
    }

    /**
     * 发送OPPO/ColorOS服务卡片更新广播
     * 参考：https://open.oppomobile.com/documentation/page/info?id=12965
     */
    private fun sendOppoCardUpdate(context: Context) {
        try {
            val cardIntent = Intent("android.appcard.action.APPCARD_UPDATE").apply {
                setPackage("com.oplus.appcard")
                putExtra("packageName", context.packageName)
                putExtra("cardIds", arrayOf(
                    "weather_classic", "weather_compare", "weather_realtime_tiny",
                    "weather_realtime_small", "weather_realtime_medium", "weather_realtime_large",
                    "weather_daily", "weather_sunrise_small", "weather_sunrise_medium",
                    "weather_uv", "weather_alert", "weather_typhoon"
                ))
            }
            context.sendBroadcast(cardIntent)
            AppLogger.info("WidgetUpdateService", "已发送OPPO服务卡片更新广播")
        } catch (e: Exception) {
            // OPPO服务卡片框架可能不存在，忽略
            AppLogger.info("WidgetUpdateService", "OPPO服务卡片广播发送失败（非OPPO设备或框架未安装）: ${e.message}")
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
