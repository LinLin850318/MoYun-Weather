package com.moyun.weather.dlam.ui.theme

import android.graphics.Color
import android.graphics.drawable.GradientDrawable

/**
 * 「晨曦」主题皮肤（自包含 shard，不注册进全局主题表）。
 *
 * 配色取自一款成熟天气 App 的日出低太阳时段天空数据：
 * 高空为柔和的堇青蓝紫，地平线被低角度朝阳染成暖桃橙金，
 * 整体明亮通透，配白色磨砂玻璃卡片与暖金色强调色。
 *
 * 资产目录 assets/themes/dawn/：
 *  - sun_glow.webp        朝阳光晕精灵（径向柔光）
 *  - sun_disc_mask.png    太阳圆盘遮罩
 *  - clouds/cirrus_light.webp  清晨高空卷云层贴图
 *  - shaders/frost.frag   运行时碎片着色器源码样例
 */
object DawnTheme {

    const val KEY = "dawn"

    /** 顶部高空堇青蓝紫（取自低太阳天顶色，略提亮以保持通透） */
    private const val BG_TOP = 0xFF3B3E72.toInt()

    /** 地平线暖桃橙金（取自低太阳地平线散射光） */
    private const val BG_BOTTOM = 0xFFFFB08A.toInt()

    /** 暖金朝阳强调色 */
    private const val ACCENT = 0xFFFFD98A.toInt()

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
        subTextColor = 0xE6FFFFFF.toInt(),
        accentColor = ACCENT,
        lightStatusBarIcons = false,
        navColor = 0x5CFFFFFF,
        dividerColor = 0x38FFFFFF,
        bigIconBg = 0x26FFFFFF,
        bigIconTint = null,
        chipColor = 0x33FFFFFF
    )

    /** 页面主背景：自顶向底的晨曦渐变 */
    fun backgroundDrawable(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(BG_TOP, BG_BOTTOM)
    )

    /**
     * 三段式晨曦渐变（可选）：高空堇青 → 中部粉霞 → 地平线暖金，
     * 用于需要更丰富层次的场合。
     */
    fun threeStopBackground(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(
            BG_TOP,
            0xFFB4769A.toInt(), // 中部粉霞过渡
            BG_BOTTOM
        )
    )

    /** 暖色光晕叠加层（可用于底部朝阳辉光） */
    fun horizonGlowDrawable(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(
            Color.argb(0, 255, 180, 130),
            Color.argb(90, 255, 170, 120)
        )
    )
}
