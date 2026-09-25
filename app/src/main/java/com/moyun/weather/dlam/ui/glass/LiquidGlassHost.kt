package com.moyun.weather.dlam.ui.glass

import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
 * @param tabRequest 外部请求切换的 tab（如功能页 AI 助手跳回天气页），-1 表示不请求。
 */
@Composable
fun LiquidGlassHost(
    contentView: FrameLayout,
    isDarkTheme: Boolean,
    onTabSelected: (Int) -> Unit,
    tabRequest: Int = -1,
    initialIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember { mutableIntStateOf(initialIndex) }
    val onTabSelectedState = rememberUpdatedState(onTabSelected)

    LaunchedEffect(tabRequest) {
        if (tabRequest in 0 until LiquidGlassNavItems.count) selectedIndex = tabRequest
    }

    // 【必须实时读取，不能缓存成常量】手势/三键导航切换、横屏、分屏都会改变导航栏高度。
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 顶栏 112dp / 底栏 inset + 92dp 的内容预留。
    val contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = GlassTokens.CONTENT_TOP_PADDING,
        bottom = bottomInset + GlassTokens.CONTENT_BOTTOM_PADDING_BASE
    )

    val backdrop = rememberLayerBackdrop()

    Box(modifier.fillMaxSize()) {

        // ---------- 被录制的层：只包含页面内容，绝不包含任何玻璃 ----------
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
            // 【刻意不加 .background(...)】
            // 本项目的动态天气背景（GLWeatherView / DynamicWeatherBackground）绘制在
            // root 的更底层，必须透过 container 显出来。若在这里铺一层不透明色，
            // 动态背景会被完全盖住——这是本工程与 ShizukuNext 最大的差异
            // （NextScaffold.kt:108 有 background，因为那边不需要透出下层 View 背景）。
        ) {
            AndroidView(
                // 关键：复用宿主传入的同一个 View 实例，保证 FragmentManager 的
                // container id 与 Fragment 的宿主容器始终是同一个对象。
                factory = { contentView },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )
        }

        // ---------- 以下全部在录制层之外：玻璃是兄弟节点 ----------

        LiquidGlassTopBar(
            title = LiquidGlassNavItems.titles.getOrElse(selectedIndex) { "" },
            backdrop = backdrop,
            isDarkTheme = isDarkTheme,
            modifier = Modifier.align(Alignment.TopCenter)
        )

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
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(
                    alpha = GlassTokens.glassSurfaceAlpha(isDarkTheme)
                ),
                accentColor = MaterialTheme.colorScheme.primary,
                isLightTheme = !isDarkTheme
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
