package com.moyun.weather.dlam.ui.theme

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground

/**
 * 二级页面外壳：为独立 Activity（紧急预警、地震订阅、运行日志、城市搜索等）
 * 注入与一级页面一致的「随天气动态背景」，保证全 App 视觉统一。
 *
 * 用法（在 Activity 的 onCreate 中）：
 * ```
 * val p = ThemeController.pagePalette()
 * val content = ... // 原来的内容视图
 * setContentView(PageShell.wrap(this, content, weatherText))
 * ```
 */
object PageShell {

    /**
     * @param content 业务内容视图
     * @param weatherText 当前天气文案（晴/雨/雪…），用于驱动背景
     */
    fun wrap(activity: Activity, content: View, weatherText: String? = null): View {
        val dynamic = MoyunApp.prefs.dynamicBg
        val root = FrameLayout(activity).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        if (dynamic) {
            val bg = DynamicWeatherBackground(activity).apply {
                setWeather(weatherText ?: MoyunApp.prefs.lastWeatherCat)
            }
            root.addView(
                bg, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            bg.start()
            // 内容与窗口背景透明，露出动态背景
            content.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            activity.window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        } else {
            root.background = ThemeController.background(ThemeController.current())
        }
        root.addView(
            content, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        return root
    }
}
