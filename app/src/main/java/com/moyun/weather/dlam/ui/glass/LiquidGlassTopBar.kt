package com.moyun.weather.dlam.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moyun.weather.dlam.liquid.backdrop.Backdrop
import com.moyun.weather.dlam.liquid.backdrop.drawBackdrop
import com.moyun.weather.dlam.liquid.backdrop.effects.blur
import com.moyun.weather.dlam.liquid.backdrop.effects.vibrancy

/**
 * 全局单一玻璃顶栏。
 *
 * 参考 `Shizuku-master/.../NextScaffold.kt:241-310` 的 `NextTopBarGlass`，
 * 但**已解耦** Shizuku 的 `R` / `ThemeHelper` / `AppCompatDelegate`：
 * 标题与 actions 由调用方传入，配色取自本项目的 `MaterialTheme.colorScheme`。
 *
 * ## 采样的正确性（三条铁律之一）
 *
 * 本组件**只消费** [backdrop]，绝不自己去 `layerBackdrop`。调用方必须把
 * `layerBackdrop(backdrop)` 挂在**只包含页面内容**的 Box 上，且本顶栏是该 Box 的
 * **兄弟节点**。否则玻璃会采样到自己，表现为纯色块/黑块或递归泛白。
 *
 * ## 底边必须是渐隐而不是硬边
 *
 * `onDrawSurface` 只能叠一层**颜色**，模糊像素本身仍然存在，所以底边依然是刀切硬边。
 * 真正要淡出的是**模糊结果本身**——这由 `onDrawBackdrop` 里的 `DstIn` 垂直渐变完成。
 * 四个 canvas 调用（`save` / `saveLayer` / `restore` / `restore`）**一个都不能少且必须成对**，
 * 漏掉 `saveLayer` 会让 `DstIn` 作用到整个画布、把页面其它内容一起擦掉。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassTopBar(
    title: String,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false,
    navAlpha: Int = -1,
    blurRadius: Dp = GlassTokens.BLUR_RADIUS,
    /**
     * 顶栏总高度。**必须显式传入 `状态栏高度 + TOP_BAR_HEIGHT`**：
     * 玻璃顶栏是从屏幕最顶端（y=0，状态栏底下）开始盖的整块模糊，
     * 只给 TOP_BAR_HEIGHT 的话整块都会被状态栏挡住，等于没做（用户反馈「层进式模糊顶栏没做」）。
     */
    height: Dp = GlassTokens.TOP_BAR_HEIGHT
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val glassSurfaceAlpha = GlassTokens.glassSurfaceAlpha(isDarkTheme, navAlpha)

    Box(
        modifier
            .fillMaxWidth()
            .height(height)
    ) {
        // 【铁律 2】保持玻璃面板是**一整个连续 layer**。
        // 拆成多个分别采样的块会产生可见接缝，并让 56/84dp 处的模糊发生跳变。
        Box(
            Modifier
                .fillMaxSize()
                // 【铁律 3】外层 graphicsLayer 必须显式 Offscreen，
                // 否则内层的 renderEffect / clip 会失效 → 圆角变方角、渐变被抹平。
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(0.dp) },
                    highlight = null,
                    shadow = null,
                    effects = {
                        vibrancy()
                        // API < 31 时 blur() 在 Blur.kt:14 静默 return，这里不会报错。
                        blur(blurRadius.toPx())
                    },
                    onDrawBackdrop = { drawBackdrop ->
                        // 淡出的是模糊后的像素本身，而不只是那层色。
                        // 这样页面才能在顶栏下方平滑地透上来。
                        //
                        // 四个 canvas 调用必须严格成对出现：
                        //   save()      —— 保存当前画布状态
                        //   saveLayer() —— 建一个独立图层，让 DstIn 只作用于图层内容
                        //   restore()   —— 结束图层合成
                        //   restore()   —— 恢复画布状态
                        // 漏掉 saveLayer 会让 DstIn 直接作用到整个画布，
                        // 把页面其它内容一起擦掉（坑 6）。
                        drawIntoCanvas { canvas ->
                            val bounds = ComposeRect(0f, 0f, size.width, size.height)
                            canvas.save()
                            canvas.saveLayer(bounds, Paint())
                            drawBackdrop()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.White,
                                    0.46f to Color.White.copy(alpha = 0.82f),
                                    0.78f to Color.White.copy(alpha = 0.3f),
                                    1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                            canvas.restore()
                            canvas.restore()
                        }
                    },
                    onDrawSurface = {
                        // 颜色渐变是**第二套独立**的衰减曲线，与上面的几何渐变都要保留。
                        drawRect(
                            Brush.verticalGradient(
                                0f to surfaceColor.copy(alpha = glassSurfaceAlpha),
                                0.42f to surfaceColor.copy(alpha = glassSurfaceAlpha * 0.78f),
                                0.78f to surfaceColor.copy(alpha = glassSurfaceAlpha * 0.34f),
                                1f to Color.Transparent
                            )
                        )
                    }
                )
        )

        // 【修复：顶栏模糊层遮挡按钮导致点击无响应】
        // 原实现使用 Material3 TopAppBar（内部 Surface 为命中目标），在玻璃层覆盖到页眉按钮区域时
        // 会拦截触摸，使下方按钮（语音/城市切换）点击不灵敏或失效。
        // 现改为**纯绘制、无交互**的标题文本：顶栏不再持有任何 clickable/pointerInput 节点，
        // 触摸事件自然穿透到下层内容，按钮恢复响应；各页面仍自行绘制自己的标题。
        if (title.isNotBlank()) {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 14.dp)
            )
        }
    }
}
