package com.moyun.weather.dlam.ui.widget

import android.widget.RemoteViews
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager

/**
 * 小组件「随天气动画」渲染辅助。
 *
 * ## 可靠性的三层保证（不出现载入失败）
 * 1. **资源存在性硬编码**：每种天气只映射到**已确认存在**的 `@drawable`，不做字符串拼装。
 * 2. **全链路 try/catch**：任一帧资源解析失败时，回退到静态渐变背景 [widgetBgFor]，
 *    绝不抛异常（RemoteViews 抛异常会导致整个组件"载入失败/无法添加"）。
 * 3. **无动画降级也是合法态**：即使动画层完全不可用，底图 + 文本仍完整可见。
 *
 * ## 组件样式（换肤）
 * 底图按 [PrefsManager.widgetStyle] 在「经典渐变 / 夜幕深色 / 极简透明」之间切换，
 * 可由小组件右上角的「切换样式」按钮循环切换（见 [WidgetRefresher.stylePi]）。
 */
object WidgetWeatherAnim {

    /**
     * 安全地把「随天气动画」应用到组件背景层。
     *
     * @param views   目标 RemoteViews
     * @param animId  动画层 View 的 id（如 `R.id.widget_anim`）
     * @param bgId    静态背景层 View 的 id（如 `R.id.widget_bg`）
     * @param text    天气文本（如「小雨」「雷阵雨」「雾」）
     */
    fun apply(views: RemoteViews, animId: Int, bgId: Int, text: String?) {
        val t = text ?: ""
        val animRes = animResFor(t)
        // 先铺静态底图（按当前组件样式换肤）：即使动画层失败也有可读背景
        runCatching { views.setImageViewResource(bgId, widgetBgFor(t)) }
        if (animRes != 0) {
            runCatching {
                views.setImageViewResource(animId, animRes)
                views.setViewVisibility(animId, android.view.View.VISIBLE)
            }.onFailure {
                // 动画资源异常 → 隐藏动画层，只用静态底图（合法降级）
                runCatching { views.setViewVisibility(animId, android.view.View.GONE) }
            }
        } else {
            runCatching { views.setViewVisibility(animId, android.view.View.GONE) }
        }
    }

    /**
     * 天气文本 → 动画 `@drawable`（animation-list）资源 id。
     * 返回 0 表示无专用动画，调用方应只用静态背景。
     *
     * 优先级从「强对流/特殊天气」到「常规天气」的顺序匹配，避免「雷阵雨」被「雨」抢先命中。
     */
    fun animResFor(text: String): Int = when {
        text.contains("雷") -> R.drawable.widget_thunder_anim
        text.contains("雪") || text.contains("霜") -> R.drawable.widget_snow_anim
        text.contains("流星") -> R.drawable.widget_meteor_anim
        text.contains("雾") || text.contains("霾") || text.contains("沙") -> R.drawable.widget_fog_anim
        text.contains("暴雨") || text.contains("大雨") -> R.drawable.widget_rain_anim
        text.contains("雨") -> R.drawable.widget_rain_anim
        // 晴必须单独映射到 sunny 动画，否则会把多云的白云层盖在晴天卡片上
        text.contains("晴") -> R.drawable.widget_sunny_anim
        text.contains("多云") || text.contains("阴") || text.contains("云") ->
            R.drawable.widget_cloudy_anim
        else -> 0
    }

    /** 当前组件样式（读 prefs，失败回退经典）。 */
    private fun currentStyle(): String = runCatching {
        MoyunApp.prefs.widgetStyle.ifBlank { PrefsManager.WIDGET_STYLE_CLASSIC }
    }.getOrDefault(PrefsManager.WIDGET_STYLE_CLASSIC)

    /** 天气文本 → 天气分类键（thunder/snow/rain/cloudy/night/sunny） */
    private fun keyFor(text: String): String = when {
        text.contains("雷") -> "thunder"
        text.contains("雪") || text.contains("霜") -> "snow"
        text.contains("雨") -> "rain"
        text.contains("雾") || text.contains("霾") || text.contains("阴") ||
            text.contains("多云") || text.contains("云") -> "cloudy"
        text.contains("流星") -> "night"
        else -> "sunny"
    }

    /**
     * 天气文本 → 静态渐变背景 `@drawable` 资源 id（永远返回一个合法资源，作为兜底）。
     * 按当前组件样式（[PrefsManager.widgetStyle]）返回对应换肤版本。
     */
    fun widgetBgFor(text: String, style: String = currentStyle()): Int {
        val k = keyFor(text)
        return when (style) {
            PrefsManager.WIDGET_STYLE_DARK -> when (k) {
                "thunder" -> R.drawable.widget_bg_dark_thunder
                "snow" -> R.drawable.widget_bg_dark_snow
                "rain" -> R.drawable.widget_bg_dark_rain
                "cloudy" -> R.drawable.widget_bg_dark_cloudy
                "night" -> R.drawable.widget_bg_dark_night
                else -> R.drawable.widget_bg_dark_sunny
            }
            PrefsManager.WIDGET_STYLE_MINIMAL -> when (k) {
                "thunder" -> R.drawable.widget_bg_min_thunder
                "snow" -> R.drawable.widget_bg_min_snow
                "rain" -> R.drawable.widget_bg_min_rain
                "cloudy" -> R.drawable.widget_bg_min_cloudy
                "night" -> R.drawable.widget_bg_min_night
                else -> R.drawable.widget_bg_min_sunny
            }
            PrefsManager.WIDGET_STYLE_OPPO -> when (k) {
                // OPPO 原生：1:1 对齐 com.coloros.weather2 v17.8.2 weather_quick_card_big.xml
                "thunder" -> R.drawable.widget_bg_oppo_thunder
                "snow" -> R.drawable.widget_bg_oppo_snow
                "rain" -> R.drawable.widget_bg_oppo_rain
                "cloudy" -> R.drawable.widget_bg_oppo_cloudy
                "night" -> R.drawable.widget_bg_oppo_night
                else -> R.drawable.widget_bg_oppo_sunny
            }
            else -> when (k) {
                "thunder" -> R.drawable.widget_bg_thunder
                "snow" -> R.drawable.widget_bg_snow
                "rain" -> R.drawable.widget_bg_rain
                "cloudy" -> R.drawable.widget_bg_cloudy
                "night" -> R.drawable.widget_bg_night
                else -> R.drawable.widget_bg_sunny
            }
        }
    }

    /**
     * 供 `WeatherWidget` 等直接调用的便捷方法：一次设好动画层 + 静态底图。
     * 组件布局固定为 `widget_weather.xml`（内含 `widget_anim` 动画层），因此无需探测。
     */
    fun applyToWeatherWidget(views: RemoteViews, text: String?) {
        apply(views, R.id.widget_anim, R.id.widget_bg, text ?: "")
    }

    /**
     * 通用便捷方法：适用于所有含 `widget_bg` + `widget_anim` 两层 ImageView 的组件布局
     * （realtime_tiny/small/medium/large、daily、sunrise、uv、alert、typhoon、compare、oppo_card）。
     * 一次设好动态动画层 + 静态兜底底图。
     */
    fun applyToWidget(views: RemoteViews, text: String?) {
        apply(views, R.id.widget_anim, R.id.widget_bg, text ?: "")
    }
}
