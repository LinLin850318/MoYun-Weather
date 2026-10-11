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
        if (isStaticActive()) {
            // 静态模式：只保留一张随时间变化的底图，不跑粒子动画循环。
            canvasView?.stop()
            canvasView?.invalidate()
        } else {
            canvasView?.start()
        }
        naturalView?.start()
    }

    fun stop() {
        glView?.onPause()
        canvasView?.stop()
        naturalView?.stop()
    }

    /** GL 是否是当前应当渲染的路径：非 natural/holographic 风格 + 用户启用 GL 引擎 + 背景总开关开 */
    private fun isGlActive(): Boolean {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        return style != "natural" && style != "holographic" && style != "coloros17" &&
            com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer &&
            bgEnabled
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
        com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer = useGLES
        applyVisibility()
    }

    /** 静态底图模式：动态背景总开关关闭时启用，保留一张随时间/天气变化的静态天空（不跑动画）。 */
    private fun isStaticActive(): Boolean = !bgEnabled

    /**
     * 依据当前风格与引擎设置，统一决定三种背景的可见性。
     * 风格 natural=自然天气背景；其余按 prefs.useGLRenderer 在 GL 与 Canvas 之间选择。
     * 总开关关闭（bgEnabled=false）时：保留 Canvas 静态天空（isStaticMode），修复白天背景不随时间的观感。
     */
    fun applyVisibility() {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        val natural = style == "natural"
        // holographic / coloros17（全息天气动效 + ColorOS17 鲜艳辉光）在 Canvas 渲染器中实现，
        // 强制走 Canvas，忽略 GL 引擎开关。
        val holographic = style == "holographic" || style == "coloros17"
        // 引擎开关一律读 prefs：此前的 useGL 字段是死字段（setRenderer 无调用方），
        // 导致用户在设置里切换引擎后背景不跟随变化。
        val useGL = com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer

        // 总开关关闭：隐藏 GL / 自然背景，Canvas 进入静态模式只画天空渐变（随时间变化）。
        if (!bgEnabled) {
            naturalView?.visibility = View.GONE
            glView?.visibility = View.GONE
            glView?.onPause()
            canvasView?.isStaticMode = true
            canvasView?.visibility = View.VISIBLE
            canvasView?.invalidate()
            return
        }

        // 总开关开启：退出静态模式，按风格/引擎选择渲染路径。
        canvasView?.isStaticMode = false
        naturalView?.visibility = if (natural) View.VISIBLE else View.GONE
        if (natural) {
            glView?.visibility = View.GONE
            canvasView?.visibility = View.GONE
            // 选 natural 风格时 GL 不参与渲染，停掉渲染线程：
            // MainActivity 无条件创建了 glBg，若不暂停则以
            // RENDERMODE_CONTINUOUSLY 全速空转、白耗电。
            glView?.onPause()
        } else {
            val glActive = useGL && !holographic
            glView?.visibility = if (glActive) View.VISIBLE else View.GONE
            canvasView?.visibility = if (!glActive) View.VISIBLE else View.GONE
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
