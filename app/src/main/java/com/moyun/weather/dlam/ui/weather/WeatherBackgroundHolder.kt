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
    /** v1.9.71：COE 原生引擎真渲染（weather.coz2），coloros17 样式主路径 */
    var coeView: OppoCoeBgView? = null
    /** COE 引擎初始化失败时置位，运行时回退到 Canvas 全彩动态背景，避免白屏 */
    @Volatile var coeFallback = false

    /** 由 OppoCoeBgView 在致命失败时回调：切到 Canvas 动态背景。 */
    fun fallbackFromCoe() {
        if (coeFallback) return
        coeFallback = true
        coeView?.visibility = View.GONE
        coeView?.stop()
        overlayFx?.setSplashOnly(false)
        android.util.Log.w("WeatherBg", "COE unavailable, fallback to Canvas dynamic bg")
        applyVisibility()
    }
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

    // v2.1.0：五主题专用渲染后端（流光/晨曦走 GLES sky+cloud，暮霭走真实 jpg）
    /** 流光/晨曦主题 GLES 背景 */
    var weatherGLView: com.moyun.weather.dlam.render.WeatherGLSurfaceView? = null
    /** 暮霭主题静态真实天气背景 */
    var duskBgView: com.moyun.weather.dlam.render.DuskBackgroundView? = null
    /** 当前主题 key（由 MainActivity 在 attach 后写入），用于决定上面两层的显隐 */
    @Volatile var currentThemeKey: String = "classic"
    /**
     * 当前昼夜状态（由集成方在 attach 后通过 [setDayNight] 推送），
     * 用于 GL 背景天空色与暮霭 jpg 选 day/night 版本。默认 true（白天）。
     */
    @Volatile var currentIsDay: Boolean = true

    /** 集成方推送昼夜切换（true=白天 / false=夜晚）。 */
    fun setDayNight(isDay: Boolean) {
        currentIsDay = isDay
        // 立即按当前天气状态刷新五主题后端
        runCatching {
            val cond = mapWeatherType(currentWeatherType)
            weatherGLView?.post { weatherGLView?.pushWeather(cond, isDay, 0.6f) }
            val dayNightTag = if (isDay) "day" else "night"
            duskBgView?.post { duskBgView?.loadFor(mapToVivoKey(currentWeatherType), dayNightTag, false, false) }
        }
    }

    private fun mapWeatherType(t: DynamicWeatherBackground.WeatherType): String = when (t) {
        DynamicWeatherBackground.WeatherType.SUNNY -> "sunny"
        DynamicWeatherBackground.WeatherType.CLOUDY -> "cloudy"
        DynamicWeatherBackground.WeatherType.OVERCAST -> "overcast"
        DynamicWeatherBackground.WeatherType.RAIN -> "rain"
        DynamicWeatherBackground.WeatherType.THUNDER -> "thunder"
        DynamicWeatherBackground.WeatherType.SNOW -> "snow"
        DynamicWeatherBackground.WeatherType.FOG -> "fog"
        DynamicWeatherBackground.WeatherType.HAZE -> "fog"
        else -> "sunny"
    }

    private fun mapToVivoKey(t: DynamicWeatherBackground.WeatherType): String = when (t) {
        DynamicWeatherBackground.WeatherType.SUNNY -> "sunny"
        DynamicWeatherBackground.WeatherType.CLOUDY -> "cloudy"
        DynamicWeatherBackground.WeatherType.OVERCAST -> "overcast"
        DynamicWeatherBackground.WeatherType.RAIN -> "light_rain"
        DynamicWeatherBackground.WeatherType.THUNDER -> "thunder_rain"
        DynamicWeatherBackground.WeatherType.SNOW -> "light_snow"
        DynamicWeatherBackground.WeatherType.FOG -> "fog"
        DynamicWeatherBackground.WeatherType.HAZE -> "haze"
        DynamicWeatherBackground.WeatherType.SAND -> "dust"
        else -> "sunny"
    }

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
        coeView?.post { coeView?.setWeather(weatherText, sunriseText, sunsetText) }
        overlayFx?.setType(type)
        fxController?.updateType(type)
        // v2.1.0：同步到五主题后端（流光/晨曦 GL、暮霭 jpg）
        runCatching {
            val cond = mapWeatherType(type)
            weatherGLView?.post {
                weatherGLView?.pushWeather(cond, currentIsDay, 0.6f)
            }
            val dayNightTag = if (currentIsDay) "day" else "night"
            duskBgView?.post {
                duskBgView?.loadFor(mapToVivoKey(type), dayNightTag, false, false)
            }
        }
    }

    /**
     * v2.1.0：根据当前主题 key 切换五主题专用渲染后端的显隐。
     *  - flow（流光）/ dawn（晨曦）：启用 [weatherGLView]，其他主题层隐藏
     *  - dusk（暮霭）：启用 [duskBgView]（真实天气 jpg）
     *  - classic（经典）/ nebula（星云）/ 其他：两者都隐藏，保留原有 COE/Canvas 路径
     */
    fun applyThemeBackend(themeKey: String) {
        currentThemeKey = themeKey
        runCatching {
            val useGL = themeKey == "flow" || themeKey == "dawn"
            val useDusk = themeKey == "dusk"
            weatherGLView?.visibility = if (useGL && bgEnabled) View.VISIBLE else View.GONE
            if (useGL && bgEnabled) {
                weatherGLView?.applyTheme(themeKey)
                weatherGLView?.onResume()
                // GL 接管背景时，隐藏原有 Canvas/COE 背景避免双重叠层
                canvasView?.visibility = View.GONE
                canvasView?.stop()
                coeView?.visibility = View.GONE
                coeView?.stop()
                naturalView?.visibility = View.GONE
            } else {
                weatherGLView?.onPause()
            }
            duskBgView?.visibility = if (useDusk && bgEnabled) View.VISIBLE else View.GONE
            if (useDusk && bgEnabled) {
                // 暮霭静态 jpg 接管时，隐藏其他动态层
                canvasView?.visibility = View.GONE
                canvasView?.stop()
                coeView?.visibility = View.GONE
                coeView?.stop()
                naturalView?.visibility = View.GONE
                // 用当前天气状态刷一次暮霭图
                val cond = mapToVivoKey(currentWeatherType)
                duskBgView?.loadFor(cond, if (currentIsDay) "day" else "night", false, false)
            }
        }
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
        if (isNaturalActive()) naturalView?.start() else naturalView?.stop()
        if (isOppoActive()) {
            if (coeFallback) {
                coeView?.stop()
                canvasView?.isStaticMode = false
                canvasView?.start()
            } else {
                coeView?.start(); coeView?.onForeground(true)
            }
            oppoView?.stop()
        } else { coeView?.stop(); oppoView?.stop() }
        // v1.9.68：动态背景开启时运行粒子覆盖层 + 振动/音效反馈（切走即停）
        if (bgEnabled) {
            // COE 原生背景已绘制完整天气粒子时，覆盖层只保留雨滴击打水花，避免双重粒子叠加
            overlayFx?.setSplashOnly(isOppoActive() && !coeFallback)
            overlayFx?.setType(currentWeatherType)
            overlayFx?.start()
            fxController?.start(currentWeatherType)
            // v2.1.0：流光/晨曦 GL 后端按主题恢复渲染（暂停由 stop() 处理）
            if (currentThemeKey == "flow" || currentThemeKey == "dawn") {
                weatherGLView?.visibility = View.VISIBLE
                weatherGLView?.onResume()
            }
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
        coeView?.onForeground(false)
        coeView?.stop()
        overlayFx?.stop()
        fxController?.stop()
        // v2.1.0：五主题专用后端随全局停止（省电，切回时由 start/applyThemeBackend 恢复）
        weatherGLView?.onPause()
    }

    /** GL 是否是当前应当渲染的路径：非 natural/holographic 风格 + 用户启用 GL 引擎 + 背景总开关开 */
    private fun isGlActive(): Boolean {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.dynamicBgStyle
        return style != "natural" && style != "holographic" && style != "coloros17" &&
            style != "oppo" &&
            com.moyun.weather.dlam.MoyunApp.prefs.useGLRenderer &&
            bgEnabled
    }

    /** 按压加速：触摸时6倍速，松手恢复。覆盖所有活跃渲染后端（含 COE 原生引擎）。 */
    fun setPressAccelerate(accelerate: Boolean) {
        val m = if (accelerate) 6f else 1f
        glView?.pressSpeedMultiplier = m
        canvasView?.setSpeedMultiplier(m)
        naturalView?.setSpeedMultiplier(m)
        // COE 原生动态背景：长按时提升粒子/云层速度，松手恢复
        runCatching { coeView?.setSpeedMultiplier(m) }
    }

    /**
     * 运行期白屏自愈：由各渲染后端在检测到纹理/GL 上下文失败时主动上报。
     * 多层降级链：当前后端失败 → Canvas 程序化天空 → 纯色渐变兜底，绝不让白屏留给用户。
     */
    fun reportRuntimeBlank(source: String) {
        if (coeFallback) return  // 已经在兜底链上，不再重复切换
        android.util.Log.w("WeatherBg", "Runtime blank reported by $source → fallback chain")
        runCatching { fallbackFromCoe() }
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
            coeView?.visibility = View.GONE
            coeView?.stop()
            glView?.visibility = View.GONE
            glView?.onPause()
            canvasView?.isStaticMode = true
            canvasView?.visibility = View.VISIBLE
            canvasView?.invalidate()
            return
        }

        canvasView?.isStaticMode = false
        naturalView?.visibility = if (natural) View.VISIBLE else View.GONE
        // v1.9.71：coloros17/oppo 走 COE 原生引擎，旧 shader 方案常驻隐藏（仅作后备）
        coeView?.visibility = if (oppo && !coeFallback) View.VISIBLE else View.GONE
        oppoView?.visibility = View.GONE

        when {
            natural -> {
                glView?.visibility = View.GONE; glView?.onPause()
                canvasView?.visibility = View.GONE
                naturalView?.start(); oppoView?.stop(); coeView?.stop()
            }
            oppo -> {
                glView?.visibility = View.GONE; glView?.onPause()
                naturalView?.stop(); oppoView?.stop()
                if (coeFallback) {
                    // COE 不可用：回退 Canvas 全彩动态，保证背景不白屏
                    coeView?.stop()
                    canvasView?.isStaticMode = false
                    canvasView?.visibility = View.VISIBLE
                    canvasView?.start()
                } else {
                    // COE 原生引擎动态背景（流星雨/云/雨雪/雾/冰雹/风沙/晚霞）
                    canvasView?.visibility = View.GONE; canvasView?.stop()
                    coeView?.start()
                }
            }
            else -> {
                val glActive = useGL && !holographic
                glView?.visibility = if (glActive) View.VISIBLE else View.GONE
                if (glActive) glView?.onResume() else glView?.onPause()
                canvasView?.visibility = if (!glActive) View.VISIBLE else View.GONE
                if (!glActive) canvasView?.start() else canvasView?.stop()
                naturalView?.stop(); oppoView?.stop(); coeView?.stop()
            }
        }
    }

    /**
     * 当前动态背景的「天空顶部色」，供液态玻璃工具条按真实背景明暗取色。
     * Canvas 渲染器的天气/时段状态始终跟随 [updateWeather] 更新，因此这里读它是可靠的。
     */
    fun currentSkyTopColor(): Int? {
        // v1.9.71：COE 原生引擎不直接暴露天空色，Canvas 渲染器状态始终跟随
        // updateWeather 更新（即使隐藏），统一用它取色，避免玻璃取色失真。
        return canvasView?.skyTopColorNow()
    }

    private fun parseWeatherType(text: String?): DynamicWeatherBackground.WeatherType =
        DynamicWeatherBackground.parseWeatherType(text)
}
