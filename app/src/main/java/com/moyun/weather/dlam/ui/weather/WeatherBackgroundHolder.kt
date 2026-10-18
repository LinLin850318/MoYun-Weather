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
    var oppoView: OppoEngineBgView? = null
    /** v1.9.68：叠加在 UI 之上的天气粒子覆盖层（雨滴击打控件卡片效果） */
    var overlayFx: WeatherOverlayFxView? = null
    /** v1.9.68：天气振动 + 程序化天气音效控制器（可选开启） */
    var fxController: WeatherFxController? = null
    var sunriseText: String? = null
    var sunsetText: String? = null
    var windDirText: String? = null   // v1.9.68：风力联动（引擎粒子强度/倾斜随风级变化）
    var windScaleText: String? = null
    var currentWeatherText: String? = null
    var currentWeatherType: DynamicWeatherBackground.WeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var bgEnabled: Boolean = true

    fun updateWeather(weatherText: String?, sunrise: String? = null, sunset: String? = null,
                      windDir: String? = null, windScale: String? = null) {
        if (sunrise != null) sunriseText = sunrise
        if (sunset != null) sunsetText = sunset
        if (windDir != null) windDirText = windDir
        if (windScale != null) windScaleText = windScale
        currentWeatherText = weatherText
        val type = parseWeatherType(weatherText)
        currentWeatherType = type
        glView?.post { glView?.setWeatherType(type) }
        canvasView?.post { canvasView?.setWeather(weatherText) }
        naturalView?.post { naturalView?.setWeather(weatherText) }
        oppoView?.post { oppoView?.setWeather(weatherText, sunriseText, sunsetText, windDirText, windScaleText) }
        overlayFx?.setType(type)
        fxController?.updateType(type)
    }

    fun setBackgroundEnabled(enabled: Boolean) {
        bgEnabled = enabled
        applyVisibility()
    }

    /** coloros17 / oppo 样式：OPPO 真实素材动态背景 */
    private fun isOppoActive(): Boolean {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        return (style == "coloros17" || style == "oppo") && bgEnabled
    }
    private fun isNaturalActive(): Boolean =
        com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle == "natural" && bgEnabled
    /** Canvas 程序化背景是否当前活跃（default/holographic/miui 等且非 GL） */
    private fun isCanvasActive(): Boolean =
        bgEnabled && !isNaturalActive() && !isOppoActive() &&
            !com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer

    fun start() {
        // 按当前真正可见的路径启停渲染，避免不可见背景空转耗电
        if (isGlActive()) glView?.onResume() else glView?.onPause()
        if (isStaticActive() || !isCanvasActive()) {
            canvasView?.stop()
            if (isStaticActive()) canvasView?.invalidate()
        } else canvasView?.start()
        if (isNaturalActive()) naturalView?.start() else naturalView?.stop()
        if (isOppoActive()) oppoView?.start() else oppoView?.stop()
        // v1.9.68：动态背景开启时运行粒子覆盖层 + 振动/音效反馈（切走即停）
        if (bgEnabled) {
            overlayFx?.setType(currentWeatherType)
            overlayFx?.start()
            fxController?.start(currentWeatherType)
        } else {
            overlayFx?.stop()
            fxController?.stop()
        }
    }

    fun stop() {
        glView?.onPause()
        canvasView?.stop()
        naturalView?.stop()
        oppoView?.stop()
        overlayFx?.stop()
        fxController?.stop()
    }

    /** GL 是否是当前应当渲染的路径：非 natural/holographic 风格 + 用户启用 GL 引擎 + 背景总开关开 */
    private fun isGlActive(): Boolean {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        return style != "natural" && style != "holographic" && style != "coloros17" &&
            style != "oppo" &&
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
        val oppo = style == "coloros17" || style == "oppo"
        // holographic 在 Canvas 渲染器中实现；coloros17/oppo 走 OPPO 真实素材视图
        val holographic = style == "holographic"
        val useGL = com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer

        // 总开关关闭：隐藏所有动态背景，Canvas 进入静态模式只画天空渐变（随时间变化）。
        if (!bgEnabled) {
            naturalView?.visibility = View.GONE
            oppoView?.visibility = View.GONE
            oppoView?.stop()
            glView?.visibility = View.GONE
            glView?.onPause()
            canvasView?.isStaticMode = true
            canvasView?.visibility = View.VISIBLE
            canvasView?.invalidate()
            return
        }

        canvasView?.isStaticMode = false
        naturalView?.visibility = if (natural) View.VISIBLE else View.GONE
        oppoView?.visibility = if (oppo) View.VISIBLE else View.GONE

        when {
            natural -> {
                glView?.visibility = View.GONE; glView?.onPause()
                canvasView?.visibility = View.GONE
                naturalView?.start(); oppoView?.stop()
            }
            oppo -> {
                // OPPO 真实素材动态背景
                glView?.visibility = View.GONE; glView?.onPause()
                canvasView?.visibility = View.GONE; canvasView?.stop()
                naturalView?.stop(); oppoView?.start()
            }
            else -> {
                val glActive = useGL && !holographic
                glView?.visibility = if (glActive) View.VISIBLE else View.GONE
                if (glActive) glView?.onResume() else glView?.onPause()
                canvasView?.visibility = if (!glActive) View.VISIBLE else View.GONE
                if (!glActive) canvasView?.start() else canvasView?.stop()
                naturalView?.stop(); oppoView?.stop()
            }
        }
    }

    /**
     * 当前动态背景的「天空顶部色」，供液态玻璃工具条按真实背景明暗取色。
     * Canvas 渲染器的天气/时段状态始终跟随 [updateWeather] 更新，因此这里读它是可靠的。
     */
    fun currentSkyTopColor(): Int? {
        if (isOppoActive()) {
            oppoView?.skyTopColorNow()?.let { return it }
        }
        return canvasView?.skyTopColorNow()
    }

    private fun parseWeatherType(text: String?): DynamicWeatherBackground.WeatherType =
        DynamicWeatherBackground.parseWeatherType(text)
}
