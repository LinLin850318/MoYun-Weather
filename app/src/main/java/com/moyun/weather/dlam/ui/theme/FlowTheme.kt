package com.moyun.weather.dlam.ui.theme

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import java.io.File

/**
 * 「流光」主题 —— 青紫渐变极光感。
 *
 * 配色取自系统天气引擎的真实天空素材：
 *  - 天空盒垂直渐变（顶部钢蓝 #4576AF → 中部淡蓝 #B1D4E5 → 地平线暖光）
 *  - 雷雨云的青蓝/长春花紫投影 #ADAFDE
 *  - 引擎主强调蓝 #256FFF 与反相亮青 #00B1FF
 * 在此基础上拉成「暮色天顶 → 极光地平线」的自上而下渐变。
 *
 * 本文件为独立分片（shard）：不修改任何公共主题注册文件，
 * 集成方自行把 [palette] 接入主题表。资源位于 assets/themes/flow/。
 */
object FlowTheme {

    /** 主题标识（集成方注册时使用） */
    const val KEY = "flow"

    // ── 派生色板（均由上述素材推得） ─────────────────────────────
    // 天顶：深暮紫靛 —— 把雷雨云长春花紫压暗到暮色高度
    private val BG_TOP = Color.parseColor("#241A52")
    // 地平线：极光青蓝 —— 主蓝 #256FFF 向亮青 #00B1FF 提亮
    private val BG_BOTTOM = Color.parseColor("#2D9CDB")
    // 强调：极光亮青
    private val ACCENT = Color.parseColor("#6FD3FF")

    /** 完整调色板（与公共 Palette 结构一致，白字 + 半透白玻璃卡片） */
    val palette: Palette = Palette(
        key = KEY,
        bgTop = BG_TOP,
        bgBottom = BG_BOTTOM,
        gradientOrientation = GradientDrawable.Orientation.TOP_BOTTOM,
        cardColor = 0x2EFFFFFF,
        cardStroke = 0x4DFFFFFF,
        cardStrokeWidthPx = 1,
        cardRadiusDp = 24f,
        cardElevationDp = 0f,
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xD9FFFFFF.toInt(),
        accentColor = ACCENT,
        lightStatusBarIcons = false,
        navColor = 0x5CFFFFFF,
        dividerColor = 0x38FFFFFF,
        bigIconBg = 0x26FFFFFF,
        bigIconTint = null,
        chipColor = 0x33FFFFFF
    )

    /** 主题背景渐变 Drawable（自上而下：暮紫 → 极光青） */
    fun backgroundDrawable(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(BG_TOP, BG_BOTTOM)
    )

    /**
     * 自包含地把主题背景应用到一个 View。
     * 不依赖任何全局 Prefs / Application 状态，可安全独立调用。
     */
    fun applyTo(view: View) {
        view.background = backgroundDrawable()
    }

    /**
     * 数字字体：大温度读数使用主题自带的细体数字（assets 内子集字体）。
     * 字体不存在时回退默认字体，不抛异常。
     */
    fun applyDigitTypeface(target: TextView, light: Boolean = true) {
        val name = if (light) "digits_light.otf" else "digits_regular.otf"
        runCatching {
            val out = File(target.context.cacheDir, "flow_$name")
            if (!out.exists()) {
                target.context.assets.open("themes/flow/fonts/$name").use { input ->
                    out.outputStream().use { output -> input.copyTo(output) }
                }
            }
            target.typeface = Typeface.createFromFile(out)
        }
    }

    /** 资源根路径（集成方按需自行加载 sky_gradient_ref.png / shaders/ / light/ / lottie/） */
    const val ASSET_DIR = "themes/flow"
}
