package com.moyun.weather.dlam.ui

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.weather.SubPageWeatherBackground

/**
 * 所有 Activity 的基类。
 *
 * 两个统一职责：
 * 1. 大字模式：通过 attachBaseContext + createConfigurationContext 统一生效，
 *    以 Activity Context（而非 Application Context）构建带 fontScale 的配置，
 *    保证 sp / dp 页面在大字模式下整体放大（修复旧实现只改 Application
 *    Resources、对 Activity 内视图无效的问题），不再运行时 updateConfiguration，
 *    避免 Android 13+ 反复 recreate / 闪退。
 * 2. 二级页面动态背景：重写 [setContentView]，当「随天气动态背景」开启时，
 *    自动把业务内容包裹进一个最底层挂动态天气背景（GL/Canvas，与主界面同源）
 *    的容器，业务内容根背景置透明以露出动态背景；关闭时保持原内容不变。
 *    这样所有继承 BaseActivity 的二级页无需各自写背景逻辑，视觉统一。
 */
open class BaseActivity : AppCompatActivity() {

    /** 动态背景包裹容器（含背景层 + 内容），仅在动态背景开启时非空 */
    private var bgWrap: FrameLayout? = null

    override fun attachBaseContext(newBase: Context) {
        val scale = if (runCatching { MoyunApp.prefs.bigFont }.getOrDefault(false))
            BIG_FONT_SCALE else 1.0f
        val cfg = Configuration(newBase.resources.configuration)
        cfg.fontScale = scale
        super.attachBaseContext(newBase.createConfigurationContext(cfg))
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        // targetSdk 35+ 时 Window.setStatusBarColor() 已废弃且不再生效，
        // 必须用 enableEdgeToEdge() 才能拿到「状态栏/导航栏透明 + 内容延伸到系统栏下方」。
        enableEdgeToEdge()
        // 启用 OPPO 无缝动画（底层为 AOSP 共享元素/内容转场，全机型可用）
        try {
            com.moyun.weather.dlam.oppo.SeamlessAnimationHelper.enableSeamlessTransition(this)
        } catch (_: Exception) {}
        super.onCreate(savedInstanceState)
    }

    // ---- 统一包裹动态背景 ----
    override fun setContentView(view: View?) {
        super.setContentView(view?.let { wrapDynamic(it) })
    }

    override fun setContentView(view: View?, params: ViewGroup.LayoutParams?) {
        super.setContentView(view?.let { wrapDynamic(it) }, params)
    }

    override fun setContentView(layoutResID: Int) {
        val content = layoutInflater.inflate(layoutResID, null)
        super.setContentView(wrapDynamic(content))
    }

    /**
     * 动态背景开启时：返回「底层动态背景 + 上层内容」的容器；
     * 关闭时原样返回内容。
     */
    private fun wrapDynamic(content: View): View {
        val enabled = runCatching { MoyunApp.prefs.dynamicBg }.getOrDefault(false)
        if (!enabled) return content
        // ComposeView 由 setContent 注入，其背景由 Compose 树自行管理（如 MainActivity
        // 已在内部放 GL/Canvas 背景），跳过包裹，避免重复挂背景层。
        if (content is androidx.compose.ui.platform.ComposeView) return content

        val container = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // 兜底：先给主题页面底色，背景层未渲染时也不会纯黑
            background = runCatching {
                ThemeController.pageBackground(ThemeController.current())
            }.getOrNull()
        }
        // 业务内容根置透明，露出底层动态背景
        runCatching { content.setBackgroundColor(android.graphics.Color.TRANSPARENT) }
        container.addView(
            content, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        // attach 在第 0 层插入动态背景（此时内容已在第 0 层，背景插入后内容变为第 1 层）
        SubPageWeatherBackground.attach(this, container)
        bgWrap = container
        return container
    }

    override fun onResume() {
        super.onResume()
        // 背景层在容器第 0 个子 View（attach 的 holder）
        runCatching { bgWrap?.let { SubPageWeatherBackground.resume(it.getChildAt(0)) } }
    }

    override fun onPause() {
        super.onPause()
        runCatching { bgWrap?.let { SubPageWeatherBackground.pause(it.getChildAt(0)) } }
    }

    companion object {
        const val BIG_FONT_SCALE = 1.30f
    }
}
