package com.moyun.weather.dlam.render

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.BitmapShader
import android.graphics.LinearGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout

/**
 * ScenicBackgroundView —— 真实天气实景背景（经典 / 暮霭主题共用）。
 *
 * 与旧的静态 jpg 背景不同，这里为实景图叠加「缓慢推镜 + 呼吸式明暗 + 云层漂移」三层动效，
 * 使暮霭重新拥有动态观感；同时保留主题切换时的淡入，避免硬切。
 *
 *  - 经典主题：assets/themes/meizu/city_manager_<weather>_<daypart>.png
 *  - 暮霭主题：assets/bg/vivo/ic_change_weather_mask_<daypart>_<weather>.jpg
 *
 * 渲染全部在软件层 Canvas 完成（无 GL 依赖），因此不存在 FBO/上下文失败问题，
 * 可作为 GL 后端的稳定兜底。
 */
class ScenicBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    enum class Style { MEIZU, VIVO }

    var style: Style = Style.MEIZU

    private val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { isAntiAlias = true }
    private var bitmap: Bitmap? = null
    /** 换图时保留上一张做底，淡入期间不会露出深底造成"闪一下" */
    private var prevBitmap: Bitmap? = null

    /** 推镜进度 0..1，循环往复，形成极缓慢的镜头运动 */
    private var drift: Float = 0f
    /** 呼吸式明暗 0..1 */
    private var breath: Float = 0.5f
    /** 换图淡入 0..1 */
    private var fade: Float = 1f
    /** 雾/霾天气的内部柔化（降采样再放大），避免整层 RenderEffect 在部分机型上出现横向分块条带 */
    private var fogSoft: Boolean = false
    private var softBitmap: Bitmap? = null
    private var animator: ValueAnimator? = null
    private var running = false

    private val scrim = object : View(context) {
        // 原实现用 GradientDrawable 三段渐变，8 位色阶在深色天空上会形成一条条横向断层。
        // 现在改为五段平滑渐变 + 抖动 + 细噪点，既压暗背景又不出现条带。
        private val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            isAntiAlias = true
            isDither = true
        }
        private val noise: Bitmap = run {
            val n = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            val rnd = java.util.Random(11L)
            for (y in 0 until 64) for (x in 0 until 64) {
                val a = rnd.nextInt(13)          // 0..12 的白色噪点，只负责打散色阶
                n.setPixel(x, y, (a shl 24) or 0x00FFFFFF)
            }
            n
        }
        private val noisePaint = Paint().apply {
            shader = BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }
        override fun onDraw(canvas: Canvas) {
            val h = height.toFloat()
            if (h <= 0f) return
            paint.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(0x4D000000, 0x30000000, 0x1C000000, 0x33000000, 0x6B000000),
                floatArrayOf(0f, 0.26f, 0.54f, 0.80f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), h, paint)
            paint.shader = null
            canvas.drawRect(0f, 0f, width.toFloat(), h, noisePaint)
        }
    }

    init {
        // 首帧解码完成前默认是透明 View，叠在白色窗口上就是一下白屏；
        // 这里先铺与主题一致的深底，解码完成后淡入，避免暮霭切主题白闪。
        setBackgroundColor(0xFF0B1220.toInt())
        setWillNotDraw(false)
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun start() {
        if (running) return
        running = true
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 26000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                drift = it.animatedValue as Float
                breath = kotlin.math.sin(drift * Math.PI * 2.0).toFloat() * 0.5f + 0.5f
                if (fade < 1f) fade = (fade + 0.045f).coerceAtMost(1f)
                invalidate()
            }
            start()
        }
        scrim.visibility = VISIBLE
    }

    fun stop() {
        running = false
        animator?.cancel(); animator = null
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (style == Style.MEIZU || style == Style.VIVO) start()
    }

    fun applyStyle(s: Style) {
        style = s
    }

    /** 雾/霾柔化：不再依赖 View RenderEffect，改为本视图内生成降采样柔化图。 */
    fun setFogSoft(on: Boolean) {
        if (fogSoft == on) return
        fogSoft = on
        softBitmap?.recycle()
        softBitmap = null
        invalidate()
    }

    private fun softOf(src: Bitmap): Bitmap {
        if (!fogSoft) return src
        softBitmap?.let { if (it.width == src.width && it.height == src.height) return it }
        softBitmap?.recycle()
        val sw = (src.width / 8).coerceAtLeast(1)
        val sh = (src.height / 8).coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val up = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        small.recycle()
        softBitmap = up
        return up
    }

    /** 切图：按候选顺序尝试，命中即用；同一资源不重复解码。 */
    fun load(assetPath: String?) {
        loadAny(listOfNotNull(assetPath))
    }

    fun loadAny(paths: List<String>) {
        for (p in paths) {
            val bmp = decode(p) ?: continue
            if (bitmap === bmp) return
            val hadBitmap = bitmap != null
            if (hadBitmap) prevBitmap = bitmap
            softBitmap?.recycle(); softBitmap = null
            bitmap = bmp
            fade = if (hadBitmap) 0f else 1f
            invalidate()
            return
        }
    }

    private fun decode(path: String): Bitmap? = runCatching {
        context.assets.open(path).use { BitmapFactory.decodeStream(it) }
    }.onFailure { Log.w("ScenicBg", "decode $path failed", it) }.getOrNull()

    override fun onDraw(canvas: Canvas) {
        val raw = bitmap ?: return
        val cur = softOf(raw)
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        // 推镜：轻微放大 + 缓慢平移（幅度极小，避免头晕）
        val scale = 1.06f + drift * 0.05f
        val panX = (drift - 0.5f) * w * 0.035f
        val panY = (0.5f - drift) * h * 0.018f

        val dw = w * scale
        val dh = h * scale
        val left = (w - dw) / 2f + panX
        val top = (h - dh) / 2f + panY
        val src = Rect(0, 0, cur.width, cur.height)
        val dst = RectF(left, top, left + dw, top + dh)
        val alpha = (((0.72f + breath * 0.28f) * fade) * 255f).toInt().coerceIn(0, 255)
        if (fade < 1f) {
            prevBitmap?.let { old ->
                val oldSrc = Rect(0, 0, old.width, old.height)
                imagePaint.alpha = ((0.72f + breath * 0.28f) * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(old, oldSrc, dst, imagePaint)
            }
        }
        imagePaint.alpha = alpha
        canvas.drawBitmap(cur, src, dst, imagePaint)
        if (fade >= 1f) {
            prevBitmap?.takeIf { it !== raw }?.recycle()
            prevBitmap = null
        }
    }

    /** 夜间压暗，保证白字可读 */
    fun setNight(isNight: Boolean) {
        imagePaint.colorFilter = null
        scrim.alpha = if (isNight) 1f else 0.72f
    }
}

/** 经典主题（实景推镜）：天气 + 昼夜/晨昏决定素材候选（按顺序回退）。 */
fun meizuSceneCandidates(
    condition: String,
    dayNight: String,
    isSunrise: Boolean,
    isSunset: Boolean
): List<String> {
    val key = when (condition.lowercase()) {
        "sunny", "clear" -> "sunny"
        "cloudy", "partly" -> "cloudy"
        "overcast" -> "overcast"
        "light_rain", "rain", "drizzle" -> "light_rain"
        "heavy_rain", "storm", "shower" -> "heavy_rain"
        "light_snow", "snow" -> "light_snow"
        "heavy_snow", "blizzard" -> "heavy_snow"
        "fog", "mist" -> "fog"
        "haze" -> "haze"
        "thunder", "thunder_rain", "thunderstorm" -> "thunder"
        "sand", "dust", "duststorm" -> "sand"
        "sleet", "rain_snow" -> "light_snow"
        "hail" -> "heavy_rain"
        "smoke" -> "haze"
        "wind" -> "cloudy"
        else -> "unknown"
    }
    val isNight = dayNight.lowercase() == "night"
    val out = mutableListOf<String>()
    if (isSunrise) out += "themes/meizu/city_manager_${key}_sunrise.png"
    if (isSunset) out += "themes/meizu/city_manager_${key}_sunset.png"
    out += "themes/meizu/city_manager_${key}_${if (isNight) "night" else "day"}.png"
    out += "themes/meizu/city_manager_${key}_day.png"
    out += "themes/meizu/city_manager_weather_unknown.png"
    return out
}
