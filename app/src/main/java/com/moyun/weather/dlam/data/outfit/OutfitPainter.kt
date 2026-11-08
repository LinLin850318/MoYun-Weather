package com.moyun.weather.dlam.data.outfit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 智能穿搭图像生成器（纯代码绘制，不依赖外部图片素材）。
 *
 * 输入：天气现象、温度、风力、降水、昼夜、月份（季节）、纬度（位置）；
 * 输出：与该条件匹配的穿搭示意图 —— 上装厚度、下装、鞋、帽子/围巾/雨具等逐层绘制，
 * 配色随季节与天气变化，画面始终包含背景天气元素（雨/雪/太阳/云）。
 */
object OutfitPainter {

    data class Input(
        val condition: String,
        val tempC: Int,
        val windLevel: Int,
        val rainy: Boolean,
        val snowy: Boolean,
        val night: Boolean,
        val month: Int,
        val latitude: Double,
    )

    fun render(context: Context, input: Input, widthPx: Int, heightPx: Int): Bitmap {
        val w = max(320, widthPx)
        val h = max(220, heightPx)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val season = seasonOf(input.month, input.latitude)
        drawSceneBackdrop(c, paint, input, w, h)
        val palette = paletteOf(input.tempC, season, input.night)

        // 人物按高度自适应，居中偏左；右侧留出文字区（由调用方叠加）
        val figureH = h * 0.74f
        val cx = w * 0.34f
        val feetY = h * 0.92f
        val headR = figureH * 0.09f
        val headCy = feetY - figureH + headR

        drawLegs(c, paint, palette, cx, headCy, headR, feetY, figureH)
        drawTorso(c, paint, palette, input, cx, headCy, headR, feetY, figureH)
        drawHead(c, paint, palette, input, cx, headCy, headR, season)
        drawAccessories(c, paint, palette, input, cx, headCy, headR, feetY, figureH)
        drawAdviceChips(c, paint, palette, input, w, h)
        return bmp
    }

    // ---------------------------------------------------------------- 背景

    private fun drawSceneBackdrop(c: Canvas, p: Paint, input: Input, w: Int, h: Int) {
        val top = if (input.night) Color.rgb(24, 34, 56) else Color.rgb(148, 190, 224)
        val bottom = if (input.night) Color.rgb(52, 64, 88) else Color.rgb(228, 236, 240)
        p.shader = android.graphics.LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(top, bottom), null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        if (!input.night && input.condition !in setOf("overcast", "rain", "snow")) {
            p.color = Color.argb(70, 255, 244, 210)
            c.drawCircle(w * 0.82f, h * 0.18f, h * 0.12f, p)
            p.color = Color.argb(230, 255, 250, 226)
            c.drawCircle(w * 0.82f, h * 0.18f, h * 0.07f, p)
        }
        // 云
        p.color = Color.argb(if (input.night) 90 else 130, 250, 250, 252)
        repeat(3) { i ->
            val cw = w * (0.16f + i * 0.05f)
            val ch = cw * 0.35f
            val x = w * (0.08f + i * 0.28f)
            val y = h * (0.12f + (i % 2) * 0.06f)
            c.drawOval(RectF(x - cw, y - ch, x + cw, y + ch), p)
        }
        // 降水
        if (input.rainy) {
            p.color = Color.argb(120, 205, 222, 240)
            p.strokeWidth = 2f
            repeat(60) {
                val x = (it * 37 % w).toFloat()
                val y = (it * 53 % (h - 40)).toFloat()
                c.drawLine(x, y, x - 3f, y + 12f, p)
            }
        }
        if (input.snowy) {
            p.color = Color.argb(220, 255, 255, 255)
            repeat(50) {
                c.drawCircle((it * 41 % w).toFloat(), (it * 59 % (h - 30)).toFloat(), 2.4f, p)
            }
        }
    }

    // ---------------------------------------------------------------- 人物

    private fun drawLegs(
        c: Canvas, p: Paint, pal: Palette, cx: Float, headCy: Float,
        headR: Float, feetY: Float, figureH: Float,
    ) {
        val hipY = feetY - figureH * 0.42f
        val legW = figureH * 0.075f
        p.color = pal.pants
        c.drawRoundRect(RectF(cx - legW * 2.2f, hipY, cx - legW * 0.3f, feetY - figureH * 0.06f),
            legW, legW, p)
        c.drawRoundRect(RectF(cx + legW * 0.3f, hipY, cx + legW * 2.2f, feetY - figureH * 0.06f),
            legW, legW, p)
        // 鞋
        p.color = pal.shoes
        c.drawRoundRect(RectF(cx - legW * 2.5f, feetY - figureH * 0.06f,
            cx - legW * 0.1f, feetY), legW * 0.8f, legW * 0.8f, p)
        c.drawRoundRect(RectF(cx + legW * 0.1f, feetY - figureH * 0.06f,
            cx + legW * 2.5f, feetY), legW * 0.8f, legW * 0.8f, p)
    }

    private fun drawTorso(
        c: Canvas, p: Paint, pal: Palette, input: Input, cx: Float, headCy: Float,
        headR: Float, feetY: Float, figureH: Float,
    ) {
        val shoulderY = headCy + headR * 1.35f
        val hemY = feetY - figureH * 0.38f
        val halfW = figureH * (if (input.tempC < 5) 0.20f else 0.175f)
        val path = Path()
        path.moveTo(cx - halfW, shoulderY + headR * 0.2f)
        path.quadTo(cx - halfW * 1.05f, shoulderY + (hemY - shoulderY) * 0.5f,
            cx - halfW * 0.9f, hemY)
        path.lineTo(cx + halfW * 0.9f, hemY)
        path.quadTo(cx + halfW * 1.05f, shoulderY + (hemY - shoulderY) * 0.5f,
            cx + halfW, shoulderY + headR * 0.2f)
        path.close()
        p.color = pal.coat
        c.drawPath(path, p)
        // 门襟与高光，表现衣物层次
        p.color = pal.coatShadow
        c.drawRect(cx - halfW * 0.08f, shoulderY + headR * 0.2f, cx + halfW * 0.08f, hemY, p)
        p.color = Color.argb(70, 255, 255, 255)
        c.drawRoundRect(RectF(cx - halfW * 0.85f, shoulderY + headR * 0.4f,
            cx - halfW * 0.35f, hemY - figureH * 0.06f), halfW * 0.2f, halfW * 0.2f, p)
        // 厚外套加领子
        if (input.tempC < 12) {
            p.color = pal.coatShadow
            c.drawRoundRect(RectF(cx - halfW * 0.55f, shoulderY, cx + halfW * 0.55f,
                shoulderY + headR * 0.55f), headR * 0.5f, headR * 0.5f, p)
        }
    }

    private fun drawHead(
        c: Canvas, p: Paint, pal: Palette, input: Input, cx: Float,
        headCy: Float, headR: Float, season: Season,
    ) {
        p.color = pal.skin
        c.drawCircle(cx, headCy, headR, p)
        // 头发/帽子
        p.color = pal.hair
        val hair = Path()
        hair.addArc(RectF(cx - headR, headCy - headR, cx + headR, headCy + headR * 0.6f),
            180f, 180f)
        hair.close()
        c.drawPath(hair, p)
        if (input.tempC < 8) {
            p.color = pal.hat
            c.drawRoundRect(RectF(cx - headR * 1.05f, headCy - headR * 1.25f,
                cx + headR * 1.05f, headCy - headR * 0.55f),
                headR * 0.35f, headR * 0.35f, p)
        }
        // 表情：极简五官，避免像贴图
        p.color = Color.rgb(48, 46, 44)
        c.drawCircle(cx - headR * 0.32f, headCy - headR * 0.05f, headR * 0.075f, p)
        c.drawCircle(cx + headR * 0.32f, headCy - headR * 0.05f, headR * 0.075f, p)
        p.strokeWidth = headR * 0.09f
        p.style = Paint.Style.STROKE
        c.drawArc(RectF(cx - headR * 0.28f, headCy + headR * 0.05f,
            cx + headR * 0.28f, headCy + headR * 0.4f), 15f, 150f, false, p)
        p.style = Paint.Style.FILL
    }

    private fun drawAccessories(
        c: Canvas, p: Paint, pal: Palette, input: Input, cx: Float,
        headCy: Float, headR: Float, feetY: Float, figureH: Float,
    ) {
        // 围巾
        if (input.tempC < 10) {
            p.color = pal.scarf
            c.drawRoundRect(RectF(cx - headR * 1.0f, headCy + headR * 0.85f,
                cx + headR * 1.0f, headCy + headR * 1.5f), headR * 0.3f, headR * 0.3f, p)
            c.drawRoundRect(RectF(cx + headR * 0.35f, headCy + headR * 1.4f,
                cx + headR * 0.85f, headCy + headR * 2.8f), headR * 0.22f, headR * 0.22f, p)
        }
        // 手套
        if (input.tempC < 3) {
            p.color = pal.scarf
            c.drawCircle(cx - figureH * 0.19f, feetY - figureH * 0.4f, headR * 0.24f, p)
            c.drawCircle(cx + figureH * 0.19f, feetY - figureH * 0.4f, headR * 0.24f, p)
        }
        // 雨伞（降水时撑在人物上方）
        if (input.rainy || input.snowy) {
            p.color = pal.umbrella
            val umb = Path()
            umb.moveTo(cx - headR * 1.9f, headCy - headR * 1.55f)
            umb.quadTo(cx, headCy - headR * 2.6f, cx + headR * 1.9f, headCy - headR * 1.55f)
            umb.close()
            c.drawPath(umb, p)
            p.color = pal.shoes
            p.strokeWidth = headR * 0.12f
            c.drawLine(cx, headCy - headR * 1.6f, cx, headCy + headR * 2.2f, p)
            // 伞面高光
            p.color = Color.argb(60, 255, 255, 255)
            c.drawArc(RectF(cx - headR * 1.5f, headCy - headR * 2.3f,
                cx + headR * 0.6f, headCy - headR * 1.3f), 200f, 70f, true, p)
        }
        // 冷天耳罩/暖天墨镜
        if (input.tempC >= 26 && !input.night) {
            p.color = Color.argb(210, 40, 44, 52)
            c.drawRoundRect(RectF(cx - headR * 0.85f, headCy - headR * 0.28f,
                cx + headR * 0.85f, headCy + headR * 0.12f), headR * 0.2f, headR * 0.2f, p)
        }
    }

    private fun drawAdviceChips(
        c: Canvas, p: Paint, pal: Palette, input: Input, w: Int, h: Int,
    ) {
        // 右侧三枚状态点：温度 / 风 / 降水，作为画面信息注脚
        val r = h * 0.028f
        val x = w * 0.74f
        var y = h * 0.42f
        val items = listOf(
            Color.rgb(255, 176, 96) to "${input.tempC}°C",
            Color.rgb(120, 196, 236) to "风 ${input.windLevel} 级",
            Color.rgb(140, 160, 210) to if (input.rainy) "带伞" else if (input.snowy) "防滑" else "无需雨具",
        )
        for ((color, label) in items) {
            p.color = color
            c.drawCircle(x, y, r, p)
            p.color = Color.argb(220, 60, 68, 82)
            p.textSize = h * 0.045f
            c.drawText(label, x + r * 1.8f, y + p.textSize * 0.35f, p)
            y += r * 3.2f
        }
    }

    // ---------------------------------------------------------------- 配色

    /**
     * 成套穿搭图：主图 + 外套 / 下装 / 鞋 / 配件四张单品卡。
     * 与主图同一套调色板，按天气与季节决定材质与配色，供 AI 卡片横向滑动查看。
     */
    fun renderSet(context: Context, input: Input, mainW: Int, mainH: Int): List<Pair<String, Bitmap>> {
        val main = render(context, input, mainW, mainH)
        val itemH = (mainH * 0.46f).toInt().coerceAtLeast(110)
        val itemW = (itemH * 0.82f).toInt()
        return listOf(
            "今日穿搭" to main,
            "外套" to renderItem(context, input, "coat", itemW, itemH),
            "下装" to renderItem(context, input, "pants", itemW, itemH),
            "鞋" to renderItem(context, input, "shoes", itemW, itemH),
            "配件" to renderItem(context, input, "acc", itemW, itemH)
        )
    }

    fun renderItem(context: Context, input: Input, kind: String, widthPx: Int, heightPx: Int): Bitmap {
        val w = max(96, widthPx)
        val h = max(96, heightPx)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val season = seasonOf(input.month, input.latitude)
        val palette = paletteOf(input.tempC, season, input.night)
        val dark = input.night

        // 卡片底：半透明玻璃，避免与主图割裂
        p.color = if (dark) Color.argb(210, 24, 32, 46) else Color.argb(220, 250, 252, 255)
        val r = h * 0.14f
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, p)
        p.color = if (dark) Color.argb(28, 255, 255, 255) else Color.argb(18, 20, 40, 60)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.2f
        c.drawRoundRect(RectF(1f, 1f, w - 1f, h - 1f), r, r, p)
        p.style = Paint.Style.FILL

        val cx = w * 0.5f
        val top = h * 0.14f
        val bottom = h * 0.74f
        when (kind) {
            "coat" -> {
                p.color = palette.coat
                val path = Path().apply {
                    moveTo(cx, top); lineTo(cx + w * 0.26f, top + h * 0.10f)
                    lineTo(cx + w * 0.30f, bottom); lineTo(cx - w * 0.30f, bottom)
                    lineTo(cx - w * 0.26f, top + h * 0.10f); close()
                }
                c.drawPath(path, p)
                p.color = palette.coatShadow
                c.drawRect(cx - w * 0.03f, top + h * 0.10f, cx + w * 0.03f, bottom, p)
                if (input.tempC <= 12) {
                    p.color = palette.scarf
                    c.drawRoundRect(RectF(cx - w * 0.12f, top + h * 0.02f, cx + w * 0.12f, top + h * 0.12f), 8f, 8f, p)
                }
            }
            "pants" -> {
                p.color = palette.pants
                c.drawRoundRect(RectF(cx - w * 0.22f, top + h * 0.05f, cx - w * 0.02f, bottom), 10f, 10f, p)
                c.drawRoundRect(RectF(cx + w * 0.02f, top + h * 0.05f, cx + w * 0.22f, bottom), 10f, 10f, p)
            }
            "shoes" -> {
                p.color = palette.shoes
                c.drawRoundRect(RectF(cx - w * 0.26f, bottom - h * 0.20f, cx - w * 0.02f, bottom), 14f, 14f, p)
                c.drawRoundRect(RectF(cx + w * 0.02f, bottom - h * 0.20f, cx + w * 0.26f, bottom), 14f, 14f, p)
                p.color = Color.argb(60, 0, 0, 0)
                c.drawRect(cx - w * 0.26f, bottom - h * 0.04f, cx - w * 0.02f, bottom, p)
                c.drawRect(cx + w * 0.02f, bottom - h * 0.04f, cx + w * 0.26f, bottom, p)
            }
            else -> {
                if (input.rainy) {
                    p.color = palette.umbrella
                    c.drawArc(RectF(cx - w * 0.30f, top + h * 0.05f, cx + w * 0.30f, top + h * 0.55f), 180f, 180f, true, p)
                    p.color = palette.coatShadow
                    c.drawRect(cx - w * 0.012f, top + h * 0.32f, cx + w * 0.012f, bottom, p)
                } else if (input.tempC <= 10) {
                    p.color = palette.scarf
                    c.drawArc(RectF(cx - w * 0.24f, top + h * 0.1f, cx + w * 0.24f, top + h * 0.6f), 200f, 140f, true, p)
                } else {
                    p.color = palette.hat
                    c.drawCircle(cx, top + h * 0.24f, w * 0.18f, p)
                    p.color = palette.coatShadow
                    c.drawRect(cx - w * 0.30f, top + h * 0.24f, cx + w * 0.30f, top + h * 0.30f, p)
                }
            }
        }

        // 单品名
        val label = when (kind) {
            "coat" -> "外套"; "pants" -> "下装"; "shoes" -> "鞋"; else -> if (input.rainy) "雨具" else "配件"
        }
        p.color = if (dark) Color.argb(235, 240, 246, 255) else Color.argb(230, 30, 44, 60)
        p.textSize = h * 0.11f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText(label, cx, h * 0.91f, p)
        return bmp
    }

    private data class Palette(
        val coat: Int,
        val coatShadow: Int,
        val pants: Int,
        val shoes: Int,
        val skin: Int,
        val hair: Int,
        val hat: Int,
        val scarf: Int,
        val umbrella: Int,
    )

    private enum class Season { WINTER, SPRING, SUMMER, AUTUMN }

    private fun seasonOf(month: Int, latitude: Double): Season {
        val m = month.coerceIn(1, 12)
        val northern = latitude >= 0
        val idx = when (m) {
            12, 1, 2 -> 0
            3, 4, 5 -> 1
            6, 7, 8 -> 2
            else -> 3
        }
        val s = if (northern) idx else (idx + 2) % 4
        return Season.values()[s]
    }

    private fun paletteOf(temp: Int, season: Season, night: Boolean): Palette {
        val dim = if (night) -18 else 0
        val coatBase = when {
            temp <= 0 -> Color.rgb(92, 112, 146)
            temp <= 10 -> Color.rgb(126, 148, 176)
            temp <= 18 -> Color.rgb(168, 176, 150)
            temp <= 26 -> Color.rgb(196, 178, 138)
            else -> Color.rgb(214, 188, 150)
        }
        val coat = adjust(coatBase, dim)
        val pants = adjust(when (season) {
            Season.WINTER -> Color.rgb(58, 66, 82)
            Season.SPRING -> Color.rgb(96, 104, 118)
            Season.SUMMER -> Color.rgb(180, 190, 200)
            Season.AUTUMN -> Color.rgb(110, 92, 76)
        }, dim)
        return Palette(
            coat = coat,
            coatShadow = darker(coat, 0.72f),
            pants = pants,
            shoes = adjust(Color.rgb(52, 48, 46), dim),
            skin = adjust(Color.rgb(238, 206, 178), dim / 3),
            hair = adjust(Color.rgb(46, 38, 34), dim / 2),
            hat = adjust(Color.rgb(198, 92, 84), dim),
            scarf = adjust(Color.rgb(224, 168, 92), dim),
            umbrella = adjust(Color.rgb(84, 156, 200), dim),
        )
    }

    private fun adjust(color: Int, delta: Int): Int {
        fun ch(v: Int) = (v + delta).coerceIn(0, 255)
        return Color.rgb(ch(Color.red(color)), ch(Color.green(color)), ch(Color.blue(color)))
    }

    private fun darker(color: Int, k: Float): Int = Color.rgb(
        (Color.red(color) * k).roundToInt().coerceIn(0, 255),
        (Color.green(color) * k).roundToInt().coerceIn(0, 255),
        (Color.blue(color) * k).roundToInt().coerceIn(0, 255),
    )

    /** 供卡片直接取用的穿搭文字（与图片同一套判据，避免图文不一致）。 */
    fun describe(input: Input): String = when {
        input.snowy && input.tempC <= 0 -> "羽绒服 + 保暖裤 + 防滑靴，帽子围巾手套全上"
        input.snowy -> "厚外套 + 毛衣 + 防水鞋，注意路面湿滑"
        input.rainy && input.tempC >= 22 -> "短袖 + 速干裤，随身带伞，鞋选透气防滑"
        input.rainy -> "薄外套 + 长裤 + 雨靴，带伞并注意防风"
        input.tempC <= 0 -> "羽绒服 + 加绒裤 + 雪地靴，围巾手套不可少"
        input.tempC <= 8 -> "厚大衣 + 毛衣 + 长裤，早晚加围巾"
        input.tempC <= 16 -> "夹克 + 卫衣 + 长裤，随身薄外套"
        input.tempC <= 24 -> "长袖或薄针织，单层即可"
        input.tempC <= 30 -> "短袖 + 轻薄长裤，注意防晒"
        else -> "短袖短裤 + 遮阳帽，大量补水"
    }.let { base ->
        if (input.windLevel >= 6) "$base；风力较大，外层选防风材质" else base
    }
}
