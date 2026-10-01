package com.moyun.weather.dlam.ui.weather

import android.view.View
import java.util.Calendar

/**
 * 全局天气背景持有者
 * 支持OpenGL ES渲染(GLWeatherView)和Canvas渲染(DynamicWeatherBackground)双模式
 * 使天气动画背景在所有页面共享，切换Fragment时背景不中断
 */
object WeatherBackgroundHolder {
    var glView: GLWeatherView? = null
    var canvasView: DynamicWeatherBackground? = null
    var currentWeatherText: String? = null
    var currentWeatherType: DynamicWeatherBackground.WeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var currentTimeOfDay: DynamicWeatherBackground.TimeOfDay = DynamicWeatherBackground.TimeOfDay.NOON
    var bgEnabled: Boolean = true
    var useGL: Boolean = true // 默认使用OpenGL ES渲染

    fun updateWeather(weatherText: String?) {
        currentWeatherText = weatherText
        val type = parseWeatherType(weatherText)
        currentWeatherType = type
        // 更新GL渲染器
        glView?.post { glView?.setWeatherType(type) }
        // 更新Canvas渲染器
        canvasView?.post { canvasView?.setWeather(weatherText) }
        // v1.9.13：降水分级（小雨/中雨/大雨暴雨）驱动 GL 粒子密度与速度
        glView?.post { glView?.setWeatherIntensity(deriveIntensity(weatherText)) }
        // v1.9.12：同步当前时段，确保夜间天空/月亮/星星生效
        setTimeOfDay(deriveTimeOfDay())
    }

    /** 依据天气文本推导降水强度系数（GL 粒子分级用）。 */
    private fun deriveIntensity(text: String?): Float {
        val t = text ?: return 1f
        return when {
            t.contains("暴雨") || t.contains("大暴雨") || t.contains("特大暴雨") -> 1.35f
            t.contains("大雨") || t.contains("雷阵雨") -> 1.2f
            t.contains("中雨") -> 0.85f
            t.contains("小雨") || t.contains("毛毛雨") || t.contains("阵雨") -> 0.5f
            else -> 1f
        }
    }

    /**
     * 设置时段（黎明/白天/黄昏/夜间），驱动 GL 渲染器的天空配色与天体显示。
     * 修复此前 GL 渲染器 timeOfDay 恒为 NOON、夜景/月亮不生效的问题。
     */
    fun setTimeOfDay(time: DynamicWeatherBackground.TimeOfDay) {
        currentTimeOfDay = time
        glView?.post { glView?.setTimeOfDay(time) }
        canvasView?.post { canvasView?.setTimeOfDay(time) }
    }

    /** 依据本机时钟推导当前时段。 */
    fun deriveTimeOfDay(): DynamicWeatherBackground.TimeOfDay {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (h) {
            in 5..6 -> DynamicWeatherBackground.TimeOfDay.DAWN
            in 7..10 -> DynamicWeatherBackground.TimeOfDay.MORNING
            in 11..13 -> DynamicWeatherBackground.TimeOfDay.NOON
            in 14..16 -> DynamicWeatherBackground.TimeOfDay.AFTERNOON
            in 17..19 -> DynamicWeatherBackground.TimeOfDay.DUSK
            else -> DynamicWeatherBackground.TimeOfDay.NIGHT
        }
    }

    fun setBackgroundEnabled(enabled: Boolean) {
        bgEnabled = enabled
        val visibility = if (enabled) View.VISIBLE else View.GONE
        glView?.visibility = visibility
        canvasView?.visibility = visibility
    }

    fun start() {
        glView?.onResume()
        canvasView?.start()
    }

    fun stop() {
        glView?.onPause()
        canvasView?.stop()
    }

    /** 按压加速：触摸时6倍速 */
    fun setPressAccelerate(accelerate: Boolean) {
        glView?.pressSpeedMultiplier = if (accelerate) 6f else 1f
        canvasView?.setSpeedMultiplier(if (accelerate) 6f else 1f)
    }

    /** 切换渲染引擎：true=OpenGL ES, false=Canvas */
    fun setRenderer(useGLES: Boolean) {
        useGL = useGLES
        glView?.visibility = if (useGLES && bgEnabled) View.VISIBLE else View.GONE
        canvasView?.visibility = if (!useGLES && bgEnabled) View.VISIBLE else View.GONE
    }

    /**
     * 当前动态背景的「天空顶部色」，供液态玻璃工具条按真实背景明暗取色。
     *
     * Canvas 渲染器的天气/时段状态始终跟随 [updateWeather] 更新（即使当前用 GL 渲染，
     * 也照样 post 了 setWeather），因此这里读它是可靠的。
     * 没有背景 View 时返回 null，调用方回退到主题调色板判断。
     */
    fun currentSkyTopColor(): Int? = canvasView?.skyTopColorNow()

    private fun parseWeatherType(text: String?): DynamicWeatherBackground.WeatherType =
        DynamicWeatherBackground.parseWeatherType(text)
}
