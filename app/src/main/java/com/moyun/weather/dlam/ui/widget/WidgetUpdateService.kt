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
                    OppoCardWidget::class.java,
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

                // 同时发送全厂商服务卡片更新广播
                sendVendorCardUpdate(context)

                AppLogger.info("WidgetUpdateService", "全部小组件刷新完成")
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("WidgetUpdateService", "刷新小组件异常", e)
            }
        }
    }

    /**
     * 发送全厂商服务卡片更新广播
     * 支持：OPPO/一加/真我、vivo/iQOO、荣耀、小米/红米、华为、三星、谷歌
     */
    private fun sendVendorCardUpdate(context: Context) {
        val cardIds = arrayOf(
            "weather_classic", "weather_compare", "weather_realtime_tiny",
            "weather_realtime_small", "weather_realtime_medium", "weather_realtime_large",
            "weather_daily", "weather_sunrise_small", "weather_sunrise_medium",
            "weather_uv", "weather_alert", "weather_typhoon"
        )

        // OPPO/一加/真我/ColorOS 服务卡片
        try {
            context.sendBroadcast(Intent("android.appcard.action.APPCARD_UPDATE").apply {
                setPackage("com.oplus.appcard")
                putExtra("packageName", context.packageName)
                putExtra("cardIds", cardIds)
            })
        } catch (e: Exception) { /* 非OPPO设备忽略 */ }

        // vivo/iQOO/OriginOS 原子组件
        try {
            context.sendBroadcast(Intent("com.vivo.atomwidget.action.UPDATE").apply {
                setPackage("com.vivo.atomwidget")
                putExtra("packageName", context.packageName)
                putExtra("widgetIds", cardIds)
            })
        } catch (e: Exception) { /* 非vivo设备忽略 */ }

        // 荣耀/MagicOS 服务卡片
        try {
            context.sendBroadcast(Intent("com.hihonor.servicewidget.action.UPDATE").apply {
                setPackage("com.hihonor.servicewidget")
                putExtra("packageName", context.packageName)
                putExtra("cardIds", cardIds)
            })
        } catch (e: Exception) { /* 非荣耀设备忽略 */ }

        // 小米/红米/澎湃OS 万能小组件
        try {
            context.sendBroadcast(Intent("com.miui.widget.action.UPDATE").apply {
                setPackage("com.miui.home")
                putExtra("packageName", context.packageName)
                putExtra("widgetIds", cardIds)
            })
        } catch (e: Exception) { /* 非小米设备忽略 */ }

        // 华为/EMUI 服务卡片
        try {
            context.sendBroadcast(Intent("com.huawei.widget.action.UPDATE").apply {
                setPackage("com.huawei.android.launcher")
                putExtra("packageName", context.packageName)
                putExtra("widgetIds", cardIds)
            })
        } catch (e: Exception) { /* 非华为设备忽略 */ }

        // 三星/One UI 小组件
        try {
            context.sendBroadcast(Intent("com.samsung.widget.action.UPDATE").apply {
                setPackage("com.sec.android.app.launcher")
                putExtra("packageName", context.packageName)
                putExtra("widgetIds", cardIds)
            })
        } catch (e: Exception) { /* 非三星设备忽略 */ }

        AppLogger.info("WidgetUpdateService", "已发送全厂商服务卡片更新广播（12个widget）")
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
