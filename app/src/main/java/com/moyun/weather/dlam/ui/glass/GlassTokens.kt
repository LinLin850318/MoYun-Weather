package com.moyun.weather.dlam.ui.glass

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moyun.weather.dlam.liquid.backdrop.isRenderEffectSupported
import com.moyun.weather.dlam.liquid.backdrop.isRuntimeShaderSupported

/**
 * 液态玻璃（Liquid Glass）接入层的共享常量与 API 分档判定。
 *
 * ## 为什么必须把 0.96f 抽成常量而不是写死半透明值
 *
 * 本项目 `minSdk = 26`，**低于 RenderEffect 的 API 门槛 31**。在这条链路上有四处静默降级，
 * 任何一处没有回退底色都会导致「内容穿透 / 文字不可读」：
 *
 * 1. `effects/Blur.kt:14`   —— `if (!isRenderEffectSupported()) return`：**模糊直接不生效**
 * 2. `effects/Lens.kt:22`   —— `if (!isRuntimeShaderSupported()) return`：**折射/色散直接不生效**
 * 3. `DrawBackdropModifier.kt:365` —— `updateEffects()` 整段早退：
 *    `if (!isRenderEffectSupported()) return`，**连 `padding` 都不更新**，
 *    玻璃节点的采样/裁剪几何按未初始化状态走；
 * 4. `DrawBackdropModifier.kt:258` 的 `CompositingStrategy.Offscreen` 与 `renderEffect`
 *    在 <31 上不产生任何视觉效果。
 *
 * 也就是说在 API 26~30 上，`drawBackdrop` 画出来的是「**未模糊的原始采样内容**」。
 * 如果这时底栏/顶栏给的是半透明色（例如 0.4f），那底下滚动的内容会**原样穿透**玻璃，
 * 与玻璃上的图标/文字重叠成一片糊，完全不可读。
 *
 * 因此 API < 31 必须回退到 **0.96f 的近乎不透明底色**——不是「半透明但不模糊」，
 * 而是「接近实心的实体面板」。这与 06-常见坑与验证.md 的验收项 B1 一致：
 * 「顶栏与底栏是接近不透明的实体面板（alpha 0.96）；绝对不能出现『半透明但不模糊』的糊状效果」。
 *
 * **三处 0.96f 回退必须同时保留**（顶栏 surface 渐变、顶栏 backdrop 淡出渐变、底栏 containerColor），
 * 缺任何一处都会破坏该层的可读性。
 */
object GlassTokens {

    /**
     * 顶栏玻璃在**状态栏之下**的标题区高度（dp）。
     *
     * 实际渲染高度 = 状态栏 inset + 本值（由 `LiquidGlassHost` 计算后传给
     * `LiquidGlassTopBar(height = ...)`），这样整块模糊从 y=0 开始，
     * 覆盖住状态栏 + 标题区，形成「层进式」的顶栏模糊。
     *
     * 历史：曾取 112dp（延伸到天气主体、遮挡内容）；后改成 48dp 但**没有加状态栏 inset**，
     * 整块被状态栏挡住、视觉上等于不存在（用户反馈「同款层进式模糊顶栏没做」）。
     */
    val TOP_BAR_HEIGHT: Dp = 56.dp

    /** 底栏 `LiquidBottomTabs` 外框高度（dp）。注意内部还有 4dp padding，可见胶囊是 56dp。 */
    val TAB_BAR_OUTER_HEIGHT: Dp = 64.dp

    /** 底栏距屏幕底部（导航栏 inset 之上）的间距。 */
    val BOTTOM_GAP: Dp = 12.dp

    /** 内容区底部额外视觉安全余量。 */
    val BOTTOM_SAFE_EXTRA: Dp = 16.dp

    /**
     * 内容区顶部预留 = 顶栏高度。
     * 顶栏是覆盖式浮层、不参与 `Scaffold` 内容流，必须由页面自己让出空间。
     */
    val CONTENT_TOP_PADDING: Dp = TOP_BAR_HEIGHT

    /**
     * 内容区底部预留中「与导航栏 inset 无关」的那部分。
     *
     * 92 = 底栏外框 64 + 外边距 12 + 安全余量 16。
     * 真正的 bottom padding 必须是 `bottomInset + CONTENT_BOTTOM_PADDING_BASE`
     * （`bottomInset` **必须实时读取**，不能缓存成常量——手势/三键切换、横屏、分屏都会变）。
     */
    val CONTENT_BOTTOM_PADDING_BASE: Dp =
        TAB_BAR_OUTER_HEIGHT + BOTTOM_GAP + BOTTOM_SAFE_EXTRA

    /** 模糊半径（dp），顶栏与底栏共用。 */
    val BLUR_RADIUS: Dp = 8.dp

    /** 折射高度与强度（dp）。API < 33 静默失效（Lens.kt:22）。 */
    val LENS_REFRACTION: Dp = 24.dp

    /** 底栏胶囊最大宽度，避免横屏/平板上拉成一条超长胶囊。 */
    val TAB_BAR_MAX_WIDTH: Dp = 640.dp

    // ---------------------------------------------------------------------
    // API 分档
    // ---------------------------------------------------------------------

    /**
     * 是否走「真·液态玻璃」路径（API >= 31，有 RenderEffect）。
     *
     * `Platform.kt:8` 已带 `@ChecksSdkIntAtLeast(S)`，这里再包一层只是为了给 UI 层
     * 一个语义明确的调用点，避免各处直接 `Build.VERSION.SDK_INT >= 31` 写散。
     */
    val isGlassBlurAvailable: Boolean
        get() = isRenderEffectSupported()

    /** 是否有 RuntimeShader 折射（API >= 33）。31/32 上「有模糊、无折射」是**预期行为**，不是 bug。 */
    val isGlassRefractionAvailable: Boolean
        get() = isRuntimeShaderSupported()

    /**
     * 玻璃面板表面不透明度（**按主题分支**，满足「浅色=旧版液态玻璃 / 深色=eb6022bd 薄玻璃」）。
     *
     * - **浅色模式**：沿用 eb6022bd **之前**的「液态玻璃」观感——用户滑块直接控制不透明度
     *   （默认 55% → 0.55 的半透明液态玻璃），下限 0.12 保证可读性；
     * - **深色模式**：采用 eb6022bd 的「薄玻璃」方案——底色只做轻微压暗（0.06~0.30），
     *   观感几乎全部来自 backdrop 模糊采样，避免深色 surfaceContainer 叠出实心板盖住页面。
     *
     * [navAlpha]（0..100，来自「悬浮底拦透明度」滑块）在两模式下都生效；
     * 未设置（-1）时按主题给默认底。
     * API < 31 必须回退 [FALLBACK_OPAQUE_ALPHA]——blur/lens 静默失效，只能靠实心底色保证可读性，
     * **任何透明度参数都不得覆盖该回退**（否则就是「半透明但不模糊」的糊状效果）。
     */
    fun glassSurfaceAlpha(isDark: Boolean, navAlpha: Int = -1): Float {
        if (!isGlassBlurAvailable) return FALLBACK_OPAQUE_ALPHA
        return if (navAlpha in 0..100) {
            if (isDark) {
                // eb6022bd 深色底栏：薄玻璃区间加宽到 0.04~0.44，
                // 让滑块从"几乎全透"到"较实"都有可感知的变化（修复调节不生效的观感问题）
                0.04f + (navAlpha / 100f) * 0.40f
            } else {
                // 旧版液态玻璃浅色底栏：滑块直接控不透明度（半透明观感），
                // 0.10 下限仅保证极端情况下图标仍可读
                (navAlpha / 100f).coerceAtLeast(0.10f)
            }
        } else {
            // 未手动设置时按主题给默认底
            if (isDark) 0.22f else 0.45f
        }
    }

    /**
     * **API < 31 的近乎不透明回退阈值。**
     *
     * 三处回退（顶栏 surface 渐变、顶栏 backdrop 淡出渐变、底栏 containerColor）都必须用它，
     * 绝对不要在任何一处简化成 0.4f/0.5f 之类的半透明值——见本文件顶部说明。
     */
    const val FALLBACK_OPAQUE_ALPHA: Float = 0.96f
}
