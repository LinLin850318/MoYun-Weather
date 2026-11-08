package com.moyun.weather.dlam.ui.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * 小组件天气画面绘制器（自研，独立实现）。
 *
 * 目标：任何天气、任何尺寸、任何主题都必须"有天气"，不能退化成一张纯色渐变。
 * 绘制顺序：天空底色 → 太阳/月亮 → 多层程序云 → 远山/地平线 → 降水粒子 →
 * 雾/霾带 → 雷电 → 玻璃高光与暗角。所有元素由天气、昼夜、尺寸与随机种子决定，
 * 同一组件每次刷新构图稳定，不同尺寸构图不同。
 */
object WidgetWeatherPainter {

    fun draw(
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
        seed: Int,
    ) {
        val random = Random(seed)
        drawSky(canvas, scene, w, h, paint)
        drawCelestial(canvas, scene, w, h, paint)
        drawCloudBanks(canvas, scene, w, h, paint, random)
        drawHorizon(canvas, scene, w, h, paint, random)
        drawPrecipitation(canvas, scene, w, h, paint, random)
        drawFogBands(canvas, scene, w, h, paint, random)
        drawLightning(canvas, scene, w, h, paint)
        drawVignette(canvas, scene, w, h, paint)
    }

    private fun drawSky(canvas: Canvas, scene: WidgetScene, w: Int, h: Int, paint: Paint) {
        // 天空只是"底"，其上是云、日月、地平线与粒子；不使用单色铺满。
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(
                opaque(scene.skyTop), blend(scene.skyTop, scene.skyBottom, 0.42f),
                blend(scene.skyTop, scene.skyBottom, 0.78f), opaque(scene.skyBottom),
            ),
            floatArrayOf(0f, 0.38f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        // 抖动：打散大面积天空的色带，避免小组件出现横向分层
        val rnd = Random(20261108)
        repeat((w * h / 900).coerceIn(120, 900)) {
            paint.color = Color.argb(if (rnd.nextBoolean()) 7 else 4, 255, 255, 255)
            canvas.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, paint)
        }
        paint.color = Color.WHITE
    }

    private fun drawCelestial(canvas: Canvas, scene: WidgetScene, w: Int, h: Int, paint: Paint) {
        val weather = scene.weather
        if (weather in setOf("overcast", "light_rain", "moderate_rain", "heavy_rain",
                "storm", "thunder", "fog", "haze", "sandstorm", "dust", "blizzard")) return
        val night = scene.night
        val cx = w * (if (night) 0.22f else 0.78f)
        val cy = h * (if (night) 0.2f else 0.24f)
        val radius = min(w, h) * (if (night) 0.10f else 0.14f)
        if (night) {
            paint.shader = RadialGradient(
                cx, cy, radius * 2.6f,
                intArrayOf(Color.argb(90, 210, 224, 255), Color.argb(0, 210, 224, 255)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, radius * 2.6f, paint)
            paint.shader = null
            paint.color = Color.argb(235, 226, 234, 250)
            canvas.drawCircle(cx, cy, radius, paint)
            // 月牙：用天空色挖出一块，形成弯月而不是圆盘
            paint.color = opaque(scene.skyTop)
            canvas.drawCircle(cx + radius * 0.45f, cy - radius * 0.3f, radius * 0.95f, paint)
        } else {
            paint.shader = RadialGradient(
                cx, cy, radius * 3.2f,
                intArrayOf(Color.argb(160, 255, 246, 214), Color.argb(0, 255, 236, 190)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, radius * 3.2f, paint)
            paint.shader = null
            paint.color = Color.argb(245, 255, 250, 232)
            canvas.drawCircle(cx, cy, radius, paint)
        }
    }

    private fun drawCloudBanks(
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
        random: Random,
    ) {
        val cloudy = scene.weather !in setOf("sunny", "meteor", "aurora")
        val layers = if (cloudy) 3 else 1
        val baseCount = if (cloudy) 9 else 4
        paint.color = Color.WHITE
        for (layer in 0 until layers) {
            val alpha = when (layer) {
                0 -> if (cloudy) 150 else 90
                1 -> if (scene.night) 96 else 120
                else -> 80
            }
            val cy = h * (0.18f + layer * 0.16f)
            val scale = 1f - layer * 0.18f
            repeat(baseCount) {
                val rx = w * (0.16f + random.nextFloat() * 0.22f) * scale
                val ry = rx * (0.26f + random.nextFloat() * 0.18f)
                val cx = w * (random.nextFloat() * 1.2f - 0.1f)
                paint.color = Color.argb(
                    alpha,
                    if (scene.night) 232 else 245,
                    if (scene.night) 238 else 248,
                    255,
                )
                canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), paint)
                // 云底阴影：同一椭圆下移一层，形成体积感
                paint.color = Color.argb(alpha / 3, 120, 132, 148)
                canvas.drawOval(RectF(cx - rx * 0.86f, cy + ry * 0.25f,
                    cx + rx * 0.86f, cy + ry * 1.15f), paint)
            }
        }
    }

    private fun drawHorizon(
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
        random: Random,
    ) {
        // 远山/地平线：低矮起伏，给画面稳定的"地"参照
        val horizonY = h * 0.82f
        val path = Path()
        path.moveTo(0f, h.toFloat())
        path.lineTo(0f, horizonY)
        var x = 0f
        while (x <= w.toFloat()) {
            val peak = horizonY - (random.nextFloat() * h * 0.08f)
            path.lineTo(x, peak)
            x += w / 6f
        }
        path.lineTo(w.toFloat(), h.toFloat())
        path.close()
        paint.color = Color.argb(if (scene.night) 150 else 110, 48, 62, 78)
        canvas.drawPath(path, paint)
    }

    private fun drawPrecipitation(
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
        random: Random,
    ) {
        if (scene.rainAmount > 0f) {
            paint.color = Color.argb((120 + 110 * scene.rainAmount).toInt(), 200, 220, 240)
            paint.strokeWidth = max(1.2f, w * 0.004f)
            val count = (scene.rainAmount * 110).toInt()
            repeat(count) {
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h * 0.92f
                val len = h * (0.03f + random.nextFloat() * 0.06f)
                canvas.drawLine(x, y, x - len * 0.28f, y + len, paint)
            }
        }
        if (scene.snowAmount > 0f) {
            val count = (scene.snowAmount * 90).toInt()
            repeat(count) {
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h * 0.94f
                val r = max(1.3f, min(w, h) * (0.006f + random.nextFloat() * 0.012f))
                paint.color = Color.argb(225, 255, 255, 255)
                canvas.drawCircle(x, y, r, paint)
            }
        }
        if (scene.sandAmount > 0f) {
            val count = (scene.sandAmount * 70).toInt()
            repeat(count) {
                paint.color = Color.argb((90 + 100 * scene.sandAmount).toInt(), 214, 182, 128)
                canvas.drawCircle(random.nextFloat() * w, random.nextFloat() * h,
                    max(1f, w * 0.003f), paint)
            }
        }
    }

    private fun drawFogBands(
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
        random: Random,
    ) {
        val foggy = scene.weather in setOf("fog", "haze", "mist", "smoke", "blizzard", "heavy_snow")
        if (!foggy) return
        repeat(4) { band ->
            val cy = h * (0.35f + band * 0.15f)
            val ry = h * (0.05f + random.nextFloat() * 0.06f)
            paint.color = Color.argb(40 + band * 8, 230, 234, 240)
            canvas.drawOval(RectF(-w * 0.1f, cy - ry, w * 1.1f, cy + ry), paint)
        }
    }

    private fun drawLightning(canvas: Canvas, scene: WidgetScene, w: Int, h: Int, paint: Paint) {
        if (scene.weather !in setOf("thunder", "storm")) return
        paint.color = Color.argb(230, 255, 252, 224)
        paint.strokeWidth = max(2f, w * 0.008f)
        val path = Path()
        var x = w * 0.62f
        path.moveTo(x, h * 0.06f)
        val steps = 6
        for (i in 1..steps) {
            x += (if (i % 2 == 0) -1 else 1) * w * 0.035f
            path.lineTo(x, h * (0.06f + i * 0.055f))
        }
        canvas.drawPath(path, paint)
    }

    private fun drawVignette(canvas: Canvas, scene: WidgetScene, w: Int, h: Int, paint: Paint) {
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.45f, max(w, h) * 0.9f,
            intArrayOf(Color.argb(0, 0, 0, 0), Color.argb((scene.vignette * 200).toInt(), 0, 0, 0)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = Color.WHITE
    }

    private fun opaque(rgb: IntArray): Int = Color.rgb(rgb[0], rgb[1], rgb[2])

    private fun blend(a: IntArray, b: IntArray, t: Float): Int {
        val r = (a[0] + (b[0] - a[0]) * t).toInt().coerceIn(0, 255)
        val g = (a[1] + (b[1] - a[1]) * t).toInt().coerceIn(0, 255)
        val bl = (a[2] + (b[2] - a[2]) * t).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
    }
}
