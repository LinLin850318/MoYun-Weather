package com.moyun.weather.dlam.ui.theme

import android.app.Dialog
import android.content.Context
import android.os.Build
import android.view.Window
import android.view.WindowManager
import com.moyun.weather.dlam.ui.UiKit

/**
 * 磨砂玻璃弹窗：在半透明玻璃背景之上，对窗口后方内容做真实模糊，
 * 使背景文字/图案被虚化而不透出（区别于单纯半透明）。
 *
 *  - Android 12 (API 31)+ 且系统开启“跨窗口模糊”：Window.setBackgroundBlurRadius 实时模糊
 *  - 低版本 / 开发者选项或省电模式关闭模糊：回退为不透明卡片，保证可读
 */
object FrostedGlass {

    /** 模糊半径（dp） */
    private const val BLUR_RADIUS_DP = 28
    /** 背景遮罩（dim），弱化背景、突出弹窗 */
    private const val DIM_AMOUNT = 0.22f

    private fun blurSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            wm?.isCrossWindowBlurEnabled == true
        } catch (_: Exception) {
            false
        }
    }

    /** 应用到已 show 的弹窗窗口 */
    fun apply(window: Window?, p: Palette) {
        if (window == null) return
        val ctx = window.context
        try {
            window.setDimAmount(DIM_AMOUNT)
            if (blurSupported(ctx)) {
                val density = ctx.resources.displayMetrics.density
                window.setBackgroundBlurRadius((BLUR_RADIUS_DP * density).toInt())
                window.setBackgroundDrawable(ThemeController.frostedDialogCard(p))
            } else {
                // 不支持实时模糊：使用不透明等效色，杜绝文字透出
                window.setBackgroundDrawable(ThemeController.dialogCard(p))
            }
        } catch (_: Exception) {
            try { window.setBackgroundDrawable(ThemeController.dialogCard(p)) } catch (_: Exception) {}
        }
    }

    /** 便捷重载：对 Dialog 在 show() 之后调用 */
    fun apply(dialog: Dialog, p: Palette) = apply(dialog.window, p)

    /**
     * 统一入口：show 弹窗并应用磨砂玻璃。
     * 用法：MaterialAlertDialogBuilder(...).create().let { FrostedGlass.show(it, p) }
     */
    fun show(dialog: Dialog, p: Palette) {
        dialog.show()
        apply(dialog.window, p)
    }
}
