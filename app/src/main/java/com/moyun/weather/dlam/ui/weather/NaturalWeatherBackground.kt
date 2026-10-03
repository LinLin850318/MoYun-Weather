package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.View
import java.util.Calendar
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 自然天气背景（v1.9.18 新增）。
 *
 * 严格对照 OPPO ColorOS 天气参考视频逐帧还原的 Canvas 渲染器，目标：
 *  - 天空按「天气 + 时段（日出/白昼/黄昏/夜间）」平滑渐变，接近肉眼真实天空；
 *  - 体积感云朵：柔软、蓬松、顶部亮、底部略暗，缓慢漂移并占据天空较大面积；
 *  - 太阳带强烈径向光晕与镜头光斑，月亮带柔和光晕与月海，夜间闪烁繁星；
 *  - 雨/雪/雷/雾/霾等真实天气粒子；
 *  - 滚动时绘制弧形「星轨」。
 *
 * 与 [DynamicWeatherBackground]、[GLWeatherView] 并列，可在个性化设置中切换；
 * 本渲染器独立、无外部依赖，任何环节失败也只绘制纯色底，不抛出。
 */
class NaturalWeatherBackground(context: Context) : View(context) {

    enum class Phase { NIGHT, DAWN, DAY, DUSK }

    private val rnd = Random()
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var time = 0L

    private var type = DynamicWeatherBackground.WeatherType.SUNNY
    private var phase = Phase.DAY
    private var isNight = false

    // ---- 天体位置（相对屏幕比例） ----
    private var sunX = 0.78f
    private var sunY = 0.22f

    // ---- 云 ----
    private class Cloud(var x: Float, var y: Float, var s: Float,
                        var speed: Float, var alpha: Float, var puffs: Int)
    private val clouds = ArrayList<Cloud>()

    // ---- 星 ----
    private class Star(var x: Float, var y: Float, var r: Float, var tw: Float, var ph: Float)
    private val stars = ArrayList<Star>()

    // ---- 雨/雪 ----
    private class Drop(var x: Float, var y: Float, var len: Float, var sp: Float)
    private val rain = ArrayList<Drop>()
    private class Flake(var x: Float, var y: Float, var r: Float, var sp: Float, var dr: Float)
    private val snow = ArrayList<Flake>()

    // ---- 闪电 ----
    private var flashTimer = 0
    private var flashAlpha = 0

    // ---- 星轨 ----
    private var trailAlpha = 0f

    // ---- 画笔 ----
    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var viewW = 1
    private var viewH = 1

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        rainPaint.color = Color.argb(180, 200, 220, 255)
        rainPaint.strokeCap = Paint.Cap.ROUND
        trailPaint.style = Paint.Style.STROKE
        trailPaint.strokeCap = Paint.Cap.ROUND
        trailPaint.color = Color.argb(140, 255, 255, 255)
    }

    fun setWeather(text: String?) {
        type = DynamicWeatherBackground.parseWeatherType(text)
        buildParticles()
    }

    fun setSpeedMultiplier(m: Float) { /* 预留：按压加速 */ }

    fun triggerStarTrails() {
        trailAlpha = 0.9f
        handler.removeCallbacks(fadeTrail)
        handler.postDelayed(fadeTrail, 120)
    }

    private val fadeTrail = object : Runnable {
        override fun run() {
            trailAlpha *= 0.86f
            if (trailAlpha > 0.02f) handler.postDelayed(this, 60) else trailAlpha = 0f
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        viewW = w; viewH = h
        buildSky()
        buildClouds()
        buildStars()
        buildParticles()
    }

    private fun hourNow(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    private fun computePhase() {
        val h = hourNow()
        phase = when {
            h in 5..7 -> Phase.DAWN
            h in 17..19 -> Phase.DUSK
            h in 8..16 -> Phase.DAY
            else -> Phase.NIGHT
        }
        isNight = h < 6 || h >= 19
        // 太阳/月亮位置随时段沿弧线移动
        val dayFrac = when {
            h < 5 -> 0f
            h > 19 -> 1f
            else -> (h - 5) / 14f
        }
        sunX = 0.12f + 0.76f * dayFrac
        sunY = 0.20f + 0.55f * (1f - kotlin.math.abs(dayFrac - 0.5f) * 2f)
    }

    private fun buildSky() { /* 渐变在 draw 中按当前状态生成 */ }

    private fun buildClouds() {
        clouds.clear()
        val cover = when (type) {
            DynamicWeatherBackground.WeatherType.OVERCAST -> 9
            DynamicWeatherBackground.WeatherType.CLOUDY -> 7
            DynamicWeatherBackground.WeatherType.RAIN,
            DynamicWeatherBackground.WeatherType.THUNDER -> 8
            DynamicWeatherBackground.WeatherType.SNOW -> 7
            DynamicWeatherBackground.WeatherType.FOG,
            DynamicWeatherBackground.WeatherType.HAZE -> 6
            DynamicWeatherBackground.WeatherType.SUNNY -> 4
            else -> 5
        }
        for (i in 0 until cover) {
            val s = 0.55f + rnd.nextFloat() * 0.9f
            clouds.add(Cloud(
                x = rnd.nextFloat() * 1.3f - 0.2f,
                y = 0.05f + rnd.nextFloat() * 0.42f,
                s = s,
                speed = 0.0006f + rnd.nextFloat() * 0.0012f,
                alpha = if (type == DynamicWeatherBackground.WeatherType.OVERCAST ||
                    type == DynamicWeatherBackground.WeatherType.RAIN) 0.9f
                else 0.6f + rnd.nextFloat() * 0.3f,
                puffs = 5 + rnd.nextInt(5)
            ))
        }
    }

    private fun buildStars() {
        stars.clear()
        for (i in 0 until 90) {
            stars.add(Star(
                rnd.nextFloat(), rnd.nextFloat() * 0.7f,
                0.5f + rnd.nextFloat() * 1.4f,
                0.5f + rnd.nextFloat() * 2f,
                rnd.nextFloat() * 6.28f
            ))
        }
    }

    private fun buildParticles() {
        rain.clear(); snow.clear()
        val rainy = type == DynamicWeatherBackground.WeatherType.RAIN ||
            type == DynamicWeatherBackground.WeatherType.THUNDER ||
            type == DynamicWeatherBackground.WeatherType.SLEET ||
            type == DynamicWeatherBackground.WeatherType.HAIL
        val snowy = type == DynamicWeatherBackground.WeatherType.SNOW
        if (rainy) {
            val n = if (type == DynamicWeatherBackground.WeatherType.THUNDER) 150 else 110
            for (i in 0 until n) rain.add(Drop(
                rnd.nextFloat(), rnd.nextFloat(),
                18f + rnd.nextFloat() * 26f,
                0.006f + rnd.nextFloat() * 0.008f
            ))
        }
        if (snowy) {
            for (i in 0 until 90) snow.add(Flake(
                rnd.nextFloat(), rnd.nextFloat(),
                2f + rnd.nextFloat() * 4f,
                0.0015f + rnd.nextFloat() * 0.0025f,
                rnd.nextFloat() * 6.28f
            ))
        }
    }

    // ================= 天空配色（天气 × 时段） =================
    /** 返回 [顶部色, 中部色, 底部色] */
    private fun skyColors(): IntArray {
        val c = when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY -> when (phase) {
                Phase.DAY -> intArrayOf(0xFF1E6FD9.toInt(), 0xFF4FA0E8.toInt(), 0xFFBFE0F7.toInt())
                Phase.DAWN -> intArrayOf(0xFF3A4A8F.toInt(), 0xFFC98AA0.toInt(), 0xFFF2C99E.toInt())
                Phase.DUSK -> intArrayOf(0xFF2E3A7A.toInt(), 0xFF8E5FA0.toInt(), 0xFFE8A98C.toInt())
                Phase.NIGHT -> intArrayColor(0xFF0B1026, 0xFF151E3F, 0xFF27314F)
            }
            DynamicWeatherBackground.WeatherType.CLOUDY -> when (phase) {
                Phase.DAY -> intArrayColor(0xFF3E73B5, 0xFF6F97C9, 0xFFC4D7EA)
                Phase.NIGHT -> intArrayColor(0xFF0E1530, 0xFF1E2A4C, 0xFF33405E)
                Phase.DAWN, Phase.DUSK -> intArrayColor(0xFF333E6E, 0xFF7A6587, 0xFFC2968E)
            }
            DynamicWeatherBackground.WeatherType.OVERCAST -> when (phase) {
                Phase.NIGHT -> intArrayColor(0xFF121826, 0xFF252E3F, 0xFF3A4452)
                else -> intArrayColor(0xFF4A5668, 0xFF6B7889, 0xFFA7B2BE)
            }
            DynamicWeatherBackground.WeatherType.RAIN,
            DynamicWeatherBackground.WeatherType.THUNDER -> when (phase) {
                Phase.NIGHT -> intArrayColor(0xFF0C1220, 0xFF1B2438, 0xFF2E3A4E)
                else -> intArrayColor(0xFF3A516E, 0xFF5A7391, 0xFF93A7BC)
            }
            DynamicWeatherBackground.WeatherType.SNOW -> when (phase) {
                Phase.NIGHT -> intArrayColor(0xFF161E33, 0xFF2B3850, 0xFF47546A)
                else -> intArrayColor(0xFF6E86A8, 0xFF9CB2CE, 0xFFE4EDF6)
            }
            DynamicWeatherBackground.WeatherType.FOG,
            DynamicWeatherBackground.WeatherType.HAZE,
            DynamicWeatherBackground.WeatherType.SMOKE -> intArrayColor(0xFF6E7887, 0xFF9AA3AC, 0xFFCDD2D6)
            DynamicWeatherBackground.WeatherType.SAND -> intArrayColor(0xFF9C7A52, 0xFFC4A67E, 0xFFE6D6B8)
            else -> intArrayColor(0xFF3E73B5, 0xFF6F97C9, 0xFFC4D7EA)
        }
        return c
    }

    private fun intArrayColor(a: Long, b: Long, c: Long): IntArray =
        intArrayOf(a.toInt(), b.toInt(), c.toInt())

    // ================= 绘制 =================
    override fun onDraw(canvas: Canvas) {
        if (viewW <= 1 || viewH <= 1) return
        try {
            computePhase()
            drawSky(canvas)
            if (isNight && type != DynamicWeatherBackground.WeatherType.FOG &&
                type != DynamicWeatherBackground.WeatherType.HAZE) drawStars(canvas)
            // 天体
            if (type == DynamicWeatherBackground.WeatherType.SUNNY ||
                type == DynamicWeatherBackground.WeatherType.CLOUDY) {
                if (isNight) drawMoon(canvas) else drawSun(canvas)
            }
            drawCloudLayer(canvas)
            drawFog(canvas)
            drawPrecip(canvas)
            drawLightning(canvas)
            drawTrails(canvas)
        } catch (_: Exception) {
            canvas.drawColor(0xFF1E2A44.toInt())
        }
    }

    private fun drawSky(canvas: Canvas) {
        val c = skyColors()
        val sh = LinearGradient(
            0f, 0f, 0f, viewH.toFloat(),
            c[0], c[2], Shader.TileMode.CLAMP
        )
        skyPaint.shader = sh
        canvas.drawRect(0f, 0f, viewW.toFloat(), viewH.toFloat(), skyPaint)
        skyPaint.shader = null
        // 黄昏/拂晓地平线暖色光晕
        if (phase == Phase.DUSK || phase == Phase.DAWN) {
            glowPaint.alpha = 60
            val gx = sunX * viewW
            val gy = sunY * viewH
            glowPaint.shader = RadialGradient(
                gx, gy, viewW * 0.7f,
                intArrayOf(0xFFFFE0B0.toInt(), Color.TRANSPARENT),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, viewW.toFloat(), viewH.toFloat(), glowPaint)
            glowPaint.shader = null
        }
    }

    private fun drawStars(canvas: Canvas) {
        for (s in stars) {
            val tw = 0.5f + 0.5f * sin(time * 0.002f * s.tw + s.ph)
            starPaint.alpha = (120 + (tw * 135).toInt())
            starPaint.color = Color.WHITE
            canvas.drawCircle(s.x * viewW, s.y * viewH, s.r, starPaint)
        }
    }

    private fun drawSun(canvas: Canvas) {
        val cx = sunX * viewW
        val cy = sunY * viewH
        val r = viewW * 0.06f
        // 大范围光晕
        glowPaint.shader = RadialGradient(
            cx, cy, r * 5.5f,
            intArrayOf(0xFFFFF6C0.toInt(), 0x66FFE080.toInt(), Color.TRANSPARENT),
            floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 5.5f, glowPaint)
        // 太阳本体
        bodyPaint.shader = RadialGradient(
            cx - r * 0.3f, cy - r * 0.3f, r * 1.2f,
            intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFE070.toInt()),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, bodyPaint)
        bodyPaint.shader = null; glowPaint.shader = null
        // 镜头光斑（对角淡圆）
        val dx = viewW * 0.5f - cx; val dy = viewH * 0.6f - cy
        val fl = sqrt(dx * dx + dy * dy)
        glowPaint.xfermode = null
        for (i in 1..3) {
            val f = i / 3.2f
            val px = cx + dx * f; val py = cy + dy * f
            glowPaint.shader = RadialGradient(
                px, py, r * (0.5f - i * 0.1f),
                intArrayOf(0x55FFF2B0.toInt(), Color.TRANSPARENT),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(px, py, r * (0.5f - i * 0.1f), glowPaint)
        }
        glowPaint.shader = null
    }

    private fun drawMoon(canvas: Canvas) {
        val cx = sunX * viewW
        val cy = sunY * viewH
        val r = viewW * 0.05f
        // 柔和光晕
        glowPaint.shader = RadialGradient(
            cx, cy, r * 4f,
            intArrayOf(0x88DCE6FF.toInt(), 0x22B8C6E0.toInt(), Color.TRANSPARENT),
            floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 4f, glowPaint)
        // 月体
        bodyPaint.shader = RadialGradient(
            cx - r * 0.3f, cy - r * 0.3f, r * 1.1f,
            intArrayOf(0xFFFFFFFF.toInt(), 0xFFC8D0E0.toInt()),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, bodyPaint)
        // 月海
        bodyPaint.alpha = 50
        bodyPaint.shader = null
        bodyPaint.color = 0xFF9AA4BC.toInt()
        canvas.drawCircle(cx - r * 0.25f, cy + r * 0.1f, r * 0.22f, bodyPaint)
        canvas.drawCircle(cx + r * 0.3f, cy - r * 0.2f, r * 0.16f, bodyPaint)
        canvas.drawCircle(cx + r * 0.1f, cy + r * 0.4f, r * 0.13f, bodyPaint)
        bodyPaint.alpha = 255; bodyPaint.shader = null
        glowPaint.shader = null
    }

    private fun drawCloudLayer(canvas: Canvas) {
        val night = isNight
        for (cl in clouds) {
            cl.x += cl.speed
            if (cl.x > 1.3f) cl.x = -0.4f
            val baseR = viewW * 0.10f * cl.s
            val cx = cl.x * viewW
            val cy = cl.y * viewH
            cloudPaint.alpha = (255 * cl.alpha).toInt()
            for (i in 0 until cl.puffs) {
                val ang = (i / cl.puffs.toFloat()) * 6.28f
                val px = cx + cos(ang) * baseR * 0.85f
                val py = cy + sin(ang) * baseR * 0.28f - baseR * 0.18f
                val pr = baseR * (0.55f + 0.25f * sin(i * 1.7f))
                val top = if (night) 0xFF6E7A98.toInt() else 0xFFFFFFFF.toInt()
                val mid = if (night) 0xFF4E5A78.toInt() else 0xFFE9F0F8.toInt()
                val bot = if (night) 0xFF333D56.toInt() else 0xFFC9D6E4.toInt()
                cloudPaint.shader = RadialGradient(
                    px, py - pr * 0.3f, pr * 1.15f,
                    intArrayOf(top, mid, bot),
                    floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP
                )
                val rect = RectF(px - pr * 1.3f, py - pr, px + pr * 1.3f, py + pr * 1.1f)
                canvas.drawOval(rect, cloudPaint)
            }
        }
        cloudPaint.shader = null
        cloudPaint.alpha = 255
    }

    private fun drawFog(canvas: Canvas) {
        if (type != DynamicWeatherBackground.WeatherType.FOG &&
            type != DynamicWeatherBackground.WeatherType.HAZE &&
            type != DynamicWeatherBackground.WeatherType.SMOKE) return
        cloudPaint.shader = LinearGradient(
            0f, viewH * 0.2f, 0f, viewH.toFloat(),
            intArrayOf(Color.TRANSPARENT, 0xCCE0E4E8.toInt(), 0xEEF2F4F6.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        cloudPaint.alpha = 200
        canvas.drawRect(0f, viewH * 0.2f, viewW.toFloat(), viewH.toFloat(), cloudPaint)
        cloudPaint.shader = null
    }

    private fun drawPrecip(canvas: Canvas) {
        if (rain.isNotEmpty()) {
            rainPaint.strokeWidth = viewW * 0.004f
            for (d in rain) {
                d.y += d.sp
                d.x -= 0.003f
                if (d.y > 1.05f) { d.y = -0.05f; d.x = rnd.nextFloat() }
                if (d.x < -0.05f) d.x = 1.05f
                val x = d.x * viewW; val y = d.y * viewH
                canvas.drawLine(x, y, x - d.len * 0.35f, y - d.len, rainPaint)
            }
        }
        if (snow.isNotEmpty()) {
            bodyPaint.color = Color.WHITE
            for (f in snow) {
                f.y += f.sp
                f.dr += 0.03f
                f.x += sin(f.dr) * 0.0015f
                if (f.y > 1.05f) { f.y = -0.05f; f.x = rnd.nextFloat() }
                bodyPaint.alpha = 230
                canvas.drawCircle(f.x * viewW, f.y * viewH, f.r, bodyPaint)
            }
            bodyPaint.color = Color.BLACK
        }
    }

    private fun drawLightning(canvas: Canvas) {
        if (type != DynamicWeatherBackground.WeatherType.THUNDER) return
        flashTimer--
        if (flashTimer <= 0) {
            flashTimer = 80 + rnd.nextInt(140)
            flashAlpha = 200
        }
        if (flashAlpha > 0) {
            skyPaint.color = Color.argb(flashAlpha, 235, 240, 255)
            skyPaint.shader = null
            canvas.drawRect(0f, 0f, viewW.toFloat(), viewH.toFloat(), skyPaint)
            // 闪电折线
            val path = Path()
            var lx = viewW * (0.3f + rnd.nextFloat() * 0.4f)
            var ly = 0f
            path.moveTo(lx, ly)
            while (ly < viewH * 0.6f) {
                ly += viewH * 0.05f
                lx += (rnd.nextFloat() - 0.5f) * viewW * 0.12f
                path.lineTo(lx, ly)
            }
            trailPaint.color = Color.argb(flashAlpha, 255, 255, 255)
            trailPaint.strokeWidth = viewW * 0.008f
            canvas.drawPath(path, trailPaint)
            trailPaint.color = Color.argb(140, 255, 255, 255)
            flashAlpha -= 35
        }
    }

    private fun drawTrails(canvas: Canvas) {
        if (trailAlpha <= 0.01f) return
        val cx = viewW * 0.5f
        val cy = viewH * 1.15f
        val n = 7
        for (i in 0 until n) {
            trailPaint.alpha = (trailAlpha * 200 * (1f - i / n.toFloat())).toInt()
            trailPaint.strokeWidth = viewW * 0.004f
            val rr = viewH * (0.8f + i * 0.18f)
            val rect = RectF(cx - rr, cy - rr, cx + rr, cy + rr)
            canvas.drawArc(rect, 205f, 130f, false, trailPaint)
        }
        trailPaint.alpha = 255
    }

    // ================= 帧循环 =================
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            time += 16
            invalidate()
            handler.postDelayed(this, 16)
        }
    }

    fun start() {
        if (running) return
        running = true
        computePhase()
        handler.post(tick)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tick)
    }
}
