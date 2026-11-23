package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.opengl.GLSurfaceView
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.FrameLayout

/**
 * WeatherGLSurfaceView —— 流光/晨曦主题的动态背景 GLSurfaceView 宿主。
 *
 *  - 默认尝试 GLES2 上下文；创建失败或渲染器致命错误时隐藏自身，由宿主切换到渐变兜底。
 *  - 不暴露给外部品牌词；仅在 [WeatherBackgroundHolder] 内部按主题挂载。
 */
class WeatherGLSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    companion object {
        private const val TAG = "WeatherGLBg"
    }

    val renderer: WeatherGLRenderer

    /** 致命失败回调：宿主（Holder）在 GL 不可用时切换到自研大气层兜底，避免整屏空白。 */
    var onFatal: (() -> Unit)? = null

    init {
        // 优先 ES2，ES3 设备自动向下兼容（ES3 上下文也能跑 ES2 shader）
        runCatching { setEGLContextClientVersion(2) }
        runCatching { setEGLConfigChooser(8, 8, 8, 8, 16, 0) }
        renderer = WeatherGLRenderer(context) { err ->
            Log.e(TAG, "GL 渲染致命错误，降级到大气层兜底", err)
            post {
                visibility = GONE
                onFatal?.invoke()
            }
        }
        runCatching {
            setRenderer(renderer)
            renderMode = RENDERMODE_CONTINUOUSLY
            preserveEGLContextOnPause = true
        }.onFailure {
            Log.e(TAG, "GLSurfaceView init failure", it)
            visibility = GONE
            onFatal?.invoke()
        }
    }

    fun applyTheme(mode: String) {
        when (mode) {
            "dawn" -> renderer.setDawnMode()
            else   -> renderer.setFlowMode()
        }
    }

    fun pushWeather(condition: String, isDay: Boolean, intensity: Float) {
        renderer.setWeather(condition, isDay, intensity)
    }

    // ---------- 出帧健康检查 ----------
    // GLSurfaceView 的 Context 失效时不会抛错，Surface 只是不再出帧，
    // 画面停在上一帧或直接变成黑色。这里对比渲染器帧计数：可见状态下
    // 连续 3 个周期（约 6 秒）没有新帧就判定上下文已死，交给宿主回退。
    private val healthHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var lastFrames = 0L
    private var stuckTicks = 0
    private var fatalSent = false
    private val healthCheck = object : Runnable {
        override fun run() {
            if (fatalSent || visibility != View.VISIBLE) return
            val now = renderer.frames()
            if (now == lastFrames) {
                stuckTicks++
                Log.w(TAG, "GL 无新帧 tick=$stuckTicks frames=$now")
                if (stuckTicks >= 3) {
                    fatalSent = true
                    visibility = GONE
                    onFatal?.invoke()
                    return
                }
            } else {
                stuckTicks = 0
                lastFrames = now
            }
            healthHandler.postDelayed(this, 2000)
        }
    }

    private fun armHealthCheck() {
        healthHandler.removeCallbacks(healthCheck)
        lastFrames = renderer.frames()
        stuckTicks = 0
        healthHandler.postDelayed(healthCheck, 2000)
    }

    override fun onResume() {
        super.onResume()
        if (!fatalSent) armHealthCheck()
    }

    override fun onPause() {
        healthHandler.removeCallbacks(healthCheck)
        super.onPause()
    }

    override fun onDetachedFromWindow() {
        healthHandler.removeCallbacks(healthCheck)
        fatalSent = true
        super.onDetachedFromWindow()
    }
}

/**
 * DuskBackgroundView —— 暮霭主题静态真实天气背景。
 *
 *  - 直接加载 assets/bg/vivo/ 下对应天气状态的 jpg，不做 GL。
 *  - 上面叠一层半透明竖向渐变，保证卡片文字可读。
 */
class DuskBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val imageView: ImageView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    private val scrim: View = object : View(context) {
        override fun onDraw(canvas: android.graphics.Canvas) {
            val gd = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x66000000.toInt(), 0x33000000.toInt(), 0x99000000.toInt())
            )
            gd.setBounds(0, 0, width, height)
            gd.draw(canvas)
        }
    }.apply {
        setBackgroundColor(Color.TRANSPARENT)
    }

    init {
        addView(imageView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    /**
     * 选择并加载对应天气的背景图。
     * @param condition sunny/cloudy/overcast/light_rain/heavy_rain/light_snow/heavy_snow/fog/thunder_rain/dust/duststorm/haze
     * @param dayNight day / night
     * @param isSunrise 是否日出时段（优先用 sunrise_ 变体）
     * @param isSunset 是否日落时段（优先用 sunset_ 变体）
     */
    fun loadFor(condition: String, dayNight: String, isSunrise: Boolean, isSunset: Boolean) {
        val assetPath = pickVivoMask(condition, dayNight, isSunrise, isSunset)
        runCatching {
            context.assets.open(assetPath).use { stream ->
                val bmp = android.graphics.BitmapFactory.decodeStream(stream)
                imageView.setImageBitmap(bmp)
            }
        }.onFailure {
            Log.w("DuskBg", "load $assetPath failed, fallback gradient", it)
            imageView.setImageDrawable(null)
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF2a1a3a.toInt(), 0xFF5a2a3a.toInt())
            )
        }
    }
}

/**
 * 暮霭主题背景图选择工具：根据天气状态/昼夜/晨昏挑选 assets/bg/vivo/ 下的 jpg。
 * 返回 assets 相对路径，例如 "bg/vivo/ic_change_weather_mask_day_sunny.jpg"。
 */
fun pickVivoMask(
    condition: String,
    dayNight: String,
    isSunrise: Boolean,
    isSunset: Boolean
): String {
    val cn = dayNight.lowercase()
    // 归一化天气键
    val key = when (condition.lowercase()) {
        "sunny", "clear" -> "sunny"
        "cloudy", "partly" -> "cloudy"
        "overcast", "fog_overcast" -> "overcast"
        "light_rain", "rain", "drizzle" -> "light_rain"
        "heavy_rain", "storm", "shower" -> "heavy_rain"
        "light_snow", "snow" -> "light_snow"
        "heavy_snow", "blizzard" -> "heavy_snow"
        "fog", "mist" -> "fog"
        "thunder", "thunder_rain", "thunderstorm" -> "thunder_rain"
        "dust" -> "dust"
        "duststorm" -> "duststorm"
        "haze" -> "haze"
        "sleet", "rain_snow" -> "light_snow"
        "hail" -> "heavy_rain"
        "smoke" -> "haze"
        "wind" -> "cloudy"
        else -> "sunny"
    }
    // 特殊天气（dust/duststorm/haze）不分昼夜
    if (key == "dust" || key == "duststorm" || key == "haze") {
        return "bg/vivo/ic_change_weather_mask_$key.jpg"
    }
    // 日出/日落变体仅 sunny/cloudy 有素材
    if (isSunrise && (key == "sunny" || key == "cloudy")) {
        return "bg/vivo/ic_change_weather_mask_sunrise_$key.jpg"
    }
    if (isSunset && (key == "sunny" || key == "cloudy")) {
        return "bg/vivo/ic_change_weather_mask_sunset_$key.jpg"
    }
    val tag = if (cn == "night") "night" else "day"
    return "bg/vivo/ic_change_weather_mask_${tag}_$key.jpg"
}
