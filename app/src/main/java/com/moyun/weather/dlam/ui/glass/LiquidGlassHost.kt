package com.moyun.weather.dlam.ui.glass

import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.liquid.backdrop.backdrops.layerBackdrop
import com.moyun.weather.dlam.liquid.backdrop.backdrops.rememberLayerBackdrop

/**
 * MoYun-Weather 的液态玻璃宿主：把 **View 体系的页面内容**（4 个 Fragment 的
 * `FrameLayout` 容器）嵌进 Compose 绘制子树，从而让 `layerBackdrop` 能真正录到页面像素。
 *
 * ## 为什么必须是这个结构（而不是「Compose 做覆盖层、View 在下面」）
 *
 * `LayerBackdrop` 的录制入口是 `LayerBackdropModifier.kt:56-59` 的
 * `ContentDrawScope.draw()` —— 它录制的是**被修饰节点的 Compose 绘制子树**。
 * 一个纯 Compose 覆盖层**看不到隔壁的 Android View**，所以「Compose 浮在 View 之上」
 * 这种写法下玻璃永远采不到页面内容（表现为纯色块，坑 1 的自检症状）。
 *
 * 正确做法就是本文件：用 `AndroidView` 把 View 内容**放进** Compose 子树，
 * 再用 `Modifier.layerBackdrop(backdrop)` 修饰「只包含这个 AndroidView 的 Box」。
 *
 * ## 三条铁律在此的落点
 *
 * 1. **采样器只录页面**：`layerBackdrop` 只挂在内层那个只含 `AndroidView` 的 Box 上；
 *    顶栏/底栏都写在该 Box **之外**，是它的兄弟节点 → 玻璃不可能采样到自己。
 * 2. **玻璃面板只能一整块**：顶栏是单个 `drawBackdrop` 节点，不拆块（避免接缝/模糊跳变）。
 * 3. **圆角/阴影节点要 `CompositingStrategy.Offscreen`**：见 `LiquidGlassTopBar` 内部。
 *
 * ## 内容预留
 *
 * 顶栏/底栏是覆盖式浮层、不参与内容流，因此内容 padding 必须**显式下发给 AndroidView 里的
 * `contentView`**（即宿主传进来的 `container`），而不是由 `Scaffold` 自动消费。
 *
 * @param contentView 宿主创建并持有 id 的 View 容器；同一实例会被 `AndroidView` 复用，
 *                    **不要在这里重新 new**，否则 Fragment 会挂到错误的父容器上。
 * @param backgroundViews 全局动态天气背景 View（GLWeatherView / DynamicWeatherBackground）。
 *                        55e76321 修复：这些 View 原挂在 `setContentView(root)` 的 root 上，
 *                        会被 `setContent` 替换掉导致动态背景消失；现在改为放进**被录制层内部**
 *                        （container 之下），既恢复动态背景显示，又让 layerBackdrop 能真正采样到背景像素。
 * @param navAlpha 悬浮底栏透明度（0..100，-1=跟随主题默认）。玻璃面板不透明度实时跟随此值。
 * @param navUiMode 底栏 UI 配色模式（PrefsManager.NAV_UI_*），液态玻璃模式下同样生效。
 * @param tabRequest 外部请求切换的 tab（如功能页 AI 助手跳回天气页），-1 表示不请求。
 * @param showGlassTopBar 顶栏玻璃：由「液态玻璃总开关」控制（liquidGlassEnabled）。
 *                        关闭时顶部不渲染玻璃浮层（页面内容透出、标题由各页面自行显示）。
 * @param showGlassBottomBar 底栏玻璃：由「底栏样式 navStyle==glass」独立控制，
 *                           与液态玻璃总开关**解耦**。关闭时底栏回退到传统 View 底栏 [legacyNavBar]。
 * @param legacyNavBar 传统 View 底栏（FloatingNavBar），底栏非玻璃时复用该实例渲染。
 */
@Composable
fun LiquidGlassHost(
    contentView: FrameLayout,
    isDarkTheme: Boolean,
    onTabSelected: (Int) -> Unit,
    tabRequest: Int = -1,
    initialIndex: Int = 0,
    backgroundViews: List<View> = emptyList(),
    navAlpha: Int = -1,
    navUiMode: String = PrefsManager.NAV_UI_THEME,
    showGlassTopBar: Boolean = true,
    showGlassBottomBar: Boolean = true,
    legacyNavBar: View? = null,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember { mutableIntStateOf(initialIndex) }
    val onTabSelectedState = rememberUpdatedState(onTabSelected)

    LaunchedEffect(tabRequest) {
        if (tabRequest in 0 until LiquidGlassNavItems.count) selectedIndex = tabRequest
    }

    // 【必须实时读取，不能缓存成常量】手势/三键导航切换、横屏、分屏都会改变导航栏高度。
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 修复「浮动胶囊不浮动」：传统 View 底栏（pill/compact/icon）原本 align BottomCenter 通栏
    // 贴边，圆角被屏幕边缘裁切。按样式给悬浮边距（参考 Shizuku NEXT / BottomAppBar）：
    //  - pill 浮动胶囊：左右 16dp、底部 inset+14dp
    //  - icon 极简图标：左右 20dp、底部 inset+14dp
    //  - compact 紧凑横条：通栏，仅让出导航栏 inset
    val legacyNavModifier = when (MoyunApp.prefs.navStyle) {
        PrefsManager.NAV_STYLE_COMPACT -> Modifier.padding(bottom = bottomInset)
        PrefsManager.NAV_STYLE_ICON -> Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = bottomInset + 14.dp)
        PrefsManager.NAV_STYLE_CAPSULE -> Modifier
            .padding(horizontal = 28.dp)
            .padding(bottom = bottomInset + 16.dp)
        else -> Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomInset + 14.dp)
    }

    // 55e76321 修复：无动态背景 View 时（dynamicBg 关闭）用主题背景兜底，
    // 避免录制层全透明导致窗口背景直接透出（白/黑刺眼）。
    val hasBackground = backgroundViews.isNotEmpty()
    val fallbackBg = androidx.compose.ui.graphics.Color(
        com.moyun.weather.dlam.ui.theme.ThemeController.current().bgTop
    )

    // 顶栏「仅保留模糊、不做固定顶拦」：顶部内容从状态栏下方直接开始，
    // 顶栏玻璃是透明的渐变光晕（不 pad 内容、不遮挡），标题由各页面自行显示。
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topPad = topInset + 8.dp
    val bottomPad = if (showGlassBottomBar)
        bottomInset + GlassTokens.CONTENT_BOTTOM_PADDING_BASE
        else bottomInset + 76.dp
    val contentPadding = PaddingValues(
        // 修复：开启液态玻璃后内容区左右各 16dp 缩进导致宽度变小，
        // 改为与未开启液态玻璃时一致（页面内容自身保留各自 padding）。
        start = 0.dp,
        end = 0.dp,
        top = topPad,
        bottom = bottomPad
    )

    val backdrop = rememberLayerBackdrop()

    Box(modifier.fillMaxSize()) {

        // ---------- 被录制的层：只包含页面内容，绝不包含任何玻璃 ----------
        Box(
            Modifier
                .fillMaxSize()
                .then(if (hasBackground) Modifier else Modifier.background(fallbackBg))
                .layerBackdrop(backdrop)
        ) {
            // 55e76321 修复：全局动态天气背景（GLWeatherView / DynamicWeatherBackground）
            // 放进录制层最底部，与页面内容一起被 layerBackdrop 采样。
            backgroundViews.forEach { bgView ->
                AndroidView(
                    // 复用宿主传入的背景 View 实例。若已被 add 到其他 parent（如 Activity root），
                    // 先移除再交给 AndroidView 管理，避免 "The specified child already has a parent" 崩溃。
                    factory = {
                        (bgView.parent as? ViewGroup)?.removeView(bgView)
                        bgView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            AndroidView(
                // 关键：复用宿主传入的同一个 View 实例，保证 FragmentManager 的
                // container id 与 Fragment 的宿主容器始终是同一个对象。
                // 若 container 已被 add 到其他 parent（如 Activity root），先移除再交给 AndroidView。
                factory = {
                    (contentView.parent as? ViewGroup)?.removeView(contentView)
                    contentView
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )
        }

        // ---------- 以下全部在录制层之外：玻璃是兄弟节点 ----------

        if (showGlassTopBar) {
            LiquidGlassTopBar(
                // 不做固定顶栏：不显示全局标题，避免与页面自身标题重复占位。
                title = "",
                backdrop = backdrop,
                isDarkTheme = isDarkTheme,
                navAlpha = navAlpha,
                // 修复：顶栏模糊强度接入「液态玻璃模糊强度 glassBlur(0-60)」设置，模糊可调。
                // 映射到 0~16dp 模糊半径；默认 glassBlur(0) 时用原生 8dp。
                blurRadius = ((MoyunApp.prefs.glassBlur * 16f) / 60f).dp.coerceAtLeast(0.dp),
                // 【关键】总高度 = 状态栏 inset + 标题区，整块模糊从 y=0（状态栏底下）开始盖。
                // 只给 TOP_BAR_HEIGHT 会被状态栏整块挡住 → 视觉上等于"顶栏没做"。
                height = topInset + GlassTokens.TOP_BAR_HEIGHT,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // 55e76321 修复：底栏 UI 配色模式（navUiMode）在液态玻璃模式下同样生效，
        // 不再是无入口的失效设置。跟随全局主题使用 surfaceContainer + 透明度滑块；
        // 独立深/浅玻璃与主题色实心按固定配色渲染。
        val glassAlpha = GlassTokens.glassSurfaceAlpha(isDarkTheme, navAlpha)
        val containerColor = when (navUiMode) {
            // 【修复透明度滑块失效】此前对独立深/浅玻璃 copy(alpha = glassAlpha.coerceAtLeast(0.72f))，
            // 把滑块映射出的 0.04~0.44 全部抬到 0.72 → 滑块怎么拖都没变化。
            // 现在直接使用 glassAlpha（API<31 时它本身就是 0.96 近不透明回退，可读性有保障）。
            PrefsManager.NAV_UI_DARK -> Color(0xCC14161A).copy(alpha = glassAlpha)
            PrefsManager.NAV_UI_LIGHT -> Color(0xCCF4F6FA).copy(alpha = glassAlpha)
            PrefsManager.NAV_UI_ACCENT -> MaterialTheme.colorScheme.primary.copy(alpha = glassAlpha.coerceAtLeast(0.60f))
            else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha)
        }

        if (showGlassBottomBar) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = bottomInset + GlassTokens.BOTTOM_GAP)
            ) {
                LiquidGlassBottomBar(
                    selectedIndex = selectedIndex,
                    onTabSelected = {
                        selectedIndex = it
                        onTabSelectedState.value(it)
                    },
                    backdrop = backdrop,
                    // API < 31 时这里是 0.96f 近不透明回退（见 GlassTokens 说明）。
                    containerColor = containerColor,
                    accentColor = MaterialTheme.colorScheme.primary,
                    isLightTheme = !isDarkTheme,
                    // 修复：底栏模糊强度同样接入「液态玻璃模糊强度 glassBlur(0-60)」设置，
                    // 与顶栏保持一致，底栏模糊可调。
                    blurRadius = ((MoyunApp.prefs.glassBlur * 16f) / 60f).dp.coerceAtLeast(0.dp)
                )
            }
        } else if (legacyNavBar != null) {
            // 底栏非玻璃：回退到传统 View 底栏（FloatingNavBar，按 navStyle 渲染 pill/compact/icon）。
            // 复用 MainActivity 创建的同一实例，避免重建状态丢失。
            AndroidView(
                factory = {
                    (legacyNavBar.parent as? ViewGroup)?.removeView(legacyNavBar)
                    legacyNavBar
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(legacyNavModifier)
            )
        }
    }
}

/**
 * 创建一个透明背景、`clipChildren=false` 的 Fragment 宿主容器。
 *
 * 抽成工厂函数是为了让宿主创建的实例**只能**通过本函数产出，
 * 避免各处 `FrameLayout(this)` 参数不一致导致 Fragment 重叠（历史 bug：
 * 见 `MainActivity.switchTo` 里「只隐藏本地 map 会导致重建后多个页面同时可见」的注释）。
 */
fun createGlassContentHost(context: Context): FrameLayout = FrameLayout(context).apply {
    layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    // 透明背景：让底层的全局动态天气背景（GL / Canvas）透上来。
    setBackgroundColor(AndroidColor.TRANSPARENT)
    clipChildren = false
}
