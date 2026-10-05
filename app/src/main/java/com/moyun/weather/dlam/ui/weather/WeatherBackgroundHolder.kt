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
        // 仅当 GL 确实是当前生效的背景路径时才启动渲染线程。
        // 选 natural 风格（或引擎切到 Canvas）时 GL 虽已创建但不可见，
        // 若仍 onResume，GLSurfaceView 会以 RENDERMODE_CONTINUOUSLY 全速空转耗电。
        if (isGlActive()) glView?.onResume() else glView?.onPause()
        canvasView?.start()
        naturalView?.start()
    }

    fun stop() {
        glView?.onPause()
        canvasView?.stop()
        naturalView?.stop()
    }

    /** GL 是否是当前应当渲染的路径：非 natural 风格 + 用户启用 GL 引擎 + 背景总开关开 */
    private fun isGlActive(): Boolean =
        com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle != "natural" &&
            com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer &&
            bgEnabled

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
        com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer = useGLES
        applyVisibility()
    }

    /**
     * 依据当前风格与引擎设置，统一决定三种背景的可见性。
     * 风格 natural=自然天气背景；其余按 prefs.useGLRenderer 在 GL 与 Canvas 之间选择。
     */
    fun applyVisibility() {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        val natural = style == "natural"
        // 引擎开关一律读 prefs：此前的 useGL 字段是死字段（setRenderer 无调用方），
        // 导致用户在设置里切换引擎后背景不跟随变化。
        val useGL = com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer
        naturalView?.visibility = if (natural && bgEnabled) View.VISIBLE else View.GONE
        if (natural) {
            glView?.visibility = View.GONE
            canvasView?.visibility = View.GONE
            // 选 natural 风格时 GL 不参与渲染，停掉渲染线程：
            // MainActivity 无条件创建了 glBg，若不暂停则以
            // RENDERMODE_CONTINUOUSLY 全速空转、白耗电。
            glView?.onPause()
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
