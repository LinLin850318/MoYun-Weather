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
    /** 流光 COE 重试次数：失败只重启原生引擎，绝不自绘兜底 */
    @Volatile private var coeRetryCount = 0
    /** 晨曦主题原生场景引擎（weather_engine + libmage），失败后回退既有后端 */
    var mageView: com.moyun.weather.dlam.render.MageWeatherBgView? = null

    /** 由 OppoCoeBgView 在致命失败时回调：切到 Canvas 动态背景。 */
    fun fallbackFromCoe() {
        // 流光必须保持 ColorOS 原生天空：失败只重启 COE，绝不切到自绘云层/视频。
        // 连续失败 3 次后保留最后一帧，等待下次进入主题再重试，避免无限重建 Surface。
        coeView?.stop()
        if (coeRetryCount >= 3) {
            android.util.Log.w("WeatherBg", "COE retry limit reached, keep last frame")
            return
        }
        coeRetryCount++
        val delay = 1_500L * coeRetryCount
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            runCatching {
                coeFallback = false
                coeView?.visibility = View.VISIBLE
                coeView?.retryStart()
                coeView?.onForeground(true)
                activeVendorKey = "flow"
                currentActiveView = coeView
            }
        }, delay)
        android.util.Log.w("WeatherBg", "COE retry #$coeRetryCount in ${delay}ms")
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
    /** v2.9.3：经典主题厂商原始天气视频（res/raw 原始动画，8 秒循环） */
    var meizuVideoView: com.moyun.weather.dlam.render.VendorVideoBackgroundView? = null
    /** v2.2.0：暮霭主题实景动态背景（呼吸推镜 + 粒子，替代纯静态 jpg） */
    var vivoBgView: com.moyun.weather.dlam.render.ScenicBackgroundView? = null
    /** v2.2.1：小米天气引擎（自研驱动 + 随包渲染资源：云层/降水/雷电/雾） */
    var xiaomiView: com.moyun.weather.dlam.render.XiaomiCloudView? = null
    /** v2.10：HyperOS 天气 MGL 场景（随包 classes6.dex + libmglnative） */
    var xiaomiMglView: com.moyun.weather.dlam.render.XiaomiMglBgView? = null
    /** v2.3.0：晨曦原生渲染视图（自研 libhyper_opengl.so），失败时回退 Canvas 引擎 */
    var nativeView: com.moyun.weather.dlam.render.NativeWeatherSurfaceView? = null
    /** v2.5.4：星云主题自研 Canvas 背景（替代厂商 COE，避免 COE_Render 崩溃） */
    var nebulaView: com.moyun.weather.dlam.render.NebulaBackgroundView? = null
    /** v2.4.0：朝霞/晚霞体积光层（每主题独立配色），叠在背景之上、内容之下 */
    var sunriseGlow: com.moyun.weather.dlam.render.SunriseGlowView? = null
    /**
     * v2.7.0：六主题统一自研大气引擎（普通 View，非 SurfaceView）。
     * 所有主题都走这一层：同一套绘制，不同主题只换配色与形态；
     * 不再多视图叠加，因此没有切换白屏、没有条带、没有厂商库崩溃。
     */
    var atmosphereView: com.moyun.weather.dlam.render.SkyAtmosphereView? = null
    /** v2.9.0：当前真正在显示的厂商后端 key（classic=实景，nebula=星云场景，flow=COE，dawn=原生，dusk=vivo，sunrise=COE） */
    @Volatile var activeVendorKey: String? = null
    /** 当前真正可见的背景 View；用于幂等判断，避免重复 stop/start 把 Surface 打碎。 */
    @Volatile private var currentActiveView: View? = null
    /** 厂商后端失败过的主题，避免反复重试导致黑屏；失败后该主题回退自研大气层 */
    private val vendorFailed = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun vendorFailedFor(theme: String) {
        // 流光的失败只走 COE 重启，绝不标记为永久失败。
        if (normalizeThemeKey(theme) == "flow") return
        vendorFailed[theme] = true
    }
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
        xiaomiMglView?.post {
            xiaomiMglView?.setScene(currentWeatherText, !isDay)
        }
        nativeView?.pushWeather(nativeCondition(currentWeatherType), nativeDayPart(), 0.6f)
        atmosphereView?.post {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            atmosphereView?.setHour(hour, !isDay)
            atmosphereView?.setScene(currentThemeKey, currentWeatherText, !isDay, hour)
        }
    }

    /** 用当前天气/昼夜刷新实景背景（经典 + 暮霭）。 */
    private fun refreshScenicBackends() {
        val cond = mapWeatherType(currentWeatherType)
        val tag = if (currentIsDay) "day" else "night"
        val nowMin = java.util.Calendar.getInstance().let {
            it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE)
        }
        fun toMin(t: String?): Int? {
            val p = t?.trim()?.split(":") ?: return null
            if (p.size < 2) return null
            return (p[0].toIntOrNull() ?: return null) * 60 + (p[1].take(2).toIntOrNull() ?: return null)
        }
        val sr = toMin(sunriseText)
        val ss = toMin(sunsetText)
        val isSunrise = sr != null && kotlin.math.abs(nowMin - sr) <= 40
        val isSunset = ss != null && kotlin.math.abs(nowMin - ss) <= 40
        meizuBgView?.post {
            meizuBgView?.loadAny(
                com.moyun.weather.dlam.render.meizuSceneCandidates(
                    cond, tag, isSunrise = isSunrise, isSunset = isSunset
                )
            )
        }
        meizuVideoView?.post {
            meizuVideoView?.load(
                com.moyun.weather.dlam.render.meizuVideoCandidates(
                    cond, tag, isSunrise = isSunrise, isSunset = isSunset
                ).firstOrNull()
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
        // 分享/截图优先取当前真正在渲染的厂商后端，画面与主界面完全一致；
        // 只有厂商后端失败时才落到自研大气层。
        val theme = normalizeThemeKey(activeVendorKey ?: currentThemeKey)
        val vendor = when (theme) {
            "flow" -> coeView
            "classic" -> meizuVideoView ?: meizuBgView
            "nebula" -> xiaomiMglView?.takeIf { it.isUsable() } ?: xiaomiView ?: nebulaView
            // 流光：只返回 COE 原生天空，截图/分享也保持同一画面。
            "dawn", "sunrise" -> nebulaView ?: xiaomiView ?: xiaomiMglView?.takeIf { it.isUsable() }
            "dusk" -> vivoBgView
            else -> null
        }
        if (theme == "flow") return coeView
        if (vendor != null && vendor.visibility == View.VISIBLE) return vendor
        return atmosphereView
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
        DynamicWeatherBackground.WeatherType.SAND -> "sand"
        DynamicWeatherBackground.WeatherType.SLEET -> "sleet"
        DynamicWeatherBackground.WeatherType.HAIL -> "hail"
        DynamicWeatherBackground.WeatherType.SMOKE -> "smoke"
        DynamicWeatherBackground.WeatherType.WIND -> "wind"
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
        DynamicWeatherBackground.WeatherType.SLEET -> "light_snow"
        DynamicWeatherBackground.WeatherType.HAIL -> "heavy_rain"
        DynamicWeatherBackground.WeatherType.SMOKE -> "haze"
        DynamicWeatherBackground.WeatherType.WIND -> "cloudy"
        else -> "sunny"
    }

    fun updateWeather(weatherText: String?, sunrise: String? = null, sunset: String? = null,
                      windDir: String? = null, windScale: String? = null) {
        if (sunrise != null) sunriseText = sunrise
        if (sunset != null) sunsetText = sunset
        if (windDir != null) windDirText = windDir
        if (windScale != null) windScaleText = windScale
        currentWeatherText = weatherText
        // 昼夜用真实日出日落判定，不能再用固定 6:00–18:00：
        // 冬季 7 点天还黑、夏季 19 点天还亮，固定阈值会让背景与实际天色错位。
        if (sunrise != null && sunset != null) {
            runCatching {
                fun toMin(t: String): Int? {
                    val p = t.trim().split(":")
                    if (p.size < 2) return null
                    val h = p[0].toIntOrNull() ?: return null
                    val m = p[1].take(2).toIntOrNull() ?: return null
                    return h * 60 + m
                }
                val sr = toMin(sunrise) ?: return@runCatching
                val ss = toMin(sunset) ?: return@runCatching
                val cal = java.util.Calendar.getInstance()
                val now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                    cal.get(java.util.Calendar.MINUTE)
                currentIsDay = if (sr <= ss) now in sr..ss else (now !in ss..sr)
            }
        }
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
        xiaomiMglView?.post {
            xiaomiMglView?.setScene(weatherText, !currentIsDay)
        }
        nativeView?.pushWeather(nativeCondition(type), nativeDayPart(), 0.6f)
        // v2.9.1：实景后端（墨韵/暮霭）此前只在主题切换时换图，实况一变仍停在旧画面。
        // 这里把天气/昼夜同步推给实景候选，保证背景与实时天气一致。
        runCatching { refreshScenicBackends() }
        atmosphereView?.post {
            atmosphereView?.setScene(
                currentThemeKey, currentWeatherText, !currentIsDay,
                java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            )
        }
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
        // 重新进入流光主题时给 COE 一次干净的重试机会；否则某一次慢启动看门狗置位后，
        // coeFallback 会永久为 true，流光就再也回不到 ColorOS 原生引擎（“时不时失效”）。
        if (themeKey == "flow" && currentThemeKey != "flow") {
            coeFallback = false
            coeRetryCount = 0
        }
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

    /** 退到后台：只停粒子/解码，不销毁 COE Surface，避免回前台重建导致流光失效。 */
    fun pause() {
        overlayFx?.stop()
        fxController?.stop()
        meizuVideoView?.stop()
        runCatching { coeView?.onForeground(false) }
        runCatching { weatherGLView?.onPause() }
    }

    /** 回到前台：复用原 COE 引擎继续播放，不重新 create/load。 */
    fun resume() {
        if (!bgEnabled) return
        start()
        runCatching { coeView?.onForeground(true) }
        if (normalizeThemeKey(currentThemeKey) == "flow") {
            // 回前台给流光一次干净的续播机会：清 fatal、复用原 Surface，不重建引擎。
            coeRetryCount = 0
            coeFallback = false
            runCatching { coeView?.retryStart() }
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
        meizuVideoView?.stop()
        vivoBgView?.stop()
        xiaomiView?.stop()
        xiaomiMglView?.stop()
        nebulaView?.stop()
        nativeView?.onPause()
        atmosphereView?.stop()
        // v2.1.0：五主题专用后端随全局停止（省电，切回时由 start/applyThemeBackend 恢复）
        weatherGLView?.onPause()
        // 清掉幂等标记，让下次 start() 真正把后端重新拉起来；否则会误判“还在显示”而空转。
        currentActiveView = null
        activeVendorKey = null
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
        meizuVideoView?.setSpeedMultiplier(m)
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
        // v2.10.2：切换“显隐”不再等于“销毁重建”。
        // 旧实现每次 applyVisibility 先把所有视图 GONE 并 stop，再启动目标视图；
        // Fragment/Activity 每次 resume、昼夜刷新、天气刷新都会触发一次，于是 COE/GL 的
        // Surface 被反复销毁重建（日志里 surfaceDestroyed/start 每 2 秒一轮），
        // 表现为暮霭黑屏闪烁、流光时不时失效。
        // 现在只处理“目标视图”的变化：目标没变就保持原样，只把其它视图隐藏。
        val theme = normalizeThemeKey(currentThemeKey)
        val target = if (bgEnabled) showVendorFor(theme) else null
        if (target != null && activeVendorKey == theme &&
            currentActiveView === target && target.visibility == View.VISIBLE) {
            allBackgroundViews().forEach { v ->
                if (v !== target && v.visibility != View.GONE) v.visibility = View.GONE
            }
            sunriseGlow?.visibility = View.GONE
            return
        }

        allBackgroundViews().forEach { v ->
            if (v !== target) {
                if (v.visibility != View.GONE) v.visibility = View.GONE
                stopView(v)
            }
        }
        sunriseGlow?.visibility = View.GONE

        if (target != null) {
            target.visibility = View.VISIBLE
            activeVendorKey = theme
            currentActiveView = target
            startVendor(theme, target)
            return
        }

        // 厂商后端不可用：自研大气层兜底
        activeVendorKey = null
        currentActiveView = null
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val night = !currentIsDay
        atmosphereView?.let { av ->
            av.visibility = View.VISIBLE
            currentActiveView = av
            av.setScene(currentThemeKey, currentWeatherText, night, hour)
            if (bgEnabled) av.start() else av.stop()
        }
    }

    private fun allBackgroundViews(): List<View> = listOfNotNull(
        glView, canvasView, naturalView, coeView, oppoView, mageView,
        weatherGLView, duskBgView, meizuBgView, meizuVideoView, vivoBgView, xiaomiView,
        xiaomiMglView, nebulaView, nativeView, atmosphereView
    )

    /** 只停当前这一个后端，不再对所有视图无差别调用 stop。 */
    private fun stopView(v: View) {
        runCatching {
            when (v) {
                weatherGLView -> weatherGLView?.onPause()
                glView -> glView?.onPause()
                canvasView -> canvasView?.stop()
                naturalView -> naturalView?.stop()
                coeView -> coeView?.stop()
                oppoView -> oppoView?.stop()
                mageView -> mageView?.stop()
                meizuBgView -> meizuBgView?.stop()
                meizuVideoView -> meizuVideoView?.stop()
                vivoBgView -> vivoBgView?.stop()
                xiaomiView -> xiaomiView?.stop()
                xiaomiMglView -> xiaomiMglView?.stop()
                nebulaView -> nebulaView?.stop()
                nativeView -> nativeView?.onPause()
                atmosphereView -> atmosphereView?.stop()
            }
        }
    }

    private fun normalizeThemeKey(t: String?): String = when (t) {
        "nebula", "flow", "dusk", "classic" -> t!!
        "dawn", "sunrise" -> "nebula"
        else -> "classic"
    }

    /** 选一个可用的厂商视图；失败过的主题直接返回 null。 */
    private fun showVendorFor(theme: String): View? {
        if (theme != "flow" && vendorFailed[theme] == true) return null
        return when (theme) {
            // 墨韵：厂商原始天气视频优先，缺失才用实景推镜。
            "classic" -> meizuVideoView ?: meizuBgView
            // 星云：先用历史 MGL 场景，再退小米云图，最后才用自研 Canvas。
            "nebula" -> xiaomiMglView?.takeIf { it.isUsable() } ?: xiaomiView ?: nebulaView
            // 流光：严格使用 ColorOS weather.coz2 原生天空背景，不做任何替换或自绘。
            "flow" -> coeView
            "dawn", "sunrise" -> nebulaView ?: xiaomiView ?: xiaomiMglView?.takeIf { it.isUsable() }
            "dusk" -> vivoBgView
            else -> null
        }
    }

    private fun startVendor(theme: String, v: View) {
        val cond = mapWeatherType(currentWeatherType)
        val tag = if (currentIsDay) "day" else "night"
        runCatching {
            when (v) {
                meizuBgView -> {
                    meizuBgView?.loadAny(com.moyun.weather.dlam.render.meizuSceneCandidates(
                        cond, tag, isSunrise = false, isSunset = false))
                    meizuBgView?.start()
                }
                meizuVideoView -> {
                    meizuVideoView?.load(com.moyun.weather.dlam.render.meizuVideoCandidates(
                        cond, tag, isSunrise = false, isSunset = false).firstOrNull())
                    meizuVideoView?.start()
                }
                vivoBgView -> {
                    vivoBgView?.load(com.moyun.weather.dlam.render.pickVivoMask(
                        mapToVivoKey(currentWeatherType), tag, false, false))
                    vivoBgView?.start()
                }
                xiaomiMglView -> {
                    xiaomiMglView?.setScene(currentWeatherText, !currentIsDay)
                    xiaomiMglView?.start()
                }
                xiaomiView -> {
                    xiaomiView?.setNight(!currentIsDay)
                    xiaomiView?.setWeather(currentWeatherText)
                    xiaomiView?.start()
                }
                nebulaView -> {
                    nebulaView?.setWeather(currentWeatherText)
                    nebulaView?.start()
                }
                coeView -> {
                    coeView?.setWeather(currentWeatherText, sunriseText, sunsetText)
                    coeView?.start()
                    coeView?.onForeground(true)
                }
                mageView -> {
                    mageView?.setScene(currentWeatherText ?: "", !currentIsDay, if (currentIsDay) "noon" else "night")
                    mageView?.start()
                }
                nativeView -> {
                    nativeView?.pushWeather(nativeCondition(currentWeatherType), nativeDayPart(), 0.6f)
                }
                weatherGLView -> {
                    weatherGLView?.pushWeather(cond, currentIsDay, 0.6f)
                    weatherGLView?.onResume()
                }
                else -> Unit
            }
        }.onFailure { markVendorFailed(theme, it) }
    }

    /** 厂商后端初始化失败：该主题永久回退自研层，不再反复重启。 */
    fun markVendorFailed(theme: String, error: Throwable? = null) {
        if (normalizeThemeKey(theme) == "flow") { fallbackFromCoe(); return }
        if (vendorFailed[theme] == true) return
        vendorFailed[theme] = true
        android.util.Log.w("WeatherBg", "vendor backend failed for $theme: ${error?.message}")
        applyVisibility()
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
        DynamicWeatherBackground.WeatherType.SLEET -> 9
        DynamicWeatherBackground.WeatherType.HAIL -> 8
        DynamicWeatherBackground.WeatherType.SMOKE -> 14
        DynamicWeatherBackground.WeatherType.WIND -> 1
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
        // 关键修复：不再对整层背景 View 挂 RenderEffect。
        // 部分机型把整层模糊切成多条横向缓冲，缓冲边界就是用户看到的横向条带（雾天尤其明显）。
        // 雾/霾改为实景背景内部「降采样→放大」的柔化，完全在软件 Canvas 内完成，没有分块边界。
        runCatching {
            // 雾天不使用降采样柔化：1/8 缩放再放大会在灰底上留下块状/横向边界。
            // 底图本身已是柔焦素材，保持原始采样即可。
            meizuBgView?.setFogSoft(false)
            vivoBgView?.setFogSoft(false)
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
