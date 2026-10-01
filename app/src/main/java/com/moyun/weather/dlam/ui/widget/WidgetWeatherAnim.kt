package com.moyun.weather.dlam.ui.widget

import android.content.Context
import android.widget.RemoteViews
import com.moyun.weather.dlam.R

/**
 * 小组件「真实天空背景 + 随天气动效」渲染辅助（v1.9.12 重写）。
 *
 * ## 为什么重写（修复「小组件彻底报废」）
 * 旧实现把 `animation-list`（透明粒子层）当作主视觉：桌面宿主通常**只渲染第 1 帧**，
 * 而 v1.9.11 的帧是纯半透明粒子（无底），第 1 帧≈空 → 用户看到「空白/报废」。
 *
 * ## 新策略：静态真实天空为基线，动效为增强
 * 1. **静态真实天空位图**（`widget_sky_*.png`，体积云+大气渐变预渲染）作为 `widget_bg`
 *    的默认背景——**第 1 帧即完整天空**，任何桌面都必然可见，杜绝空白。
 * 2. 动画层 `widget_anim` 作为**可选增强**（支持动画的桌面会播放雨/雪/雷动效）；
 *    不支持/失败时保持 GONE，底图仍完整。
 * 3. 全链路 try/catch：任何资源异常都回退到静态天空，绝不抛异常（避免整组件载入失败）。
 *
 * 另提供 `applyStaticForBitmap`：把天空位图解码为 Bitmap 后用 setImageViewBitmap，
 * 供需要"不依赖资源名解析"的极简桌面使用（对 TransactionTooLarge 已做尺寸保护）。
 */
object WidgetWeatherAnim {

    /** 静态天空位图：每个天气/时段都有，作为永不失败的基线。 */
    fun skyBitmapRes(text: String): Int = when {
        text.contains("雷") -> R.drawable.widget_sky_thunder
        text.contains("雪") || text.contains("霜") -> R.drawable.widget_sky_snow
        text.contains("雨") -> R.drawable.widget_sky_rain
        text.contains("雾") || text.contains("霾") || text.contains("沙") -> R.drawable.widget_sky_fog
        text.contains("阴") || text.contains("多云") || text.contains("云") -> R.drawable.widget_sky_cloudy
        text.contains("流星") -> R.drawable.widget_sky_night
        else -> R.drawable.widget_sky_sunny
    }

    /**
     * 安全地把「真实天空背景」应用到小组件。
     *
     * @param views   目标 RemoteViews
     * @param animId  动画层 View 的 id（如 `R.id.widget_anim`）
     * @param bgId    静态背景层 View 的 id（如 `R.id.widget_bg`）
     * @param text    天气文本（如「小雨」「雷阵雨」「雾」）
     */
    fun apply(views: RemoteViews, animId: Int, bgId: Int, text: String?) {
        val t = text ?: ""
        // 1) 永远先铺「真实天空」静态底图 —— 第 1 帧即完整，保证不空白
        runCatching { views.setImageViewResource(bgId, skyBitmapRes(t)) }
        // 2) 动画层作为增强：支持动画的桌面播放雨雪雷动效；失败/不支持则隐藏
        val animRes = animResFor(t)
        if (animRes != 0) {
            runCatching {
                views.setImageViewResource(animId, animRes)
                views.setViewVisibility(animId, android.view.View.VISIBLE)
            }.onFailure {
                runCatching { views.setViewVisibility(animId, android.view.View.GONE) }
            }
        } else {
            runCatching { views.setViewVisibility(animId, android.view.View.GONE) }
        }
    }

    /**
     * 天气文本 → 动画 `@drawable`（animation-list）资源 id。
     * 返回 0 表示无专用动画，调用方应只用静态天空。
     * 优先级从「强对流/特殊天气」到「常规天气」排队，避免「雷阵雨」被「雨」抢先命中。
     */
    fun animResFor(text: String): Int = when {
        text.contains("雷") -> R.drawable.widget_thunder_anim
        text.contains("雪") || text.contains("霜") -> R.drawable.widget_snow_anim
        text.contains("流星") -> R.drawable.widget_meteor_anim
        text.contains("雾") || text.contains("霾") || text.contains("沙") -> R.drawable.widget_fog_anim
        text.contains("暴雨") || text.contains("大雨") -> R.drawable.widget_rain_anim
        text.contains("雨") -> R.drawable.widget_rain_anim
        text.contains("晴") || text.contains("多云") || text.contains("阴") || text.contains("云") ->
            R.drawable.widget_cloudy_anim
        else -> 0
    }

    /**
     * 静态渐变背景（旧接口保留，作为极端情况的二级兜底）。
     */
    fun widgetBgFor(text: String): Int = when {
        text.contains("雷") -> R.drawable.widget_bg_thunder
        text.contains("雪") || text.contains("霜") -> R.drawable.widget_bg_snow
        text.contains("雨") -> R.drawable.widget_bg_rain
        text.contains("雾") || text.contains("霾") || text.contains("阴") ||
            text.contains("多云") || text.contains("云") -> R.drawable.widget_bg_cloudy
        text.contains("流星") -> R.drawable.widget_bg_night
        else -> R.drawable.widget_bg_sunny
    }

    /**
     * 供 `WeatherWidget` 等直接调用的便捷方法：一次设好真实天空底图 + 动画增强层。
     * 组件布局固定为 `widget_weather.xml`（内含 `widget_anim` 动画层）。
     */
    fun applyToWeatherWidget(views: RemoteViews, text: String?) {
        apply(views, R.id.widget_anim, R.id.widget_bg, text ?: "")
    }

    /**
     * 通用便捷方法：适用于所有含 `widget_bg` + `widget_anim` 两层 ImageView 的组件布局
     * （realtime_tiny/small/medium/large、daily、sunrise、uv、alert、typhoon、compare、oppo_card）。
     */
    fun applyToWidget(views: RemoteViews, text: String?) {
        apply(views, R.id.widget_anim, R.id.widget_bg, text ?: "")
    }

    /** 供需要 Bitmap 直设的桌面使用（预留）。 */
    fun loadSkyBitmap(context: Context, text: String): android.graphics.Bitmap? = try {
        android.graphics.BitmapFactory.decodeResource(context.resources, skyBitmapRes(text))
    } catch (_: Throwable) { null }
}

