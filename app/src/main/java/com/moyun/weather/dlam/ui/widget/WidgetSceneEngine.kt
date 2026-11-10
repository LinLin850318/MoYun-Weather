package com.moyun.weather.dlam.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.render.meizuSceneCandidates
import com.moyun.weather.dlam.render.pickVivoMask
import java.util.Random

/**
 * 小组件场景渲染引擎（自研，独立计数）。
 *
 * 与"只铺一层颜色渐变"的旧实现不同，本引擎按 [WidgetSceneTable] 的 1500 组场景参数，
 * 逐层合成：天空渐层 → 主题实景底图 → 多层云 → 降水粒子 → 玻璃高光 → 辉光/暗角。
 * 每层尺寸与透明度都随组件宽高比与昼夜变化，避免 2x1 / 4x4 共用一张图。
 */
object WidgetSceneEngine {

    private const val MAX_W = 720
    private const val MAX_H = 960

    fun compose(
        context: Context,
        text: String,
        isNight: Boolean,
        minW: Int,
        minH: Int,
    ): Bitmap? = runCatching {
        val density = context.resources.displayMetrics.density
        val rawW = (minW * density).toInt().coerceAtLeast(1)
        val rawH = (minH * density).toInt().coerceAtLeast(1)
        val scale = minOf(
            1f,
            MAX_W.toFloat() / rawW,
            MAX_H.toFloat() / rawH,
        )
        val w = (rawW * scale).toInt().coerceIn(120, MAX_W)
        val h = (rawH * scale).toInt().coerceIn(120, MAX_H)

        val theme = runCatching { MoyunApp.prefs.theme }.getOrDefault("classic")
        val weather = conditionKey(text)
        val span = guessSpan(rawW, rawH)
        val scene = WidgetSceneTable.find(theme, weather, span.first, span.second, isNight)

        // 时段细分：黎明/黄昏用暖色霞光，正午提亮，避免小组件背景一天不变
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val golden = hour in 5..7 || hour in 17..19
        // v2.7.0：小组件背景直接由主界面同一套大气引擎出图：
        // 主题、真实天气、当前小时、昼夜全部参与，早/晚/雨/雪/雾各有对应天色，
        // 不再是固定场景表 + 渐变。分享卡也复用这条路径，保证三处画面一致。
        runCatching {
            return@runCatching com.moyun.weather.dlam.render.SkyAtmosphereRenderer.renderToBitmap(
                w, h, theme, text, hour, isNight
            )
        }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // 自研天气画布：天空、日月、程序云、地平线、降水、雾带、雷电、暗角全部绘制，
        // 不存在"只剩渐变"的路径；主题底图仅作为低透明度材质叠加。
        WidgetWeatherPainter.draw(canvas, scene, w, h, paint,
            seed = weather.hashCode() * 31 + span.first * 7 + span.second * 13 +
                if (isNight) 101 else 0)
        drawThemeBase(context, canvas, theme, weather, isNight, w, h, paint, scene)
        drawCloudTexture(context, canvas, scene, w, h, paint)
        drawGlassSheen(canvas, scene, w, h, paint)
        if (golden) {
            // 霞光时段叠加一层暖金侧光，让同一场景在清晨/傍晚与正午明显不同
            paint.shader = RadialGradient(
                w * (if (hour < 12) 0.8f else 0.2f), h * 0.22f, w * 0.9f,
                intArrayOf(0x40FFD9A0, 0x00FFD9A0), floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.shader = null
        }
        bitmap
    }.getOrElse {
        // 任何异常都必须回到"完整天气画面"，绝不返回 null 让上层退回纯渐变
        runCatching {
            val w = (minW * context.resources.displayMetrics.density).toInt().coerceIn(120, MAX_W)
            val h = (minH * context.resources.displayMetrics.density).toInt().coerceIn(120, MAX_H)
            val scene = WidgetSceneTable.find(
                runCatching { MoyunApp.prefs.theme }.getOrDefault("classic"),
                conditionKey(text), 2, 2, isNight
            )
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
            WidgetWeatherPainter.draw(Canvas(bmp), scene, w, h,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG), 7)
            bmp
        }.getOrNull()
    }

    // ---------------------------------------------------------------- 天空

    private fun drawSky(canvas: Canvas, scene: WidgetScene, w: Int, h: Int, paint: Paint) {
        // 三段渐变：天空顶部色 → 底部色，颜色带顺序为 (顶0,底0,顶1,底1,顶2,底2)
        paint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(
                scene.skyTop[0] or 0xFF000000.toInt(),
                scene.skyBottom[0] or 0xFF000000.toInt(),
                scene.skyTop[1] or 0xFF000000.toInt(),
                scene.skyBottom[1] or 0xFF000000.toInt(),
                scene.skyTop[2] or 0xFF000000.toInt(),
                scene.skyBottom[2] or 0xFF000000.toInt(),
            ),
            floatArrayOf(0f, 0.18f, 0.34f, 0.62f, 0.8f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
    }

    // ------------------------------------------------------------ 主题底图

    private fun drawThemeBase(
        context: Context,
        canvas: Canvas,
        theme: String,
        weather: String,
        isNight: Boolean,
        w: Int,
        h: Int,
        paint: Paint,
        scene: WidgetScene,
    ): Boolean {
        val candidates = when (theme) {
            "classic" -> meizuSceneCandidates(
                weather, if (isNight) "night" else "day", false, false)
            "dusk" -> listOf(pickVivoMask(weather, if (isNight) "night" else "day", false, false))
            // 流光/星云/晨曦：直接以随包的真实天气云图为整卡底图（全屏 cover），
            // 不再用天空渐变充当背景。
            else -> listOf(
                "themes/xiaomi/${scene.cloudKey}_${if (isNight) "dark" else "light"}.webp",
                "themes/xiaomi/${scene.cloudKey}_${if (isNight) "light" else "dark"}.webp",
                "themes/xiaomi/cloud_${if (isNight) "dark" else "light"}.webp",
            )
        }
        val bitmap = decodeFirst(context, candidates) ?: return false
        drawCenterCrop(canvas, bitmap, w, h, paint, 255)
        bitmap.recycle()
        return true
    }

    /** 只叠加云层贴图纹理（低透明度），主体云形由 WidgetWeatherPainter 负责。 */
    private fun drawCloudTexture(
        context: Context,
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
    ) {
        val suffixes = if (scene.night) listOf("dark", "light") else listOf("light", "dark")
        for (suffix in suffixes) {
            val bitmap = decodeAsset(context, "themes/xiaomi/${scene.cloudKey}_$suffix.webp")
            if (bitmap != null) {
                val src = Rect(0, 0, bitmap.width, (bitmap.height * 0.6f).toInt())
                drawCenterCrop(canvas, bitmap, w, h, paint, 46, src)
                bitmap.recycle()
                break
            }
        }
    }

    // ---------------------------------------------------------------- 云层

    private fun drawClouds(
        context: Context,
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
    ) {
        val key = scene.cloudKey
        val suffixes = if (scene.night) listOf("dark", "light") else listOf("light", "dark")
        var drawn = false
        for (suffix in suffixes) {
            val bitmap = decodeAsset(context, "themes/xiaomi/${key}_$suffix.webp")
            if (bitmap != null) {
                // 上半区叠加：云层不覆盖整张卡片，避免"卡中卡"
                val rect = Rect(0, 0, bitmap.width, (bitmap.height * 0.62f).toInt())
                drawCenterCrop(canvas, bitmap, w, h, paint, scene.cloudAlpha, rect)
                bitmap.recycle()
                drawn = true
                break
            }
        }
        if (!drawn) {
            // 无素材时用轻量程序云补位，保持层次而不是纯色
            drawProceduralClouds(canvas, scene, w, h, paint)
        }
    }

    private fun drawProceduralClouds(
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
    ) {
        val random = Random(scene.weather.hashCode().toLong() + if (scene.night) 7 else 3)
        val baseAlpha = if (scene.night) 46 else 62
        repeat(7) { index ->
            val cx = w * (0.1f + random.nextFloat() * 0.85f)
            val cy = h * (0.12f + random.nextFloat() * 0.42f)
            val rx = w * (0.16f + random.nextFloat() * 0.26f)
            val ry = rx * (0.34f + random.nextFloat() * 0.2f)
            paint.color = Color.argb(
                (baseAlpha * (0.6f + index * 0.05f)).toInt().coerceIn(20, 120),
                235, 240, 250,
            )
            canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), paint)
        }
        paint.color = Color.WHITE
    }

    // ---------------------------------------------------------------- 粒子

    private fun drawParticles(canvas: Canvas, scene: WidgetScene, w: Int, h: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (scene.rainAmount > 0f) {
            val rng = Random(scene.weather.hashCode().toLong() + 11)
            val count = (scene.rainAmount * 90).toInt()
            paint.color = Color.argb((150 * scene.rainAmount + 40).toInt(), 205, 222, 240)
            paint.strokeWidth = 1.4f
            repeat(count) {
                val x = rng.nextFloat() * w
                val y = rng.nextFloat() * h
                val len = 8f + rng.nextFloat() * 12f
                canvas.drawLine(x, y, x + len * 0.16f, y + len, paint)
            }
        }
        if (scene.snowAmount > 0f) {
            val rng = Random(scene.weather.hashCode().toLong() + 13)
            val count = (scene.snowAmount * 70).toInt()
            paint.color = Color.argb(210, 255, 255, 255)
            repeat(count) {
                val x = rng.nextFloat() * w
                val y = rng.nextFloat() * h
                val r = 1.4f + rng.nextFloat() * 2.2f
                canvas.drawCircle(x, y, r, paint)
            }
        }
        if (scene.sandAmount > 0f) {
            val rng = Random(scene.weather.hashCode().toLong() + 17)
            val count = (scene.sandAmount * 60).toInt()
            paint.color = Color.argb((120 * scene.sandAmount).toInt(), 214, 178, 120)
            repeat(count) {
                val x = rng.nextFloat() * w
                val y = rng.nextFloat() * h
                canvas.drawCircle(x, y, 1.2f + rng.nextFloat() * 1.8f, paint)
            }
        }
    }

    // ------------------------------------------------------------ 玻璃高光

    private fun drawGlassSheen(canvas: Canvas, scene: WidgetScene, w: Int, h: Int, paint: Paint) {
        val path = Path()
        val wf = w.toFloat()
        val hf = h.toFloat()
        path.moveTo(0f, hf * 0.02f)
        path.lineTo(wf * 0.72f, 0f)
        path.lineTo(wf * 0.38f, hf)
        path.lineTo(0f, hf)
        path.close()
        paint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(Color.argb(38, 255, 255, 255), Color.argb(0, 255, 255, 255)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawPath(path, paint)
        paint.shader = null
    }

    private fun drawGlowAndVignette(
        canvas: Canvas,
        scene: WidgetScene,
        w: Int,
        h: Int,
        paint: Paint,
    ) {
        paint.shader = RadialGradient(
            w * 0.78f, h * 0.16f, w * 0.85f,
            intArrayOf(Color.argb((80 * scene.glow).toInt(), 255, 246, 220),
                Color.argb(0, 255, 246, 220)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.46f, maxOf(w, h) * 0.86f,
            intArrayOf(Color.argb(0, 0, 0, 0), Color.argb((scene.vignette * 255).toInt(), 0, 0, 0)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = Color.WHITE
    }

    // ---------------------------------------------------------------- 工具

    private fun guessSpan(w: Int, h: Int): Pair<Int, Int> {
        val ratio = w.toFloat() / h.coerceAtLeast(1)
        return when {
            ratio >= 2.6f -> 4 to 1
            ratio >= 1.6f -> 4 to 2
            ratio >= 1.15f -> 2 to 1
            ratio >= 0.85f -> 2 to 2
            ratio >= 0.45f -> 2 to 4
            else -> 4 to 4
        }
    }

    private fun decodeFirst(context: Context, candidates: List<String>): Bitmap? {
        for (path in candidates) {
            decodeAsset(context, path)?.let { return it }
        }
        return null
    }

    private fun decodeAsset(context: Context, path: String): Bitmap? = runCatching {
        context.assets.open(path).use { input ->
            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeStream(input, null, options)
        }
    }.getOrNull()

    private fun drawCenterCrop(
        canvas: Canvas,
        bitmap: Bitmap,
        w: Int,
        h: Int,
        paint: Paint,
        alpha: Int,
        src: Rect? = null,
    ) {
        val source = src ?: Rect(0, 0, bitmap.width, bitmap.height)
        val scale = maxOf(w.toFloat() / source.width(), h.toFloat() / source.height())
        val dw = (source.width() * scale).toInt()
        val dh = (source.height() * scale).toInt()
        val left = (w - dw) / 2
        val top = (h - dh) / 2
        paint.alpha = alpha.coerceIn(0, 255)
        canvas.drawBitmap(bitmap, source, Rect(left, top, left + dw, top + dh), paint)
        paint.alpha = 255
    }

    fun conditionKey(text: String): String {
        val value = text.trim()
        return when {
            value.contains("雷") -> "thunder"
            value.contains("暴雨") -> "storm"
            value.contains("大雨") -> "heavy_rain"
            value.contains("中雨") -> "moderate_rain"
            value.contains("雨夹雪") -> "sleet"
            value.contains("冻雨") -> "freezing_rain"
            value.contains("雨") -> "light_rain"
            value.contains("暴雪") -> "blizzard"
            value.contains("大雪") -> "heavy_snow"
            value.contains("中雪") -> "moderate_snow"
            value.contains("雪") -> "light_snow"
            value.contains("沙尘") -> "sandstorm"
            value.contains("扬沙") -> "dust"
            value.contains("雾") -> "fog"
            value.contains("霾") -> "haze"
            value.contains("阴") -> "overcast"
            value.contains("多云") -> "partly"
            value.contains("晴") -> "sunny"
            else -> "cloudy"
        }
    }
}
