package com.moyun.weather.dlam.ui.weather

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.moyun.weather.dlam.MoyunApp

/**
 * 二级页面「随天气动态背景」挂载器。
 *
 * 主界面（MainActivity）的动态背景是全局单例（WeatherBackgroundHolder），二级 Activity
 * 若直接复用同一个 View 实例会把它从主界面视图树里摘走。因此二级页各自**新建**一套
 * 动态背景 View，并挂到本页 root 的最底层。
 *
 * ## 与「关于/个性化」里选择的动态背景效果保持同步
 * - 渲染引擎跟随 [MoyunApp.prefs.useGLRenderer]：GL 可用则用 GLWeatherView，
 *   否则降级 DynamicWeatherBackground（Canvas）；两者都按同一份天气文本渲染。
 * - 天气文本 / 时段跟随全局：优先取 [WeatherBackgroundHolder.currentWeatherText]
 *   （主界面已刷新的实况），没有则回退 [MoyunApp.prefs.widgetText]。
 * - 关闭动态背景开关（dynamicBg=false）时本方法直接不挂背景，走主题纯色。
 *
 * 用法：把返回值作为 addView 的最底层子 View 塞进 root（可传已有 root 或新建）。
 * 全流程 try/catch，任何异常都不会影响二级页正常显示。
 */
object SubPageWeatherBackground {

    /**
     * 在 [root] 的第 0 层插入动态天气背景。
     *
     * @param activity 宿主 Activity（用于取 Context / 生命周期，可空则用 root.context）
     * @param root     页面根容器（FrameLayout 或任意 ViewGroup）
     * @return 挂载成功返回该背景 View，未挂载返回 null
     */
    fun attach(activity: Activity?, root: ViewGroup): View? {
        return try {
            if (!MoyunApp.prefs.dynamicBg) return null
            val ctx = activity ?: root.context
            // v1.9.18：按三选一 skyStyle 决定渲染引擎
            val style = MoyunApp.prefs.skyStyle
            val useGL = style == "gl" && GLWeatherView.isSupported(ctx)
            val useNatural = style == "natural"

            var glView: GLWeatherView? = null
            if (useGL) {
                glView = try {
                    GLWeatherView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                } catch (_: Throwable) {
                    null
                }
            }

            // 统一用一层 FrameLayout 承载（GL / Canvas / Natural），便于 addView 到 root 第 0 层
            val holder = FrameLayout(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }

            // 应用当前天气：优先全局实况，回退 widget 快照
            val weatherText = WeatherBackgroundHolder.currentWeatherText
                ?.takeIf { it.isNotBlank() }
                ?: MoyunApp.prefs.widgetText.takeIf { it.isNotBlank() }

            if (glView != null) {
                runCatching {
                    glView.setWeatherType(DynamicWeatherBackground.parseWeatherType(weatherText))
                    glView.setTimeOfDay(WeatherBackgroundHolder.deriveTimeOfDay())
                    glView.setWeatherIntensity(WeatherBackgroundHolder.deriveIntensity(weatherText))
                }
                holder.addView(glView)
            } else if (useNatural) {
                val natural = NaturalSkyBackground(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                runCatching {
                    natural.setWeather(weatherText)
                    natural.setTimeOfDay(WeatherBackgroundHolder.deriveTimeOfDay())
                }
                holder.addView(natural)
                natural.start()
            } else {
                val canvas = DynamicWeatherBackground(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                runCatching {
                    canvas.setWeather(weatherText)
                    canvas.setTimeOfDay(WeatherBackgroundHolder.deriveTimeOfDay())
                }
                holder.addView(canvas)
            }

            // v1.9.14：注册进全局同步 —— 主页面天气刷新/时段变化实时传播到本页背景。
            // （natural 模式自有时钟驱动，注册收益有限，此处仅注册 GL/Canvas。）
            WeatherBackgroundHolder.registerSubBackground(glView, if (glView == null && !useNatural) holder.getChildAt(0) as? DynamicWeatherBackground else null)
            holder.tag = glView to (if (glView == null && !useNatural) holder.getChildAt(0) as? DynamicWeatherBackground else null)

            root.addView(holder, 0)
            holder
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * 页面 onDestroy 时调用：从全局同步注册表中反注册背景视图，避免泄漏。
     * 传入 [attach] 返回的 holder View。
     */
    fun detach(bg: View?) {
        if (bg == null) return
        runCatching {
            val pair = bg.tag as? Pair<GLWeatherView?, DynamicWeatherBackground?> ?: return
            WeatherBackgroundHolder.unregisterSubBackground(pair.first, pair.second)
            bg.tag = null
        }
    }

    /** 页面 onResume 时恢复动画（GL 需 onResume，Canvas/Natural 需 start） */
    fun resume(bg: View?) {
        if (bg == null) return
        runCatching {
            val holder = bg as? FrameLayout ?: return
            val child = holder.getChildAt(0)
            when (child) {
                is GLWeatherView -> child.onResume()
                is DynamicWeatherBackground -> child.start()
                is NaturalSkyBackground -> child.start()
            }
        }
    }

    /** 页面 onPause 时暂停动画，避免后台耗电 */
    fun pause(bg: View?) {
        if (bg == null) return
        runCatching {
            val holder = bg as? FrameLayout ?: return
            val child = holder.getChildAt(0)
            when (child) {
                is GLWeatherView -> child.onPause()
                is DynamicWeatherBackground -> child.stop()
                is NaturalSkyBackground -> child.stop()
            }
        }
    }
}
