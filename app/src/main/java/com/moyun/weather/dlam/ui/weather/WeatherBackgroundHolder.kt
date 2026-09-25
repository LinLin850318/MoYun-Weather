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

    private fun parseWeatherType(text: String?): DynamicWeatherBackground.WeatherType {
        return when {
            text == null -> DynamicWeatherBackground.WeatherType.SUNNY
            text.contains("雷") -> DynamicWeatherBackground.WeatherType.THUNDER
            text.contains("雪") -> DynamicWeatherBackground.WeatherType.SNOW
            text.contains("雨") -> DynamicWeatherBackground.WeatherType.RAIN
            text.contains("雾") -> DynamicWeatherBackground.WeatherType.FOG
            text.contains("霾") -> DynamicWeatherBackground.WeatherType.HAZE
            text.contains("沙") || text.contains("尘") -> DynamicWeatherBackground.WeatherType.SAND
            text.contains("大风") || text.contains("风") -> DynamicWeatherBackground.WeatherType.WIND
            text.contains("阴") -> DynamicWeatherBackground.WeatherType.OVERCAST
            text.contains("多云") || text.contains("云") -> DynamicWeatherBackground.WeatherType.CLOUDY
            else -> DynamicWeatherBackground.WeatherType.SUNNY
        }
    }
}
