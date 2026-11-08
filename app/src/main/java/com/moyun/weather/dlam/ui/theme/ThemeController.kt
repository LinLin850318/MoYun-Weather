package com.moyun.weather.dlam.ui.theme

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.WindowManager
import android.widget.RadioButton
import androidx.core.graphics.ColorUtils
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.PrefsManager

data class Palette(
    val key: String,
    val bgTop: Int,
    val bgBottom: Int,
    val gradientOrientation: GradientDrawable.Orientation,
    val cardColor: Int,
    val cardStroke: Int,
    val cardStrokeWidthPx: Int,
    val cardRadiusDp: Float,
    val cardElevationDp: Float,
    val textColor: Int,
    val subTextColor: Int,
    val accentColor: Int,
    val lightStatusBarIcons: Boolean,
    val navColor: Int,
    val dividerColor: Int,
    val bigIconBg: Int,
    val bigIconTint: Int?,
    val chipColor: Int
) {
    val cardAlpha: Float get() = Color.alpha(cardColor) / 255f
}

object ThemeController {

    /**
     * 经典皮肤（v2.0.0）：深蓝渐变，白字半透明玻璃卡。
     * 配色沿用原 oppo palette（bgTop #1a2a4a → bgBottom #2a4a6a）。
     */
    val classic = Palette(
        key = PrefsManager.THEME_CLASSIC,
        bgTop = 0xFF1a2a4a.toInt(),
        bgBottom = 0xFF2a4a6a.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TL_BR,
        cardColor = 0x28FFFFFF,
        cardStroke = 0x1FFFFFFF,
        cardStrokeWidthPx = 1,
        cardRadiusDp = 20f,
        cardElevationDp = 0f,
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xCCFFFFFF.toInt(),
        accentColor = 0xFFFFFFFF.toInt(),
        lightStatusBarIcons = false,
        navColor = 0x33FFFFFF,
        dividerColor = 0x22FFFFFF,
        bigIconBg = 0x22FFFFFF,
        bigIconTint = null,
        chipColor = 0x22FFFFFF
    )

    val notif = Palette(
        key = PrefsManager.THEME_NOTIF,
        bgTop = 0xFF0E0F13.toInt(),
        bgBottom = 0xFF14161C.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TOP_BOTTOM,
        cardColor = 0xFF1C1E24.toInt(),
        cardStroke = 0xFF2A2D33.toInt(),
        cardStrokeWidthPx = 1,
        cardRadiusDp = 16f,
        cardElevationDp = 0f,
        textColor = 0xFFF2F3F5.toInt(),
        subTextColor = 0xFF9BA0A8.toInt(),
        accentColor = 0xFF7AB8FF.toInt(),
        lightStatusBarIcons = false,
        navColor = 0xFF1C1E24.toInt(),
        dividerColor = 0xFF2A2D33.toInt(),
        bigIconBg = 0x00000000,
        bigIconTint = 0xFF7AB8FF.toInt(),
        chipColor = 0xFF262930.toInt()
    )

    val biliPai = Palette(
        key = PrefsManager.THEME_BILIPAI,
        bgTop = 0xFFF7F8FA.toInt(),
        bgBottom = 0xFFEAF0FB.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TOP_BOTTOM,
        cardColor = 0xFFFFFFFF.toInt(),
        cardStroke = 0x14000000,
        cardStrokeWidthPx = 1,
        cardRadiusDp = 20f,
        cardElevationDp = 3f,
        textColor = 0xFF1E2327.toInt(),
        subTextColor = 0xFF8A9099.toInt(),
        accentColor = 0xFFFB7299.toInt(),
        lightStatusBarIcons = true,
        navColor = 0xF2FFFFFF.toInt(),
        dividerColor = 0x14000000,
        bigIconBg = 0x1AFB7299,
        bigIconTint = 0xFFFB7299.toInt(),
        chipColor = 0xFFFFF0F5.toInt()
    )

    /**
     * 星云皮肤（v2.0.0）：深蓝极光，白磨砂卡、24dp 大圆角。
     * 配色沿用原 coloros palette（bgTop #0066FF → bgBottom #4DA3FF）。
     */
    val nebula = Palette(
        key = PrefsManager.THEME_NEBULA,
        bgTop = 0xFF0066FF.toInt(),
        bgBottom = 0xFF4DA3FF.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TOP_BOTTOM,
        cardColor = 0x2EFFFFFF,
        cardStroke = 0x4DFFFFFF,
        cardStrokeWidthPx = 1,
        cardRadiusDp = 24f,
        cardElevationDp = 0f,
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xD9FFFFFF.toInt(),
        accentColor = 0xFFFFFFFF.toInt(),
        lightStatusBarIcons = false,
        navColor = 0x5CFFFFFF,
        dividerColor = 0x38FFFFFF,
        bigIconBg = 0x26FFFFFF,
        bigIconTint = null,
        chipColor = 0x33FFFFFF
    )

    /** 流光皮肤（v2.0.0）：青紫极光渐变，引用 FlowTheme.palette。 */
    val flow: Palette get() = FlowTheme.palette

    /** 晨曦皮肤（v2.0.0）：暖金日出，引用 DawnTheme.palette。 */
    val dawn: Palette get() = DawnTheme.palette

    /** 暮霭皮肤（v2.0.0）：紫橙暮色，引用 DuskTheme.palette。 */
    val dusk: Palette get() = DuskTheme.palette

    /** 朝霞皮肤：天顶冷紫过渡到地平线暖金，卡片沿用暖白玻璃。 */
    val sunrise: Palette = Palette(
        key = PrefsManager.THEME_SUNRISE,
        bgTop = 0xFF3C4E86.toInt(),
        bgBottom = 0xFFF7C98E.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TOP_BOTTOM,
        cardColor = 0x33FFFFFF,
        cardStroke = 0x55FFE8C6,
        cardStrokeWidthPx = 1,
        cardRadiusDp = 24f,
        cardElevationDp = 0f,
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xE6FFF2DC.toInt(),
        accentColor = 0xFFFFD79A.toInt(),
        lightStatusBarIcons = false,
        navColor = 0x5CFFF0DC.toInt(),
        dividerColor = 0x44FFE3BC,
        bigIconBg = 0x2EFFFFFF,
        bigIconTint = null,
        chipColor = 0xFFFFE8BE.toInt()
    )

    /**
     * 终末地（ENDFIELD）主题：白底、纯柠檬黄 #FFF200 强调、黑色粗体字、直角工业感。
     * 参考明日方舟终末地启动页/宣传视觉。
     */
    val endfield = Palette(
        key = PrefsManager.THEME_ENDFIELD,
        bgTop = 0xFFF5F5F2.toInt(),
        bgBottom = 0xFFEDEDE8.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TOP_BOTTOM,
        cardColor = 0xFFFFFFFF.toInt(),
        cardStroke = 0xFFCCCCCC.toInt(),
        cardStrokeWidthPx = 1,
        cardRadiusDp = 0f,
        cardElevationDp = 0f,
        textColor = 0xFF0A0A0A.toInt(),
        subTextColor = 0xFF777777.toInt(),
        accentColor = 0xFFFFF200.toInt(),
        lightStatusBarIcons = true,
        navColor = 0xFFFAFAF7.toInt(),
        dividerColor = 0xFFCCCCCC.toInt(),
        bigIconBg = 0x1AFFF200,
        bigIconTint = 0xFF0A0A0A.toInt(),
        chipColor = 0xFFFFF200.toInt()
    )

    /** 当前圆角风格（由组件实验室 shapeMode 驱动），Compose 层使用 */
    var cornerStyle: RoundedCornerStyle = RoundedCornerStyle.Circular
        private set

    /** 返回 Compose Shape：连续曲率模式下用 RoundedRectangle，否则用 RoundedCornerShape */
    fun composeShape(radiusDp: Float): Shape = when (cornerStyle) {
        RoundedCornerStyle.Continuous -> RoundedRectangle(Dp(radiusDp), RoundedCornerStyle.Continuous)
        else -> RoundedCornerShape(Dp(radiusDp))
    }

    fun current(): Palette {
        val prefs = MoyunApp.prefs
        // prefs.theme 已经做过旧值迁移（coloros→nebula, oppo→classic, notif/bilipai/endfield→classic）。
        val key = prefs.theme
        // followSystemDark：本版本五套皮肤均为固定设计，不再做明/暗双版本；
        // 若用户是从旧 biliPai/notif 迁移而来，prefs.theme 已落到 classic，直接返回 classic。
        var p = when (key) {
            PrefsManager.THEME_NEBULA -> nebula
            PrefsManager.THEME_FLOW -> flow
            PrefsManager.THEME_DAWN -> dawn
            PrefsManager.THEME_DUSK -> dusk
            PrefsManager.THEME_SUNRISE -> sunrise
            PrefsManager.THEME_NOTIF -> notif
            PrefsManager.THEME_BILIPAI -> biliPai
            PrefsManager.THEME_ENDFIELD -> endfield
            else -> classic
        }
        // 组件实验室的可调项在全 App 生效
        if (prefs.dynamicSeed != 0) {
            p = p.copy(accentColor = prefs.dynamicSeed, bigIconTint = prefs.dynamicSeed)
        }
        if (prefs.shapeRadius > 0) {
            p = p.copy(cardRadiusDp = prefs.shapeRadius.toFloat())
        }
        // 连续曲率形状在 Compose 层生效（View 端 GradientDrawable 仅支持传统圆角）
        cornerStyle = if (prefs.shapeMode == 1) RoundedCornerStyle.Continuous else RoundedCornerStyle.Circular
        if (prefs.glassAlpha in 0..100) {
            val a = (prefs.glassAlpha / 100f * 255f).toInt().coerceIn(0, 255)
            p = p.copy(cardColor = ColorUtils.setAlphaComponent(p.cardColor, a))
        }
        return p
    }

    /**
     * 二级页面统一调色板：开启随天气动态背景时，背景为深色/彩色，
     * 强制白色文字与半透明白色卡片，确保在动态背景上可读；否则返回 [current]。
     */
    fun pagePalette(): Palette {
        val base = current()
        if (!MoyunApp.prefs.dynamicBg) return base
        return base.copy(
            textColor = 0xFFFFFFFF.toInt(),
            subTextColor = 0xCCFFFFFF.toInt(),
            accentColor = 0xFFFFFFFF.toInt(),
            dividerColor = 0x33FFFFFF,
            chipColor = 0x26FFFFFF,
            cardColor = 0x26FFFFFF
        )
    }


    /**
     * 底拦 UI 独立配色：navUiMode=theme 时跟随全局；其余返回固定配色的 Palette 副本，
     * 使底拦在任何全局主题下都保持用户选定的样式。
     */
    fun navBarPalette(base: Palette, mode: String): Palette = when (mode) {
        PrefsManager.NAV_UI_DARK -> base.copy(
            navColor = 0xF214161C.toInt(),
            dividerColor = 0x33FFFFFF,
            accentColor = 0xFFFFFFFF.toInt(),
            subTextColor = 0x99FFFFFF.toInt()
        )
        PrefsManager.NAV_UI_LIGHT -> base.copy(
            navColor = 0xF2FFFFFF.toInt(),
            dividerColor = 0x14000000,
            accentColor = 0xFF0066FF.toInt(),
            subTextColor = 0x991E2327.toInt()
        )
        PrefsManager.NAV_UI_ACCENT -> base.copy(
            navColor = base.accentColor,
            dividerColor = 0x33FFFFFF,
            accentColor = 0xFFFFFFFF.toInt(),
            subTextColor = 0xCCFFFFFF.toInt()
        )
        else -> base
    }

    fun background(p: Palette): GradientDrawable = GradientDrawable(
        p.gradientOrientation,
        intArrayOf(p.bgTop, p.bgBottom)
    )

    /** 页面背景：动态天气背景开启时返回透明，让全局DynamicWeatherBackground透出 */
    fun pageBackground(p: Palette): android.graphics.drawable.Drawable {
        return if (MoyunApp.prefs.dynamicBg) {
            android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
        } else {
            background(p)
        }
    }

    fun card(p: Palette, radiusDp: Float = p.cardRadiusDp, fillColor: Int = p.cardColor): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        // 液态玻璃：模糊度>0 时增大圆角
        val glassBlur = MoyunApp.prefs.glassBlur.coerceIn(0, 60)
        val effectiveRadius = if (glassBlur > 0) radiusDp + glassBlur * 0.3f else radiusDp
        d.cornerRadius = effectiveRadius.dp()
        // 用户自定义卡片透明度（0-100），覆盖默认cardColor的alpha
        val userAlpha = (MoyunApp.prefs.cardAlpha.coerceIn(0, 100) * 2.55f).toInt().coerceIn(0, 255)
        val baseColor = ColorUtils.setAlphaComponent(fillColor, userAlpha)
        // 液态玻璃：模糊度>0 时降低卡片不透明度，叠加白色高光
        val glassAlpha = MoyunApp.prefs.glassHighlight.coerceIn(0, 60) / 100f
        if (glassBlur > 0) {
            val baseA = Color.alpha(baseColor)
            val reduceAlpha = (glassBlur / 60f * 0.4f * baseA).toInt()
            val glassColor = ColorUtils.setAlphaComponent(baseColor, (baseA - reduceAlpha).coerceAtLeast(20))
            d.setColor(glassColor)
            // 白色高光边框
            val highlightAlpha = (glassAlpha * 200).toInt().coerceIn(0, 200)
            d.setStroke(2f.dp().toInt(), ColorUtils.setAlphaComponent(Color.WHITE, highlightAlpha))
        } else {
            d.setColor(baseColor)
            if (p.cardStrokeWidthPx > 0) d.setStroke(p.cardStrokeWidthPx, p.cardStroke)
        }
        return d
    }

    /** 弹窗专用不透明卡片背景（忽略cardAlpha/glassBlur，防止背景透体重叠） */
    fun dialogCard(p: Palette): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = p.cardRadiusDp.dp()
        // 合成不透明等效色后，再强制与文字达到可读对比度，修复部分主题看不清
        d.setColor(ensureReadable(compositeOpaque(p.cardColor, p.bgBottom), p.textColor))
        return d
    }

    /**
     * 磨砂玻璃弹窗背景：半透明玻璃色，配合窗口背景模糊（FrostedGlass.apply）使用。
     * @param alpha 玻璃不透明度 0..255，默认 214（84%），隐约透出被模糊的背景。
     */
    fun frostedDialogCard(p: Palette, alpha: Int = 214): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = p.cardRadiusDp.dp()
        // 同样先做对比度保障，避免半透明玻璃落在鲜艳天空上时白字看不清
        val solid = ensureReadable(compositeOpaque(p.cardColor, p.bgBottom), p.textColor)
        d.setColor(ColorUtils.setAlphaComponent(solid, alpha.coerceIn(40, 255)))
        // 顶部细高光，强化玻璃质感
        d.setStroke(1, ColorUtils.setAlphaComponent(Color.WHITE, 40))
        return d
    }

    /** 源上合成：fg（可带alpha）合成到不透明 bg 上，返回完全不透明颜色 */
    private fun compositeOpaque(fg: Int, bg: Int): Int {
        val fa = Color.alpha(fg)
        if (fa == 255) return fg
        if (fa == 0) return 0xFF000000.toInt() or (bg and 0x00FFFFFF)
        val fr = Color.red(fg); val fgN = Color.green(fg); val fb = Color.blue(fg)
        val br = Color.red(bg); val bgN = Color.green(bg); val bb = Color.blue(bg)
        val a = fa / 255f
        val r = (fr * a + br * (1 - a)).toInt().coerceIn(0, 255)
        val g = (fgN * a + bgN * (1 - a)).toInt().coerceIn(0, 255)
        val b = (fb * a + bb * (1 - a)).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    /** 相对亮度近似（0=黑，1=白），用于判断文字/卡片明暗 */
    private fun luminanceOf(c: Int): Float =
        (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f

    private fun mix(c1: Int, c2: Int, k: Float): Int = Color.rgb(
        (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * k).toInt().coerceIn(0, 255),
        (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * k).toInt().coerceIn(0, 255),
        (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * k).toInt().coerceIn(0, 255)
    )

    /**
     * 对比度保障：根据文字明暗，把卡片色向相反方向调整，直到亮度差足够。
     * 文字偏亮（白字）→ 卡片压暗到 luminance<=0.2；文字偏暗 → 卡片提亮到 >=0.78。
     * 用二分求混合比例，保证弹窗在任何主题/天气背景下文字都清晰。
     */
    private fun ensureReadable(card: Int, text: Int): Int {
        val textLight = luminanceOf(text) > 0.5f
        val target = if (textLight) 0.20f else 0.80f
        val cur = luminanceOf(card)
        val ok = if (textLight) cur <= target else cur >= target
        if (ok) return card
        val toward = if (textLight) Color.BLACK else Color.WHITE
        var lo = 0f; var hi = 1f; var best = card
        repeat(12) {
            val mid = (lo + hi) / 2f
            val c = mix(card, toward, mid)
            val l = luminanceOf(c)
            val good = if (textLight) l <= target else l >= target
            if (good) { best = c; hi = mid } else { lo = mid }
        }
        return best
    }

    fun pill(p: Palette, color: Int = p.chipColor): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = 999f.dp()
        val glassBlur = MoyunApp.prefs.glassBlur.coerceIn(0, 60)
        if (glassBlur > 0) {
            val baseAlpha = Color.alpha(color)
            val reduceAlpha = (glassBlur / 60f * 0.3f * baseAlpha).toInt()
            d.setColor(ColorUtils.setAlphaComponent(color, (baseAlpha - reduceAlpha).coerceAtLeast(30)))
            val glassAlpha = MoyunApp.prefs.glassHighlight.coerceIn(0, 60) / 100f
            d.setStroke(1f.dp().toInt(), ColorUtils.setAlphaComponent(Color.WHITE, (glassAlpha * 150).toInt().coerceIn(0, 150)))
        } else {
            d.setColor(color)
        }
        return d
    }

    fun navBackground(p: Palette, alphaPercent: Int): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = 28f.dp()
        val rgb = p.navColor and 0x00FFFFFF
        var alpha = (alphaPercent.coerceIn(0, 100) * 2.55f).toInt().coerceIn(0, 255)
        // 仅「液态玻璃」底栏样式才让 glassBlur 参与并保留可读最低底；
        // 传统三样式（浮动胶囊/紧凑横条/极简图标）完全由透明度滑块控制，允许真正调到 0
        // （修复 glassBlur 默认 26 时 coerceAtLeast(30) 导致滑块到 0 仍有淡底、看似无效）。
        val isGlassStyle = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_GLASS
        val glassBlur = MoyunApp.prefs.glassBlur.coerceIn(0, 60)
        if (glassBlur > 0 && isGlassStyle) {
            alpha = (alpha * (1f - glassBlur / 60f * 0.5f)).toInt().coerceAtLeast(30)
        }
        d.setColor((alpha shl 24) or rgb)
        // 液态玻璃：白色高光边框（同样仅玻璃样式）
        val glassAlpha = MoyunApp.prefs.glassHighlight.coerceIn(0, 60) / 100f
        if (glassBlur > 0 && isGlassStyle) {
            val highlightAlpha = (glassAlpha * 180).toInt().coerceIn(0, 180)
            d.setStroke(2f.dp().toInt(), ColorUtils.setAlphaComponent(Color.WHITE, highlightAlpha))
        } else {
            d.setStroke(1, ColorUtils.setAlphaComponent(p.dividerColor, alpha))
        }
        return d
    }

    fun applySystemBars(activity: Activity, p: Palette) {
        activity.window.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setDecorFitsSystemWindows(false)
            } else {
                @Suppress("DEPRECATION")
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                decorView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            }
            val controller = androidx.core.view.WindowCompat.getInsetsController(this, decorView)
            controller.isAppearanceLightStatusBars = p.lightStatusBarIcons
            controller.isAppearanceLightNavigationBars = p.lightStatusBarIcons
            statusBarColor = Color.TRANSPARENT
            navigationBarColor = Color.TRANSPARENT
        }
    }

    fun alpha(color: Int, factor: Float): Int =
        ColorUtils.setAlphaComponent(color, (Color.alpha(color) * factor).toInt())

    fun Float.dp(): Float = this * MoyunApp.instance.resources.displayMetrics.density

    val Int.dp: Int get() = (this * MoyunApp.instance.resources.displayMetrics.density).toInt()

    fun textColorStateList(p: Palette): ColorStateList = ColorStateList(
        arrayOf(
            intArrayOf(android.R.attr.state_selected),
            intArrayOf(android.R.attr.state_checked),
            intArrayOf()
        ),
        intArrayOf(p.accentColor, p.accentColor, p.subTextColor)
    )

    fun bold(p: Palette): Typeface = Typeface.DEFAULT_BOLD
}
