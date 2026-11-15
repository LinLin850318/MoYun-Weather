package com.moyun.weather.dlam.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.Log
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.render.meizuSceneCandidates
import com.moyun.weather.dlam.render.pickVivoMask
import com.moyun.weather.dlam.ui.theme.ThemeController
import kotlin.random.Random

/**
 * 小组件背景渲染（v2.2.0 重写）。
 *
 * 取代"仅渐变色"的旧方案，按「实际组件像素尺寸 × 主题 × 天气 × 昼夜」逐卡合成：
 *  1. 主题底图：经典=实景素材、暮霭=实景素材、流光/晨曦/星云=主题渐变天空；
 *  2. 云层叠加：从云端天气卡素材中取云层，按组件实际比例 centerCrop 后半透明叠加，
 *     使 2x2 / 2x4 / 4x4 等不同尺寸都有独立的云层构图，而不是同一张图拉伸；
 *  3. 天气粒子：雨丝 / 雪点 / 沙尘按天气静态绘制（RemoteViews 无需动画即可体现天气）；
 *  4. 底部压暗 + 主题辉光，保证小组件文字可读。
 */
object WidgetBackground {

    /** 新版：交给独立计数的分层场景引擎；失败时回退旧合成。 */
    fun compose(context: Context, text: String, isNight: Boolean, minW: Int, minH: Int): Bitmap? {
        val mode = runCatching { MoyunApp.prefs.widgetCardMode }
            .getOrDefault(com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_VENDOR)
        val style = runCatching { MoyunApp.prefs.dynamicBgStyle }.getOrDefault("coloros17")
        // 用户显式选择“动态天空”时优先走历史动态天色引擎；
        // 只有默认的“跟随主题”才使用随包厂商整卡资源。
        if (mode == com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_SKY) {
            val sky = WidgetSceneEngine.compose(context, text, isNight, minW, minH) ?: return null
            return roundCorners(sky, 20f * context.resources.displayMetrics.density)
        }
        if (mode == com.moyun.weather.dlam.data.PrefsManager.WIGET_CARD_VENDOR ||
            style == "coloros17" || style == "oppo") {
            // 厂商卡片：直接取随包厂商整卡素材（圆形/圆角与厂商原版一致），
            // 不再在自研引擎上"仿"一遍厂商卡。
            return vendorCardBitmap(context, text, isNight, minW, minH)
        }
        // 自研实时天色：按真实天气 + 当前小时 + 昼夜 + 主题出图
        // 输出按卡片圆角裁切，四角透明，叠在桌面上是"透明卡片 + 实时天色"，不是一块实色矩形。
        val sky = WidgetSceneEngine.compose(context, text, isNight, minW, minH) ?: return null
        return roundCorners(sky, 20f * context.resources.displayMetrics.density)
    }

    /** 把厂商整卡 drawable 解成位图，并按真实卡片圆角裁切，四角透明、露出桌面。 */
    private fun vendorCardBitmap(context: Context, text: String, isNight: Boolean, minW: Int, minH: Int): Bitmap? =
        runCatching {
            val density = context.resources.displayMetrics.density
            val w = (minW * density).toInt().coerceIn(160, 900)
            val h = (minH * density).toInt().coerceIn(160, 1000)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val drawable = androidx.core.content.ContextCompat.getDrawable(
                context, cardBgResSized(text, isNight, minW, minH))
                ?: return@runCatching null
            drawable.setBounds(0, 0, w, h)
            drawable.draw(c)
            // 厂商整卡素材本身是直角矩形；统一按卡片圆角裁切，四角透明露出桌面。
            roundCorners(bmp, 20f * density)
        }.getOrNull()

    private fun roundCorners(src: Bitmap, radius: Float): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0x00000000
        p.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        val r = android.graphics.RectF(0f, 0f, out.width.toFloat(), out.height.toFloat())
        val path = android.graphics.Path().apply {
            addRoundRect(r, radius, radius, android.graphics.Path.Direction.CW)
        }
        val inv = android.graphics.Path().apply {
            addRect(r, android.graphics.Path.Direction.CW); op(path, android.graphics.Path.Op.INTERSECT)
        }
        // 裁掉圆角外的四个角
        val outside = android.graphics.Path().apply {
            addRect(r, android.graphics.Path.Direction.CW); op(path, android.graphics.Path.Op.DIFFERENCE)
        }
        c.drawPath(outside, p)
        p.xfermode = null
        if (src !== out) src.recycle()
        return out
    }

    private fun composeLegacy(context: Context, text: String, isNight: Boolean, minW: Int, minH: Int): Bitmap? {
        val density = context.resources.displayMetrics.density
        // RemoteViews 对大位图很敏感：超过约 1.4MB 时部分机型会直接不显示或黑块。
        // 统一压到安全尺寸并用 RGB_565，既保证清晰度又避免宿主拒绝加载。
        val rawW = (minW * density).toInt()
        val rawH = (minH * density).toInt()
        val limitW = 720
        val limitH = 960
        val scale = minOf(1f, limitW.toFloat() / rawW.coerceAtLeast(1),
            1f, limitH.toFloat() / rawH.coerceAtLeast(1))
        val w = (rawW * scale).toInt().coerceIn(200, limitW)
        val h = (rawH * scale).toInt().coerceIn(200, limitH)
        val theme = runCatching { MoyunApp.prefs.theme }.getOrDefault("classic")
        val p = ThemeController.current()
        return runCatching {
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
            val c = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            // 1) 主题天空（渐变兜底，保证任何情况下不透明、不透壁纸）
            paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                intArrayOf(p.bgTop, p.bgBottom), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.shader = null

            // 2) 主题实景底图（经典 / 暮霭）
            val cond = conditionKey(text)
            val base = when (theme) {
                "classic" -> decodeFirst(context, meizuSceneCandidates(
                    cond, if (isNight) "night" else "day", false, false))
                "dusk" -> decodeFirst(context, listOf(pickVivoMask(
                    cond, if (isNight) "night" else "day", false, false)))
                else -> null
            }
            base?.let {
                drawCenterCrop(c, it, w, h, paint, alpha = 255)
                it.recycle()
            }

            // 3) 云层叠加：使用随包的云层贴图，而不是再合成一张完整卡片
            //    （旧实现把整张天气卡当背景，导致小组件出现"卡中卡"与文字重影）
            val cloud = decodeXiaomiCloud(context, text, isNight)
            cloud?.let {
                drawCenterCrop(c, it, w, h, paint, alpha = if (base == null) 150 else 90)
                it.recycle()
            }

            // 4) 主题辉光 + 底部压暗
            paint.shader = android.graphics.RadialGradient(
                w * 0.78f, h * 0.16f, w * 0.9f,
                intArrayOf(withAlpha(p.accentColor, 66), 0x00000000),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.shader = LinearGradient(0f, h * 0.55f, 0f, h.toFloat(),
                intArrayOf(0x00000000, 0x66000000), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, h * 0.55f, w.toFloat(), h.toFloat(), paint)
            paint.shader = null

            // 5) 天气粒子（静态版：雨丝 / 雪点 / 沙尘）
            drawParticles(c, text, w.toFloat(), h.toFloat(), paint)
            out
        }.onFailure { Log.w("WidgetBg", "compose failed: ${it.message}") }.getOrNull()
    }

    fun composeInto(
        context: Context,
        views: android.widget.RemoteViews,
        viewId: Int,
        text: String,
        isNight: Boolean,
        minW: Int,
        minH: Int
    ) {
        val bmp = compose(context, text, isNight, minW, minH)
        if (bmp != null) {
            runCatching { views.setImageViewBitmap(viewId, bmp) }
        } else {
            runCatching { views.setImageViewResource(viewId, cardBgResSized(text, isNight, minW, minH)) }
        }
    }

    /** 按天气/昼夜取随包云层贴图；失败返回 null，背景仍由渐变兜底。 */
    private fun decodeXiaomiCloud(context: Context, text: String, isNight: Boolean): Bitmap? {
        val key = when {
            text.contains("雷") -> "overcast"
            text.contains("雨") -> "rain"
            text.contains("雪") -> "snow"
            text.contains("沙") || text.contains("尘") -> "sand"
            text.contains("雾") || text.contains("霾") -> "fog"
            text.contains("阴") -> "overcast"
            else -> "cloud"
        }
        val variant = if (isNight) "dark" else "light"
        return runCatching {
            context.assets.open("themes/xiaomi/${key}_$variant.webp").use {
                BitmapFactory.decodeStream(it)
            }
        }.getOrNull()
    }

    private fun conditionKey(text: String): String = when {
        text.contains("雷") -> "thunder_rain"
        text.contains("雹") -> "heavy_rain"
        text.contains("大雨") || text.contains("暴雨") || text.contains("中雨") -> "heavy_rain"
        text.contains("雨") -> "light_rain"
        text.contains("暴雪") || text.contains("大雪") -> "heavy_snow"
        text.contains("雪") || text.contains("霜") -> "light_snow"
        text.contains("雾") -> "fog"
        text.contains("霾") || text.contains("烟") -> "haze"
        text.contains("沙") || text.contains("尘") -> "dust"
        text.contains("阴") -> "overcast"
        text.contains("云") -> "cloudy"
        else -> "sunny"
    }

    private fun decodeFirst(context: Context, paths: List<String>): Bitmap? {
        for (p in paths) {
            val b = runCatching {
                context.assets.open(p).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (b != null) return b
        }
        return null
    }

    private fun drawCenterCrop(c: Canvas, bmp: Bitmap, w: Int, h: Int, paint: Paint, alpha: Int) {
        val scale = maxOf(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val left = (w - dw) / 2f
        val top = (h - dh) / 2f
        paint.alpha = alpha
        c.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height),
            RectF(left, top, left + dw, top + dh), paint)
        paint.alpha = 255
    }

    private fun drawParticles(c: Canvas, text: String, w: Float, h: Float, paint: Paint) {
        val rnd = Random(7)
        when {
            text.contains("雷") || text.contains("雨") -> {
                paint.color = 0x55FFFFFF
                paint.strokeWidth = 1.6f
                repeat(26) {
                    val x = rnd.nextFloat() * w
                    val y = rnd.nextFloat() * h
                    val len = 12f + rnd.nextFloat() * 18f
                    c.drawLine(x, y, x - len * 0.26f, y + len, paint)
                }
            }
            text.contains("雪") -> {
                paint.color = 0xCCFFFFFF.toInt()
                repeat(30) {
                    val x = rnd.nextFloat() * w
                    val y = rnd.nextFloat() * h
                    c.drawCircle(x, y, 1.4f + rnd.nextFloat() * 2.4f, paint)
                }
            }
            text.contains("沙") || text.contains("尘") || text.contains("风") -> {
                paint.color = 0x66FFE9C9
                repeat(22) {
                    c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, 1f + rnd.nextFloat() * 2f, paint)
                }
            }
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
}
