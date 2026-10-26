package com.moyun.weather.dlam.ui.theme

import android.graphics.drawable.GradientDrawable

/**
 * 暮霭（Dusk）主题 —— 独立皮肤分片。
 *
 * 配色取材自素材库中真实的傍晚/夜间天空渐变与色板：
 *  - 天幕顶部取自夜间天空盒顶端的深靛蓝，并向素材中的紫罗兰色板靠拢，压暗成暮紫；
 *  - 天幕底部取夜间天空盒地平线的灰蓝，向素材中的杏橙色板与城市窗光暖灰混合，成朦胧暖褐；
 *  - 强调色取自杏橙色板并微掺紫，得到柔和桃杏色。
 *
 * 本文件自包含：对外仅暴露 [palette] 与 [backgroundDrawable]，
 * 不修改全局主题注册表，不持有任何外部状态。
 */
object DuskTheme {

    /** 主题标识键，由外层注册逻辑接入；此处仅做数据描述。 */
    const val KEY: String = "dusk"

    /** 主题资源目录（assets/themes/dusk/）。 */
    const val ASSET_DIR: String = "themes/dusk"

    /** 完整调色板。 */
    val palette: Palette = Palette(
        key = KEY,
        // 顶部：暮紫深靛，由夜天空顶端蓝向紫罗兰混合后压暗
        bgTop = 0xFF443372.toInt(),
        // 底部：地平线暖褐杏，由夜天空地平线灰蓝向杏橙/暖灰混合
        bgBottom = 0xFFB5997C.toInt(),
        gradientOrientation = GradientDrawable.Orientation.TL_BR,
        // 半透明白色磨砂卡片，在暮紫天幕上保持玻璃感
        cardColor = 0x28FFFFFF,
        cardStroke = 0x1FFFFFFF,
        cardStrokeWidthPx = 1,
        cardRadiusDp = 22f,
        cardElevationDp = 0f,
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xDDFFFFFF.toInt(),
        // 桃杏强调色
        accentColor = 0xFFF5AC77.toInt(),
        lightStatusBarIcons = false,
        // 底栏：暮紫加深、95% 不透明
        navColor = 0xF23C2D64.toInt(),
        dividerColor = 0x33FFFFFF,
        bigIconBg = 0x26FFFFFF,
        bigIconTint = null,
        chipColor = 0x33FFFFFF
    )

    /**
     * 页面背景渐变：与 [palette] 同源，独立方法便于外层直接取 Drawable。
     * 方向取左上→右下，模拟暮霭从天顶紫向地平线暖褐的斜向铺展。
     */
    fun backgroundDrawable(): GradientDrawable = GradientDrawable(
        palette.gradientOrientation,
        intArrayOf(palette.bgTop, palette.bgBottom)
    )

    /** 资源文件名：夜间城市天际线天幕图（用于大图/氛围背景）。 */
    const val ASSET_SKYLINE: String = "$ASSET_DIR/sky_night_horizon.png"

    /** 资源文件名：天气循环 Lottie（白色日轮，任意深底可直接着色）。 */
    const val ASSET_LOOP_LOTTIE: String = "$ASSET_DIR/weather_loop.json"

    /** 资源文件名：下拉刷新 Lottie。 */
    const val ASSET_PULL_LOTTIE: String = "$ASSET_DIR/weather_pulldown.json"

    /** 资源文件名：细体图标字形集。 */
    const val ASSET_ICONS_THIN: String = "$ASSET_DIR/dusk_icons_thin.otf"

    /** 资源文件名：夜间路口细砖纹理（可作点缀平铺）。 */
    const val ASSET_NIGHT_TILE: String = "$ASSET_DIR/crossing_night_tile.png"
}
