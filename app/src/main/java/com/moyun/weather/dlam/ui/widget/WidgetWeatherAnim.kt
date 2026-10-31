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
 * 底图按 [PrefsManager.widgetStyle] 在「经典渐变 / 极简透明 / 炫彩天气」之间切换，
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
        // 所有样式一律静态：动画层永远隐藏（用户明确要求不要动态效果，大太阳遮挡是 bug）
        runCatching { views.setImageViewResource(bgId, widgetBgFor(t)) }
        runCatching { views.setViewVisibility(animId, android.view.View.GONE) }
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

    /** 天气文本 → 细分天气键（13 种 + 晴夜），用于全彩背景映射 */
    private fun keyFor(text: String): String = when {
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
        text.contains("流星") -> "night"
        else -> if (isNightNow("", "")) "night" else "sunny"
    }

    /** 当前 App 主题 key（读 prefs，失败回退 classic）。 */
    private fun currentThemeKey(): String = runCatching {
        MoyunApp.prefs.theme.ifBlank { PrefsManager.THEME_CLASSIC }
    }.getOrDefault(PrefsManager.THEME_CLASSIC)

    /**
     * 5 主题小组件卡片背景：随 App 主题切换的整卡渐变。
     * 对应 classic/nebula/flow/dawn/dusk 五套主题配色，全不透明，白字可读。
     * 天气图标 + 温度叠在该渐变之上。
     */
    fun widgetThemeCardBg(): Int = when (currentThemeKey()) {
        PrefsManager.THEME_NEBULA -> R.drawable.widget_theme_nebula
        PrefsManager.THEME_FLOW -> R.drawable.widget_theme_flow
        PrefsManager.THEME_DAWN -> R.drawable.widget_theme_dawn
        PrefsManager.THEME_DUSK -> R.drawable.widget_theme_dusk
        else -> R.drawable.widget_theme_classic
    }

    /**
     * 天气文本 → 静态渐变背景 `@drawable` 资源 id（永远返回一个合法资源，作为兜底）。
     * 按当前组件样式（[PrefsManager.widgetStyle]）返回对应换肤版本。
     */
    fun widgetBgFor(text: String, style: String = currentStyle(), minW: Int = 320, minH: Int = 180): Int {
        val k = keyFor(text)
        // 经典样式下，若 App 已切到五套主题之一，则优先用主题渐变作为卡片底，
        // 实现"小组件随主题切换"；天气图标+温度仍叠在上面。
        if (style == PrefsManager.WIDGET_STYLE_CLASSIC) {
            val tk = currentThemeKey()
            if (tk != PrefsManager.THEME_CLASSIC) return widgetThemeCardBg()
        }
        return when (style) {
            PrefsManager.WIDGET_STYLE_MINIMAL -> when (k) {
                "thunder", "storms", "hailstone" -> R.drawable.widget_bg_min_thunder
                "snow", "sleet" -> R.drawable.widget_bg_min_snow
                "drizzle" -> R.drawable.widget_bg_min_rain
                "night" -> R.drawable.widget_bg_min_night
                "sunny" -> R.drawable.widget_bg_min_sunny
                else -> R.drawable.widget_bg_min_cloudy
            }
            PrefsManager.WIDGET_STYLE_OPPO -> {
                // 炫彩天气：按组件真实尺寸选 OPPO 原版完整背景（2x2/2x4/4x4），
                // 整卡不透明、不透壁纸；尺寸由调用方按 AppWidgetOptions 传入，避免拉伸变形
                cardBgResSized(text, isNightNow("", ""), minW, minH)
            }
            // 经典标准版：全彩色天气背景，每种天气独立三色渐变，整卡静态渲染不留白
            else -> when (k) {
                "thunder" -> R.drawable.widget_bg_thunder
                "hailstone" -> R.drawable.widget_bg_hailstone
                "sleet" -> R.drawable.widget_bg_sleet
                "snow" -> R.drawable.widget_bg_snow
                "storms" -> R.drawable.widget_bg_storms
                "drizzle" -> R.drawable.widget_bg_drizzle
                "sandstorm" -> R.drawable.widget_bg_sandstorm
                "haze" -> R.drawable.widget_bg_haze
                "fog" -> R.drawable.widget_bg_fog
                "wind" -> R.drawable.widget_bg_wind
                "overcast" -> R.drawable.widget_bg_overcast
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
    fun applyToWeatherWidget(views: RemoteViews, text: String?, minW: Int = 320, minH: Int = 180) {
        val t = text ?: ""
        runCatching { views.setImageViewResource(R.id.widget_bg, widgetBgFor(t, currentStyle(), minW, minH)) }
        runCatching { views.setViewVisibility(R.id.widget_anim, android.view.View.GONE) }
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
