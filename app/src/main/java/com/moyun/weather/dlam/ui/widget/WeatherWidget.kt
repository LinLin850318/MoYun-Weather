package com.moyun.weather.dlam.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R

/**
 * 桌面天气小组件（4x2）。
 *
 * 主界面成功刷新天气后会把最新城市/温度/天气/范围/空气质量写入 PrefsManager，
 * 本组件读取该快照渲染；点击组件打开主界面。
 */
class WeatherWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        val prefs = MoyunApp.prefs
        for (id in ids) {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            views.setTextViewText(R.id.widget_city, prefs.widgetCity.ifBlank { "我的位置" })
            views.setTextViewText(R.id.widget_temp,
                if (prefs.widgetTemp.isBlank()) "--" else "${prefs.widgetTemp}°")
            views.setTextViewText(R.id.widget_text, prefs.widgetText.ifBlank { "天气" })
            views.setTextViewText(R.id.widget_range, prefs.widgetRange)
            views.setTextViewText(R.id.widget_aqi,
                if (prefs.widgetAqi.isBlank()) "" else "AQI ${prefs.widgetAqi}")

            val launch = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 0, launch,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            manager.updateAppWidget(id, views)
        }
    }

    companion object {
        /** 主界面刷新后调用，主动更新所有组件实例 */
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val cn = ComponentName(context, WeatherWidget::class.java)
            runCatching {
                val ids = mgr.getAppWidgetIds(cn)
                if (ids.isNotEmpty()) {
                    context.sendBroadcast(
                        Intent(context, WeatherWidget::class.java).apply {
                            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                        }
                    )
                }
            }
        }
    }
}
