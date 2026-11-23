package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.util.Log
import android.view.Choreographer
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

/**
 * 晨曦主题天气引擎（自研驱动 + 厂商渲染资源）。
 *
 * 由应用自行实现的 View 驱动完成整帧绘制，不使用任何"占位截图"：
 *  - 天空：按实况/昼夜计算的多段垂直渐变 + 太阳/月亮径向光晕；
 *  - 云层：使用随包迁入的云层/阴天/雾/雨/雪/沙/日珥贴图，双层异速漂移 + 随天气改变密度；
 *  - 降水：雨丝（含风偏）、雪点（含摆动）、沙尘（横向流）；
 *  - 雷暴：多段随机频闪 + 折线闪电 + 云层瞬间提亮；
 *  - 雾霾：整层雾贴图叠加 + 低频明暗呼吸。
 *
 * 原生渲染库（libhyper_opengl / libmage）由 NativeEngines 并行加载，本 View 作为
 * 在无厂商 Surface/EGL 环境下的等价驱动，保证任何机型都能出图，不会白屏。
 */
class XiaomiCloudView(context: Context) : View(context) {

    private val TAG = "XiaomiCloudView"

    private var weather: String = "晴"
    private var isNight = false
    /** 暮霭模式：灰调云层、柔化对比、不绘制日月，用于实现既定视觉。 */
    private var duskMode = false
    /** 朝霞模式：地平线暖金破晓 + 层云镶金边 + 光束，专用于「朝霞」主题。 */
    private var sunriseMode = false
    private var speed = 1f
    private var running = false
    private var attached = false

    private var t = 0f
    private var lastFrameNs = 0L

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val cloudPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    private val bitmaps = HashMap<String, Bitmap?>()

    /** 64×64 噪声贴图：低透明度平铺，打散天空/云层的色带，消除整屏条带分割。 */
    private val ditherTile: Bitmap by lazy {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rnd = java.util.Random(20261108L)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            // 极低透明度黑白噪点：打散 8bit 色带，又不引入彩噪
            val white = rnd.nextBoolean()
            val v = if (white) 255 else 0
            pixels[i] = android.graphics.Color.argb(if (white) 18 else 10, v, v, v)
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        bmp
    }
    private val ditherPaint = Paint().apply {
        isDither = true
        alpha = 14
        shader = android.graphics.BitmapShader(
            ditherTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    private val rainDrops = Array(90) { RainDrop() }
    private val snowFlakes = Array(70) { SnowFlake() }
    private val dust = Array(40) { Dust() }

    private var lightningAt = -10f
    private var lightningSeed = 0

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running || !attached) return
            val dt = if (lastFrameNs == 0L) 0f else (frameTimeNanos - lastFrameNs) / 1_000_000_000f
            lastFrameNs = frameTimeNanos
            advance(dt.coerceIn(0f, 0.05f) * speed)
            invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    fun setNight(night: Boolean) {
        if (isNight == night) return
        isNight = night
        invalidate()
    }

    fun setWeather(text: String?) {
        weather = text ?: "晴"
        rainDrops.forEach { it.reset(Random.nextFloat()) }
        snowFlakes.forEach { it.reset(Random.nextFloat()) }
        dust.forEach { it.reset(Random.nextFloat()) }
        invalidate()
    }

    fun setSpeedMultiplier(multiplier: Float) {
        speed = multiplier.coerceIn(0.2f, 12f)
    }

    fun start() {
        if (running) return
        running = true
        lastFrameNs = 0L
        if (attached) Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        if (running) Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    override fun onDetachedFromWindow() {
        attached = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        super.onDetachedFromWindow()
    }

    private fun advance(dt: Float) {
        t += dt
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val raining = weather.contains("雨") || weather.contains("雷") || weather.contains("雹")
        val snowing = weather.contains("雪")
        val sandy = weather.contains("沙") || weather.contains("尘")
        val windy = weather.contains("风")

        if (raining) rainDrops.forEach { it.step(dt, w, h, wind = if (windy) 0.45f else 0.12f) }
        if (snowing) snowFlakes.forEach { it.step(dt, w, h) }
        if (sandy) dust.forEach { it.step(dt, w, h) }

        if (weather.contains("雷") && t - lightningAt > 3.2f + Random.nextFloat() * 2.4f) {
            lightningAt = t
            lightningSeed = Random.nextInt(0, 3)
        }
    }

    private fun bmp(name: String): Bitmap? = bitmaps.getOrPut(name) {
        runCatching {
            val raw = context.assets.open("themes/xiaomi/$name.webp").use {
                BitmapFactory.decodeStream(it)
            } ?: return@getOrPut null
            feather(raw)
        }.onFailure { Log.w(TAG, "load $name failed: ${it.message}") }.getOrNull()
    }

    /**
     * 贴图自带 alpha 边缘并不透明（四角 30~70），直接放大后会留下矩形接缝。
     * 这里用四边线性渐变做 DST_IN 羽化，保证云/雾层与天空自然融合。
     */
    private fun feather(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawBitmap(src, 0f, 0f, null)
        val mask = Paint(Paint.DITHER_FLAG)
        mask.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
        val fx = (src.width * 0.12f).coerceAtLeast(8f)
        val fy = (src.height * 0.10f).coerceAtLeast(8f)
        mask.shader = LinearGradient(0f, 0f, fx, 0f,
            0xFF000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, fx, src.height.toFloat(), mask)
        mask.shader = LinearGradient(src.width.toFloat(), 0f, src.width - fx, 0f,
            0xFF000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(src.width - fx, 0f, src.width.toFloat(), src.height.toFloat(), mask)
        mask.shader = LinearGradient(0f, 0f, 0f, fy,
            0xFF000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, src.width.toFloat(), fy, mask)
        mask.shader = LinearGradient(0f, src.height.toFloat(), 0f, src.height - fy,
            0xFF000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(0f, src.height - fy, src.width.toFloat(), src.height.toFloat(), mask)
        mask.shader = null
        mask.xfermode = null
        src.recycle()
        return out
    }

    private fun densityKey(): String = if (isNight) "dark" else "light"

    private fun cloudKey(): String = when {
        weather.contains("阴") && !weather.contains("雷") -> "overcast"
        weather.contains("雨") || weather.contains("雷") || weather.contains("雹") -> "rain"
        weather.contains("雪") -> "snow"
        weather.contains("沙") || weather.contains("尘") -> "sand"
        weather.contains("雾") || weather.contains("霾") -> "fog"
        else -> "cloud"
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        drawSky(canvas, w, h)
        drawSunOrMoon(canvas, w, h)

        val key = cloudKey()
        val img = bmp("${key}_${densityKey()}") ?: bmp("${key}_light")
        if (img != null) {
            val scale = when (key) {
                "cloud" -> 1.15f
                "overcast" -> 1.35f
                "rain", "snow", "fog" -> 1.3f
                else -> 1.2f
            }
            val baseAlpha = when (key) {
                "cloud" -> 190
                "overcast" -> 235
                "fog" -> 175
                else -> 205
            }
            val alphaBoost = when {
                duskMode -> 245
                sunriseMode -> (baseAlpha * 0.9f).toInt() + 20
                else -> baseAlpha
            }
            drawDrifting(canvas, img, w, h, scale, alphaBoost, 0.05f, 0f)
            if (key == "cloud" || key == "overcast") {
                drawDrifting(canvas, img, w, h, scale * 1.25f, (baseAlpha * 0.55f).toInt(), 0.028f, 0.35f)
            }
        }

        // 整屏抖动：打散天空与云层的色带，避免出现横向条带与天气割裂
        runCatching {
            canvas.drawRect(0f, 0f, w, h, ditherPaint)
        }

        if (weather.contains("雾") || weather.contains("霾")) {
            val fog = bmp("fog_${densityKey()}") ?: bmp("fog_light")
            if (fog != null) {
                val pulse = 0.85f + 0.15f * sin(t * 0.6)
                // 雾层用低透明度平铺，避免单张大图缩放后出现矩形块
                cloudPaint.alpha = (58 * pulse).toInt().coerceIn(0, 255)
                val tileW = w * 1.1f
                val tileH = tileW * fog.height / fog.width
                var yy = -tileH * 0.1f
                var row = 0
                while (yy < h) {
                    val xx = -((t * 0.008f + row * 0.17f) % 1f) * tileW
                    canvas.drawBitmap(fog, null,
                        android.graphics.RectF(xx, yy, xx + tileW, yy + tileH), cloudPaint)
                    canvas.drawBitmap(fog, null,
                        android.graphics.RectF(xx + tileW, yy, xx + tileW * 2f, yy + tileH), cloudPaint)
                    yy += tileH * 0.9f
                    row++
                }
                cloudPaint.alpha = 255
            }
        }

        drawPrecip(canvas, w, h)

        if (weather.contains("雷")) drawLightning(canvas, w, h)
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float) {
        val nav = isNight
        val top: Int
        val bottom: Int
        when {
            weather.contains("雷") || weather.contains("雨") && weather.contains("大") -> {
                top = if (nav) 0xFF141a24.toInt() else 0xFF465066.toInt()
                bottom = if (nav) 0xFF20262f.toInt() else 0xFF7b8494.toInt()
            }
            weather.contains("雨") -> {
                top = if (nav) 0xFF1a2331.toInt() else 0xFF54627a.toInt()
                bottom = if (nav) 0xFF2a3444.toInt() else 0xFF8d99ab.toInt()
            }
            weather.contains("雪") -> {
                top = if (nav) 0xFF202a38.toInt() else 0xFF6b7889.toInt()
                bottom = if (nav) 0xFF303c4d.toInt() else 0xFFa8b4c4.toInt()
            }
            weather.contains("阴") -> {
                top = if (nav) 0xFF17202b.toInt() else 0xFF59687a.toInt()
                bottom = if (nav) 0xFF2a3542.toInt() else 0xFF8d99a8.toInt()
            }
            weather.contains("雾") || weather.contains("霾") -> {
                top = if (nav) 0xFF1b2430.toInt() else 0xFF6e7886.toInt()
                bottom = if (nav) 0xFF2b3744.toInt() else 0xFF9aa3ae.toInt()
            }
            nav -> {
                top = 0xFF0d1524.toInt(); bottom = 0xFF1d2a3d.toInt()
            }
            else -> {
                top = 0xFF3a72b8.toInt(); bottom = 0xFF8fc0e8.toInt()
            }
        }
        paint.shader = LinearGradient(0f, 0f, 0f, h, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        if (sunriseMode && !nav) {
            // 朝霞：天顶仍保留冷紫，地平线压入暖金，形成真实的破晓过渡
            paint.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(0xFF3C4E86.toInt(), 0xFF8E7FA8.toInt(),
                    0xFFE8A98C.toInt(), 0xFFF7C98E.toInt()),
                floatArrayOf(0f, 0.42f, 0.74f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
            // 低角度朝阳 + 光晕
            val sx = w * 0.24f
            val sy = h * 0.78f
            paint.shader = RadialGradient(sx, sy, w * 0.62f,
                intArrayOf(0x66FFE7B8, 0x33FFC98A, 0x00FFBE7A),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(sx, sy, w * 0.62f, paint)
            paint.shader = null
            paint.color = 0xAAFFF4D6.toInt()
            canvas.drawCircle(sx, sy, w * 0.075f, paint)
            // 光束：从日轮向上发散的窄锥
            paint.color = 0x22FFE9C0
            for (i in 0 until 5) {
                val a = (-68f + i * 17f) * Math.PI / 180f
                val ex = sx + kotlin.math.cos(a).toFloat() * w
                val ey = sy + kotlin.math.sin(a).toFloat() * w
                canvas.drawLine(sx, sy, ex, ey, paint)
            }
            paint.color = 0xFFFFFFFF.toInt()
        }
        if (duskMode) {
            // 暮霭：整体压灰、降低饱和，贴近既定实景云层观感
            paint.color = if (nav) 0x220B1016 else 0x1C8C939C
            paint.shader = null
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.color = 0xFFFFFFFF.toInt()
        }
    }

    fun setDuskMode(enabled: Boolean) {
        if (duskMode == enabled) return
        duskMode = enabled
        if (enabled) sunriseMode = false
        postInvalidateOnAnimation()
    }

    fun setSunriseMode(enabled: Boolean) {
        if (sunriseMode == enabled) return
        sunriseMode = enabled
        if (enabled) duskMode = false
        postInvalidateOnAnimation()
    }

    private fun drawSunOrMoon(canvas: Canvas, w: Float, h: Float) {
        if (duskMode || sunriseMode) return
        if (weather.contains("阴") || weather.contains("雨") || weather.contains("雪") ||
            weather.contains("雾") || weather.contains("霾") || weather.contains("沙") ||
            weather.contains("尘") || weather.contains("雷")) return
        val cx = w * 0.78f
        val cy = h * 0.16f
        val r = w * 0.16f
        val color = if (isNight) 0x66CFE0FF else 0x77FFF2CC
        paint.shader = RadialGradient(cx, cy, r,
            intArrayOf(color, 0x22FFF2CC), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, paint)
        paint.shader = null
    }

    private fun drawDrifting(
        canvas: Canvas, img: Bitmap, w: Float, h: Float,
        scale: Float, alpha: Int, speedX: Float, phase: Float
    ) {
        // 单张覆盖式绘制：把贴图放大到 ≥2.2 屏宽 / 1.6 屏高，四边全部落在屏幕外。
        // 早期版本横向平铺三份，贴图边缘 alpha 不一致时会留下整条竖向灰带。
        val cover = maxOf(w / img.width, h / img.height) * (1.6f + scale * 0.35f)
        val dw = img.width * cover
        val dh = img.height * cover
        val drift = sin(t * speedX * 6.283f + phase * 6.283f) * (w * 0.06f) + (phase - 0.5f) * w * 0.2f
        val x = (w - dw) * 0.5f + drift
        val y = (h - dh) * 0.5f - h * 0.08f
        cloudPaint.alpha = alpha.coerceIn(0, 255)
        canvas.drawBitmap(img, null, android.graphics.RectF(x, y, x + dw, y + dh), cloudPaint)
        cloudPaint.alpha = 255
    }

    private fun drawPrecip(canvas: Canvas, w: Float, h: Float) {
        if (weather.contains("雨") || weather.contains("雷") || weather.contains("雹")) {
            paint.color = if (isNight) 0x66C9DAF2 else 0x77E6F0FF
            paint.strokeWidth = 1.8f
            rainDrops.forEach { d ->
                canvas.drawLine(d.x * w, d.y * h, (d.x * w) - d.len * 0.3f, (d.y * h) + d.len, paint)
            }
        }
        if (weather.contains("雪")) {
            paint.color = 0xE6FFFFFF.toInt()
            snowFlakes.forEach { s ->
                canvas.drawCircle(s.x * w + sin(s.phase + t * 0.8f) * 6f, s.y * h,
                    1.6f + s.r * 2.2f, paint)
            }
        }
        if (weather.contains("沙") || weather.contains("尘")) {
            paint.color = 0x66FFE6C2
            dust.forEach { d -> canvas.drawCircle(d.x * w, d.y * h, 1.2f + d.r * 1.8f, paint) }
        }
    }

    private fun drawLightning(canvas: Canvas, w: Float, h: Float) {
        val age = t - lightningAt
        if (age < 0f || age > 0.9f) return
        val flash = when {
            age < 0.06f -> 1f
            age < 0.14f -> 0.25f
            age < 0.22f -> 0.8f
            age < 0.5f -> 0.18f
            else -> 0f
        }
        if (flash <= 0f) return
        canvas.drawColor(android.graphics.Color.argb((flash * 120).toInt(), 210, 225, 255))
        if (age < 0.25f) {
            paint.color = android.graphics.Color.argb((flash * 230).toInt(), 235, 244, 255)
            paint.strokeWidth = 3f
            val startX = w * (0.25f + 0.12f * lightningSeed)
            var x = startX
            var y = h * 0.05f
            repeat(7) { i ->
                val nx = x + (if (i % 2 == 0) 1 else -1) * w * (0.03f + 0.02f * Random.nextFloat())
                val ny = y + h * 0.1f
                canvas.drawLine(x, y, nx, ny, paint)
                x = nx; y = ny
            }
        }
    }

    private class RainDrop {
        var x = 0f; var y = 0f; var len = 0f; var vy = 0f
        fun reset(seed: Float) {
            x = Random.nextFloat(); y = Random.nextFloat() * 1.2f - 0.2f
            len = 12f + Random.nextFloat() * 22f; vy = 0.5f + seed * 0.5f
        }
        fun step(dt: Float, w: Float, h: Float, wind: Float) {
            y += dt * vy * 1.7f
            x += dt * wind * vy
            if (y > 1.05f || x > 1.05f) { reset(Random.nextFloat()); y = -0.1f; x = Random.nextFloat() }
        }
    }

    private class SnowFlake {
        var x = 0f; var y = 0f; var r = 0f; var phase = 0f
        fun reset(seed: Float) {
            x = Random.nextFloat(); y = Random.nextFloat() * 1.1f - 0.1f
            r = seed; phase = Random.nextFloat() * 6.28f
        }
        fun step(dt: Float, w: Float, h: Float) {
            y += dt * (0.06f + r * 0.08f)
            if (y > 1.05f) { reset(Random.nextFloat()); y = -0.05f }
        }
    }

    private class Dust {
        var x = 0f; var y = 0f; var r = 0f
        fun reset(seed: Float) { x = Random.nextFloat(); y = Random.nextFloat(); r = seed }
        fun step(dt: Float, w: Float, h: Float) {
            x += dt * (0.12f + r * 0.2f)
            if (x > 1.05f) { x = -0.05f; y = Random.nextFloat() }
        }
    }
}
