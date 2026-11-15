package com.moyun.weather.dlam.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 墨云自研「全主题统一大气渲染器」。
 *
 * 一套算法同时承担六个主题的天空与天气表达，彻底摆脱厂商场景包：
 *  - 墨韵 classic：水墨青灰、远山剪影、薄雾、留白式云；
 *  - 星云 nebula：深空星野、体积星云、尘埃带、流星，白天降饱和；
 *  - 流光 flow：极光光带、青绿/紫红流动、冷色天幕；
 *  - 晨曦 dawn：冷蓝到蜜桃的破晓渐变、低角度晨光、雾带；
 *  - 暮霭 dusk：灰调厚云海（严格保持用户基准观感，不画日月）；
 *  - 朝霞 sunrise：暖金玫瑰天幕、地平线光束、镶金云层。
 *
 * 天气（晴/多云/阴/雨/雷/雪/雾/霾/沙）与一天中的小时共同驱动云量、能见度、
 * 降水、天色调，保证「背景与天气一致」，并且同一时刻小组件、分享卡、主界面
 * 看到的是同一套配色与同一套天气元素。
 *
 * 纯 Canvas 绘制、无 GL、无厂商类依赖；可被 View 逐帧调用，也可直接渲染到位图。
 */
object SkyAtmosphereRenderer {

    const val THEME_CLASSIC = "classic"
    const val THEME_NEBULA = "nebula"
    const val THEME_FLOW = "flow"
    const val THEME_DAWN = "dawn"
    const val THEME_DUSK = "dusk"
    const val THEME_SUNRISE = "sunrise"

    private const val TAG = "SkyAtmosphere"

    private class Puff(val x: Float, val y: Float, val rx: Float, val ry: Float, val a: Float, val layer: Int)
    private class Star(val x: Float, val y: Float, val r: Float, val a: Int, val ph: Float, val sp: Float)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val soft = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isDither = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val rect = RectF()

    // 预生成元素，避免每帧 new
    private var puffs: List<Puff> = emptyList()
    private var stars: List<Star> = emptyList()
    private var puffsKey = ""

    private fun seedOf(key: String): Int = key.hashCode()

    private fun cloudPuffs(w: Float, h: Float, density: Int): List<Puff> {
        val key = "${w.toInt()}x${h.toInt()}_$density"
        if (key == puffsKey && puffs.isNotEmpty()) return puffs
        val rnd = java.util.Random(seedOf(key).toLong())
        val list = ArrayList<Puff>(density * 7)
        repeat(density) { i ->
            val cx = 0.05f + rnd.nextFloat() * 0.95f
            val cy = 0.10f + rnd.nextFloat() * 0.52f
            val scale = 0.06f + rnd.nextFloat() * 0.11f
            val layer = i % 3
            val core = 3 + rnd.nextInt(4)
            repeat(core) { j ->
                val dx = (rnd.nextFloat() - 0.5f) * scale * 2.2f
                val dy = (rnd.nextFloat() - 0.5f) * scale * 0.7f
                list.add(
                    Puff(
                        x = (cx + dx) * w,
                        y = (cy + dy) * h,
                        rx = scale * w * (0.45f + rnd.nextFloat() * 0.75f),
                        ry = scale * h * (0.16f + rnd.nextFloat() * 0.22f),
                        a = 0.55f + rnd.nextFloat() * 0.45f,
                        layer = layer
                    )
                )
            }
        }
        puffs = list
        puffsKey = key
        return list
    }

    private var starsKey = ""

    private fun buildStars(w: Float, h: Float, count: Int): List<Star> {
        val key = "st${w.toInt()}x${h.toInt()}_$count"
        if (key == starsKey && stars.isNotEmpty()) return stars
        val rnd = java.util.Random(seedOf(key).toLong())
        val list = ArrayList<Star>(count)
        repeat(count) {
            list.add(
                Star(
                    x = rnd.nextFloat(), y = rnd.nextFloat() * 0.82f,
                    r = 0.6f + rnd.nextFloat() * 1.7f,
                    a = 100 + rnd.nextInt(140),
                    ph = rnd.nextFloat() * 6.28f,
                    sp = 0.5f + rnd.nextFloat() * 1.8f
                )
            )
        }
        stars = list
        starsKey = key
        return list
    }

    // ------------------------------------------------------------------ 对外入口

    fun render(
        canvas: Canvas,
        w: Float,
        h: Float,
        theme: String,
        weather: String,
        hour: Int,
        night: Boolean,
        timeSec: Float,
    ) {
        if (w <= 0f || h <= 0f) return
        val key = normalizeTheme(theme)
        val cond = conditionOf(weather)
        val p = paletteOf(key, hour, night, cond)

        drawSky(canvas, w, h, p)
        drawCelestial(canvas, w, h, key, p, hour, night, timeSec, cond)
        themedLayer(canvas, w, h, key, p, hour, night, timeSec, cond)
        drawClouds(canvas, w, h, key, p, hour, night, timeSec, cond)
        drawGround(canvas, w, h, key, p, hour, night)
        drawVendorPolish(canvas, w, h, key, p, hour, night, timeSec, cond)
        drawPrecipitation(canvas, w, h, key, p, timeSec, cond)
        drawGrade(canvas, w, h, key, p, night, cond)
        // 雾/霾/沙尘是低对比灰面，最容易被 8bit 色深放大成横向条带。
        // 这里铺一层与画布同尺寸的真实噪点（不缩放、不平铺，不会产生 tile 接缝），
        // 把相邻色阶的边界打散；其它天气不铺，避免画面发脏。
        if (cond == Condition.FOG || cond == Condition.HAZE || cond == Condition.SAND) {
            drawDither(canvas, w, h)
        }
    }

    /** 与画布同尺寸的低透明噪声层，专门打散雾霾大面积色阶带（无平铺接缝）。 */
    private var noiseBitmap: Bitmap? = null
    private var noiseKey = ""

    private fun drawDither(canvas: Canvas, w: Float, h: Float) {
        val iw = w.toInt().coerceAtLeast(1)
        val ih = h.toInt().coerceAtLeast(1)
        val key = "${iw}x$ih"
        val bmp = if (key == noiseKey && noiseBitmap != null) noiseBitmap!! else runCatching {
            val px = IntArray(iw * ih)
            val rnd = java.util.Random(20261114L)
            for (i in px.indices) {
                // 透明为主，少量白/黑点；亮度随机，避免规则网格形成新的纹理
                val a = if (rnd.nextInt(100) < 12) 2 + rnd.nextInt(7) else 0
                val v = if (rnd.nextBoolean()) 255 else 0
                px[i] = Color.argb(a, v, v, v)
            }
            Bitmap.createBitmap(iw, ih, Bitmap.Config.ARGB_8888).also {
                it.setPixels(px, 0, iw, 0, 0, iw, ih)
            }.also { noiseBitmap = it; noiseKey = key }
        }.getOrNull() ?: return
        paint.shader = null
        paint.alpha = 255
        canvas.drawBitmap(bmp, 0f, 0f, paint)
    }

    fun renderToBitmap(
        width: Int,
        height: Int,
        theme: String,
        weather: String,
        hour: Int,
        night: Boolean,
        timeSec: Float = 0f,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        render(c, width.toFloat(), height.toFloat(), theme, weather, hour, night, timeSec)
        return bmp
    }

    fun normalizeTheme(raw: String?): String = when (raw) {
        THEME_CLASSIC, THEME_NEBULA, THEME_FLOW, THEME_DUSK -> raw!!
        THEME_DAWN, THEME_SUNRISE -> THEME_NEBULA
        else -> THEME_CLASSIC
    }

    enum class Condition { SUNNY, CLOUDY, OVERCAST, RAIN, THUNDER, SNOW, FOG, HAZE, SAND }

    fun conditionOf(text: String?): Condition {
        val t = text.orEmpty()
        return when {
            t.contains("雷") -> Condition.THUNDER
            t.contains("雨") -> Condition.RAIN
            t.contains("雪") || t.contains("冰粒") || t.contains("霰") -> Condition.SNOW
            t.contains("雾") -> Condition.FOG
            t.contains("霾") -> Condition.HAZE
            t.contains("沙") || t.contains("尘") -> Condition.SAND
            t.contains("阴") -> Condition.OVERCAST
            t.contains("云") -> Condition.CLOUDY
            else -> Condition.SUNNY
        }
    }

    // ------------------------------------------------------------------ 调色

    private data class Palette(
        val top: Int, val mid: Int, val bottom: Int,
        val glow: Int, val sun: Int, val moon: Int,
        val cloud: Int, val cloudShade: Int, val cloudRim: Int,
        val ground: Int, val haze: Int, val accent: Int,
        val sunX: Float, val sunY: Float, val bodyVisible: Boolean,
    )

    private fun paletteOf(theme: String, hour: Int, night: Boolean, cond: Condition): Palette {
        // 一天中的相对位置：0=午夜 0.5=正午
        val dayPhase = ((hour + 12) % 24) / 24f
        val sunset = abs(dayPhase - 0.5f) > 0.30f && !night
        val overcast = cond == Condition.OVERCAST || cond == Condition.RAIN ||
            cond == Condition.THUNDER || cond == Condition.SNOW || cond == Condition.FOG || cond == Condition.HAZE
        val sunX = 0.5f + sin((dayPhase - 0.25f) * 6.283f) * 0.42f
        val sunY = 0.66f - sin((dayPhase - 0.25f) * 6.283f).coerceAtLeast(0f) * 0.46f

        fun c(r: Int, g: Int, b: Int, a: Int = 255) = Color.argb(a, r, g, b)
        fun dim(r: Int, g: Int, b: Int, f: Float) = c((r * f).toInt().coerceIn(0, 255), (g * f).toInt().coerceIn(0, 255), (b * f).toInt().coerceIn(0, 255))

        return when (theme) {
            THEME_NEBULA -> {
                if (night || hour !in 6..18) {
                    Palette(c(6, 8, 24), c(16, 14, 44), c(28, 22, 62),
                        c(110, 78, 190), c(255, 236, 210), c(226, 232, 255),
                        c(120, 104, 172), c(58, 48, 96), c(180, 168, 236),
                        c(8, 10, 22), c(30, 22, 60), c(150, 120, 255),
                        0.72f, 0.28f, false)
                } else {
                    Palette(c(44, 52, 96), c(86, 96, 150), c(150, 142, 190),
                        c(190, 176, 230), c(255, 244, 220), c(240, 240, 255),
                        c(196, 190, 224), c(120, 116, 158), c(255, 238, 210),
                        c(38, 40, 70), c(150, 146, 190), c(168, 140, 240),
                        sunX, sunY, false)
                }
            }
            THEME_FLOW -> {
                if (night) {
                    Palette(c(4, 12, 26), c(6, 30, 48), c(10, 48, 58),
                        c(46, 232, 190), c(220, 244, 255), c(210, 236, 255),
                        c(26, 62, 74), c(8, 26, 36), c(120, 240, 210),
                        c(4, 10, 18), c(20, 60, 64), c(80, 250, 210),
                        sunX, sunY, false)
                } else {
                    Palette(c(18, 44, 74), c(26, 90, 104), c(44, 132, 128),
                        c(120, 250, 220), c(255, 248, 226), c(236, 248, 255),
                        c(68, 130, 136), c(24, 60, 72), c(170, 252, 232),
                        c(10, 26, 34), c(56, 120, 122), c(70, 240, 200),
                        sunX, sunY, true)
                }
            }
            THEME_DAWN -> {
                if (night) {
                    Palette(c(6, 10, 24), c(18, 26, 46), c(38, 46, 66),
                        c(240, 186, 140), c(255, 226, 186), c(226, 234, 255),
                        c(58, 66, 88), c(26, 32, 48), c(200, 180, 160),
                        c(6, 10, 18), c(40, 50, 70), c(255, 190, 140),
                        sunX, sunY, false)
                } else {
                    Palette(c(58, 84, 132), c(122, 152, 190), c(246, 196, 158),
                        c(255, 206, 158), c(255, 238, 206), c(244, 246, 255),
                        c(230, 210, 196), c(150, 152, 166), c(255, 226, 190),
                        c(40, 52, 68), c(210, 190, 178), c(255, 184, 132),
                        sunX, sunY, hour in 5..8 || sunset)
                }
            }
            THEME_DUSK -> {
                // 暮霭：用户基准是灰调厚云、无日月，这里白天黑夜都保持低饱和灰
                if (night) {
                    Palette(c(18, 20, 24), c(34, 36, 42), c(54, 56, 62),
                        c(120, 116, 110), c(0, 0, 0), c(200, 206, 220),
                        c(104, 106, 112), c(56, 58, 64), c(150, 150, 156),
                        c(10, 12, 16), c(70, 72, 78), c(150, 150, 158),
                        sunX, sunY, false)
                } else {
                    Palette(c(176, 180, 186), c(198, 201, 205), c(214, 216, 218),
                        c(238, 236, 232), c(0, 0, 0), c(0, 0, 0),
                        c(226, 228, 230), c(158, 162, 168), c(248, 248, 246),
                        c(120, 124, 128), c(206, 208, 210), c(200, 202, 206),
                        sunX, sunY, false)
                }
            }
            THEME_SUNRISE -> {
                if (night) {
                    Palette(c(10, 8, 22), c(30, 18, 40), c(62, 34, 56),
                        c(255, 150, 110), c(255, 200, 150), c(228, 232, 255),
                        c(80, 52, 74), c(38, 24, 38), c(255, 176, 138),
                        c(8, 6, 14), c(54, 30, 50), c(255, 150, 110),
                        sunX, sunY, false)
                } else {
                    Palette(c(54, 62, 116), c(178, 118, 142), c(255, 176, 128),
                        c(255, 190, 120), c(255, 232, 180), c(0, 0, 0),
                        c(255, 206, 172), c(176, 120, 132), c(255, 226, 176),
                        c(42, 36, 48), c(255, 184, 140), c(255, 168, 108),
                        sunX, sunY, hour in 5..9 || sunset)
                }
            }
            else -> { // 墨韵
                if (night) {
                    Palette(c(8, 14, 20), c(18, 28, 36), c(38, 48, 56),
                        c(120, 150, 160), c(230, 240, 248), c(232, 240, 250),
                        c(50, 62, 70), c(24, 32, 38), c(150, 170, 178),
                        c(8, 12, 16), c(40, 50, 58), c(120, 150, 160),
                        sunX, sunY, false)
                } else {
                    Palette(c(150, 172, 182), c(186, 200, 206), c(224, 228, 226),
                        c(250, 246, 232), c(255, 250, 236), c(0, 0, 0),
                        c(238, 240, 240), c(150, 162, 168), c(255, 252, 244),
                        c(96, 108, 112), c(216, 222, 224), c(160, 180, 188),
                        sunX, sunY, true)
                }
            }
        }.let { base ->
            // 天气对天色的统一修正：阴雨压暗压灰、雾霾发白发黄、沙尘偏赭
            when (cond) {
                Condition.OVERCAST -> base.copy(
                    top = blend(base.top, c(96, 102, 108), 0.35f),
                    mid = blend(base.mid, c(132, 136, 140), 0.35f),
                    bottom = blend(base.bottom, c(170, 172, 174), 0.30f),
                    cloud = blend(base.cloud, c(150, 152, 156), 0.35f)
                )
                Condition.RAIN, Condition.THUNDER -> base.copy(
                    top = blend(base.top, c(52, 60, 68), 0.45f),
                    mid = blend(base.mid, c(84, 92, 100), 0.40f),
                    bottom = blend(base.bottom, c(126, 132, 138), 0.32f),
                    cloud = blend(base.cloud, c(110, 116, 124), 0.45f),
                    cloudShade = blend(base.cloudShade, c(58, 64, 72), 0.4f)
                )
                Condition.SNOW -> base.copy(
                    top = blend(base.top, c(150, 162, 176), 0.30f),
                    mid = blend(base.mid, c(190, 198, 208), 0.32f),
                    bottom = blend(base.bottom, c(224, 228, 234), 0.30f)
                )
                Condition.FOG -> base.copy(
                    top = blend(base.top, c(206, 210, 214), 0.42f),
                    mid = blend(base.mid, c(220, 222, 224), 0.50f),
                    bottom = blend(base.bottom, c(232, 234, 234), 0.55f),
                    cloud = blend(base.cloud, c(226, 228, 230), 0.5f)
                )
                Condition.HAZE -> base.copy(
                    top = blend(base.top, c(196, 190, 172), 0.40f),
                    mid = blend(base.mid, c(214, 206, 186), 0.45f),
                    bottom = blend(base.bottom, c(226, 220, 200), 0.42f)
                )
                Condition.SAND -> base.copy(
                    top = blend(base.top, c(196, 166, 122), 0.40f),
                    mid = blend(base.mid, c(214, 184, 138), 0.45f),
                    bottom = blend(base.bottom, c(228, 202, 158), 0.42f)
                )
                else -> base
            }
        }
    }

    private fun blend(a: Int, b: Int, f: Float): Int {
        val ar = Color.red(a); val ag = Color.green(a); val ab = Color.blue(a); val aa = Color.alpha(a)
        val br = Color.red(b); val bg = Color.green(b); val bb = Color.blue(b); val ba = Color.alpha(b)
        return Color.argb(
            (aa + (ba - aa) * f).toInt(),
            (ar + (br - ar) * f).toInt(),
            (ag + (bg - ag) * f).toInt(),
            (ab + (bb - ab) * f).toInt()
        )
    }

    // ------------------------------------------------------------------ 天空

    private fun drawSky(canvas: Canvas, w: Float, h: Float, p: Palette) {
        val shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(p.top, p.mid, p.bottom, p.bottom),
            floatArrayOf(0f, 0.48f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = shader
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        // 大气辉光：地平线附近一层柔光，避免天地硬切
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.72f, w * 0.85f,
            intArrayOf(alphaOf(p.glow, 70), alphaOf(p.glow, 18), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.30f, w, h, paint)
        paint.shader = null
    }

    private fun alphaOf(color: Int, a: Int): Int =
        Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))

    // ------------------------------------------------------------------ 日月

    private fun drawCelestial(
        canvas: Canvas, w: Float, h: Float, theme: String, p: Palette,
        hour: Int, night: Boolean, t: Float, cond: Condition
    ) {
        if (!p.bodyVisible) return
        val x = p.sunX * w
        val y = p.sunY * h
        val visible = cond != Condition.OVERCAST && cond != Condition.RAIN && cond != Condition.THUNDER
        val alpha = if (cond == Condition.FOG || cond == Condition.HAZE) 90 else 255
        if (!visible && theme == THEME_CLASSIC) return
        // 外层光晕
        val r = w * (if (theme == THEME_SUNRISE) 0.20f else 0.14f)
        paint.shader = RadialGradient(
            x, y, r,
            intArrayOf(alphaOf(p.sun, 110), alphaOf(p.sun, 34), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, r, paint)
        paint.shader = null
        // 本体：夜间为月，白天为日
        soft.style = Paint.Style.FILL
        if (night) {
            soft.color = alphaOf(p.moon, min(255, alpha))
            canvas.drawCircle(x, y, w * 0.036f, soft)
            soft.color = alphaOf(p.mid, 90)
            canvas.drawCircle(x - w * 0.010f, y - h * 0.006f, w * 0.011f, soft)
            canvas.drawCircle(x + w * 0.012f, y + h * 0.008f, w * 0.007f, soft)
        } else {
            soft.color = alphaOf(p.sun, alpha)
            canvas.drawCircle(x, y, w * 0.048f, soft)
            soft.color = Color.argb(200, 255, 255, 245)
            canvas.drawCircle(x, y, w * 0.040f, soft)
        }
    }

    // ------------------------------------------------------------------ 主题专属层

    private fun themedLayer(
        canvas: Canvas, w: Float, h: Float, theme: String, p: Palette,
        hour: Int, night: Boolean, t: Float, cond: Condition
    ) {
        when (theme) {
            THEME_NEBULA -> {
                drawNebula(canvas, w, h, p, night, t)
                if (cond != Condition.OVERCAST && cond != Condition.RAIN && cond != Condition.THUNDER) {
                    drawStarField(canvas, w, h, p, night, t)
                }
            }
            THEME_FLOW -> drawAurora(canvas, w, h, p, night, t, cond)
            THEME_DAWN -> if (!night) drawMistVeil(canvas, w, h, p, t)
            THEME_DUSK -> drawDuskSea(canvas, w, h, p, t, cond)
            THEME_SUNRISE -> if (!night) drawSunriseRays(canvas, w, h, p, t)
            else -> if (night) drawStarField(canvas, w, h, p, true, t)
        }
    }

    private fun drawStarField(canvas: Canvas, w: Float, h: Float, p: Palette, night: Boolean, t: Float) {
        val count = if (night) 300 else 90
        val list = buildStars(w, h, count)
        val baseAlpha = if (night) 255 else 110
        list.forEach { s ->
            val tw = 0.55f + 0.45f * sin(t * s.sp + s.ph)
            val a = (s.a * tw * (baseAlpha / 255f)).toInt().coerceIn(0, 255)
            soft.color = Color.argb(a, 255, 255, 250)
            canvas.drawCircle(s.x * w, s.y * h, s.r, soft)
        }
        // 亮星带十字光晕
        val rnd = java.util.Random(seedOf("bright${w.toInt()}").toLong())
        repeat(6) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h * 0.55f
            val r = 2.2f + rnd.nextFloat() * 2.2f
            soft.color = Color.argb(60, 255, 255, 255)
            canvas.drawCircle(x, y, r * 4.2f, soft)
            soft.color = Color.argb(220, 255, 255, 250)
            canvas.drawCircle(x, y, r, soft)
            soft.color = Color.argb(90, 255, 255, 255)
            canvas.drawLine(x - r * 3f, y, x + r * 3f, y, soft)
            canvas.drawLine(x, y - r * 3f, x, y + r * 3f, soft)
        }
    }

    private fun drawNebula(canvas: Canvas, w: Float, h: Float, p: Palette, night: Boolean, t: Float) {
        val colors = if (night) intArrayOf(
            Color.rgb(96, 72, 200), Color.rgb(52, 120, 196),
            Color.rgb(180, 72, 156), Color.rgb(40, 96, 150)
        ) else intArrayOf(
            Color.rgb(154, 138, 206), Color.rgb(126, 168, 212),
            Color.rgb(204, 152, 190), Color.rgb(140, 168, 204)
        )
        val rnd = java.util.Random(424211L)
        repeat(8) { i ->
            val cx = (0.08f + rnd.nextFloat() * 0.84f + sin(t * 0.03f + i) * 0.015f) * w
            val cy = (0.10f + rnd.nextFloat() * 0.50f + cos(t * 0.024f + i) * 0.012f) * h
            val rad = (0.16f + rnd.nextFloat() * 0.26f) * w
            val c = colors[i % colors.size]
            paint.shader = RadialGradient(
                cx, cy, rad,
                intArrayOf(alphaOf(c, if (night) 62 else 38), alphaOf(c, 20), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, rad, paint)
        }
        paint.shader = null
        // 尘埃带：两条斜向光带 + 内侧细亮线
        line.strokeWidth = h * 0.05f
        line.color = if (night) 0x24C6B6FF else 0x14C6D2FF
        canvas.drawLine(-w * 0.1f, h * 0.74f, w * 1.12f, h * 0.26f, line)
        line.strokeWidth = h * 0.014f
        line.color = if (night) 0x44E8DCFF else 0x28E8EEFF
        canvas.drawLine(w * 0.04f, h * 0.80f, w * 1.04f, h * 0.36f, line)
        line.strokeWidth = 1.2f
        line.color = if (night) 0x66FFFFFF else 0x33FFFFFF
        canvas.drawLine(w * 0.12f, h * 0.70f, w * 0.92f, h * 0.34f, line)
        // 星云核心高光
        paint.shader = RadialGradient(
            w * 0.64f, h * 0.32f, w * 0.24f,
            intArrayOf(alphaOf(p.accent, 44), Color.TRANSPARENT),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.64f, h * 0.32f, w * 0.24f, paint)
        paint.shader = null
        // 流星
        val cycle = t % 9f
        if (cycle < 1.4f) {
            val f = cycle / 1.4f
            val sx = w * (0.18f + f * 0.50f)
            val sy = h * (0.16f + f * 0.20f)
            line.strokeWidth = 2.4f
            line.color = Color.argb(((1f - f) * 210).toInt(), 224, 234, 255)
            canvas.drawLine(sx, sy, sx - w * 0.10f, sy - h * 0.055f, line)
        }
    }

    private fun drawAurora(canvas: Canvas, w: Float, h: Float, p: Palette, night: Boolean, t: Float, cond: Condition) {
        val strength = when (cond) {
            Condition.RAIN, Condition.THUNDER, Condition.SNOW, Condition.FOG, Condition.OVERCAST -> 0.45f
            Condition.CLOUDY -> 0.72f
            else -> 1f
        }
        repeat(3) { band ->
            val pts = Path()
            val yBase = h * (0.24f + band * 0.10f)
            val amp = h * (0.07f + band * 0.015f)
            val shift = t * (0.10f + band * 0.05f) + band * 1.7f
            pts.moveTo(-w * 0.1f, yBase + sin(shift) * amp)
            var x = -w * 0.1f
            while (x < w * 1.1f) {
                val nx = x + w * 0.10f
                val yy = yBase + sin(x / w * 4.2f + shift) * amp +
                    sin(x / w * 9.0f + shift * 1.6f) * amp * 0.35f
                val ny = yBase + sin(nx / w * 4.2f + shift) * amp +
                    sin(nx / w * 9.0f + shift * 1.6f) * amp * 0.35f
                pts.cubicTo(x + (nx - x) * 0.4f, yy, x + (nx - x) * 0.7f, ny, nx, ny)
                x = nx
            }
            val colors = when (band) {
                0 -> intArrayOf(0x00FFFFFF, 0x5538F0C0, 0x7720D8B0, 0x00FFFFFF)
                1 -> intArrayOf(0x00FFFFFF, 0x44A070FF, 0x668050E0, 0x00FFFFFF)
                else -> intArrayOf(0x00FFFFFF, 0x3330E8D8, 0x5530D8C8, 0x00FFFFFF)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = h * (0.055f + band * 0.02f)
            paint.shader = LinearGradient(
                -w * 0.1f, 0f, w * 1.1f, 0f,
                colors, null, Shader.TileMode.CLAMP
            )
            paint.alpha = (255 * strength).toInt()
            canvas.drawPath(pts, paint)
            paint.shader = null
            paint.alpha = 255
            paint.style = Paint.Style.FILL
        }
        // 极光帷幕下的冷光
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.28f, w * 0.7f,
            intArrayOf(0x2230F0C0, Color.TRANSPARENT),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, h * 0.28f, w * 0.7f, paint)
        paint.shader = null
    }

    private fun drawDuskSea(canvas: Canvas, w: Float, h: Float, p: Palette, t: Float, cond: Condition) {
        // 厚云海：三层大团云横铺，低对比、灰调，严格保持基准观感
        val base = listOf(0.52f to 0.20f, 0.62f to 0.34f, 0.72f to 0.50f)
        base.forEachIndexed { layer, (yFrac, alphaF) ->
            val rnd = java.util.Random(seedOf("dusk$layer").toLong())
            val drift = sin(t * (0.02f + layer * 0.006f)) * w * 0.02f
            repeat(16) { i ->
                val cx = (rnd.nextFloat() * 1.2f - 0.1f) * w + drift
                val cy = (yFrac + (rnd.nextFloat() - 0.5f) * 0.10f) * h
                val rx = w * (0.12f + rnd.nextFloat() * 0.16f)
                val ry = h * (0.030f + rnd.nextFloat() * 0.045f) * (1f + layer * 0.25f)
                val c = if (i % 3 == 0) p.cloudShade else p.cloud
                paint.shader = RadialGradient(
                    cx, cy, max(rx, ry),
                    intArrayOf(alphaOf(c, (alphaF * 255 * 0.55f).toInt()), alphaOf(c, (alphaF * 255 * 0.20f).toInt()), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP
                )
                rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
                canvas.drawOval(rect, paint)
            }
        }
        paint.shader = null
        // 云海下沿的灰雾，压住地平线
        paint.shader = LinearGradient(
            0f, h * 0.58f, 0f, h,
            intArrayOf(0x00FFFFFF, alphaOf(p.haze, 70), alphaOf(p.haze, 140)),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.58f, w, h, paint)
        paint.shader = null
        if (cond == Condition.FOG || cond == Condition.HAZE) {
            paint.color = alphaOf(p.haze, 120)
            canvas.drawRect(0f, 0f, w, h, paint)
        }
    }

    /**
     * 晨曦雾霭：整屏连续雾幕，不再画 4 条独立横带。
     * 之前按 0.52/0.62/0.72/0.82 四条 LinearGradient 矩形叠画，条带上下沿是硬边界，
     * 在灰雾底色上就是用户看到的“横向分割线”。现在用一层覆盖全屏的纵向渐变 +
     * 一层大半径径向柔光，边缘全部落在屏幕外，任何机型都不会出现条带。
     */
    private fun drawMistVeil(canvas: Canvas, w: Float, h: Float, p: Palette, t: Float) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(
                Color.TRANSPARENT,
                alphaOf(p.haze, 22),
                alphaOf(p.haze, 52),
                alphaOf(p.haze, 60),
                alphaOf(p.haze, 28),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.28f, 0.56f, 0.74f, 0.90f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val breathe = 0.5f + 0.5f * sin(t * 0.035f)
        val cx = w * (0.5f + 0.08f * sin(t * 0.02f))
        val cy = h * (0.64f + 0.03f * breathe)
        paint.shader = RadialGradient(
            cx, cy, w * 0.92f,
            intArrayOf(alphaOf(p.haze, (70 + 22 * breathe).toInt()), alphaOf(p.haze, 26), Color.TRANSPARENT),
            floatArrayOf(0f, 0.46f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, w * 0.92f, paint)
        paint.shader = null
    }

    private fun drawSunriseRays(canvas: Canvas, w: Float, h: Float, p: Palette, t: Float) {
        val cx = w * 0.5f
        val cy = h * 0.78f
        repeat(7) { i ->
            val angle = (-128f + i * 16f) * (Math.PI.toFloat() / 180f) + sin(t * 0.05f + i) * 0.02f
            val len = h * 1.1f
            val spread = 0.06f
            path.reset()
            path.moveTo(cx, cy)
            path.lineTo(cx + cos(angle - spread) * len, cy + sin(angle - spread) * len)
            path.lineTo(cx + cos(angle + spread) * len, cy + sin(angle + spread) * len)
            path.close()
            paint.color = alphaOf(p.accent, 26 + (i % 3) * 8)
            canvas.drawPath(path, paint)
        }
        paint.shader = RadialGradient(
            cx, cy, w * 0.5f,
            intArrayOf(alphaOf(p.accent, 90), Color.TRANSPARENT),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, w * 0.5f, paint)
        paint.shader = null
    }

    // ------------------------------------------------------------------ 云

    private fun drawClouds(
        canvas: Canvas, w: Float, h: Float, theme: String, p: Palette,
        hour: Int, night: Boolean, t: Float, cond: Condition
    ) {
        // 雾/霾/沙尘本身是一整片低对比灰面：再叠 7 层横向云带，就会被 8bit 色深
        // 放大成一条条水平分割线（用户反馈的“条带”）。这类天气只用下面
        // Condition.FOG/HAZE/SAND 分支的全屏连续雾幕，不画云带。
        if (cond == Condition.FOG || cond == Condition.HAZE || cond == Condition.SAND) return
        val density = when (cond) {
            Condition.SUNNY -> if (theme == THEME_CLASSIC) 5 else 2
            Condition.CLOUDY -> 8
            Condition.OVERCAST -> 13
            Condition.RAIN, Condition.THUNDER -> 12
            Condition.SNOW -> 11
            Condition.FOG -> 7
            Condition.HAZE -> 6
            Condition.SAND -> 7
        }
        val list = cloudPuffs(w, h, density)
        // 云层按层绘制：远层淡、近层实，带朝向太阳的镶边
        list.sortedBy { it.layer }.forEach { c ->
            val drift = sin(t * 0.02f + c.x / w * 3f) * w * 0.008f
            val x = c.x + drift
            val y = c.y + sin(t * 0.015f + c.y / h * 2f) * h * 0.004f
            val a = (c.a * when (c.layer) {
                0 -> 0.34f
                1 -> 0.58f
                else -> 0.82f
            } * 255).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                x - c.rx * 0.25f, y - c.ry * 0.35f, max(c.rx, c.ry) * 1.05f,
                intArrayOf(
                    Color.argb(min(255, a + 20), Color.red(p.cloudRim), Color.green(p.cloudRim), Color.blue(p.cloudRim)),
                    Color.argb(a, Color.red(p.cloud), Color.green(p.cloud), Color.blue(p.cloud)),
                    Color.argb((a * 0.45f).toInt(), Color.red(p.cloudShade), Color.green(p.cloudShade), Color.blue(p.cloudShade)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 0.75f, 1f), Shader.TileMode.CLAMP
            )
            rect.set(x - c.rx, y - c.ry, x + c.rx, y + c.ry)
            canvas.drawOval(rect, paint)
        }
        paint.shader = null
        if (theme == THEME_DUSK && cond == Condition.OVERCAST) {
            paint.color = alphaOf(p.cloud, 60)
            canvas.drawRect(0f, 0f, w, h, paint)
        }
    }

    // ------------------------------------------------------------------ 地面

    private fun drawGround(canvas: Canvas, w: Float, h: Float, theme: String, p: Palette, hour: Int, night: Boolean) {
        when (theme) {
            THEME_CLASSIC -> {
                // 三层远山，墨色渐深
                repeat(3) { layer ->
                    val baseY = h * (0.80f + layer * 0.055f)
                    path.reset()
                    path.moveTo(-w * 0.05f, baseY)
                    var x = -w * 0.05f
                    val rnd = java.util.Random(seedOf("hill$layer").toLong())
                    while (x < w * 1.05f) {
                        val nx = x + w * (0.10f + rnd.nextFloat() * 0.10f)
                        val peak = baseY - h * (0.03f + rnd.nextFloat() * 0.05f) * (1f - layer * 0.2f)
                        path.quadTo((x + nx) / 2f, peak, nx, baseY + (rnd.nextFloat() - 0.5f) * h * 0.01f)
                        x = nx
                    }
                    path.lineTo(w * 1.05f, h + 2f)
                    path.lineTo(-w * 0.05f, h + 2f)
                    path.close()
                    paint.color = blend(p.ground, if (night) Color.rgb(4, 8, 12) else Color.rgb(70, 84, 90), 0.55f - layer * 0.12f)
                    paint.alpha = (150 + layer * 30).coerceAtMost(230)
                    canvas.drawPath(path, paint)
                    paint.alpha = 255
                }
            }
            THEME_DUSK -> {
                paint.shader = LinearGradient(
                    0f, h * 0.86f, 0f, h,
                    intArrayOf(Color.TRANSPARENT, alphaOf(p.ground, 120)),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, h * 0.86f, w, h, paint)
                paint.shader = null
            }
            THEME_DAWN, THEME_SUNRISE -> {
                paint.shader = LinearGradient(
                    0f, h * 0.84f, 0f, h,
                    intArrayOf(Color.TRANSPARENT, alphaOf(p.ground, if (night) 160 else 110)),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, h * 0.84f, w, h, paint)
                paint.shader = null
            }
            else -> Unit
        }
    }

    // ------------------------------------------------------------------ 降水

    /**
     * 厂商级收口细节（v2.8.0）：
     * 各厂商天气 App 的「高级感」主要不在配色，而在几处统一的光学细节——
     * 低角度太阳的扇形光束、地平线辉光、云底压暗、雨天地面水花。
     * 这里对除暮霭外的主题统一补上；暮霭保持用户指定的灰调厚云基准，不参与。
     */
    private fun drawVendorPolish(
        canvas: Canvas, w: Float, h: Float, theme: String, p: Palette,
        hour: Int, night: Boolean, t: Float, cond: Condition
    ) {
        if (theme == THEME_DUSK) return

        // 1) 低角度光束：太阳在地平线附近时才有，晴天最明显
        val lowSun = !night && (hour in 6..8 || hour in 16..18) && p.bodyVisible
        if (lowSun && (cond == Condition.SUNNY || cond == Condition.CLOUDY)) {
            val cx = p.sunX * w
            val cy = p.sunY * h
            val rays = 9
            repeat(rays) { i ->
                val ang = (-0.9f + i * 1.8f / (rays - 1)) + sin(t * 0.03f + i) * 0.01f
                path.reset()
                path.moveTo(cx, cy)
                val len = h * 1.35f
                path.lineTo(cx + sin(ang) * len, cy + cos(ang) * len)
                path.lineTo(cx + sin(ang + 0.045f) * len, cy + cos(ang + 0.045f) * len)
                path.close()
                paint.shader = LinearGradient(
                    cx, cy, cx + sin(ang) * len, cy + cos(ang) * len,
                    intArrayOf(alphaOf(p.sun, 60), alphaOf(p.sun, 14), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, paint)
            }
            paint.shader = null
        }

        // 2) 地平线辉光：贴近地面的窄带亮部，让天空有「厚度」
        if (!night) {
            paint.shader = LinearGradient(
                0f, h * 0.52f, 0f, h * 0.78f,
                intArrayOf(Color.TRANSPARENT, alphaOf(p.glow, 42), Color.TRANSPARENT),
                floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, h * 0.52f, w, h * 0.78f, paint)
            paint.shader = null
        }

        // 3) 云底压暗 + 顶部微光：只当前三主题有云时，强调体积感
        if (cond == Condition.CLOUDY || cond == Condition.OVERCAST) {
            // 旧实现是一条实心矩形，上下沿就是雾天最明显的两条横带。
            // 改成上下透明的纵向渐变，只保留云底压暗的观感，不留硬边。
            paint.shader = LinearGradient(
                0f, h * 0.06f, 0f, h * 0.28f,
                intArrayOf(Color.TRANSPARENT, alphaOf(p.cloudShade, 42), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, h * 0.06f, w, h * 0.28f, paint)
            paint.shader = null
        }

        // 4) 雨天地面水花：底部一圈小椭圆涟漪，随时间扩散
        if (cond == Condition.RAIN || cond == Condition.THUNDER) {
            repeat(26) { i ->
                val seed = i * 71
                val x = (seed % 100) / 100f * w
                val phase = ((seed % 29) / 29f + t * 0.16f) % 1f
                val y = h * (0.90f + (seed % 7) / 7f * 0.07f)
                val radius = w * (0.006f + phase * 0.014f)
                line.strokeWidth = 1.1f
                line.color = Color.argb(((1f - phase) * 90).toInt().coerceIn(0, 255), 220, 232, 244)
                canvas.drawOval(x - radius, y - radius * 0.32f, x + radius, y + radius * 0.32f, line)
            }
        }
    }

    private fun drawPrecipitation(
        canvas: Canvas, w: Float, h: Float, theme: String, p: Palette, t: Float, cond: Condition
    ) {
        when (cond) {
            Condition.RAIN, Condition.THUNDER -> {
                val count = if (cond == Condition.THUNDER) 150 else 110
                line.strokeWidth = 1.6f
                repeat(count) { i ->
                    val seed = i * 37
                    val x0 = (seed % 100) / 100f * w
                    val speed = 0.35f + ((seed / 100) % 10) / 10f * 0.5f
                    val phase = ((seed % 17) / 17f + t * speed) % 1f
                    val y = phase * h * 1.2f - h * 0.1f
                    val len = h * (0.030f + ((seed % 7) / 7f) * 0.035f)
                    val slant = w * 0.012f
                    line.color = Color.argb(70 + (i % 5) * 14, 198, 214, 232)
                    canvas.drawLine(x0 + slant * phase, y, x0 + slant * phase - slant, y + len, line)
                }
                if (cond == Condition.THUNDER) {
                    // 闪电：按时间片偶发，同帧照亮全屏
                    val window = t % 7f
                    if (window < 0.22f) {
                        val a = ((0.22f - window) / 0.22f * 150).toInt()
                        paint.color = Color.argb(a, 235, 240, 255)
                        canvas.drawRect(0f, 0f, w, h, paint)
                        // 折线电弧
                        path.reset()
                        var x = w * 0.62f
                        var y = 0f
                        path.moveTo(x, y)
                        val rnd = java.util.Random(9917L)
                        while (y < h * 0.62f) {
                            y += h * (0.05f + rnd.nextFloat() * 0.08f)
                            x += (rnd.nextFloat() - 0.5f) * w * 0.10f
                            path.lineTo(x, y)
                        }
                        line.strokeWidth = 2.6f
                        line.color = Color.argb(230, 240, 246, 255)
                        canvas.drawPath(path, line)
                    }
                }
            }
            Condition.SNOW -> {
                repeat(120) { i ->
                    val seed = i * 53
                    val x0 = (seed % 100) / 100f * w
                    val speed = 0.10f + ((seed / 100) % 10) / 10f * 0.18f
                    val phase = ((seed % 23) / 23f + t * speed) % 1f
                    val y = phase * h
                    val sway = sin(t * 0.6f + i) * w * 0.012f
                    soft.color = Color.argb(150 + (i % 4) * 25, 255, 255, 255)
                    canvas.drawCircle(x0 + sway, y, 1.3f + (i % 3) * 0.8f, soft)
                }
            }
            Condition.FOG, Condition.HAZE, Condition.SAND -> {
                val tint = when (cond) {
                    Condition.HAZE -> Color.argb(120, 214, 206, 186)
                    Condition.SAND -> Color.argb(130, 214, 186, 142)
                    else -> Color.argb(110, 226, 230, 232)
                }
                // 整屏纵向透明度渐变在 8bit 合成下一定会出现横向断层；雾天改为
                // 单一纯色底 + 完全重叠的径向雾团，纵向没有任何分段，肉眼不再有横带。
                paint.shader = null
                paint.color = Color.argb(38, Color.red(tint), Color.green(tint), Color.blue(tint))
                canvas.drawRect(0f, 0f, w, h, paint)
                // 14 枚圆心/半径全部错开的柔雾团。旧实现按 (i%3, i/3) 排成三行，
                // 三行圆心固定，叠出来就是三条水平“带”。现在用固定种子随机分布，
                // 上下左右都互相咬合，没有任何一行能被看成分割线。
                val rnd = java.util.Random((cond.ordinal * 733L) + 20261115L)
                repeat(14) { i ->
                    val cx = w * (rnd.nextFloat() * 1.06f - 0.03f) + sin(t * 0.03f + i * 1.7f) * w * 0.04f
                    val cy = h * (rnd.nextFloat() * 1.02f - 0.01f) + sin(t * 0.025f + i) * h * 0.025f
                    val r = w * (0.40f + rnd.nextFloat() * 0.55f)
                    paint.shader = RadialGradient(
                        cx, cy, r,
                        intArrayOf(
                            Color.argb(58, Color.red(tint), Color.green(tint), Color.blue(tint)),
                            Color.argb(20, Color.red(tint), Color.green(tint), Color.blue(tint)),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, w, h, paint)
                }
                paint.shader = null
                // dither：低透明噪点，专门压掉大面积同色渐变的色阶带
                val dots = java.util.Random((cond.ordinal * 97 + 7).toLong())
                repeat((w * h / 900f).toInt().coerceIn(240, 900)) {
                    val x = dots.nextFloat() * w
                    val y = dots.nextFloat() * h
                    val white = dots.nextBoolean()
                    paint.color = if (white) Color.WHITE else Color.BLACK
                    paint.alpha = 4 + dots.nextInt(9)
                    canvas.drawCircle(x, y, 0.7f + dots.nextFloat() * 1.4f, paint)
                }
                paint.alpha = 255
            }
            else -> Unit
        }
    }

    // ------------------------------------------------------------------ 调色收口

    private fun drawGrade(
        canvas: Canvas, w: Float, h: Float, theme: String, p: Palette, night: Boolean, cond: Condition
    ) {
        // 雾/霾/沙尘本身是低对比灰面，再叠四段纵向 alpha 渐变会把 8bit 色阶放大成
        // 一条条横带。这里整屏只用同一档纯色压暗，不做任何 y 方向分段。
        if (cond == Condition.FOG || cond == Condition.HAZE || cond == Condition.SAND) {
            paint.shader = null
            paint.color = Color.argb(if (night) 44 else 32, 0, 0, 0)
            canvas.drawRect(0f, 0f, w, h, paint)
            return
        }
        // 顶部压暗保证状态栏可读，底部压暗托住卡片
        val topA = if (theme == THEME_DUSK) 30 else 52
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.argb(topA, 0, 0, 0), Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(84, 0, 0, 0)),
            floatArrayOf(0f, 0.16f, 0.70f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        // 玻璃感：左上冷光、右下暖影，极轻
        paint.shader = RadialGradient(
            w * 0.12f, h * 0.06f, w * 0.55f,
            intArrayOf(Color.argb(28, 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        if (cond == Condition.FOG || cond == Condition.HAZE || cond == Condition.SAND) {
            paint.color = Color.argb(46, Color.red(p.haze), Color.green(p.haze), Color.blue(p.haze))
            canvas.drawRect(0f, 0f, w, h, paint)
        }
        if (night && (theme == THEME_NEBULA || theme == THEME_FLOW)) {
            paint.color = Color.argb(18, 10, 12, 24)
            canvas.drawRect(0f, 0f, w, h, paint)
        }
    }
}
