package com.moyun.weather.dlam.ui

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout

/**
 * 设备形态适配：单包自动识别 手机 / 平板 / 折叠屏(Flip 小屏 / FOLD 大屏)。
 *
 * 以「最小宽度 dp (smallestScreenWidthDp)」为权威判据，与系统资源限定符一致：
 *  - < 600dp：手机、折叠屏 Flip 折叠态（紧凑单栏）
 *  - >= 600dp：平板、折叠屏 FOLD 展开态（约束内容最大宽度并居中，避免卡片过宽）
 */
object ScreenUtils {

    /** 最小宽度（dp），跨旋转保持稳定 */
    fun smallestWidthDp(context: Context): Int =
        context.resources.configuration.smallestScreenWidthDp

    /** 当前可用宽度（dp），随折叠/旋转变化 */
    fun widthDp(context: Context): Int =
        context.resources.configuration.screenWidthDp

    /** 是否为宽屏（平板 / 折叠屏展开态） */
    fun isWide(context: Context): Boolean =
        smallestWidthDp(context) >= 600 || widthDp(context) >= 600

    /** 宽屏下内容的最大宽度（dp） */
    private const val MAX_CONTENT_DP = 720

    /**
     * 将纵向内容容器在宽屏设备上约束为最大宽度并水平居中。
     * 适用于放在 NestedScrollView / ScrollView（FrameLayout 子类）中的 LinearLayout。
     */
    fun constrainContent(content: View) {
        val ctx = content.context
        if (!isWide(ctx)) return
        val density = ctx.resources.displayMetrics.density
        val maxPx = (MAX_CONTENT_DP * density).toInt()
        val lp = content.layoutParams
        lp.width = maxPx
        if (lp is FrameLayout.LayoutParams) {
            lp.gravity = android.view.Gravity.CENTER_HORIZONTAL
        }
        content.layoutParams = lp
        content.isHorizontalScrollBarEnabled = false
    }

    /** 宽屏下的额外水平内边距（dp），用于非滚动容器 */
    fun sidePaddingDp(context: Context): Int =
        if (isWide(context)) ((widthDp(context) - MAX_CONTENT_DP) / 2).coerceAtLeast(24) else 0
}
