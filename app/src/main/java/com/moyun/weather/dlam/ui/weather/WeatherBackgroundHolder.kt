package com.moyun.weather.dlam.ui.weather

import android.view.View

/**
 * 全局天气背景持有者
 * 支持三种渲染：OpenGL ES（GLWeatherView）、Canvas（DynamicWeatherBackground）、
 * 自然天气背景（NaturalWeatherBackground，v1.9.18 新增）。
 * 使天气动画背景在所有页面共享，切换Fragment时背景不中断。
 */
object WeatherBackgroundHolder {
    var glView: GLWeatherView? = null
    var canvasView: DynamicWeatherBackground? = null
    var naturalView: NaturalWeatherBackground? = null
    var currentWeatherText: String? = null
    var currentWeatherType: DynamicWeatherBackground.WeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var bgEnabled: Boolean = true
    var useGL: Boolean = true // 默认使用OpenGL ES渲染

    fun updateWeather(weatherText: String?) {
        currentWeatherText = weatherText
        val type = parseWeatherType(weatherText)
        currentWeatherType = type
        glView?.post { glView?.setWeatherType(type) }
        canvasView?.post { canvasView?.setWeather(weatherText) }
        naturalView?.post { naturalView?.setWeather(weatherText) }
    }

    fun setBackgroundEnabled(enabled: Boolean) {
        bgEnabled = enabled
        applyVisibility()
    }

    fun start() {
        glView?.onResume()
        canvasView?.start()
        naturalView?.start()
    }

    fun stop() {
        glView?.onPause()
        canvasView?.stop()
        naturalView?.stop()
    }

    /** 按压加速：触摸时6倍速 */
    fun setPressAccelerate(accelerate: Boolean) {
        glView?.pressSpeedMultiplier = if (accelerate) 6f else 1f
        canvasView?.setSpeedMultiplier(if (accelerate) 6f else 1f)
        naturalView?.setSpeedMultiplier(if (accelerate) 6f else 1f)
    }

    /** 自然天气背景：滚动时触发星轨 */
    fun triggerNaturalTrails() {
        naturalView?.triggerStarTrails()
    }

    /** 切换渲染引擎：true=OpenGL ES, false=Canvas */
    fun setRenderer(useGLES: Boolean) {
        useGL = useGLES
        applyVisibility()
    }

    /**
     * 依据当前风格与引擎设置，统一决定三种背景的可见性。
     * 风格 natural=自然天气背景；其余按 useGL 在 GL 与 Canvas 之间选择。
     */
    fun applyVisibility() {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        val natural = style == "natural"
        naturalView?.visibility = if (natural && bgEnabled) View.VISIBLE else View.GONE
        if (natural) {
            glView?.visibility = View.GONE
            canvasView?.visibility = View.GONE
        } else {
            glView?.visibility = if (useGL && bgEnabled) View.VISIBLE else View.GONE
            canvasView?.visibility = if (!useGL && bgEnabled) View.VISIBLE else View.GONE
        }
    }

    /**
     * 当前动态背景的「天空顶部色」，供液态玻璃工具条按真实背景明暗取色。
     * Canvas 渲染器的天气/时段状态始终跟随 [updateWeather] 更新，因此这里读它是可靠的。
     */
    fun currentSkyTopColor(): Int? = canvasView?.skyTopColorNow()

    private fun parseWeatherType(text: String?): DynamicWeatherBackground.WeatherType =
        DynamicWeatherBackground.parseWeatherType(text)
}
