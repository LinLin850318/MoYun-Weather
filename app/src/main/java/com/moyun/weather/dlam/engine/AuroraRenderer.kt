package com.moyun.weather.dlam.engine

import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.ui.weather.GLWeatherView
import com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder

/**
 * Aurora 极光融合渲染引擎（应用内实现，对标 ColorOS 17 Aurora Engine 的跨后端一体化绘制）。
 *
 * 说明：ColorOS 的 Aurora 是系统级渲染引擎，第三方应用无法直接调用；这里在应用内实现等效的
 * 「渲染后端融合调度」——把 OpenGL ES、Canvas、自然写实三套渲染后端统一管理，按
 * 天气样式、设备 GL 能力、省电与低内存状态实时选择最优后端，并支持运行时无缝切换（不黑屏）。
 */
object AuroraRenderer {

    enum class Backend { GL, CANVAS, NATURAL }

    /** 渲染后端与样式的映射特征 */
    private val FORCE_CANVAS_STYLES = setOf("holographic", "coloros17")
    private const val STYLE_NATURAL = "natural"

    /**
     * 综合决策当前应使用的渲染后端。
     *
     * @param style      动态背景样式（default/oppo/miui/natural/holographic/coloros17）
     * @param glSupported 设备是否支持 OpenGL ES 2.0 且 GL 未被标记为损坏
     * @param lowPower   是否处于省电模式
     * @param lowMemory  是否低内存设备（PolarLight 判定）
     */
    fun selectBackend(
        style: String = MoyunApp.prefs.dynamicBgStyle,
        glSupported: Boolean = glAvailable(),
        lowPower: Boolean = PowerState.isPowerSave,
        lowMemory: Boolean = PolarLight.quality == PolarLight.Quality.LOW
    ): Backend = when {
        style == STYLE_NATURAL -> Backend.NATURAL
        // 全息 / ColorOS17 的扫描辉光层在 Canvas 实现，强制 Canvas
        style in FORCE_CANVAS_STYLES -> Backend.CANVAS
        // 其余样式优先 GL；省电或低内存设备回退 Canvas 以降低 GPU/功耗
        glSupported && !lowPower && !lowMemory -> Backend.GL
        else -> Backend.CANVAS
    }

    /** GL 路径是否可用：用户开启 GL 引擎、设备支持、且历史上未发生致命渲染错误 */
    fun glAvailable(context: android.content.Context? = null): Boolean {
        val ctx = context ?: MoyunApp.get()
        return MoyunApp.prefs.useGLRenderer &&
            !MoyunApp.prefs.weatherGlBroken &&
            GLWeatherView.isSupported(ctx)
    }

    /**
     * 应用后端决策：同步 useGLRenderer 偏好并刷新 Holder 可见性（无缝切换）。
     * 由设置变更、天气变化、onResume 调用。
     */
    fun apply(context: android.content.Context) {
        val backend = selectBackend(glSupported = glAvailable(context))
        // 仅在 GL 后端时让 useGLRenderer 生效，避免 Holder 选错
        val wantGL = backend == Backend.GL
        if (MoyunApp.prefs.useGLRenderer != wantGL) {
            MoyunApp.prefs.useGLRenderer = wantGL
        }
        WeatherBackgroundHolder.applyVisibility()
    }

    /** 当前后端名（供诊断/日志） */
    fun currentBackendName(): String = selectBackend().name
}
