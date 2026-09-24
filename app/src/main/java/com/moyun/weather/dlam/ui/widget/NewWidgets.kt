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

/** 小组件共享工具 */
private fun launchIntent(context: Context): PendingIntent {
    val launch = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    return PendingIntent.getActivity(
        context, 0, launch,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

private fun weatherIcon(text: String): Int = when {
    text.contains("雷") -> R.drawable.w_thunder
    text.contains("雪") -> R.drawable.w_snow
    text.contains("雨") -> R.drawable.w_rain
    text.contains("雾") || text.contains("霾") -> R.drawable.w_fog
    text.contains("阴") -> R.drawable.w_overcast
    text.contains("多云") || text.contains("云") -> R.drawable.w_cloudy
    else -> R.drawable.w_clear
}

private fun refreshBroadcast(context: Context, cls: Class<*>) {
    val mgr = AppWidgetManager.getInstance(context)
    val cn = ComponentName(context, cls)
    runCatching {
        val ids = mgr.getAppWidgetIds(cn)
        if (ids.isNotEmpty()) {
            context.sendBroadcast(
                Intent(context, cls).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
            )
        }
    }
}

// ========== 实时天气·胶囊(2x1) ==========
class RealtimeTinyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_realtime_tiny)
            v.setTextViewText(R.id.widget_temp, "${s.temp}°")
            v.setTextViewText(R.id.widget_text_range, "${s.text}  ${s.range}")
            v.setImageViewResource(R.id.widget_icon, weatherIcon(s.text))
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeTinyWidget::class.java) }
}

// ========== 实时天气·小(2x2) ==========
class RealtimeSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_realtime_small)
            v.setTextViewText(R.id.widget_city, s.city)
            v.setTextViewText(R.id.widget_temp, "${s.temp}°")
            v.setTextViewText(R.id.widget_text, s.text)
            v.setTextViewText(R.id.widget_range, s.range)
            v.setImageViewResource(R.id.widget_icon, weatherIcon(s.text))
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeSmallWidget::class.java) }
}

// ========== 实时天气·中(4x2) ==========
class RealtimeMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_realtime_medium)
            v.setTextViewText(R.id.widget_city, s.city)
            v.setTextViewText(R.id.widget_temp, "${s.temp}°")
            v.setTextViewText(R.id.widget_text_range, "${s.text}  ${s.range}")
            v.setImageViewResource(R.id.widget_icon, weatherIcon(s.text))
            // 逐小时
            v.removeAllViews(R.id.hourly_container)
            s.hourly.take(6).forEach { h ->
                val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                hv.setTextViewText(R.id.h_time, h.time)
                hv.setImageViewResource(R.id.h_icon, weatherIcon(h.icon))
                hv.setTextViewText(R.id.h_temp, "${h.temp}°")
                v.addView(R.id.hourly_container, hv)
            }
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeMediumWidget::class.java) }
}

// ========== 实时天气·大(4x3) ==========
class RealtimeLargeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_realtime_large)
            v.setTextViewText(R.id.widget_city, s.city)
            v.setTextViewText(R.id.widget_temp, "${s.temp}°")
            v.setTextViewText(R.id.widget_text_range, "${s.text}  ${s.range}")
            v.setImageViewResource(R.id.widget_icon, weatherIcon(s.text))
            // 逐小时
            v.removeAllViews(R.id.hourly_container)
            s.hourly.take(6).forEach { h ->
                val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                hv.setTextViewText(R.id.h_time, h.time)
                hv.setImageViewResource(R.id.h_icon, weatherIcon(h.icon))
                hv.setTextViewText(R.id.h_temp, "${h.temp}°")
                v.addView(R.id.hourly_container, hv)
            }
            // 多日
            v.removeAllViews(R.id.daily_container)
            s.daily.take(5).forEach { d ->
                val dv = RemoteViews(context.packageName, R.layout.widget_day_item)
                dv.setTextViewText(R.id.d_day, d.day)
                dv.setImageViewResource(R.id.d_icon, weatherIcon(d.icon))
                dv.setTextViewText(R.id.d_range, d.range)
                v.addView(R.id.daily_container, dv)
            }
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeLargeWidget::class.java) }
}

// ========== 多日天气(4x2) ==========
class DailyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_daily)
            v.setTextViewText(R.id.widget_city, s.city)
            v.setTextViewText(R.id.widget_temp, "${s.temp}°")
            v.setTextViewText(R.id.widget_text, s.text)
            v.setImageViewResource(R.id.widget_icon, weatherIcon(s.text))
            v.setTextViewText(R.id.widget_aqi, if (s.aqiCategory.isBlank()) "" else "空气${s.aqiCategory} ${s.aqi}")
            v.removeAllViews(R.id.daily_container)
            s.daily.take(5).forEach { d ->
                val dv = RemoteViews(context.packageName, R.layout.widget_day_item)
                dv.setTextViewText(R.id.d_day, d.day)
                dv.setImageViewResource(R.id.d_icon, weatherIcon(d.icon))
                dv.setTextViewText(R.id.d_range, d.range)
                v.addView(R.id.daily_container, dv)
            }
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, DailyWidget::class.java) }
}

// ========== 日出日落·中(4x2) ==========
class SunriseMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_sunrise_medium)
            v.setTextViewText(R.id.widget_city, s.city)
            v.setTextViewText(R.id.widget_temp, "${s.temp}°")
            v.setTextViewText(R.id.widget_text_range, "${s.text}  ${s.range}")
            v.setTextViewText(R.id.widget_sunset, s.sunset)
            v.setTextViewText(R.id.widget_sunrise, "明日日出 ${s.sunrise}")
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, SunriseMediumWidget::class.java) }
}

// ========== 日出日落·小(2x2) ==========
class SunriseSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_sunrise_small)
            v.setTextViewText(R.id.widget_sunset, s.sunset)
            v.setTextViewText(R.id.widget_sunrise, "明日日出 ${s.sunrise}")
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, SunriseSmallWidget::class.java) }
}

// ========== 紫外线(4x2) ==========
class UvWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_uv)
            v.setTextViewText(R.id.widget_city, s.city)
            v.setTextViewText(R.id.widget_temp, "${s.temp}°")
            v.setTextViewText(R.id.widget_text_range, "${s.text}  ${s.range}")
            v.setTextViewText(R.id.widget_uv, "${s.uvLevel} ${s.uv}")
            v.setTextViewText(R.id.widget_uv_tip, when {
                s.uv.toIntOrNull() ?: 0 >= 8 -> "尽量避免外出"
                s.uv.toIntOrNull() ?: 0 >= 6 -> "注意防晒"
                s.uv.toIntOrNull() ?: 0 >= 3 -> "涂抹防晒霜"
                else -> "紫外线较弱"
            })
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, UvWidget::class.java) }
}

// ========== 气象预警(4x2) ==========
class AlertWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = MoyunApp.prefs
        val hasAlert = prefs.widgetAlertTitle.isNotBlank()
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_alert)
            if (hasAlert) {
                v.setViewVisibility(R.id.alert_card, android.view.View.VISIBLE)
                v.setViewVisibility(R.id.widget_alert_empty, android.view.View.GONE)
                v.setTextViewText(R.id.widget_alert_title, prefs.widgetAlertTitle)
                v.setTextViewText(R.id.widget_alert_content, prefs.widgetAlertContent)
                v.setTextViewText(R.id.widget_alert_level, prefs.widgetAlertLevel)
                v.setTextViewText(R.id.widget_alert_time, prefs.widgetAlertTime)
                v.setTextViewText(R.id.widget_alert_region, prefs.widgetAlertRegion)
            } else {
                v.setViewVisibility(R.id.alert_card, android.view.View.GONE)
                v.setViewVisibility(R.id.widget_alert_empty, android.view.View.VISIBLE)
            }
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, AlertWidget::class.java) }
}

// ========== 台风路径(4x2) ==========
class TyphoonWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = MoyunApp.prefs
        val hasTyphoon = prefs.widgetTyphoonName.isNotBlank()
        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_typhoon)
            if (hasTyphoon) {
                v.setViewVisibility(R.id.widget_typhoon_empty, android.view.View.GONE)
                v.setTextViewText(R.id.widget_typhoon_name, prefs.widgetTyphoonName)
                v.setTextViewText(R.id.widget_typhoon_status, prefs.widgetTyphoonStatus.ifBlank { "活动中" })
                v.setTextViewText(R.id.widget_typhoon_dist, prefs.widgetTyphoonDist)
                v.setTextViewText(R.id.widget_typhoon_speed, prefs.widgetTyphoonSpeed)
                v.setTextViewText(R.id.widget_typhoon_power, prefs.widgetTyphoonPower)
                v.setTextViewText(R.id.widget_typhoon_pressure, prefs.widgetTyphoonPressure)
            } else {
                v.setViewVisibility(R.id.widget_typhoon_empty, android.view.View.VISIBLE)
            }
            v.setOnClickPendingIntent(R.id.widget_root, launchIntent(context))
            manager.updateAppWidget(id, v)
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, TyphoonWidget::class.java) }
}
