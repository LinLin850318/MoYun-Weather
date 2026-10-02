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
 * 所有操作包裹runCatching，避免单个异常导致载入失败。
 */
class WeatherWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        // 实时性：组件更新时确保后台兜底刷新闹钟已就位（≤15 分钟）
        WidgetRefresher.schedule(context)
        val prefs = MoyunApp.prefs
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context, 0, launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_weather)
                v.safeText(R.id.widget_city, prefs.widgetCity.ifBlank { "我的位置" })
                v.safeText(R.id.widget_temp, if (prefs.widgetTemp.isBlank()) "--" else "${prefs.widgetTemp}°")
                v.safeText(R.id.widget_text, prefs.widgetText.ifBlank { "天气" })
                v.safeText(R.id.widget_range, prefs.widgetRange)
                v.safeText(R.id.widget_aqi, if (prefs.widgetAqi.isBlank()) "" else "AQI ${prefs.widgetAqi}")
                // 随天气动画（含安全降级：动画不可用时自动回退静态渐变背景）
                runCatching { WidgetWeatherAnim.applyToWeatherWidget(context, v, prefs.widgetText) }
                    .onFailure { v.safeAnimBg(R.id.widget_bg, prefs.widgetText) }
                v.safeClick(R.id.widget_root, pi)
                manager.updateAppWidget(id, v)
            }
        }
    }

    companion object {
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

/** 安全设置文本 */
private fun RemoteViews.safeText(viewId: Int, text: String) {
    runCatching { setTextViewText(viewId, text) }
}

/** 安全设置点击事件 */
private fun RemoteViews.safeClick(viewId: Int, pi: PendingIntent) {
    runCatching { setOnClickPendingIntent(viewId, pi) }
}

/** 根据天气类型返回真实天空背景位图（v1.9.12：预渲染体积云天空） */
private fun weatherAnimBg(text: String): Int = when {
    text.contains("雷") -> R.drawable.widget_sky_thunder
    text.contains("雪") -> R.drawable.widget_sky_snow
    text.contains("雨") -> R.drawable.widget_sky_rain
    text.contains("雾") || text.contains("霾") -> R.drawable.widget_sky_fog
    text.contains("阴") -> R.drawable.widget_sky_overcast
    text.contains("多云") || text.contains("云") -> R.drawable.widget_sky_cloudy
    else -> R.drawable.widget_sky_sunny
}

/** 安全设置天气渐变背景 */
private fun RemoteViews.safeAnimBg(viewId: Int, text: String) {
    runCatching { setImageViewResource(viewId, weatherAnimBg(text)) }
}
