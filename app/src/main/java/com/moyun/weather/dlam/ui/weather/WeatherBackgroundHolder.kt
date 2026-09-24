package com.moyun.weather.dlam.ui.weather

/**
 * 全局天气背景持有者
 * 使DynamicWeatherBackground在所有页面共享，切换Fragment时背景不中断
 */
object WeatherBackgroundHolder {
    var backgroundView: DynamicWeatherBackground? = null
    var currentWeatherText: String? = null
    var bgEnabled: Boolean = true

    fun updateWeather(weatherText: String?) {
        currentWeatherText = weatherText
        backgroundView?.post {
            backgroundView?.setWeather(weatherText)
        }
    }

    fun setBackgroundEnabled(enabled: Boolean) {
        bgEnabled = enabled
        backgroundView?.visibility = if (enabled) android.view.View.VISIBLE else android.view.View.GONE
    }
}
