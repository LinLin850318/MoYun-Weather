package com.moyun.weather.dlam.ui.theme

import android.app.Dialog
import android.content.Context
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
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
        // 弹窗毛玻璃透明度（个性化设置可调）：默认 84%，仅影响"透背景不透视文字"的玻璃底色
        val glassAlpha = runCatching { com.moyun.weather.dlam.MoyunApp.prefs.dialogGlassAlpha }
            .getOrDefault(84).coerceIn(30, 100)
        try {
            window.setDimAmount(DIM_AMOUNT)
            if (blurSupported(ctx)) {
                val density = ctx.resources.displayMetrics.density
                window.setBackgroundBlurRadius((BLUR_RADIUS_DP * density).toInt())
                window.setBackgroundDrawable(ThemeController.frostedDialogCard(p, ((glassAlpha / 100f) * 255f).toInt().coerceIn(40, 255)))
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
        tintDialog(dialog, p)
        // 列表项（单选/多选）可能在首帧布局后才完成填充，post 再着一次，覆盖延迟项
        dialog.window?.decorView?.post { tintDialog(dialog, p) }
    }

    /**
     * 修复弹窗文字看不清：弹窗背景跟随项目固定 Palette，而 Material 弹窗文字默认跟随
     * 系统 night mode；当项目 Palette 明暗与系统不一致时（如深色主题+白天，或浅色主题+夜晚），
     * 会出现文字与背景同色。这里递归把弹窗内文字显式着色为 Palette 颜色：
     *  - 普通文字（标题/正文/单选项 CheckedTextView）→ p.textColor
     *  - 按钮（取消/确定）→ p.accentColor
     */
    fun tintDialog(dialog: Dialog, p: Palette) {
        val root = dialog.window?.findViewById<ViewGroup>(android.R.id.content) ?: return
        fun walk(v: View) {
            when (v) {
                is Button -> v.setTextColor(p.accentColor)
                is TextView -> v.setTextColor(p.textColor)
                is ViewGroup -> for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(root)
    }
}
