package com.moyun.weather.dlam.ui.weather

import android.view.View
import java.util.Calendar

/**
 * 全局天气背景持有者
 * 支持OpenGL ES渲染(GLWeatherView)和Canvas渲染(DynamicWeatherBackground)双模式
 * 使天气动画背景在所有页面共享，切换Fragment时背景不中断
 */
object WeatherBackgroundHolder {
    var glView: GLWeatherView? = null
    var canvasView: DynamicWeatherBackground? = null
    var naturalView: NaturalSkyBackground? = null
    var currentWeatherText: String? = null
    var currentWeatherType: DynamicWeatherBackground.WeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var currentTimeOfDay: DynamicWeatherBackground.TimeOfDay = DynamicWeatherBackground.TimeOfDay.NOON
    var bgEnabled: Boolean = true
    var useGL: Boolean = true // 默认使用OpenGL ES渲染

    // v1.9.14：二级页（城市管理/双城对比等）自建的背景视图注册表。
    // 修复二级页背景与主页面不一致：主界面天气刷新/时段切换/降水分级变化时，
    // 二级页自建的背景 View 此前只在 attach 时拿到一次快照，之后不再跟随，
    // 页面停留期间会出现「主页天空已变、二级页还是旧状态」的不同步。
    private val subGlViews = mutableListOf<GLWeatherView>()
    private val subCanvasViews = mutableListOf<DynamicWeatherBackground>()

    /** 二级页挂载背景后调用：注册后所有天气/时段/强度更新都会同步到该视图。 */
    fun registerSubBackground(gl: GLWeatherView?, canvas: DynamicWeatherBackground?) {
        gl?.let { if (!subGlViews.contains(it)) subGlViews.add(it) }
        canvas?.let { if (!subCanvasViews.contains(it)) subCanvasViews.add(it) }
    }

    /** 二级页销毁时调用，避免泄漏已销毁页面的 View。 */
    fun unregisterSubBackground(gl: GLWeatherView?, canvas: DynamicWeatherBackground?) {
        gl?.let { subGlViews.remove(it) }
        canvas?.let { subCanvasViews.remove(it) }
    }

    fun updateWeather(weatherText: String?) {
        currentWeatherText = weatherText
        val type = parseWeatherType(weatherText)
        currentWeatherType = type
        val intensity = deriveIntensity(weatherText)
        // 更新GL渲染器
        glView?.post { glView?.setWeatherType(type) }
        // 更新Canvas渲染器
        canvasView?.post { canvasView?.setWeather(weatherText) }
        // v1.9.18：自然天气背景
        naturalView?.post { naturalView?.setWeatherType(type) }
        // v1.9.13：降水分级（小雨/中雨/大雨暴雨）驱动 GL 粒子密度与速度
        glView?.post { glView?.setWeatherIntensity(intensity) }
        naturalView?.post { naturalView?.setWeatherIntensity(intensity) }
        // v1.9.14：同步到所有二级页背景
        synchronized(subGlViews) {
            subGlViews.toList().forEach { sv -> sv.post {
                runCatching { sv.setWeatherType(type); sv.setWeatherIntensity(intensity) }
            } }
        }
        synchronized(subCanvasViews) {
            subCanvasViews.toList().forEach { sv -> sv.post {
                runCatching { sv.setWeather(weatherText) }
            } }
        }
        // v1.9.12：同步当前时段，确保夜间天空/月亮/星星生效
        setTimeOfDay(deriveTimeOfDay())
    }

    /** 依据天气文本推导降水强度系数（GL 粒子分级用）。 */
    fun deriveIntensity(text: String?): Float {
        val t = text ?: return 1f
        return when {
            t.contains("暴雨") || t.contains("大暴雨") || t.contains("特大暴雨") -> 1.35f
            t.contains("大雨") || t.contains("雷阵雨") -> 1.2f
            t.contains("中雨") -> 0.85f
            t.contains("小雨") || t.contains("毛毛雨") || t.contains("阵雨") -> 0.5f
            else -> 1f
        }
    }

    /**
     * 设置时段（黎明/白天/黄昏/夜间），驱动 GL 渲染器的天空配色与天体显示。
     * 修复此前 GL 渲染器 timeOfDay 恒为 NOON、夜景/月亮不生效的问题。
     */
    fun setTimeOfDay(time: DynamicWeatherBackground.TimeOfDay) {
        currentTimeOfDay = time
        glView?.post { glView?.setTimeOfDay(time) }
        canvasView?.post { canvasView?.setTimeOfDay(time) }
        naturalView?.post { naturalView?.setTimeOfDay(time) }
        synchronized(subGlViews) {
            subGlViews.toList().forEach { sv -> sv.post { runCatching { sv.setTimeOfDay(time) } } }
        }
        synchronized(subCanvasViews) {
            subCanvasViews.toList().forEach { sv -> sv.post { runCatching { sv.setTimeOfDay(time) } } }
        }
    }

    /** 依据本机时钟推导当前时段。 */
    fun deriveTimeOfDay(): DynamicWeatherBackground.TimeOfDay {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (h) {
            in 5..6 -> DynamicWeatherBackground.TimeOfDay.DAWN
            in 7..10 -> DynamicWeatherBackground.TimeOfDay.MORNING
            in 11..13 -> DynamicWeatherBackground.TimeOfDay.NOON
            in 14..16 -> DynamicWeatherBackground.TimeOfDay.AFTERNOON
            in 17..19 -> DynamicWeatherBackground.TimeOfDay.DUSK
            else -> DynamicWeatherBackground.TimeOfDay.NIGHT
        }
    }

    fun setBackgroundEnabled(enabled: Boolean) {
        bgEnabled = enabled
        val visibility = if (enabled) View.VISIBLE else View.GONE
        glView?.visibility = visibility
        canvasView?.visibility = visibility
        naturalView?.visibility = visibility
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

    /** 切换渲染引擎：true=OpenGL ES, false=Canvas */
    fun setRenderer(useGLES: Boolean) {
        useGL = useGLES
        glView?.visibility = if (useGLES && bgEnabled) View.VISIBLE else View.GONE
        canvasView?.visibility = if (!useGLES && bgEnabled) View.VISIBLE else View.GONE
    }

    /** v1.9.18：按 skyStyle 切换三个背景视图的可见性。 */
    fun applySkyStyleVisibility() {
        val style = com.moyun.weather.dlam.MoyunApp.prefs.skyStyle
        glView?.visibility = if (style == "gl" && bgEnabled) View.VISIBLE else View.GONE
        canvasView?.visibility = if (style == "canvas" && bgEnabled) View.VISIBLE else View.GONE
        naturalView?.visibility = if (style == "natural" && bgEnabled) View.VISIBLE else View.GONE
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
