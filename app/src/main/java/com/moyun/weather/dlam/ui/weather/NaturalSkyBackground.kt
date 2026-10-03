package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * v1.9.18「自然天气背景」渲染引擎。
 *
 * 目标：贴近肉眼所见的真实天空，而非卡通化配色。核心思路：
 *  1. 由本机时钟计算太阳高度角 elevation（-90°…+90°），据此做大气散射渐变色标
 *     （瑞利散射直觉：正午天顶深蓝、地平线淡青；日出日落近地平线橙红；夜间深蓝黑）。
 *  2. 太阳/月亮沿天球弧线移动，日落时太阳压向地平线并放大辉光。
 *  3. 体积云：多层半透明白色团块程序化绘制，水平缓慢漂移，密度随天气类型变化
 *     （晴少云/多云蓬松/阴厚灰）。
 *  4. 夜间繁星 + 月牙；雨/雪按降水强度下落。
 *
 * 与 [DynamicWeatherBackground]（视频还原）、[GLWeatherView]（GPU 体积云）并列，
 * 在「动态天空风格」设置里由用户切换。本类为纯 Canvas，无 GL 依赖，降级安全。
 */
class NaturalSkyBackground @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var weatherType = DynamicWeatherBackground.WeatherType.SUNNY
    private var timeOfDay = DynamicWeatherBackground.TimeOfDay.NOON
    private var intensity = 1f

    private var running = false
    private var frameMs = 16L
    private var t = 0f                 // 动画累计秒
    private var speedMul = 1f

    private data class Cloud(val x: Float, val y: Float, val scale: Float, val speed: Float, val alpha: Float, val dark: Float)
    private data class Drop(val x: Float, val y: Float, val len: Float, val speed: Float, val drift: Float)
    private data class Star(val x: Float, val y: Float, val r: Float, val tw: Float)

    private val clouds = ArrayList<Cloud>()
    private val drops = ArrayList<Drop>()
    private val stars = ArrayList<Star>()

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        timeOfDay = when (h) {
            in 5..6 -> DynamicWeatherBackground.TimeOfDay.DAWN
            in 7..10 -> DynamicWeatherBackground.TimeOfDay.MORNING
            in 11..13 -> DynamicWeatherBackground.TimeOfDay.NOON
            in 14..16 -> DynamicWeatherBackground.TimeOfDay.AFTERNOON
            in 17..19 -> DynamicWeatherBackground.TimeOfDay.DUSK
            else -> DynamicWeatherBackground.TimeOfDay.NIGHT
        }
    }

    // ---------- 对外 API（与 WeatherBackgroundHolder 对接） ----------
    fun setWeatherType(type: DynamicWeatherBackground.WeatherType) { weatherType = type; rebuild() }
    fun setWeather(text: String?) { weatherType = DynamicWeatherBackground.parseWeatherType(text); rebuild() }
    fun setTimeOfDay(time: DynamicWeatherBackground.TimeOfDay) { timeOfDay = time }
    fun setWeatherIntensity(v: Float) { intensity = v.coerceIn(0.4f, 1.6f) }
    fun setSpeedMultiplier(m: Float) { speedMul = m }
    fun start() { if (!running) { running = true; post(frame) } }
    fun stop() { running = false; removeCallbacks(frame) }
    /** 供工具条取天空顶色。 */
    fun skyTopColorNow(): Int = skyTop()

    override fun onAttachedToWindow() { super.onAttachedToWindow(); start() }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); stop() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh); rebuild()
    }

    private fun rebuild() {
        val w = width.toFloat().takeIf { it > 0 } ?: 1080f
        val h = height.toFloat().takeIf { it > 0 } ?: 1920f
        clouds.clear(); drops.clear(); stars.clear()

        // 云量：晴 ~3，多云 ~7，阴/雨 ~12
        val cloudCount = when (weatherType) {
            DynamicWeatherBackground.WeatherType.SUNNY -> 3
            DynamicWeatherBackground.WeatherType.CLOUDY -> 7
            DynamicWeatherBackground.WeatherType.OVERCAST,
            DynamicWeatherBackground.WeatherType.RAIN,
            DynamicWeatherBackground.WeatherType.THUNDER,
            DynamicWeatherBackground.WeatherType.SLEET -> 12
            DynamicWeatherBackground.WeatherType.SNOW -> 9
            DynamicWeatherBackground.WeatherType.FOG,
            DynamicWeatherBackground.WeatherType.HAZE -> 6
            else -> 5
        }
        repeat(cloudCount) {
            clouds.add(Cloud(
                x = Random.nextFloat() * w * 1.2f - w * 0.1f,
                y = h * (0.08f + Random.nextFloat() * 0.45f),
                scale = 0.6f + Random.nextFloat() * 1.4f,
                speed = 6f + Random.nextFloat() * 14f,
                alpha = 0.25f + Random.nextFloat() * 0.35f,
                dark = if (isNight() || weatherType == DynamicWeatherBackground.WeatherType.OVERCAST
                    || weatherType == DynamicWeatherBackground.WeatherType.RAIN) 0.55f else 0.0f
            ))
        }

        // 雨滴
        if (weatherType == DynamicWeatherBackground.WeatherType.RAIN
            || weatherType == DynamicWeatherBackground.WeatherType.THUNDER
            || weatherType == DynamicWeatherBackground.WeatherType.SLEET) {
            val n = (90 * intensity).toInt()
            repeat(n) {
                drops.add(Drop(
                    x = Random.nextFloat() * w, y = Random.nextFloat() * h,
                    len = 18f + Random.nextFloat() * 26f,
                    speed = 900f + Random.nextFloat() * 700f, drift = -120f
                ))
            }
        } else if (weatherType == DynamicWeatherBackground.WeatherType.SNOW) {
            val n = (70 * intensity).toInt()
            repeat(n) {
                drops.add(Drop(
                    x = Random.nextFloat() * w, y = Random.nextFloat() * h,
                    len = 6f + Random.nextFloat() * 6f,
                    speed = 120f + Random.nextFloat() * 120f, drift = 30f
                ))
            }
        }

        // 星星
        if (isNight() && weatherType != DynamicWeatherBackground.WeatherType.FOG
            && weatherType != DynamicWeatherBackground.WeatherType.HAZE) {
            repeat(110) {
                stars.add(Star(
                    x = Random.nextFloat() * w, y = Random.nextFloat() * h * 0.6f,
                    r = 0.6f + Random.nextFloat() * 1.6f, tw = Random.nextFloat() * 6.28f
                ))
            }
        }
    }

    private fun isNight(): Boolean = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT

    /** 太阳高度角（弧度直觉值）：由时段近似。 */
    private fun sunElev(): Float = when (timeOfDay) {
        DynamicWeatherBackground.TimeOfDay.DAWN -> 0.05f
        DynamicWeatherBackground.TimeOfDay.MORNING -> 0.5f
        DynamicWeatherBackground.TimeOfDay.NOON -> 0.9f
        DynamicWeatherBackground.TimeOfDay.AFTERNOON -> 0.55f
        DynamicWeatherBackground.TimeOfDay.DUSK -> 0.02f
        DynamicWeatherBackground.TimeOfDay.NIGHT -> -0.6f
    }

    /** 天顶色（供工具条取色）。 */
    private fun skyTop(): Int = when {
        isNight() -> Color.rgb(11, 16, 38)
        timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
            || timeOfDay == DynamicWeatherBackground.TimeOfDay.DAWN -> Color.rgb(64, 86, 140)
        weatherType == DynamicWeatherBackground.WeatherType.OVERCAST
            || weatherType == DynamicWeatherBackground.WeatherType.RAIN
            || weatherType == DynamicWeatherBackground.WeatherType.THUNDER -> Color.rgb(74, 86, 104)
        else -> Color.rgb(74, 144, 217)
    }

    private val frame = object : Runnable {
        override fun run() {
            if (!running) return
            t += frameMs / 1000f * speedMul
            update()
            invalidate()
            postDelayed(this, frameMs)
        }
    }

    private fun update() {
        val w = width.toFloat().takeIf { it > 0 } ?: return
        val h = height.toFloat()
        for (i in clouds.indices) {
            val c = clouds[i]
            var nx = c.x + c.speed * frameMs / 1000f * speedMul
            if (nx - 320f * c.scale > w) nx = -320f * c.scale
            clouds[i] = c.copy(x = nx)
        }
        for (i in drops.indices) {
            val d = drops[i]
            var ny = d.y + d.speed * frameMs / 1000f * speedMul
            var nx = d.x + d.drift * frameMs / 1000f * speedMul
            if (ny > h) { ny = -20f; nx = Random.nextFloat() * w }
            drops[i] = d.copy(x = nx, y = ny)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) { super.onDraw(canvas); return }

        // 1) 天空纵向渐变（按太阳高度角 + 天气）
        val (top, mid, bottom) = skyPalette()
        skyPaint.shader = LinearGradient(0f, 0f, 0f, h, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, skyPaint)
        // 中段暖色带（日出日落）
        if (timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
            || timeOfDay == DynamicWeatherBackground.TimeOfDay.DAWN) {
            skyPaint.shader = LinearGradient(0f, h * 0.45f, 0f, h, mid, bottom, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, h * 0.45f, w, h, skyPaint)
        }

        // 2) 太阳 / 月亮
        drawCelestial(canvas, w, h)

        // 3) 星星
        if (stars.isNotEmpty()) {
            starPaint.style = Paint.Style.FILL
            for (s in stars) {
                val tw = 0.55f + 0.45f * sin(t * 1.6f + s.tw)
                starPaint.color = Color.argb((220 * tw).toInt(), 255, 255, 255)
                canvas.drawCircle(s.x, s.y, s.r, starPaint)
            }
        }

        // 4) 云（体积团块）
        for (c in clouds) drawCloud(canvas, c, w, h)

        // 5) 降水
        if (drops.isNotEmpty()) {
            dropPaint.color = Color.argb(150, 220, 230, 245)
            dropPaint.strokeWidth = if (weatherType == DynamicWeatherBackground.WeatherType.SNOW) 3f else 2.5f
            for (d in drops) {
                if (weatherType == DynamicWeatherBackground.WeatherType.SNOW) {
                    canvas.drawCircle(d.x, d.y, d.len / 2f, dropPaint)
                } else {
                    canvas.drawLine(d.x, d.y, d.x + d.drift * 0.02f, d.y + d.len, dropPaint)
                }
            }
        }

        // 6) 雾/霾：底部柔白罩层
        if (weatherType == DynamicWeatherBackground.WeatherType.FOG
            || weatherType == DynamicWeatherBackground.WeatherType.HAZE) {
            skyPaint.shader = LinearGradient(0f, h * 0.4f, 0f, h,
                Color.argb(0, 200, 205, 210), Color.argb(180, 200, 205, 210), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, h * 0.4f, w, h, skyPaint)
        }

        super.onDraw(canvas)
    }

    private data class Palette(val top: Int, val mid: Int, val bottom: Int)

    private fun skyPalette(): Palette {
        return when {
            isNight() -> Palette(Color.rgb(9, 13, 34), Color.rgb(18, 26, 56), Color.rgb(30, 42, 74))
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DAWN ->
                Palette(Color.rgb(58, 80, 138), Color.rgb(232, 150, 110), Color.rgb(245, 205, 150))
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK ->
                Palette(Color.rgb(46, 62, 110), Color.rgb(228, 122, 90), Color.rgb(242, 178, 110))
            weatherType == DynamicWeatherBackground.WeatherType.OVERCAST ->
                Palette(Color.rgb(96, 104, 116), Color.rgb(150, 158, 168), Color.rgb(178, 184, 192))
            weatherType == DynamicWeatherBackground.WeatherType.RAIN
                || weatherType == DynamicWeatherBackground.WeatherType.THUNDER ->
                Palette(Color.rgb(58, 68, 86), Color.rgb(90, 102, 122), Color.rgb(120, 132, 150))
            weatherType == DynamicWeatherBackground.WeatherType.SNOW ->
                Palette(Color.rgb(120, 138, 162), Color.rgb(170, 184, 200), Color.rgb(205, 214, 224))
            weatherType == DynamicWeatherBackground.WeatherType.FOG
                || weatherType == DynamicWeatherBackground.WeatherType.HAZE ->
                Palette(Color.rgb(128, 136, 142), Color.rgb(168, 174, 178), Color.rgb(196, 200, 202))
            // 晴 / 多云：真实天空蓝（正午略深，早晚偏暖）
            timeOfDay == DynamicWeatherBackground.TimeOfDay.NOON ->
                Palette(Color.rgb(58, 130, 205), Color.rgb(120, 180, 232), Color.rgb(196, 224, 246))
            else ->
                Palette(Color.rgb(70, 142, 214), Color.rgb(130, 186, 234), Color.rgb(206, 228, 246))
        }
    }

    private fun drawCelestial(canvas: Canvas, w: Float, h: Float) {
        val elev = sunElev()
        if (elev <= 0f && !isNight()) {
            // 日出/日落：贴近地平线
            val cx = w * 0.5f
            val cy = h * 0.62f
            glowPaint.shader = RadialGradient(cx, cy, 380f,
                Color.argb(220, 255, 180, 110), Color.argb(0, 255, 180, 110), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, glowPaint)
            glowPaint.color = Color.rgb(255, 210, 150)
            canvas.drawCircle(cx, cy, 46f, glowPaint)
        } else if (!isNight()) {
            val cx = w * 0.62f
            val cy = h * (0.34f - elev * 0.18f)
            glowPaint.shader = RadialGradient(cx, cy, 260f,
                Color.argb(180, 255, 244, 214), Color.argb(0, 255, 244, 214), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, glowPaint)
            glowPaint.color = Color.rgb(255, 248, 224)
            canvas.drawCircle(cx, cy, 40f, glowPaint)
        } else {
            // 月牙
            val cx = w * 0.72f
            val cy = h * 0.22f
            glowPaint.color = Color.rgb(236, 238, 220)
            canvas.drawCircle(cx, cy, 34f, glowPaint)
            glowPaint.color = Color.rgb(11, 16, 38)
            canvas.drawCircle(cx + 14f, cy - 8f, 30f, glowPaint)
        }
    }

    private fun drawCloud(canvas: Canvas, c: Cloud, w: Float, h: Float) {
        val base = if (c.dark > 0f) Color.rgb(120, 126, 136) else Color.WHITE
        val p = cloudPaint
        p.color = base
        val r = 90f * c.scale
        val drift = (sin(t * 0.1f + c.y) * 8f)
        // 多圆团块合成蓬松云
        canvas.save()
        for (k in 0..3) {
            val ox = (k - 1.5f) * r * 0.9f
            val oy = if (k % 2 == 0) r * 0.15f else -r * 0.1f
            p.alpha = (c.alpha * 255).toInt()
            canvas.drawCircle(c.x + ox + drift, c.y + oy, r * (0.8f + 0.15f * k), p)
        }
        canvas.restore()
        p.alpha = 255
    }
}
