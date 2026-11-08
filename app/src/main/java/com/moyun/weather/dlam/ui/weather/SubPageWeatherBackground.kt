package com.moyun.weather.dlam.ui.weather

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.render.NebulaBackgroundView
import com.moyun.weather.dlam.render.ScenicBackgroundView
import com.moyun.weather.dlam.render.WeatherGLSurfaceView
import com.moyun.weather.dlam.render.XiaomiCloudView
import com.moyun.weather.dlam.render.meizuSceneCandidates
import com.moyun.weather.dlam.render.pickVivoMask

/**
 * 二级 / 三级页面「随天气动态背景」挂载器。
 *
 * 每个二级页新建一套与**主界面当前主题完全一致**的背景后端，而不是统一用 Canvas：
 *  - classic：ScenicBackgroundView(MEIZU) 实景推镜；
 *  - dusk：ScenicBackgroundView(VIVO) 暖灰云海；
 *  - dawn / sunrise：XiaomiCloudView（晨曦冷调 / 朝霞暖金）；
 *  - flow：WeatherGLSurfaceView（GLES 流光）；
 *  - nebula：NebulaBackgroundView（自研星空/星云/流星）；
 *  - 其它：DynamicWeatherBackground（Canvas）。
 *
 * 天气文本与昼夜状态取自 [WeatherBackgroundHolder]（主界面已刷新的实况），
 * 保证二级页与主页看到的是同一份天气与同一主题。
 */
object SubPageWeatherBackground {

    /** 在 [root] 的第 0 层插入主题一致的动态天气背景。 */
    fun attach(activity: Activity?, root: ViewGroup): View? {
        return try {
            if (!MoyunApp.prefs.dynamicBg) return null
            val ctx = activity ?: root.context
            val theme = runCatching { MoyunApp.prefs.theme }.getOrDefault("classic")
            val weatherText = WeatherBackgroundHolder.currentWeatherText
                ?.takeIf { it.isNotBlank() }
                ?: MoyunApp.prefs.widgetText
            val isDay = WeatherBackgroundHolder.currentIsDay

            val holder = FrameLayout(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            val child: View? = when (theme) {
                "classic" -> ScenicBackgroundView(ctx).apply {
                    style = ScenicBackgroundView.Style.MEIZU
                    layoutParams = wrap()
                    loadAny(
                        meizuSceneCandidates(
                            mapWeather(WeatherBackgroundHolder.currentWeatherType),
                            if (isDay) "day" else "night",
                            false,
                            false
                        )
                    )
                    start()
                }
                "dusk" -> ScenicBackgroundView(ctx).apply {
                    style = ScenicBackgroundView.Style.VIVO
                    layoutParams = wrap()
                    load(
                        pickVivoMask(
                            mapVivoKey(WeatherBackgroundHolder.currentWeatherType),
                            if (isDay) "day" else "night",
                            false,
                            true
                        )
                    )
                    start()
                }
                "dawn" -> XiaomiCloudView(ctx).apply {
                    layoutParams = wrap()
                    setSunriseMode(false)
                    setNight(!isDay)
                    setWeather(weatherText)
                    start()
                }
                "sunrise" -> XiaomiCloudView(ctx).apply {
                    layoutParams = wrap()
                    setSunriseMode(true)
                    setNight(!isDay)
                    setWeather(weatherText)
                    start()
                }
                "flow" -> WeatherGLSurfaceView(ctx).apply {
                    layoutParams = wrap()
                    applyTheme("flow")
                    pushWeather(mapWeather(WeatherBackgroundHolder.currentWeatherType), isDay, 0.6f)
                    onResume()
                }
                "nebula" -> NebulaBackgroundView(ctx).apply {
                    layoutParams = wrap()
                    setNight(!isDay)
                    setWeather(weatherText)
                    start()
                }
                else -> DynamicWeatherBackground(ctx).apply {
                    layoutParams = wrap()
                    runCatching { setWeather(weatherText) }
                    start()
                }
            }
            child?.let { holder.addView(it) }
            root.addView(holder, 0)
            holder
        } catch (_: Throwable) {
            null
        }
    }

    fun resume(bg: View?) {
        if (bg == null) return
        runCatching {
            val child = (bg as? FrameLayout)?.getChildAt(0) ?: return
            when (child) {
                is ScenicBackgroundView -> child.start()
                is XiaomiCloudView -> child.start()
                is WeatherGLSurfaceView -> child.onResume()
                is NebulaBackgroundView -> child.start()
                is DynamicWeatherBackground -> child.start()
                is com.moyun.weather.dlam.render.NativeWeatherSurfaceView -> child.onResume()
            }
        }
    }

    fun pause(bg: View?) {
        if (bg == null) return
        runCatching {
            val child = (bg as? FrameLayout)?.getChildAt(0) ?: return
            when (child) {
                is ScenicBackgroundView -> child.stop()
                is XiaomiCloudView -> child.stop()
                is WeatherGLSurfaceView -> child.onPause()
                is NebulaBackgroundView -> child.stop()
                is DynamicWeatherBackground -> child.stop()
                is com.moyun.weather.dlam.render.NativeWeatherSurfaceView -> child.onPause()
            }
        }
    }

    private fun wrap() = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT
    )

    private fun mapWeather(t: DynamicWeatherBackground.WeatherType): String = when (t) {
        DynamicWeatherBackground.WeatherType.SUNNY -> "sunny"
        DynamicWeatherBackground.WeatherType.CLOUDY -> "cloudy"
        DynamicWeatherBackground.WeatherType.OVERCAST -> "overcast"
        DynamicWeatherBackground.WeatherType.RAIN -> "rain"
        DynamicWeatherBackground.WeatherType.THUNDER -> "storm"
        DynamicWeatherBackground.WeatherType.SNOW -> "snow"
        DynamicWeatherBackground.WeatherType.FOG -> "fog"
        DynamicWeatherBackground.WeatherType.HAZE -> "haze"
        DynamicWeatherBackground.WeatherType.SAND -> "sand"
        else -> "cloudy"
    }

    private fun mapVivoKey(t: DynamicWeatherBackground.WeatherType): String = when (t) {
        DynamicWeatherBackground.WeatherType.SUNNY -> "sunny"
        DynamicWeatherBackground.WeatherType.CLOUDY -> "cloudy"
        DynamicWeatherBackground.WeatherType.OVERCAST -> "overcast"
        DynamicWeatherBackground.WeatherType.RAIN -> "rain"
        DynamicWeatherBackground.WeatherType.THUNDER -> "storm"
        DynamicWeatherBackground.WeatherType.SNOW -> "snow"
        DynamicWeatherBackground.WeatherType.FOG -> "fog"
        DynamicWeatherBackground.WeatherType.HAZE -> "haze"
        DynamicWeatherBackground.WeatherType.SAND -> "sand"
        else -> "cloudy"
    }
}
