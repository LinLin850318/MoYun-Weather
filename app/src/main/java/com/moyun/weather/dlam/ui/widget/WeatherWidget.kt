package com.moyun.weather.dlam.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.moyun.weather.dlam.MainActivity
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
        // 与「小时天气 / 灵动天气卡」共用 WidgetData.snapshot()：
        // 旧实现直读 prefs.widget*，绕过了 snapshot() 的整份同源兜底，
        // 在快照字段缺失时会与其它组件拼出不同的城市/温度/天气组合。
        val s = runCatching { WidgetData.snapshot(context) }.getOrElse {
            WidgetData.Snapshot(
                city = "我的位置", temp = "--", text = "晴", range = "",
                aqi = "", aqiCategory = "", hourly = emptyList(), daily = emptyList(),
                sunrise = "--", sunset = "--", uv = "", uvLevel = ""
            )
        }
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
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text, s.text)
                v.safeText(R.id.widget_range, s.range)
                // AQI 缺失时显示 "--"（与「多日天气」一致），不再留空导致同一组件内空缺
                v.safeText(R.id.widget_aqi, if (s.aqi.isNotBlank()) "AQI ${s.aqi}" else "AQI --")
                // 逐小时条（图1 同款：现在 / 20:00 / 21:00 … 图标+温度）
                // addView 是 RemoteViews 官方支持的动态子视图 API，无需自定义 View
                //
                // 【修复显示不全】按组件实际可用高度自适应小时数：
                // 布局是「大温度顶区(weight=1) + 逐小时条(wrap_content)」纵向堆叠，
                // 逐小时条约需 46dp（时间 11sp + 图标 24dp + 温度 13sp + 间距）。
                // 若容器只有 2 行格（约 110dp），塞 6 个小时项会把底栏挤出可视区 → 被裁切。
                // 故按 minHeight 决定条数：矮容器 3 个（保证完整不裁），正常/大容器 6 个。
                val opts = runCatching { manager.getAppWidgetOptions(id) }.getOrNull()
                val minH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
                val maxH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
                val hourCount = when {
                    maxH > 0 && maxH < 150 -> 3
                    minH > 0 && minH < 150 -> 3
                    else -> 6
                }
                runCatching { v.removeAllViews(R.id.hourly_container) }
                val hours = s.hourly.ifEmpty {
                    listOf("现在", "1小时", "2小时", "3小时", "4小时", "5小时")
                        .map { WidgetData.HourItem(it, "--", s.text) }
                }
                hours.take(hourCount).forEach { h ->
                    runCatching {
                        val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                        hv.safeText(R.id.h_time, h.time)
                        hv.safeText(R.id.h_temp, "${h.temp}°")
                        hv.safeImage(R.id.h_icon, weatherIconRes(h.icon))
                        v.addView(R.id.hourly_container, hv)
                    }
                }
                // 随天气动画（含安全降级：动画不可用时自动回退静态渐变背景）
                runCatching { WidgetWeatherAnim.applyToWeatherWidget(v, s.text) }
                    .onFailure { v.safeAnimBg(R.id.widget_bg, s.text) }
                // OPPO 1:1 整卡背景（card_*，随天气/昼夜切换）
                v.setImageViewResource(R.id.widget_bg, cardBgRes(s.text, isNightNow(s.sunrise, s.sunset)))
                v.safeClick(R.id.widget_root, pi)
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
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

/** 安全设置图片 */
private fun RemoteViews.safeImage(viewId: Int, resId: Int) {
    runCatching { setImageViewResource(viewId, resId) }
}

/**
 * 天气文本 → 图标资源。
 * 优先用 OPPO 原版小时图标（`oppo_ic_hour_*`，与 App 内小时天气同一套矢量），
 * 命中不到时回退通用 `w_*`，保证一定有图、不会空白。
 */
private fun weatherIconRes(text: String): Int = when {
    text.contains("雷") -> R.drawable.w_thunder
    text.contains("雪") -> R.drawable.oppo_ic_hour_snow_light
    text.contains("雨") -> R.drawable.w_rain
    text.contains("雾") || text.contains("霾") || text.contains("沙") || text.contains("尘") ->
        R.drawable.oppo_ic_hour_haze
    text.contains("阴") -> R.drawable.oppo_ic_hour_overcast
    text.contains("多云") || text.contains("云") -> R.drawable.oppo_ic_hour_cloudy_day
    text.contains("风") -> R.drawable.oppo_ic_hour_wind
    else -> R.drawable.w_clear
}

/** 安全设置点击事件 */
private fun RemoteViews.safeClick(viewId: Int, pi: PendingIntent) {
    runCatching { setOnClickPendingIntent(viewId, pi) }
}

/** 根据天气类型返回静态渐变背景（跟随当前组件样式换肤） */
private fun weatherAnimBg(text: String): Int = WidgetWeatherAnim.widgetBgFor(text)

/** 安全设置天气渐变背景 */
private fun RemoteViews.safeAnimBg(viewId: Int, text: String) {
    runCatching { setImageViewResource(viewId, weatherAnimBg(text)) }
}
