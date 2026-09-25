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

/** 根据天气类型返回动画背景drawable */
private fun weatherAnimBg(text: String): Int = when {
    text.contains("雷") -> R.drawable.widget_thunder_anim
    text.contains("雪") -> R.drawable.widget_snow_anim
    text.contains("雨") -> R.drawable.widget_rain_anim
    text.contains("雾") || text.contains("霾") -> R.drawable.widget_cloudy_anim
    text.contains("阴") -> R.drawable.widget_cloudy_anim
    text.contains("多云") || text.contains("云") -> R.drawable.widget_cloudy_anim
    else -> R.drawable.widget_sunny_anim
}

/** 安全设置widget背景为动画drawable */
private fun RemoteViews.safeAnimBg(viewId: Int, text: String) {
    runCatching { setInt(viewId, "setBackgroundResource", weatherAnimBg(text)) }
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

/** 安全设置文本，避免ID不存在导致崩溃 */
private fun RemoteViews.safeText(viewId: Int, text: String) {
    runCatching { setTextViewText(viewId, text) }
}

/** 安全设置图片资源 */
private fun RemoteViews.safeImage(viewId: Int, resId: Int) {
    runCatching { setImageViewResource(viewId, resId) }
}

/** 安全设置点击事件 */
private fun RemoteViews.safeClick(viewId: Int, pi: PendingIntent) {
    runCatching { setOnClickPendingIntent(viewId, pi) }
}

/** 安全添加子视图到容器 */
private fun RemoteViews.safeAdd(containerId: Int, child: RemoteViews) {
    runCatching { addView(containerId, child) }
}

/** 安全移除所有子视图 */
private fun RemoteViews.safeRemove(containerId: Int) {
    runCatching { removeAllViews(containerId) }
}

// ========== 实时天气·胶囊(1x1) ==========
class RealtimeTinyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_tiny)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeTinyWidget::class.java) }
}

// ========== 实时天气·小(2x2) ==========
class RealtimeSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_small)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text, s.text)
                v.safeText(R.id.widget_range, s.range)
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeSmallWidget::class.java) }
}

// ========== 实时天气·中(3x2) ==========
class RealtimeMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_medium)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                v.safeRemove(R.id.hourly_container)
                s.hourly.take(5).forEach { h ->
                    val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                    hv.safeText(R.id.h_time, h.time)
                    hv.safeText(R.id.h_temp, "${h.temp}°")
                    hv.safeImage(R.id.h_icon, weatherIcon(h.icon))
                    v.safeAdd(R.id.hourly_container, hv)
                }
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeMediumWidget::class.java) }
}

// ========== 实时天气·大(4x3) ==========
class RealtimeLargeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_large)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                // 逐小时
                v.safeRemove(R.id.hourly_container)
                s.hourly.take(6).forEach { h ->
                    val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                    hv.safeText(R.id.h_time, h.time)
                    hv.safeText(R.id.h_temp, "${h.temp}°")
                    hv.safeImage(R.id.h_icon, weatherIcon(h.icon))
                    v.safeAdd(R.id.hourly_container, hv)
                }
                // 多日
                v.safeRemove(R.id.daily_container)
                s.daily.take(4).forEach { d ->
                    val dv = RemoteViews(context.packageName, R.layout.widget_day_item)
                    dv.safeText(R.id.d_day, "${d.day} ${d.date}")
                    dv.safeImage(R.id.d_icon, weatherIcon(d.icon))
                    dv.safeText(R.id.d_range, d.range)
                    v.safeAdd(R.id.daily_container, dv)
                }
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeLargeWidget::class.java) }
}

// ========== 多日天气(4x2) ==========
class DailyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_daily)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text, s.text)
                v.safeText(R.id.widget_aqi, "${s.aqiCategory} ${s.aqi}")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                v.safeRemove(R.id.daily_container)
                s.daily.take(5).forEach { d ->
                    val dv = RemoteViews(context.packageName, R.layout.widget_day_item)
                    dv.safeText(R.id.d_day, "${d.day} ${d.date}")
                    dv.safeImage(R.id.d_icon, weatherIcon(d.icon))
                    dv.safeText(R.id.d_range, d.range)
                    v.safeAdd(R.id.daily_container, dv)
                }
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, DailyWidget::class.java) }
}

// ========== 日出日落·中(3x2) ==========
class SunriseMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_sunrise_medium)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeText(R.id.widget_sunset, s.sunset)
                v.safeText(R.id.widget_sunrise, "明日日出 ${s.sunrise}")
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, SunriseMediumWidget::class.java) }
}

// ========== 日出日落·小(2x2) ==========
class SunriseSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_sunrise_small)
                v.safeText(R.id.widget_sunset, s.sunset)
                v.safeText(R.id.widget_sunrise, "明日日出 ${s.sunrise}")
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, SunriseSmallWidget::class.java) }
}

// ========== 紫外线(2x2) ==========
class UvWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = WidgetData.snapshot(context)
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_uv)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeText(R.id.widget_uv, "${s.uvLevel} ${s.uv}")
                val uvVal = s.uv.toIntOrNull() ?: 0
                v.safeText(R.id.widget_uv_tip, when {
                    uvVal >= 8 -> "尽量避免外出"
                    uvVal >= 6 -> "注意防晒"
                    uvVal >= 3 -> "涂抹防晒霜"
                    else -> "紫外线较弱"
                })
                v.safeAnimBg(R.id.widget_root, s.text)
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, UvWidget::class.java) }
}

// ========== 气象预警(3x2) ==========
class AlertWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = MoyunApp.prefs
        val hasAlert = prefs.widgetAlertTitle.isNotBlank()
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_alert)
                if (hasAlert) {
                    runCatching { v.setViewVisibility(R.id.alert_card, android.view.View.VISIBLE) }
                    runCatching { v.setViewVisibility(R.id.widget_alert_empty, android.view.View.GONE) }
                    v.safeText(R.id.widget_alert_title, prefs.widgetAlertTitle)
                    v.safeText(R.id.widget_alert_content, prefs.widgetAlertContent)
                    v.safeText(R.id.widget_alert_level, prefs.widgetAlertLevel)
                    v.safeText(R.id.widget_alert_time, prefs.widgetAlertTime)
                    v.safeText(R.id.widget_alert_region, prefs.widgetAlertRegion)
                } else {
                    runCatching { v.setViewVisibility(R.id.alert_card, android.view.View.GONE) }
                    runCatching { v.setViewVisibility(R.id.widget_alert_empty, android.view.View.VISIBLE) }
                }
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, AlertWidget::class.java) }
}

// ========== 实时台风路径(3x3) ==========
class TyphoonWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = MoyunApp.prefs
        val hasTyphoon = prefs.widgetTyphoonName.isNotBlank()
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_typhoon)
                if (hasTyphoon) {
                    runCatching { v.setViewVisibility(R.id.widget_typhoon_status, android.view.View.VISIBLE) }
                    runCatching { v.setViewVisibility(R.id.widget_typhoon_empty, android.view.View.GONE) }
                    v.safeText(R.id.widget_typhoon_name, prefs.widgetTyphoonName)
                    v.safeText(R.id.widget_typhoon_dist, prefs.widgetTyphoonDist)
                    v.safeText(R.id.widget_typhoon_speed, prefs.widgetTyphoonSpeed)
                    v.safeText(R.id.widget_typhoon_power, prefs.widgetTyphoonPower)
                    v.safeText(R.id.widget_typhoon_pressure, prefs.widgetTyphoonPressure)
                } else {
                    runCatching { v.setViewVisibility(R.id.widget_typhoon_status, android.view.View.GONE) }
                    runCatching { v.setViewVisibility(R.id.widget_typhoon_empty, android.view.View.VISIBLE) }
                }
                v.safeClick(R.id.widget_root, launchIntent(context))
                manager.updateAppWidget(id, v)
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, TyphoonWidget::class.java) }
}

/** 刷新所有小组件 */
object WidgetRefresher {
    fun refreshAll(context: Context) {
        RealtimeTinyWidget.refreshAll(context)
        RealtimeSmallWidget.refreshAll(context)
        RealtimeMediumWidget.refreshAll(context)
        RealtimeLargeWidget.refreshAll(context)
        DailyWidget.refreshAll(context)
        SunriseSmallWidget.refreshAll(context)
        SunriseMediumWidget.refreshAll(context)
        UvWidget.refreshAll(context)
        AlertWidget.refreshAll(context)
        TyphoonWidget.refreshAll(context)
    }
}
