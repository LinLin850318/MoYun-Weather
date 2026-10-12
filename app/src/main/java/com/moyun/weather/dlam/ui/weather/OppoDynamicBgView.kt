package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.engine.PolarLight
import com.moyun.weather.dlam.ui.widget.cardBgResSized
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * OPPO / ColorOS17 风格的应用内全屏动态天气背景。
 *
 * 与旧的纯程序化渐变背景不同，这里**直接使用从 OPPO 天气提取的真实素材**：
 *  - 底层天空：按「天气 + 昼夜」选取 OPPO 原版整卡天空位图（weather_quick_card_*_4x4），
 *    centerCrop 铺满，再做极缓慢的 KenBurns 呼吸/平移，保证天空的颜色、云层、氛围与 OPPO 一致；
 *  - 动态层：太阳用 OPPO 的 sun.webp（呼吸+自转+光晕），雨用 rain_001.png 雨丝纹理，
 *    雷用 lightning0~9.webp 序列帧+全屏闪光，云用 storm cloud 位图漂移，
 *    雪/雾/霾/沙/风/雹等 OPPO 靠程序化着色器生成的天气，用视觉等效的粒子/云带实现。
 *
 * 全部用硬件加速 Canvas 绘制，不依赖 ASTC/ETC 纹理扩展或第三方 native 引擎，
 * 任何素材解码失败都静默降级，绝不黑屏。
 */
class OppoDynamicBgView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : View(context, attrs, defStyle) {

    private var type: DynamicWeatherBackground.WeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    private var isNight = false
    private var weatherText = "晴"
    private var bgKey = ""

    private var bg: Bitmap? = null
    private val matrix = Matrix()
    private val dest = RectF()

    // ---- 素材（懒加载，失败为 null，绘制处判空）----
    private fun decode(resId: Int, sample: Int = 1): Bitmap? = runCatching {
        BitmapFactory.Options().apply {
            inScaled = false
            if (sample > 1) { inSampleSize = sample }
        }.let { BitmapFactory.decodeResource(resources, resId, it) }
    }.getOrNull()
    private val sunBmp by lazy { decode(R.drawable.oppo_bg_sun) }
    private val rainBmp by lazy { decode(R.drawable.oppo_bg_rain) }
    private val rippleBmp by lazy { decode(R.drawable.oppo_bg_rain_ripple) }
    private val cloudBmp by lazy { decode(R.drawable.oppo_bg_storm_cloud) }
    private val hailBmp by lazy { decode(R.drawable.oppo_bg_hail) }
    private val flashBmp by lazy { decode(R.drawable.oppo_bg_flash) }
    private val lightningBmps: List<Bitmap?> by lazy {
        (0..9).map { decode(resources.getIdentifier("oppo_bg_lightning_$it", "drawable", context.packageName)) }
    }

    // ---- 粒子 ----
    private class P(var x: Float, var y: Float, var sp: Float, var sz: Float,
                   var drift: Float = 0f, var phase: Float = 0f, var alpha: Int = 255)
    private val rain = ArrayList<P>()
    private val snow = ArrayList<P>()
    private val stars = ArrayList<P>()
    private val fogBands = ArrayList<P>()
    private val clouds = ArrayList<P>()
    private val sand = ArrayList<P>()
    private val wind = ArrayList<P>()
    private val hail = ArrayList<P>()
    private val ripples = ArrayList<P>()
    private data class Meteor(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float)
    private val meteors = ArrayList<Meteor>()

    private var animT = 0f
    private var running = false
    private var speedMul = 1f
    private var nextLightning = 3.5f
    private var lightningT = 0f
    private var lightningIdx = 0

    private val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particleScale = PolarLight.particleScale()
    private fun pn(base: Int) = (base * particleScale).toInt().coerceAtLeast((base / 3).coerceAtLeast(1))

    fun setWeather(text: String?) {
        val t = text ?: "晴"
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val night = hour < 6 || hour >= 19
        val nt = DynamicWeatherBackground.parseWeatherType(t)
        val key = "$t|$night"
        weatherText = t
        if (key != bgKey) {
            bgKey = key
            isNight = night
            type = nt
            loadBg()
            initParticles()
        } else {
            isNight = night; type = nt
        }
    }

    fun setSpeedMultiplier(m: Float) { speedMul = m }

    private fun loadBg() {
        runCatching {
            val resId = cardBgResSized(weatherText, isNight, 400, 400)
            val b = decode(resId)
            bg = b
        }
    }

    private fun rnd(a: Float, b: Float) = a + Random.nextFloat() * (b - a)

    private fun initParticles() {
        rain.clear(); snow.clear(); stars.clear(); fogBands.clear(); clouds.clear()
        sand.clear(); wind.clear(); hail.clear(); ripples.clear(); meteors.clear()
        val w = if (width > 0) width.toFloat() else 1080f
        val h = if (height > 0) height.toFloat() else 2400f
        when (type) {
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER, DynamicWeatherBackground.WeatherType.SLEET -> {
                repeat(pn(140)) { rain.add(P(rnd(0f, w), rnd(0f, h), rnd(900f, 1500f), rnd(1.5f, 3.2f))) }
                repeat(pn(10)) { ripples.add(P(rnd(0f, w), h - rnd(40f, 220f), 0f, rnd(8f, 20f), phase = rnd(0f, 2f))) }
            }
            DynamicWeatherBackground.WeatherType.SNOW -> repeat(pn(90)) { snow.add(P(rnd(0f, w), rnd(0f, h), rnd(60f, 150f), rnd(3f, 8f), rnd(20f, 60f), rnd(0f, 6.28f))) }
            DynamicWeatherBackground.WeatherType.FOG, DynamicWeatherBackground.WeatherType.HAZE, DynamicWeatherBackground.WeatherType.SMOKE -> repeat(7) { fogBands.add(P(rnd(-0.2f, 1.0f) * w, rnd(0.15f, 0.95f) * h, rnd(18f, 46f), rnd(0.28f, 0.6f) * h, phase = rnd(0f, 6.28f))) }
            DynamicWeatherBackground.WeatherType.CLOUDY, DynamicWeatherBackground.WeatherType.OVERCAST -> repeat(5) { clouds.add(P(rnd(-0.3f, 1.1f) * w, rnd(0.05f, 0.55f) * h, rnd(10f, 26f), rnd(0.5f, 1.1f), phase = rnd(0f, 6.28f))) }
            DynamicWeatherBackground.WeatherType.SAND -> repeat(pn(120)) { sand.add(P(rnd(0f, w), rnd(0f, h), rnd(300f, 700f), rnd(2f, 6f), rnd(-40f, 40f))) }
            DynamicWeatherBackground.WeatherType.WIND -> repeat(pn(26)) { wind.add(P(rnd(0f, w), rnd(0f, h), rnd(500f, 900f), rnd(60f, 160f))) }
            DynamicWeatherBackground.WeatherType.HAIL -> {
                repeat(pn(60)) { hail.add(P(rnd(0f, w), rnd(0f, h), rnd(500f, 900f), rnd(5f, 11f))) }
                repeat(pn(140)) { rain.add(P(rnd(0f, w), rnd(0f, h), rnd(900f, 1400f), rnd(1.5f, 2.6f))) }
            }
            else -> {}
        }
        if (isNight) repeat(pn(70)) { stars.add(P(rnd(0f, w), rnd(0f, h * 0.6f), 0f, rnd(1.5f, 3.5f), phase = rnd(0f, 6.28f))) }
    }

    private val frame = object : Runnable {
        override fun run() {
            if (running) {
                animT += 0.016f * speedMul
                update()
                invalidate()
                postDelayed(this, 16)
            }
        }
    }

    fun start() { if (!running) { running = true; post(frame) } }
    fun stop() { running = false; removeCallbacks(frame) }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow(); start()
        if (bg == null) loadBg()
        if (rain.isEmpty() && snow.isEmpty() && fogBands.isEmpty() && clouds.isEmpty()) initParticles()
    }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); stop() }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh); initParticles()
    }

    private fun update() {
        val dt = 0.016f * speedMul
        val w = width.toFloat(); val h = height.toFloat()
        rain.forEach { p -> p.y += p.sp * dt; p.x -= p.sp * 0.18f * dt; if (p.y > h) { p.y = -20f; p.x = rnd(0f, w + 200f) } }
        snow.forEach { p ->
            p.phase += dt; p.y += p.sp * dt
            p.x += sin(p.phase) * p.drift * dt * 0.5f
            if (p.y > h) { p.y = -10f; p.x = rnd(0f, w) }
        }
        fogBands.forEach { b -> b.x -= b.sp * dt; if (b.x < -w * 0.7f) b.x = w + rnd(0f, w * 0.3f) }
        clouds.forEach { c -> c.x += c.sp * dt; if (c.x > w + 300f) c.x = -400f }
        sand.forEach { p -> p.x += p.sp * dt; p.y += p.drift * dt; if (p.x > w) { p.x = -20f; p.y = rnd(0f, h) } }
        wind.forEach { p -> p.x += p.sp * dt; if (p.x > w + 200f) p.x = -p.sz; p.y += sin(animT * 2f + p.phase) * 0.4f }
        hail.forEach { p -> p.y += p.sp * dt; p.x += 120f * dt; if (p.y > h) { p.y = -20f; p.x = rnd(0f, w) } }
        ripples.forEach { r -> r.phase += dt * 0.8f; if (r.phase > 2.5f) r.phase = 0f }
        // 流星
        if (isNight && (type == DynamicWeatherBackground.WeatherType.SUNNY || type == DynamicWeatherBackground.WeatherType.CLOUDY)) {
            if (meteors.isEmpty() && Random.nextFloat() < 0.004f * speedMul)
                meteors.add(Meteor(rnd(w * 0.2f, w), rnd(0f, h * 0.3f), -rnd(500f, 800f), rnd(260f, 420f), 1f))
            val it = meteors.iterator()
            while (it.hasNext()) { val m = it.next(); m.x += m.vx * dt; m.y += m.vy * dt; m.life -= dt * 0.8f; if (m.life <= 0f) it.remove() }
        }
        // 闪电
        if (type == DynamicWeatherBackground.WeatherType.THUNDER) {
            if (lightningT > 0f) lightningT -= dt * 2.2f
            nextLightning -= dt
            if (nextLightning <= 0f) { nextLightning = rnd(3f, 7f); lightningT = 1f; lightningIdx = Random.nextInt(10) }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        drawSky(canvas, w, h)
        when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY, DynamicWeatherBackground.WeatherType.CLOUDY -> if (isNight) { drawStars(canvas, w, h); drawMeteors(canvas); drawMoonGlow(canvas, w, h) }
                                   else drawSun(canvas, w, h)
            DynamicWeatherBackground.WeatherType.RAIN -> { drawRainTexture(canvas, w, h); drawRipples(canvas, h) }
            DynamicWeatherBackground.WeatherType.THUNDER -> { drawRainTexture(canvas, w, h); drawLightning(canvas, w, h) }
            DynamicWeatherBackground.WeatherType.SNOW -> drawSnow(canvas)
            DynamicWeatherBackground.WeatherType.FOG, DynamicWeatherBackground.WeatherType.HAZE, DynamicWeatherBackground.WeatherType.SMOKE -> drawFogBands(canvas, w, h)
            DynamicWeatherBackground.WeatherType.CLOUDY, DynamicWeatherBackground.WeatherType.OVERCAST -> drawCloudLayers(canvas, w, h)
            DynamicWeatherBackground.WeatherType.SAND -> drawSand(canvas)
            DynamicWeatherBackground.WeatherType.WIND -> drawWind(canvas)
            DynamicWeatherBackground.WeatherType.HAIL, DynamicWeatherBackground.WeatherType.SLEET -> { drawRainTexture(canvas, w, h); if (type == DynamicWeatherBackground.WeatherType.SLEET) drawSnow(canvas) else drawHail(canvas, h) }
            else -> {}
        }
        // 阴天/雾天等本身偏亮，夜间整体压一点蓝，增强层次
        if (isNight) {
            fxPaint.shader = LinearGradient(0f, 0f, 0f, h,
                intArrayOf(0x00000000, 0x33000B22), null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, fxPaint)
            fxPaint.shader = null
        }
    }

    /** OPPO 真实天空底图 centerCrop + 极缓慢 KenBurns 呼吸 */
    private fun drawSky(canvas: Canvas, w: Float, h: Float) {
        val b = bg
        if (b == null) { canvas.drawColor(0xFF1E63C4.toInt()); return }
        val zoom = 1.06f + 0.03f * sin(animT * 0.12f)
        val scale = maxOf(w / b.width, h / b.height) * zoom
        val dw = b.width * scale; val dh = b.height * scale
        val panX = (w - dw) / 2f + 0.02f * w * sin(animT * 0.07f)
        val panY = (h - dh) / 2f + 0.015f * h * cos(animT * 0.05f)
        dest.set(panX, panY, panX + dw, panY + dh)
        bmpPaint.alpha = 255
        canvas.drawBitmap(b, null, dest, bmpPaint)
    }

    private fun drawSun(canvas: Canvas, w: Float, h: Float) {
        // 光晕
        val cx = w * 0.78f; val cy = h * 0.20f
        val r = minOf(w, h) * 0.30f
        fxPaint.shader = RadialGradient(cx, cy, r * 1.25f,
            intArrayOf(0x66FFE9A8, 0x22FFD27A, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r * 1.25f, fxPaint); fxPaint.shader = null
        val b = sunBmp ?: run { canvas.drawCircle(cx, cy, r * 0.5f, Paint().apply { color = 0xFFFFD54F.toInt() }); return }
        val breathe = 1f + 0.05f * sin(animT * 1.4f)
        val d = r * 1.25f * breathe
        matrix.setRotate(animT * 6f, b.width / 2f, b.height / 2f)
        matrix.postScale(d / b.width, d / b.height, b.width / 2f, b.height / 2f)
        matrix.postTranslate(cx - d / 2f, cy - d / 2f)
        bmpPaint.alpha = 255
        canvas.drawBitmap(b, matrix, bmpPaint)
    }

    private fun drawMoonGlow(canvas: Canvas, w: Float, h: Float) {
        val cx = w * 0.80f; val cy = h * 0.18f; val r = minOf(w, h) * 0.16f
        fxPaint.shader = RadialGradient(cx, cy, r * 1.6f,
            intArrayOf(0x55CFE3FF, 0x10B0C8FF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r * 1.6f, fxPaint); fxPaint.shader = null
        fxPaint.color = 0xF2F3F6FF.toInt(); canvas.drawCircle(cx, cy, r * 0.62f, fxPaint)
        fxPaint.color = 0x3320304F
        canvas.drawCircle(cx - r * 0.18f, cy - r * 0.12f, r * 0.16f, fxPaint)
        canvas.drawCircle(cx + r * 0.12f, cy + r * 0.18f, r * 0.10f, fxPaint)
        fxPaint.color = Color.WHITE
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float) {
        stars.forEach { s ->
            val a = (120 + 120 * sin(animT * 2f + s.phase)).toInt().coerceIn(40, 255)
            fxPaint.color = Color.argb(a, 255, 255, 255)
            canvas.drawCircle(s.x, s.y, s.sz, fxPaint)
        }
    }

    private fun drawMeteors(canvas: Canvas) {
        meteors.forEach { m ->
            val a = (255 * m.life).toInt().coerceIn(0, 255)
            fxPaint.color = Color.argb(a, 255, 255, 255)
            fxPaint.strokeWidth = 3f
            canvas.drawLine(m.x, m.y, m.x - m.vx * 0.06f, m.y - m.vy * 0.06f, fxPaint)
        }
        fxPaint.strokeWidth = 1f
    }

    /** 雨丝纹理平铺下落 */
    private fun drawRainTexture(canvas: Canvas, w: Float, h: Float) {
        val b = rainBmp
        if (b == null) { drawRainLines(canvas, w, h); return }
        val tileW = w * 0.62f; val tileH = tileW * b.height / b.width
        val off = (animT * 900f) % tileH
        bmpPaint.alpha = 210
        var y = -tileH + off
        var row = 0
        while (y < h) {
            var x = if (row % 2 == 0) -tileW * 0.25f else 0f
            var col = 0
            while (x < w) {
                dest.set(x, y, x + tileW, y + tileH)
                canvas.drawBitmap(b, null, dest, bmpPaint)
                x += tileW; col++
            }
            y += tileH; row++
        }
        bmpPaint.alpha = 255
    }

    private fun drawRainLines(canvas: Canvas, w: Float, h: Float) {
        fxPaint.color = 0xCCE6F0FF.toInt(); fxPaint.strokeWidth = 2.5f
        rain.forEach { p -> canvas.drawLine(p.x, p.y, p.x - p.sz * 3f, p.y + p.sz * 9f, fxPaint) }
        fxPaint.strokeWidth = 1f; fxPaint.color = Color.WHITE
    }

    private fun drawRipples(canvas: Canvas, h: Float) {
        val b = rippleBmp ?: return
        bmpPaint.alpha = 90
        ripples.forEach { r ->
            val s = r.sz * (1f + r.phase)
            val d = s * 6f
            dest.set(r.x - d / 2f, r.y - d / 2f, r.x + d / 2f, r.y + d / 2f)
            canvas.drawBitmap(b, null, dest, bmpPaint)
        }
        bmpPaint.alpha = 255
    }

    private fun drawSnow(canvas: Canvas) {
        fxPaint.color = Color.WHITE
        snow.forEach { p ->
            fxPaint.alpha = (200 + 40 * sin(p.phase)).toInt().coerceIn(160, 255)
            canvas.drawCircle(p.x, p.y, p.sz, fxPaint)
        }
        fxPaint.alpha = 255
    }

    private fun drawFogBands(canvas: Canvas, w: Float, h: Float) {
        val haze = type == DynamicWeatherBackground.WeatherType.HAZE
        val base = if (haze) 0xCDD2C4.toInt() else Color.WHITE
        fogBands.forEach { band ->
            val a = (if (haze) 70 else 92) + (26 * sin(animT * 0.6f + band.phase)).toInt()
            fxPaint.color = Color.argb(a.coerceIn(30, 130),
                Color.red(base), Color.green(base), Color.blue(base))
            val bw = w * 1.35f; val bh = band.sz
            canvas.drawOval(band.x - bw / 2f, band.y - bh / 2f, band.x + bw / 2f, band.y + bh / 2f, fxPaint)
        }
    }

    private fun drawCloudLayers(canvas: Canvas, w: Float, h: Float) {
        val b = cloudBmp
        bmpPaint.alpha = 150
        if (b != null) {
            clouds.forEach { c ->
                val cw = w * 0.55f * c.sz; val ch = cw * b.height / b.width
                dest.set(c.x - cw / 2f, c.y - ch / 2f, c.x + cw / 2f, c.y + ch / 2f)
                canvas.drawBitmap(b, null, dest, bmpPaint)
            }
            bmpPaint.alpha = 255
        }
    }

    private fun drawSand(canvas: Canvas) {
        fxPaint.color = 0x99D8B878.toInt()
        sand.forEach { p ->
            fxPaint.alpha = (120 + 80 * sin(animT * 3f + p.phase)).toInt().coerceIn(60, 220)
            canvas.drawCircle(p.x, p.y, p.sz, fxPaint)
        }
        fxPaint.alpha = 255
    }

    private fun drawWind(canvas: Canvas) {
        fxPaint.color = 0x99FFFFFF.toInt(); fxPaint.strokeWidth = 2.5f
        wind.forEach { p ->
            val x = ((p.x % (width + p.sz + 200f)) - p.sz)
            canvas.drawLine(x, p.y, x + p.sz, p.y + 6f * sin(animT * 3f + p.phase), fxPaint)
        }
        fxPaint.strokeWidth = 1f; fxPaint.color = Color.WHITE
    }

    private fun drawHail(canvas: Canvas, h: Float) {
        val b = hailBmp
        hail.forEach { p ->
            if (b != null) { val d = p.sz * 2.4f; dest.set(p.x - d / 2f, p.y - d / 2f, p.x + d / 2f, p.y + d / 2f); canvas.drawBitmap(b, null, dest, bmpPaint) }
            else { fxPaint.color = 0xEEFFFFFF.toInt(); canvas.drawCircle(p.x, p.y, p.sz, fxPaint) }
        }
        fxPaint.color = Color.WHITE
    }

    private fun drawLightning(canvas: Canvas, w: Float, h: Float) {
        if (lightningT <= 0f) return
        val a = (255 * lightningT).toInt().coerceIn(0, 255)
        // 全屏闪光
        fxPaint.color = Color.argb((a * 0.35f).toInt(), 220, 230, 255)
        canvas.drawRect(0f, 0f, w, h, fxPaint)
        // 闪电序列帧
        val b = lightningBmps.getOrNull(lightningIdx)
        if (b != null) {
            bmpPaint.alpha = a
            val d = minOf(w, h) * 0.9f
            val cx = w * (0.35f + 0.3f * (lightningIdx % 3) / 2f); val cy = h * 0.32f
            dest.set(cx - d / 2f, cy - d / 2f, cx + d / 2f, cy + d / 2f)
            canvas.drawBitmap(b, null, dest, bmpPaint)
            bmpPaint.alpha = 255
        }
        fxPaint.color = Color.WHITE
    }
}
