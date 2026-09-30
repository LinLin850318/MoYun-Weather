package com.moyun.weather.dlam.ui

import android.content.Context
import android.content.res.Configuration
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.moyun.weather.dlam.MoyunApp

/**
 * 所有 Activity 的基类。
 *
 * 大字模式在这里通过 attachBaseContext + createConfigurationContext 统一生效：
 *  - 以 Activity Context（而非 Application Context）构建带 fontScale 的配置，
 *    保证用 sp / dp 渲染的页面在大字模式下整体放大（修复旧实现只改 Application
 *    Resources、对 Activity 内视图无效的问题）。
 *  - 不再在运行时调用 Resources.updateConfiguration，避免部分机型（Android 13+）
 *    反复 recreate / 配置不一致导致的闪退。
 */
open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        val scale = if (runCatching { MoyunApp.prefs.bigFont }.getOrDefault(false))
            BIG_FONT_SCALE else 1.0f
        val cfg = Configuration(newBase.resources.configuration)
        cfg.fontScale = scale
        super.attachBaseContext(newBase.createConfigurationContext(cfg))
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        // 【修复「系统状态栏不透明」】
        // targetSdk 35+ 时 `Window.setStatusBarColor()` 已被废弃且不再生效，
        // ThemeController 里那句 statusBarColor = TRANSPARENT 会被系统忽略，
        // 状态栏于是按系统默认画成不透明底色。
        // 必须用 enableEdgeToEdge() 才能真正拿到「状态栏/导航栏透明 + 内容延伸到系统栏下方」，
        // 各页面与玻璃工具条再各自用 WindowInsets 让位。
        enableEdgeToEdge()
        // 启用 OPPO 无缝动画（底层为 AOSP 共享元素/内容转场，全机型可用）
        try {
            com.moyun.weather.dlam.oppo.SeamlessAnimationHelper.enableSeamlessTransition(this)
        } catch (_: Exception) {}
        super.onCreate(savedInstanceState)
    }

    companion object {
        const val BIG_FONT_SCALE = 1.30f
    }
}
