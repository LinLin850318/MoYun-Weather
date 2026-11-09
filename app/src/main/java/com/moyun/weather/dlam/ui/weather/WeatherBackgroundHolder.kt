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
    /** v2.6.0：卡片级雨滴层（雨丝 + 落到卡片边缘的水花/涟漪），叠在内容之上 */
    var rainOverlay: com.moyun.weather.dlam.render.RainOverlayView? = null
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
    /** 暮霭主题静态真实天气背景（保留兼容，当前由 vivoBgView 接管） */
    var duskBgView: com.moyun.weather.dlam.render.DuskBackgroundView? = null
    /** v2.2.0：经典主题实景推镜背景（主题素材，昼夜/晨昏分档） */
    var meizuBgView: com.moyun.weather.dlam.render.ScenicBackgroundView? = null
    /** v2.2.0：暮霭主题实景动态背景（呼吸推镜 + 粒子，替代纯静态 jpg） */
    var vivoBgView: com.moyun.weather.dlam.render.ScenicBackgroundView? = null
    /** v2.2.1：晨曦主题天气引擎（自研驱动 + 随包渲染资源：云层/降水/雷电/雾） */
    var xiaomiView: com.moyun.weather.dlam.render.XiaomiCloudView? = null
    /** v2.3.0：晨曦原生渲染视图（自研 libhyper_opengl.so），失败时回退 Canvas 引擎 */
    var nativeView: com.moyun.weather.dlam.render.NativeWeatherSurfaceView? = null
    /** v2.5.4：星云主题自研 Canvas 背景（替代厂商 COE，避免 COE_Render 崩溃） */
    var nebulaView: com.moyun.weather.dlam.render.NebulaBackgroundView? = null
    /** v2.4.0：朝霞/晚霞体积光层（每主题独立配色），叠在背景之上、内容之下 */
    var sunriseGlow: com.moyun.weather.dlam.render.SunriseGlowView? = null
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
        refreshSunriseGlow()
        // 立即按当前天气状态刷新五主题后端
        runCatching {
            val cond = mapWeatherType(currentWeatherType)
            weatherGLView?.post { weatherGLView?.pushWeather(cond, isDay, 0.6f) }
            val dayNightTag = if (isDay) "day" else "night"
            duskBgView?.post { duskBgView?.loadFor(mapToVivoKey(currentWeatherType), dayNightTag, false, false) }
            refreshScenicBackends()
        }
        xiaomiView?.post {
            xiaomiView?.setNight(!isDay)
            xiaomiView?.setWeather(currentWeatherText)
        }
        nativeView?.pushWeather(nativeCondition(currentWeatherType), nativeDayPart(), 0.6f)
    }

    /** 用当前天气/昼夜刷新实景背景（经典 + 暮霭）。 */
    private fun refreshScenicBackends() {
        val cond = mapWeatherType(currentWeatherType)
        val tag = if (currentIsDay) "day" else "night"
        meizuBgView?.post {
            meizuBgView?.loadAny(
                com.moyun.weather.dlam.render.meizuSceneCandidates(
                    cond, tag, isSunrise = false, isSunset = false
                )
            )
        }
        vivoBgView?.post {
            vivoBgView?.load(com.moyun.weather.dlam.render.pickVivoMask(
                mapToVivoKey(currentWeatherType), tag, false, false
            ))
        }
    }

    /** 供分享图截取：返回当前真正在渲染的背景视图。 */
    fun activeBackgroundView(): View? {
        val theme = currentThemeKey
        return when (theme) {
            "classic" -> meizuBgView
            "dusk" -> vivoBgView ?: xiaomiView
            "sunrise" -> xiaomiView ?: vivoBgView
            "flow" -> weatherGLView
            "dawn" -> if (nativeView?.available == true) nativeView else (xiaomiView ?: weatherGLView)
            "nebula" -> nebulaView ?: canvasView
            else -> canvasView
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
        xiaomiView?.post {
            xiaomiView?.setNight(!currentIsDay)
            xiaomiView?.setWeather(weatherText)
        }
        nativeView?.pushWeather(nativeCondition(type), nativeDayPart(), 0.6f)
        overlayFx?.setType(type)
        runCatching {
            val rain = type == DynamicWeatherBackground.WeatherType.RAIN ||
                type == DynamicWeatherBackground.WeatherType.THUNDER ||
                type == DynamicWeatherBackground.WeatherType.HAIL
            val strength = when (type) {
                DynamicWeatherBackground.WeatherType.THUNDER -> 1f
                DynamicWeatherBackground.WeatherType.HAIL -> 0.8f
                DynamicWeatherBackground.WeatherType.RAIN -> 0.6f
                else -> 0f
            }
            rainOverlay?.setWeather(rain, strength, windIntensity())
            if (rain) rainOverlay?.start() else rainOverlay?.stop()
        }
        fxController?.updateType(type)
        applyBackdropBlur(type)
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
            refreshScenicBackends()
        }
    }

    /**
     * v2.2.0：主题 = 背景后端，一一对应，杜绝"选了主题却没有该主题天气效果"。
     *  - 经典 → 实景推镜（主题素材，昼夜/晨昏对应）
     *  - 星云 → 原生粒子引擎（不可用时回退 Canvas）
     *  - 流光 / 晨曦 → GLES 天空+云+天气粒子
     *  - 暮霭 → 实景动态（呼吸推镜 + 雨雪粒子）
     */
    fun applyThemeBackend(themeKey: String) {
        currentThemeKey = themeKey
        runCatching { applyVisibility() }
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
        applyVisibility()
        if (bgEnabled) {
            // 星云等主题此前只留水花，导致"雨滴经过卡片"看不出雨丝；
            // 现统一开启完整粒子层：雨丝从卡片上方掠过 + 命中卡片溅起水花。
            overlayFx?.setSplashOnly(false)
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
        coeView?.onForeground(false)
        coeView?.stop()
        overlayFx?.stop()
        fxController?.stop()
        meizuBgView?.stop()
        vivoBgView?.stop()
        xiaomiView?.stop()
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

    /**
     * 按压加速：长按时 10 倍速（原 6 倍在部分机型上观感不明显），松手恢复。
     * 覆盖所有活跃渲染后端 + UI 粒子覆盖层；同时放行"长按音效"，并给一次触感反馈。
     */
    fun setPressAccelerate(accelerate: Boolean) {
        val m = if (accelerate) 10f else 1f
        glView?.pressSpeedMultiplier = m
        canvasView?.setSpeedMultiplier(m)
        naturalView?.setSpeedMultiplier(m)
        runCatching { coeView?.setSpeedMultiplier(m) }
        xiaomiView?.setSpeedMultiplier(m)
        nativeView?.setSpeedMultiplier(m)
        overlayFx?.setSpeedMultiplier(m)
        runCatching {
            if (accelerate) fxController?.onPressStart(currentWeatherType)
            else fxController?.onPressEnd()
        }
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
        // 统一入口：先全部隐藏，再按主题点亮唯一后端，杜绝多层叠在一起互相遮挡
        // （旧实现里 Canvas 常驻可见，把 GL 主题压在下面，导致"晨曦/流光无效果"）。
        val layers = listOfNotNull<View>(
            glView, canvasView, naturalView, coeView, oppoView,
            weatherGLView, duskBgView, meizuBgView, vivoBgView, xiaomiView, nebulaView
        )
        layers.forEach { it.visibility = View.GONE }
        refreshSunriseGlow()
        weatherGLView?.onPause()
        glView?.onPause()
        canvasView?.stop()
        naturalView?.stop()
        coeView?.stop()
        oppoView?.stop()
        meizuBgView?.stop()
        vivoBgView?.stop()
        xiaomiView?.stop()
        nebulaView?.stop()
        nativeView?.onPause()

        // 总开关关闭：保留一张随时间变化的静态天空，避免纯黑/纯白
        if (!bgEnabled) {
            canvasView?.isStaticMode = true
            canvasView?.visibility = View.VISIBLE
            canvasView?.invalidate()
            return
        }
        canvasView?.isStaticMode = false
        // 任何主题切换都先让 Canvas 天空垫底并保持可见：SurfaceView 首帧到达前
        // 看到的是同色系天空而不是白屏，从根本上消除切换瞬间的白色闪烁。
        canvasView?.visibility = View.VISIBLE
        canvasView?.start()
        // 其余后端先统一隐藏，避免上一主题的视图盖在新主题之上（旧版切换后
        // 仍可见导致的"半白半旧"观感）。
        meizuBgView?.takeIf { currentThemeKey != "classic" }?.visibility = View.GONE
        coeView?.takeIf { currentThemeKey != "nebula" || coeFallback }?.visibility = View.GONE
        weatherGLView?.takeIf { currentThemeKey != "flow" }?.visibility = View.GONE
        xiaomiView?.takeIf { currentThemeKey != "dawn" && currentThemeKey != "dusk" }?.visibility = View.GONE
        nativeView?.takeIf { currentThemeKey != "dawn" }?.visibility = View.GONE
        vivoBgView?.visibility = View.GONE
        nebulaView?.visibility = View.GONE
        duskBgView?.visibility = View.GONE
        naturalView?.visibility = View.GONE
        oppoView?.visibility = View.GONE

        when (currentThemeKey) {
            "classic" -> {
                meizuBgView?.visibility = View.VISIBLE
                meizuBgView?.start()
                refreshScenicBackends()
            }
            "nebula" -> {
                // 星云：自研 Canvas 星空/星云/流星，不依赖厂商 COE，任何 ROM 不崩溃
                nebulaView?.visibility = View.VISIBLE
                nebulaView?.setNight(!currentIsDay)
                nebulaView?.setWeather(currentWeatherText)
                nebulaView?.start()
            }
            "flow" -> {
                weatherGLView?.visibility = View.VISIBLE
                weatherGLView?.applyTheme(currentThemeKey)
                weatherGLView?.onResume()
                weatherGLView?.pushWeather(
                    mapWeatherType(currentWeatherType), currentIsDay, windIntensity()
                )
            }
            "dawn" -> {
                xiaomiView?.setDuskMode(false)
                // 晨曦：优先自研原生 GL 引擎，初始化失败自动回退 Canvas 引擎
                xiaomiView?.setSunriseMode(false)
                if (nativeView?.available == true) {
                    nativeView?.visibility = View.VISIBLE
                    nativeView?.onResume()
                    nativeView?.pushWeather(
                        nativeCondition(currentWeatherType), nativeDayPart(), windIntensity())
                    xiaomiView?.stop()
                } else {
                    nativeView?.visibility = View.GONE
                    xiaomiView?.visibility = View.VISIBLE
                    xiaomiView?.setNight(!currentIsDay)
                    xiaomiView?.setWeather(currentWeatherText)
                    xiaomiView?.start()
                }
            }
            "sunrise" -> {
                // 朝霞：专属破晓背景（暖金地平线 + 光束 + 镶金云层）
                xiaomiView?.setSunriseMode(true)
                xiaomiView?.visibility = View.VISIBLE
                xiaomiView?.setNight(!currentIsDay)
                xiaomiView?.setWeather(currentWeatherText)
                xiaomiView?.start()
                vivoBgView?.visibility = View.GONE
            }
            "dusk" -> {
                // 暮霭：实景暖灰云海 + 呼吸推镜（与晨曦的冷调程序云明显区分）
                xiaomiView?.stop()
                vivoBgView?.visibility = View.VISIBLE
                vivoBgView?.load(com.moyun.weather.dlam.render.pickVivoMask(
                    mapToVivoKey(currentWeatherType),
                    if (currentIsDay) "day" else "night",
                    false,
                    true
                ))
                vivoBgView?.start()
            }
            else -> {
                canvasView?.visibility = View.VISIBLE
                canvasView?.start()
            }
        }

        // 上层后端已自绘完整天空时，撤掉垫底的 Canvas 天空：
        // 两层天空同时可见会形成明暗拼接、竖向条带与"天气割裂"。
        // 延迟到 SurfaceView 首帧后执行，兼顾切换瞬间不闪白。
        val hasOwnSky = currentThemeKey in setOf("classic", "nebula", "flow", "dawn", "sunrise", "dusk")
        if (hasOwnSky) {
            canvasView?.postDelayed({
                if (bgEnabled && !coeFallback && currentThemeKey in
                    setOf("classic", "nebula", "flow", "dawn", "sunrise", "dusk")) {
                    canvasView?.visibility = View.GONE
                    canvasView?.stop()
                }
            }, 420L)
        }
    }

    private fun nativeCondition(t: DynamicWeatherBackground.WeatherType): Int = when (t) {
        DynamicWeatherBackground.WeatherType.SUNNY -> 0
        DynamicWeatherBackground.WeatherType.CLOUDY -> 1
        DynamicWeatherBackground.WeatherType.OVERCAST -> 3
        DynamicWeatherBackground.WeatherType.RAIN -> 4
        DynamicWeatherBackground.WeatherType.THUNDER -> 8
        DynamicWeatherBackground.WeatherType.SNOW -> 9
        DynamicWeatherBackground.WeatherType.FOG -> 13
        DynamicWeatherBackground.WeatherType.HAZE -> 14
        DynamicWeatherBackground.WeatherType.SAND -> 15
        else -> 1
    }

    /** 0=黎明 1=上午 2=正午 3=下午 4=黄昏 5=夜晚 */
    private fun nativeDayPart(): Int {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour in 5..7 -> 0
            hour in 8..10 -> 1
            hour in 11..13 -> 2
            hour in 14..16 -> 3
            hour in 17..19 -> 4
            else -> 5
        }
    }

    /** 由风力等级估算降水/云层强度，避免所有天气都一个样。 */
    private fun windIntensity(): Float {
        val s = windScaleText?.replace("级", "")?.trim()?.toIntOrNull() ?: 3
        return (s / 12f).coerceIn(0.25f, 1f)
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

    /**
     * 背景高斯模糊：雾/霾/重雨时对"背景层"做真实 RenderEffect 模糊（API 31+），
     * 内容卡片保持清晰。低版本自动跳过（由云层本身的水汽感兜底）。
     */
    private fun applyBackdropBlur(type: DynamicWeatherBackground.WeatherType) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return
        val radius = when (type) {
            DynamicWeatherBackground.WeatherType.FOG,
            DynamicWeatherBackground.WeatherType.HAZE,
            DynamicWeatherBackground.WeatherType.SMOKE -> 30f
            DynamicWeatherBackground.WeatherType.RAIN,
            DynamicWeatherBackground.WeatherType.THUNDER,
            DynamicWeatherBackground.WeatherType.HAIL -> 9f
            else -> 0f
        }
        runCatching {
            listOfNotNull(canvasView, meizuBgView, vivoBgView).forEach { v ->
                v.setRenderEffect(
                    if (radius > 0f)
                        android.graphics.RenderEffect.createBlurEffect(
                            radius, radius, android.graphics.Shader.TileMode.CLAMP)
                    else null
                )
            }
        }
    }

    private fun parseWeatherType(text: String?): DynamicWeatherBackground.WeatherType =
        DynamicWeatherBackground.parseWeatherType(text)
    /** 依据当前时间计算朝霞/晚霞强度，并推给光晕层（0 表示完全隐藏）。 */
    fun refreshSunriseGlow() {
    val glow = sunriseGlow ?: return
    val cal = java.util.Calendar.getInstance()
    val minutes = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
    // 日出窗口 04:50–07:20，日落窗口 16:40–19:40，两侧各留 20 分钟渐隐
    fun window(centerStart: Int, centerEnd: Int, fade: Int): Float {
        val d = when {
            minutes in centerStart..centerEnd -> 0
            minutes < centerStart -> centerStart - minutes
            else -> minutes - centerEnd
        }
        if (d >= fade) return 0f
        // 中段最强，两端线性淡出
        val span = (centerEnd - centerStart).coerceAtLeast(1)
        val inside = minutes.coerceIn(centerStart, centerEnd)
        val mid = (inside - centerStart).toFloat() / span
        val peak = 1f - kotlin.math.abs(mid - 0.45f) * 1.1f
        return (peak.coerceIn(0.25f, 1f) * (1f - d.toFloat() / fade)) * 0.85f
    }
    val dawn = window(290, 440, 20)
    val dusk = window(1000, 1180, 20)
    val value = maxOf(dawn, dusk)
    glow.setTheme(currentThemeKey)
    glow.setIntensity(value, dusk > dawn)
    if (value > 0.01f) {
        if (glow.visibility != View.VISIBLE) glow.visibility = View.VISIBLE
        glow.start()
    } else {
        glow.stop()
        glow.visibility = View.GONE
    }
    }

}
