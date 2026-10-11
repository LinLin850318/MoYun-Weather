package com.moyun.weather.dlam.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.util.AppLogger

/**
 * OPPO 风格实时天气卡片小组件（高仿 OPPO 天气桌面卡片）：
 * 蓝白渐变圆角背景，城市 + 天气描述 + 大温度 + 天气图标，
 * 底部逐小时温度行 + 分页指示点。点击进入应用。
 */
class OppoCardWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) updateOne(context, mgr, id)
    }

    companion object {
        fun updateOne(context: Context, mgr: AppWidgetManager, id: Int) {
            try {
                // 与「实况天气 / 小时天气」共用同一份快照读取，保证三者同源同刻
                val s = WidgetData.snapshot(context)
                val views = RemoteViews(context.packageName, R.layout.widget_oppo_card)
                views.setTextViewText(R.id.oppo_city, s.city)
                // 温度统一带"°"（此前此处漏了单位，与其他组件"8°"/"8"不一致）
                views.setTextViewText(R.id.oppo_temp, "${s.temp}°")
                views.setTextViewText(R.id.oppo_text, s.text)
                // 【1:1 OPPO 实况卡】温度区间（如"9°~21°"）+ AQI 行（如"AQI 64"）
                views.setTextViewText(R.id.oppo_range, s.range.ifBlank { "--" })
                val aqiText = if (s.aqi.isNotBlank()) "AQI ${s.aqi}" else ""
                views.setTextViewText(R.id.oppo_aqi, aqiText)
                // OPPO 图标动效以静态清晰优先：30dp 图标不拉伸不扭曲（全幅帧动画已隐藏）
                views.setImageViewResource(R.id.oppo_icon, weatherIcon(s.text))
                // 整卡背景：OPPO 完整体系按尺寸+天气+时段（2x2/2x4/4x4），fallback card_*
                val opts2 = runCatching { mgr.getAppWidgetOptions(id) }.getOrNull()
                val mW = opts2?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
                val mH = opts2?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
                val night = isNightNow(s.city, s.text)
                views.setImageViewResource(R.id.oppo_bg, cardBgResSized(s.text, night, mW, mH))
                // 全幅动画层隐藏防遮挡
                runCatching { views.setViewVisibility(R.id.oppo_anim, android.view.View.GONE) }

                // 逐小时行：固定 6 项（OPPO 小时卡 6 列）
                val hourCount = 6
                // 快照无逐时数据时，用主温度和今日高低温插值兜底，不显示 --
                val mainTemp = s.temp.toIntOrNull()
                val rangeNums = Regex("-?\\d+").findAll(s.range).map { it.value.toIntOrNull() }.filterNotNull().toList()
                val rLow = rangeNums.getOrNull(0)
                val rHigh = rangeNums.getOrNull(1)
                val hours = if (s.hourly.isNotEmpty()) s.hourly
                else List(hourCount) { idx ->
                    val timeLabel = if (idx == 0) "现在"
                    else WidgetData.currentHourLabel().let { l ->
                        val hh = l.substringBefore(":").toInt()
                        val h2 = if (hh + idx >= 24) hh + idx - 24 else hh + idx
                        (if (h2 < 10) "0$h2" else "$h2") + ":00"
                    }
                    val hourNow = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    val fallbackTemp = when {
                        mainTemp != null && rLow != null && rHigh != null -> {
                            val ratio = idx.toDouble() / (hourCount - 1).coerceAtLeast(1)
                            val target = if (hourNow >= 15) rLow else rHigh
                            Math.round(mainTemp + (target - mainTemp) * ratio).toString()
                        }
                        mainTemp != null -> (mainTemp - idx).toString()
                        else -> "--"
                    }
                    WidgetData.HourItem(timeLabel, fallbackTemp, s.text)
                }
                // OPPO 1:1：第一列固定"现在"，其余列绝对时间 HH:00（如 08:00/09:00）
                hours.take(hourCount).forEachIndexed { idx, h ->
                    val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                    hv.setTextViewText(R.id.h_time, if (idx == 0) "现在" else WidgetData.widgetHourLabel(h.time))
                    hv.setTextViewText(R.id.h_temp, h.temp + "°")
                    hv.setImageViewResource(R.id.h_icon, weatherIcon(h.icon))
                    views.addView(R.id.oppo_hourly, hv)
                }

                // 点击整卡进入应用
                val pi = PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                views.setOnClickPendingIntent(R.id.oppo_root, pi)
                // 刷新 / 切换样式按钮（「切换城市」按钮已按产品需求移除）
                views.setOnClickPendingIntent(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                views.setOnClickPendingIntent(R.id.widget_switch_style, WidgetRefresher.stylePi(context))

                mgr.updateAppWidget(id, views)
                AppLogger.logUserAction("Widget", "OppoCardWidget updated ${s.city} ${s.temp}°")
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("Widget", "OppoCardWidget update failed", e)
            }
        }

        /** 与 NewWidgets.weatherIcon 一致的天气文本 → 图标映射 */
        private fun weatherIcon(text: String): Int = when {
            text.contains("冰雹") -> R.drawable.w_thunder
            text.contains("雷") -> R.drawable.w_thunder
            text.contains("雪") -> R.drawable.w_snow
            text.contains("雨") -> R.drawable.w_rain
            text.contains("雾") || text.contains("霾") || text.contains("烟") -> R.drawable.w_fog
            text.contains("沙") || text.contains("尘") -> R.drawable.w_fog
            text.contains("阴") -> R.drawable.w_overcast
            text.contains("多云") || text.contains("云") -> R.drawable.w_cloudy
            else -> R.drawable.w_clear
        }
    }
}
