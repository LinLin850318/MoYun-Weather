package com.moyun.weather.dlam.ui.theme

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.core.graphics.ColorUtils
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

    val oppo = Palette(
        key = PrefsManager.THEME_OPPO,
        bgTop = 0xFF3E8BFF.toInt(),
        bgBottom = 0xFF71D9FF.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TL_BR,
        cardColor = 0x33FFFFFF,
        cardStroke = 0x40FFFFFF,
        cardStrokeWidthPx = 1,
        cardRadiusDp = 22f,
        cardElevationDp = 0f,
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xCCFFFFFF.toInt(),
        accentColor = 0xFFFFFFFF.toInt(),
        lightStatusBarIcons = false,
        navColor = 0x40FFFFFF,
        dividerColor = 0x33FFFFFF,
        bigIconBg = 0x26FFFFFF,
        bigIconTint = null,
        chipColor = 0x26FFFFFF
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

    fun current(): Palette {
        val prefs = MoyunApp.prefs
        var p = when (prefs.theme) {
            PrefsManager.THEME_NOTIF -> notif
            PrefsManager.THEME_BILIPAI -> biliPai
            else -> oppo
        }
        // 组件实验室的可调项在全 App 生效
        if (prefs.dynamicSeed != 0) {
            p = p.copy(accentColor = prefs.dynamicSeed, bigIconTint = prefs.dynamicSeed)
        }
        if (prefs.shapeRadius > 0) {
            p = p.copy(cardRadiusDp = prefs.shapeRadius.toFloat())
        }
        if (prefs.glassAlpha in 0..100) {
            val a = (prefs.glassAlpha / 100f * 255f).toInt().coerceIn(0, 255)
            p = p.copy(cardColor = ColorUtils.setAlphaComponent(p.cardColor, a))
        }
        return p
    }

    fun background(p: Palette): GradientDrawable = GradientDrawable(
        p.gradientOrientation,
        intArrayOf(p.bgTop, p.bgBottom)
    )

    fun card(p: Palette, radiusDp: Float = p.cardRadiusDp, fillColor: Int = p.cardColor): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = radiusDp.dp()
        d.setColor(fillColor)
        if (p.cardStrokeWidthPx > 0) d.setStroke(p.cardStrokeWidthPx, p.cardStroke)
        return d
    }

    fun pill(p: Palette, color: Int = p.chipColor): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = 999f.dp()
        d.setColor(color)
        return d
    }

    fun navBackground(p: Palette, alphaPercent: Int): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = 28f.dp()
        val rgb = p.navColor and 0x00FFFFFF
        val alpha = (alphaPercent.coerceIn(0, 100) * 2.55f).toInt().coerceIn(0, 255)
        d.setColor((alpha shl 24) or rgb)
        d.setStroke(1, p.dividerColor)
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
