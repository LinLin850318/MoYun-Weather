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

    override fun onAppWidgetOptionsChanged(
        context: Context, mgr: AppWidgetManager, id: Int, newOptions: android.os.Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, mgr, id, newOptions)
        runCatching { updateOne(context, mgr, id) }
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
                val mW0 = opts2?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
                val mH0 = opts2?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
                // 灵动天气卡默认 4x2 扁横卡：首次 options 尚未就绪时按 250x110 选 middle 背景，
                // 避免落到 2x2 方图被横向拉伸
                val mW = if (mW0 > 0) mW0 else 250
                val mH = if (mH0 > 0) mH0 else 110
                val night = isNightNow(s.city, s.text)
                // v1.9.65：OPPO 真实渲染方案——主题背景位图+渐变罩+夜间深色罩合成（RemoteViews 预合成）
                OppoCardBg.composeInto(context, views, R.id.oppo_bg, s.text, night, mW, mH)
                // 全幅动画层隐藏防遮挡
                runCatching { views.setViewVisibility(R.id.oppo_anim, android.view.View.GONE) }

                // 逐小时行：固定 6 项（OPPO 小时卡 6 列）
                val hourCount = 6
                // 快照无逐时数据时，用主温度和今日高低温插值兜底，不显示 --
                val mainTemp = s.temp.toIntOrNull()
                val rangeNums = Regex("-?\\d+").findAll(s.range).map { it.value.toIntOrNull() }.filterNotNull().toList()
                val rLow = rangeNums.getOrNull(0)
                val rHigh = rangeNums.getOrNull(1)
                // 无论快照逐时几项都补齐到 hourCount 列（与实况卡共用同一套插值兜底）
                val hours = WidgetData.ensureHours(s, hourCount)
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
