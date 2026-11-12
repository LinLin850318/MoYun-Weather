package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import java.util.Calendar

/**
 * 统一大气背景视图：六主题共用一套自研渲染，普通 View（硬件加速 Canvas），
 * 不使用 SurfaceView / GL / 厂商场景包，因此没有 Surface 首帧黑屏、没有
 * 主题切换白屏，也不会因为缺少厂商私有库而整屏崩溃。
 *
 * 逐帧动画由 [postInvalidateOnAnimation] 驱动；[snapBitmap] 可直接拿到当前
 * 这一帧的画面，供分享卡与桌面小组件复用，保证「看到什么就分享/生成什么」。
 */
class SkyAtmosphereView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var theme: String = SkyAtmosphereRenderer.THEME_CLASSIC
        private set
    var weather: String = ""
        private set
    var hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        private set
    var night: Boolean = false
        private set

    private var running = false
    private var timeSec = 0f
    private var lastNs = 0L
    private var lastFrame: Bitmap? = null

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        // 整层硬件层在 1256×2760 这类大画布上会被 GPU 切成多条缓冲区，
        // 雾天的大面积同色渐变正好把接缝显出来。改用直接绘制，条带消失。
        setLayerType(LAYER_TYPE_NONE, null)
    }

    fun setScene(theme: String?, weather: String?, nightOverride: Boolean? = null, hourOverride: Int? = null) {
        this.theme = SkyAtmosphereRenderer.normalizeTheme(theme)
        this.weather = weather.orEmpty()
        this.hour = hourOverride ?: Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        this.night = nightOverride ?: isNightHour(this.hour)
        invalidate()
    }

    fun setTheme(theme: String?) {
        this.theme = SkyAtmosphereRenderer.normalizeTheme(theme)
        invalidate()
    }

    fun setWeather(text: String?) {
        weather = text.orEmpty()
        invalidate()
    }

    fun setHour(hour: Int, night: Boolean) {
        this.hour = hour
        this.night = night
        invalidate()
    }

    fun start() {
        if (running) return
        running = true
        lastNs = 0L
        postInvalidateOnAnimation()
    }

    fun stop() {
        running = false
    }

    fun isRunning(): Boolean = running

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (running) postInvalidateOnAnimation()
    }

    override fun onDetachedFromWindow() {
        running = false
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        val now = SystemClock.elapsedRealtime()
        val dt = if (lastNs == 0L) 0f else ((now - lastNs) / 1000f).coerceIn(0f, 0.12f)
        lastNs = now
        timeSec += dt
        SkyAtmosphereRenderer.render(
            canvas, width.toFloat(), height.toFloat(),
            theme, weather, hour, night, timeSec
        )
        if (running) postInvalidateOnAnimation()
    }

    /** 把当前这一刻的画面渲染成位图（尺寸可指定），用于分享卡与小组件。 */
    fun snapBitmap(width: Int, height: Int): Bitmap {
        val t = timeSec
        return SkyAtmosphereRenderer.renderToBitmap(
            width.coerceAtLeast(1), height.coerceAtLeast(1),
            theme, weather, hour, night, t
        )
    }

    companion object {
        fun isNightHour(hour: Int): Boolean = hour < 6 || hour >= 19
    }
}
