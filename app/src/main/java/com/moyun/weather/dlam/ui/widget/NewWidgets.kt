package com.moyun.weather.dlam.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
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

/**
 * OPPO 1:1 卡片背景（card_* 整卡背景，随天气 + 昼夜切换）。
 * 完整复制自 OPPO 天气 APK 的 26 张背景；夜间优先使用 *_night 变体，缺省回退日间版。
 */
fun cardBgResSized(text: String, isNight: Boolean, minW: Int, minH: Int): Int {
    val k = keyForBg(text)
    // 按真实宽高比匹配 OPPO 原版背景，避免错用比例导致拉伸变形：
    //  4x4 大方卡(≈250x250, 比1.0)        -> 4x4(0.94)
    //  4x2 扁横条(≈250x110, 比2.3)        -> middle 专用(2.14)
    //  4x3 横卡  (≈250x180, 比1.39)       -> 标准 2x4(1.87)
    //  2x2 小方卡(≈110x110, 比1.0)        -> 2x2(0.94)
    val isBig = minW >= 240 && minH >= 240
    val isMiddle = !isBig && minW >= 240 && minH in 1..140   // 很扁的横条
    val isWide = !isBig && !isMiddle && minW >= 240          // 普通横卡
    val size = when { isBig -> "4x4"; (isWide || isMiddle) -> "2x4"; else -> "2x2" }
    val period = if (isNight) "night" else periodOfDay()
    val dayFallbacks = when (period) {
        "morning" -> listOf("morning", "daytime")
        "evening" -> listOf("evening", "daytime")
        else -> listOf("daytime")
    }

    // 反射取资源，命中即返回
    fun tryRes(name: String): Int? {
        val v = runCatching { R.drawable::class.java.getField(name).getInt(null) }.getOrNull()
        return if (v != null && v != 0) v else null
    }

    // ① 宽卡（4x2 实况/小时卡）：优先 OPPO middle 专用完整背景（图1同款紫色天空，944x444，整卡深色不透壁纸）
    if (isMiddle) {
        // 仅很扁的 4x2 横条才用 OPPO middle 专用背景（比例 2.14）；
        // 4x3 横卡若误用会被纵向拉长，故只在此处走 middle
        middleDarkRes(k, period)?.let { n -> tryRes(n)?.let { return it } }
    }

    // ② 按尺寸 + dark（白天深色版，白字清晰）→ night 夜间普通版（本身深色）→ 普通版
    val cand = mutableListOf<String>()
    if (isNight) {
        cand.add("weather_quick_card_${k}_night_${size}")
        cand.add("weather_quick_card_${k}_dark_daytime_${size}")
    } else {
        for (tm in dayFallbacks) cand.add("weather_quick_card_${k}_dark_${tm}_${size}")
        for (tm in dayFallbacks) cand.add("weather_quick_card_${k}_${tm}_${size}")
        cand.add("weather_quick_card_${k}_night_${size}")
    }
    for (n in cand) { tryRes(n)?.let { return it } }

    // ③ 兜底：经典全彩不透明渐变（绝不透壁纸）
    return when (k) {
        "thunder", "storms", "hailstone" -> R.drawable.widget_bg_thunder
        "snow", "sleet" -> R.drawable.widget_bg_snow
        "drizzle" -> R.drawable.widget_bg_drizzle
        "fog" -> R.drawable.widget_bg_fog
        "haze" -> R.drawable.widget_bg_haze
        "sandstorm" -> R.drawable.widget_bg_sandstorm
        "wind" -> R.drawable.widget_bg_wind
        "overcast" -> R.drawable.widget_bg_overcast
        "cloudy" -> R.drawable.widget_bg_cloudy
        "night" -> R.drawable.widget_bg_night
        else -> R.drawable.widget_bg_sunny
    }
}

/** 宽卡 middle 专用完整背景（OPPO 4x2 小时/实况卡，特殊命名），无此资源返回 null */
private fun middleDarkRes(k: String, period: String): String? = when (k) {
    "sunny" -> if (period == "evening" || period == "morning")
        "weather_quick_card_sunning_evening_middle_dark_bg" else null
    "cloudy" -> when (period) {
        "evening" -> "weather_quick_card_cloudy_evening_middle_dark_bg"
        "morning" -> "weather_quick_card_cloudy_morning_middle_dark_bg"
        else -> "weather_quick_card_cloudy_evening_middle_dark_bg"
    }
    "fog" -> "weather_quick_card_fog_middle_dark_bg"
    "snow", "sleet" -> "weather_quick_card_snow_middle_dark_bg"
    "thunder", "storms", "hailstone" -> "weather_quick_card_thunder_middle_dark_bg"
    else -> null
}

fun cardBgRes(text: String, isNight: Boolean): Int {
    val night = if (isNight) "_night" else ""
    return when {
        text.contains("冰雹") -> if (isNight) R.drawable.card_hail else R.drawable.card_hail
        text.contains("雷") -> if (isNight) R.drawable.card_thunder_storm else R.drawable.card_thunder_shower
        text.contains("雪") -> when {
            text.contains("暴雪") -> R.drawable.card_heavy_snow
            text.contains("大雪") -> R.drawable.card_heavy_snow
            text.contains("中雪") -> R.drawable.card_middle_snow
            else -> if (isNight) R.drawable.card_light_snow else R.drawable.card_light_snow
        }
        text.contains("雨") -> when {
            text.contains("暴雨") || text.contains("大雨") -> R.drawable.card_heavy_rain
            text.contains("中雨") -> R.drawable.card_middle_rain
            text.contains("冻雨") -> R.drawable.card_freezing_rain
            text.contains("雨夹雪") -> R.drawable.card_sleet
            else -> if (isNight) R.drawable.card_light_rain else R.drawable.card_light_rain
        }
        text.contains("霾") -> R.drawable.card_smog
        text.contains("沙") || text.contains("尘") || text.contains("浮尘") -> R.drawable.card_sand_dust
        text.contains("雾") -> R.drawable.card_fog
        text.contains("阴") -> if (isNight) R.drawable.card_overcast else R.drawable.card_overcast
        text.contains("多云") -> if (isNight) R.drawable.card_cloudy_night else R.drawable.card_cloudy
        text.contains("风") -> R.drawable.card_wind
        text.contains("晴") || text.contains("云") -> if (isNight) R.drawable.card_sunny_night else R.drawable.card_sunny
        else -> if (isNight) R.drawable.card_sunny_night else R.drawable.card_sunny
    }
}

/** 由快照的 sunrise/sunset（HH:mm）判断当前是否为夜间；缺数据按 日出6点/日落18点 兜底 */
fun isNightNow(sunrise: String, sunset: String): Boolean {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    fun parse(s: String, def: Int): Int = runCatching { s.split(":")[0].toInt() }.getOrDefault(def)
    val sh = parse(sunrise, 6); val eh = parse(sunset, 18)
    return if (sh >= eh) hour >= sh || hour < eh else hour < sh || hour >= eh
}

private fun refreshBroadcast(context: Context, cls: Class<*>) {
    runCatching {
        val mgr = AppWidgetManager.getInstance(context)
        val cn = ComponentName(context, cls)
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

/** 安全操作RemoteViews，所有调用包裹try-catch */
private fun RemoteViews.safeText(viewId: Int, text: String) {
    try { setTextViewText(viewId, text) } catch (e: Exception) { Log.w("Widget", "safeText $viewId failed: ${e.message}") }
}
private fun RemoteViews.safeImage(viewId: Int, resId: Int) {
    try { setImageViewResource(viewId, resId) } catch (e: Exception) { Log.w("Widget", "safeImage $viewId failed: ${e.message}") }
}
private fun RemoteViews.safeClick(viewId: Int, pi: PendingIntent) {
    try { setOnClickPendingIntent(viewId, pi) } catch (e: Exception) { Log.w("Widget", "safeClick $viewId failed: ${e.message}") }
}
private fun RemoteViews.safeAdd(containerId: Int, child: RemoteViews) {
    try { addView(containerId, child) } catch (e: Exception) { Log.w("Widget", "safeAdd $containerId failed: ${e.message}") }
}
private fun RemoteViews.safeRemove(containerId: Int) {
    try { removeAllViews(containerId) } catch (e: Exception) { Log.w("Widget", "safeRemove $containerId failed: ${e.message}") }
}
private fun RemoteViews.safeVisible(viewId: Int, visible: Boolean) {
    try { setViewVisibility(viewId, if (visible) android.view.View.VISIBLE else android.view.View.GONE) } catch (e: Exception) { Log.w("Widget", "safeVisible $viewId failed: ${e.message}") }
}

/**
 * 按组件实际可用高度决定「逐小时 / 多日」最多显示几项，**用于修复小组件显示不全**。
 *
 * 背景：本工程小组件布局普遍是「主信息区(layout_weight=1) + 底部条(wrap_content)」纵向堆叠。
 * 底部每个 item 约需 46dp（时间 11sp + 图标 24dp + 温度 13sp + 间距）。当用户把组件缩到
 * 2 行格（约 110dp）时，若仍按 3 行格设计塞 5~6 项，底部条会被挤出容器 → 内容被裁切（用户反馈）。
 *
 * @param manager AppWidgetManager
 * @param id      组件 id
 * @param full    空间充足时显示的项数（3 行格）
 * @param compact 空间紧张时显示的项数（2 行格），保证每项都完整可见而非被裁一半
 */
private fun hourCountFor(
    manager: AppWidgetManager,
    id: Int,
    full: Int,
    compact: Int = 3
): Int {
    val opts = try { manager.getAppWidgetOptions(id) } catch (e: Exception) { null }
    val minH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
    val maxH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
    val smallest = if (minH > 0) minH else maxH
    // 2 行格约 110~149dp；低于 150dp 视为紧凑容器
    return if (smallest > 0 && smallest < 150) compact else full
}

/**
 * 实时天气系列统一背景：按 尺寸(2x2/2x4/4x4) × 天气 × 昼夜 预合成炫彩不透明云层整卡，
 * 修复早期固定 widget_bg_sunny 不随天气变化、以及 _bg 半透明图透壁纸的问题。
 * 任何失败都回退到不透明经典渐变，保证组件绝不透明/绝不空白。
 */
private fun RemoteViews.applyRealtimeBg(
    context: Context, manager: AppWidgetManager, id: Int, s: WidgetData.Snapshot
) {
    try {
        val opts = runCatching { manager.getAppWidgetOptions(id) }.getOrNull()
        var mW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        var mH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        // options 未就绪时按方卡兜底，避免落到错误比例
        if (mW <= 0) mW = 180
        if (mH <= 0) mH = 180
        val night = isNightNow(s.sunrise, s.sunset)
        WidgetBackground.composeInto(context, this, R.id.widget_bg, s.text, night, mW, mH)
    } catch (e: Exception) {
        Log.w("Widget", "applyRealtimeBg failed: ${e.message}")
        runCatching { setImageViewResource(R.id.widget_bg, cardBgResSized(s.text, false, 180, 180)) }
    }
}

/** 安全获取widget数据快照，失败时返回默认值（缺数据一律 "--"，不伪造具体数值） */
private fun safeSnapshot(context: Context): WidgetData.Snapshot {
    return try { WidgetData.snapshot(context) } catch (e: Exception) {
        Log.e("Widget", "snapshot failed: ${e.message}")
        WidgetData.Snapshot(
            city = "我的位置", temp = "--", text = "晴", range = "",
            aqi = "", aqiCategory = "", hourly = emptyList(), daily = emptyList(),
            sunrise = "--", sunset = "--", uv = "", uvLevel = ""
        )
    }
}

/** 创建多日天气占位项（数据为空时显示） */
private fun dayPlaceholder(context: Context, day: String): RemoteViews {
    val dv = RemoteViews(context.packageName, R.layout.widget_day_item)
    dv.safeText(R.id.d_day, day)
    dv.safeImage(R.id.d_icon, R.drawable.w_clear)
    dv.safeText(R.id.d_range, "--/--")
    return dv
}

/** 创建逐小时占位项 */
private fun hourPlaceholder(context: Context, time: String): RemoteViews {
    val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
    hv.safeText(R.id.h_time, time)
    hv.safeText(R.id.h_temp, "--°")
    hv.safeImage(R.id.h_icon, R.drawable.w_clear)
    return hv
}

// ========== 实时天气·胶囊(1x1) ==========
class RealtimeTinyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_tiny)
                v.applyRealtimeBg(context, manager, id, s)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 1x1 尺寸过小，不放置切换/刷新按钮（点击整卡进入应用）
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "TinyWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeTinyWidget::class.java) }
}

// ========== 实时天气·小(2x2) ==========
class RealtimeSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        // 快照无温度时触发后台取数（新装/清数据后避免一直显示 --°）
        if (s.temp == "--") runCatching {
            context.startService(android.content.Intent(context, WidgetUpdateService::class.java))
        }
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_small)
                v.applyRealtimeBg(context, manager, id, s)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text, s.text)
                v.safeText(R.id.widget_range, s.range)
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "SmallWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeSmallWidget::class.java) }
}

// ========== 实时天气·中(3x2) ==========
class RealtimeMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_medium)
                v.applyRealtimeBg(context, manager, id, s)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                v.safeRemove(R.id.hourly_container)
                val hours = s.hourly.ifEmpty {
                    WidgetData.hourPlaceholders(6)
                }
                // 【修复显示不全】按容器高度自适应条数，2 行格时只放 3 项，保证完整不裁
                hours.take(hourCountFor(manager, id, full = 5)).forEach { h ->
                    val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                    hv.safeText(R.id.h_time, WidgetData.widgetHourLabel(h.time))
                    hv.safeText(R.id.h_temp, "${h.temp}°")
                    hv.safeImage(R.id.h_icon, weatherIcon(h.icon))
                    v.safeAdd(R.id.hourly_container, hv)
                }
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "MediumWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeMediumWidget::class.java) }
}

// ========== 实时天气·大(3x3) ==========
class RealtimeLargeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_realtime_large)
                v.applyRealtimeBg(context, manager, id, s)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                // 逐小时
                v.safeRemove(R.id.hourly_container)
                val hours = s.hourly.ifEmpty {
                    WidgetData.hourPlaceholders(6)
                }
                // 【修复显示不全】按容器高度自适应条数
                hours.take(hourCountFor(manager, id, full = 6)).forEach { h ->
                    val hv = RemoteViews(context.packageName, R.layout.widget_hour_item)
                    hv.safeText(R.id.h_time, WidgetData.widgetHourLabel(h.time))
                    hv.safeText(R.id.h_temp, "${h.temp}°")
                    hv.safeImage(R.id.h_icon, weatherIcon(h.icon))
                    v.safeAdd(R.id.hourly_container, hv)
                }
                // 多日
                v.safeRemove(R.id.daily_container)
                val days = s.daily.ifEmpty {
                    listOf("今天", "明天", "后天", "周四", "周五").map { WidgetData.DayItem(it, "", "晴", "--/--") }
                }
                days.take(hourCountFor(manager, id, full = 4, compact = 2)).forEach { d ->
                    val dv = RemoteViews(context.packageName, R.layout.widget_day_item)
                    dv.safeText(R.id.d_day, d.day.ifBlank { "今天" })
                    dv.safeText(R.id.d_date, d.date)
                    dv.safeImage(R.id.d_icon, weatherIcon(d.icon))
                    dv.safeText(R.id.d_range, d.range)
                    v.safeAdd(R.id.daily_container, dv)
                }
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "LargeWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, RealtimeLargeWidget::class.java) }
}

// ========== 多日天气(4x2) ==========
class DailyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_daily)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text, s.text)
                v.safeText(R.id.widget_aqi, if (s.aqi.isNotBlank()) "${s.aqiCategory} ${s.aqi}" else "")
                v.safeImage(R.id.widget_icon, weatherIcon(s.text))
                v.safeRemove(R.id.daily_container)
                // 关键修复：数据为空时显示占位，避免空白
                val days = s.daily.ifEmpty {
                    listOf("今天", "明天", "后天", "周四", "周五").map { WidgetData.DayItem(it, "", "晴", "--/--") }
                }
                days.take(hourCountFor(manager, id, full = 5, compact = 3)).forEach { d ->
                    val dv = RemoteViews(context.packageName, R.layout.widget_day_item)
                    dv.safeText(R.id.d_day, d.day.ifBlank { "今天" })
                    dv.safeText(R.id.d_date, d.date)
                    dv.safeImage(R.id.d_icon, weatherIcon(d.icon))
                    dv.safeText(R.id.d_range, d.range)
                    v.safeAdd(R.id.daily_container, dv)
                }
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "DailyWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, DailyWidget::class.java) }
}

// ========== 日出日落·中(3x2) ==========
class SunriseMediumWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_sunrise_medium)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeText(R.id.widget_sunset, s.sunset)
                v.safeText(R.id.widget_sunrise, "明日日出 ${s.sunrise}")
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "SunriseMedium update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, SunriseMediumWidget::class.java) }
}

// ========== 日出日落·小(2x2) ==========
class SunriseSmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_sunrise_small)
                v.safeText(R.id.widget_sunset, s.sunset)
                v.safeText(R.id.widget_sunrise, "明日日出 ${s.sunrise}")
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "SunriseSmall update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, SunriseSmallWidget::class.java) }
}

// ========== 紫外线(2x2) ==========
class UvWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_uv)
                v.safeText(R.id.widget_city, s.city)
                v.safeText(R.id.widget_temp, "${s.temp}°")
                v.safeText(R.id.widget_text_range, "${s.text}  ${s.range}")
                v.safeText(R.id.widget_uv, if (s.uv.isBlank()) "--" else "${s.uvLevel} ${s.uv}")
                // UV 缺失时必须显示"--"：旧实现 `?: 0` 会把"无数据"当成 0，
                // 从而给出"无需防护"这类**基于不存在数据的确定性建议**
                val uvVal = s.uv.toIntOrNull()
                v.safeText(R.id.widget_uv_tip, when {
                    uvVal == null -> "--"
                    uvVal >= 11 -> "避免外出"
                    uvVal >= 8 -> "防晒必备"
                    uvVal >= 6 -> "注意防晒"
                    uvVal >= 3 -> "适当防护"
                    else -> "无需防护"
                })
                // 多尺寸独立背景：按组件真实尺寸 + 主题 + 天气逐卡合成（含云层叠加）
                v.applyRealtimeBg(context, manager, id, s)
                WidgetWeatherAnim.applyToWidget(v, s.text)
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "UvWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, UvWidget::class.java) }
}

// ========== 实时气象预警(3x2) ==========
class AlertWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = MoyunApp.prefs
        // 背景动画与其它组件共用同一份快照读取，避免同一套天气出现两种背景
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_alert)
                val hasAlert = prefs.widgetAlertTitle.isNotBlank()
                if (hasAlert) {
                    v.safeVisible(R.id.alert_card, true)
                    v.safeVisible(R.id.widget_alert_empty, false)
                    v.safeText(R.id.widget_alert_title, prefs.widgetAlertTitle)
                    v.safeText(R.id.widget_alert_content, prefs.widgetAlertContent)
                    v.safeText(R.id.widget_alert_level, prefs.widgetAlertLevel)
                    v.safeText(R.id.widget_alert_time, prefs.widgetAlertTime)
                    v.safeText(R.id.widget_alert_region, prefs.widgetAlertRegion)
                } else {
                    v.safeVisible(R.id.alert_card, false)
                    v.safeVisible(R.id.widget_alert_empty, true)
                }
                WidgetWeatherAnim.applyToWidget(v, s.text.ifBlank { "雷阵雨" })
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "AlertWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, AlertWidget::class.java) }
}

// ========== 实时台风路径(4x3) ==========
class TyphoonWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = MoyunApp.prefs
        // 背景动画与其它组件共用同一份快照读取，避免同一套天气出现两种背景
        val s = safeSnapshot(context)
        val pi = launchIntent(context)
        for (id in ids) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_typhoon)
                val hasTyphoon = prefs.widgetTyphoonName.isNotBlank()
                if (hasTyphoon) {
                    v.safeVisible(R.id.widget_typhoon_status, true)
                    v.safeVisible(R.id.widget_typhoon_empty, false)
                    v.safeText(R.id.widget_typhoon_name, prefs.widgetTyphoonName)
                    v.safeText(R.id.widget_typhoon_dist, prefs.widgetTyphoonDist)
                    v.safeText(R.id.widget_typhoon_speed, prefs.widgetTyphoonSpeed)
                    v.safeText(R.id.widget_typhoon_power, prefs.widgetTyphoonPower)
                    v.safeText(R.id.widget_typhoon_pressure, prefs.widgetTyphoonPressure)
                } else {
                    v.safeVisible(R.id.widget_typhoon_status, false)
                    v.safeVisible(R.id.widget_typhoon_empty, true)
                }
                WidgetWeatherAnim.applyToWidget(v, s.text.ifBlank { "中雨" })
                v.safeClick(R.id.widget_root, pi)
                // 刷新/切换按钮（仅含该元素的布局生效；其余布局该 id 不存在时被 RemoteViews 忽略）
                v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
                v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
                manager.updateAppWidget(id, v)
            } catch (e: Exception) {
                Log.e("Widget", "TyphoonWidget update failed: ${e.message}")
            }
        }
    }
    companion object { fun refreshAll(c: Context) = refreshBroadcast(c, TyphoonWidget::class.java) }
}


/** 天气文本 → OPPO 背景资源名前缀 */
private fun keyForBg(text: String): String = when {
    text.contains("雷") -> "thunder"
    text.contains("冰雹") -> "hailstone"
    text.contains("雨夹雪") || text.contains("冻雨") -> "sleet"
    text.contains("雪") || text.contains("霜") -> "snow"
    text.contains("暴雨") || text.contains("大雨") || text.contains("风暴") -> "storms"
    text.contains("雨") || text.contains("毛毛雨") -> "drizzle"
    text.contains("沙") || text.contains("尘") -> "sandstorm"
    text.contains("霾") || text.contains("烟") -> "haze"
    text.contains("雾") -> "fog"
    text.contains("风") -> "wind"
    text.contains("阴") -> "overcast"
    text.contains("多云") || text.contains("云") -> "cloudy"
    else -> "sunny"
}

/** 当前时段：morning/evening/daytime */
private fun periodOfDay(): String {
    val h = runCatching { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }.getOrDefault(12)
    return when {
        h in 5..8 -> "morning"
        h in 17..19 -> "evening"
        else -> "daytime"
    }
}