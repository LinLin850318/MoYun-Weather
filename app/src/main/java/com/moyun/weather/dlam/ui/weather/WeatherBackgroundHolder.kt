package com.moyun.weather.dlam.ui.weather

import android.view.View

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
