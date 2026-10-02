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
        // 实时性：组件更新时确保后台兜底刷新闹钟已就位（≤15 分钟）
        WidgetRefresher.schedule(context)
        for (id in ids) updateOne(context, mgr, id)
    }

    companion object {
        fun updateOne(context: Context, mgr: AppWidgetManager, id: Int) {
            try {
                val s = WidgetData.snapshot(context)
                val views = RemoteViews(context.packageName, R.layout.widget_oppo_card)
                views.setTextViewText(R.id.oppo_city, s.city)
                views.setTextViewText(R.id.oppo_temp, s.temp)
                views.setTextViewText(R.id.oppo_text, s.text)
                views.setImageViewResource(R.id.oppo_icon, weatherIcon(s.text))

                // 今日高低温（从 Snapshot.range 解析："16° ~ 8°"）
                val (hi, lo) = parseHighLow(s.range)
                views.setTextViewText(
                    R.id.oppo_hl,
                    if (hi != null && lo != null) "最高 ${hi}° / 最低 ${lo}°" else ""
                )
                // 空气质量小徽章
                val aqi = s.aqi
                if (aqi.isNotBlank() && aqi != "--") {
                    views.setViewVisibility(R.id.oppo_aqi, android.view.View.VISIBLE)
                    views.setTextViewText(R.id.oppo_aqi, "${s.aqiCategory.ifBlank { "AQI" }} $aqi")
                } else {
                    views.setViewVisibility(R.id.oppo_aqi, android.view.View.GONE)
                }

                // 真实天空静态底图（v1.9.12）：第 1 帧即完整天空，避免空白
                // 背景随「天气 + 时段」变化：按当前小时映射 dawn/day/dusk/night
                runCatching {
                    val phase = WidgetWeatherAnim.phaseForHour(
                        java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    )
                    views.setImageViewResource(
                        R.id.oppo_bg,
                        WidgetWeatherAnim.skyBitmapResWithPhase(context, s.text, phase)
                    )
                }
                // 随天气动画层：v1.9.13 起固定停用（修复跨桌面 animation-list 缩放异常），仅保留静态天空底图
                runCatching { views.setViewVisibility(R.id.oppo_anim, android.view.View.GONE) }

                // 逐小时行：最多 6 项；无数据时用占位，避免空白
                val hours = if (s.hourly.isNotEmpty()) s.hourly
                else List(6) { WidgetData.HourItem(if (it == 0) "现在" else "--", "--", s.text) }
                hours.take(6).forEach { h ->
                    val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                    hv.setTextViewText(R.id.h_time, h.time)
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

                mgr.updateAppWidget(id, views)
                AppLogger.logUserAction("Widget", "OppoCardWidget updated ${s.city} ${s.temp}°")
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("Widget", "OppoCardWidget update failed", e)
            }
        }

        /** 从 "16° ~ 8°" / "16/8" / "16~8" 解析出 (高, 低)；无法解析返回 (null,null) */
        private fun parseHighLow(range: String): Pair<String?, String?> {
            if (range.isBlank()) return Pair(null, null)
            val parts = range.split("~", "/", " ", "，", "、")
                .map { it.filter { c -> c.isDigit() || c == '-' } }
                .filter { it.isNotBlank() }
            if (parts.size < 2) return Pair(null, null)
            return parts[0] to parts[1]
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
