package com.moyun.weather.dlam.ui.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.liquid.backdrop.Backdrop
import com.moyun.weather.dlam.liquid.tabs.LiquidBottomTab
import com.moyun.weather.dlam.liquid.tabs.LiquidBottomTabs

/**
 * 墨云天气的底栏导航项。
 *
 * **复用项目现有业务导航**（`ui/nav/FloatingNavBar.kt:38-44` 的图标与文案，以及
 * `MainActivity.kt:399-404` 的 Fragment 映射），不另造页面：
 * `0=天气 WeatherFragment` / `1=详情 DetailsFragment` / `2=功能 FeaturesFragment` / `3=关于 AboutFragment`。
 */
object LiquidGlassNavItems {
    val icons = intArrayOf(
        R.drawable.ic_tab_weather,
        R.drawable.ic_tab_details,
        R.drawable.ic_tab_features,
        R.drawable.ic_tab_about
    )

    /** 与 `FloatingNavBar.kt:44` 完全一致的文案。 */
    val labels = arrayOf("天气", "详情", "功能", "关于")

    /** 顶栏标题用的页面名，顺序与 [labels] 对应。 */
    val titles = labels

    val count: Int get() = icons.size
}

/**
 * 液态玻璃动态模糊底栏（真实 backdrop 采样）。
 *
 * 内部直接使用 liquid 引擎的 `LiquidBottomTabs`（三层结构：可见胶囊 → 隐形采样层 → 指示器），
 * **不要在这里删改任何一层**：
 * - 中间那层 `.alpha(0f)` 的 Row 是 `tabsBackdrop` 的**唯一录制源**；
 *   删掉它，指示器的折射会退化成纯色圆盘（坑 4）。
 * - 它同时带 `.clearAndSetSemantics {}`，否则 TalkBack 会把每个 tab 朗读两遍（坑 9）。
 *
 * ## API < 31 降级
 *
 * [containerColor] 由调用方传入，必须是 `GlassTokens.glassSurfaceAlpha(...)` 的结果——
 * 在 API 26~30 上它是 **0.96f 的近不透明回退**，因为此时 `blur()`/`lens()` 静默失效
 * （`Blur.kt:14`、`Lens.kt:22`），半透明底会让页面内容直接穿透玻璃、与图标文字糊在一起。
 */
@Composable
fun LiquidGlassBottomBar(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    accentColor: Color = Color.Unspecified,
    isLightTheme: Boolean = true,
    blurRadius: Dp = 8.dp
) {
    // 【根因修复：点击底栏后指示器不移动】
    // selectedTabIndex 的类型是 `() -> Int`，引擎内部用
    // `snapshotFlow { selectedTabIndex() }` 去观察它。
    // 如果直接传 `{ selectedIndex }`，这个 lambda 会把**当前 Int 值捕获进去**：
    // selectedIndex 变化时虽然会重组出新的 lambda，但引擎的
    // `LaunchedEffect(dampedDragAnimation)` 并不随之重启（key 没变），
    // 于是 snapshotFlow 一直在调用**旧 lambda**，永远读到初始值 →
    // animateToValue 永不触发 → 指示器卡死不动。
    // 正确做法：用 rememberUpdatedState 持有最新值，再 remember 出一个**稳定**的
    // lambda 去读它。这样 lambda 实例不变（effect 不重启），读到的值却是实时的。
    val selectedState = rememberUpdatedState(selectedIndex)
    val selectedProvider = remember { { selectedState.value } }

    // 底栏图标/文字颜色必须显式跟着背景明暗走：
    // 之前完全依赖 MaterialTheme 的 LocalContentColor（浅色主题=近黑），
    // 而玻璃底色是按「真实背景」取的深色 → 未选中项就成了深色底上的黑字，看不清。
    // 选中项给满不透明度，未选中项压到 0.72 以保持层次。
    val contentColor = if (isLightTheme) Color(0xFF16181D) else Color(0xFFF2F4F8)

    Row(
        modifier
            // 横屏 / 平板上不要把胶囊拉成一条超长条。
            .widthIn(max = GlassTokens.TAB_BAR_MAX_WIDTH)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidBottomTabs(
            // 稳定 lambda + 实时取值，详见上方「根因修复」注释。
            selectedTabIndex = selectedProvider,
            onTabSelected = onTabSelected,
            backdrop = backdrop,
            tabsCount = LiquidGlassNavItems.count,
            containerColor = containerColor,
            accentColor = accentColor,
            // 【必须显式传】默认值 `!isSystemInDarkTheme()` 与项目自己的主题判定不一致，
            // 会导致应用内切换日夜模式后玻璃取色不跟着变（坑 10）。
            isLightTheme = isLightTheme,
            // 修复：底栏模糊强度接入「液态玻璃模糊强度 glassBlur(0-60)」设置，模糊可调。
            blurRadius = blurRadius,
            modifier = Modifier.weight(1f)
        ) {
            LiquidGlassNavItems.labels.forEachIndexed { index, label ->
                val selected = selectedIndex == index
                // 【可读性修复】未选中项此前 0.72 不透明度，在明亮天空背景的浅色玻璃上
                // 图标与文字几乎隐形（用户截图圈选「功能」tab 看不清）。
                // 提升到 0.9 保持层次的同时确保可读；选中项满不透明度。
                val itemColor = contentColor.copy(alpha = if (selected) 1f else 0.9f)
                LiquidBottomTab(
                    onClick = { onTabSelected(index) },
                    selected = selected
                ) {
                    Icon(
                        painter = painterResource(LiquidGlassNavItems.icons[index]),
                        // 图标 contentDescription 传 null：下面的文字已经提供了无障碍标签。
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = itemColor
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = itemColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
