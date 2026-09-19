package com.moyun.weather.dlam.ui.lab

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.materialkolor.rememberDynamicColorScheme

/**
 * 组件实验室：集中展示本次集成的 Compose 开源组件
 *  - Kyant0 Shapes：iOS 连续曲率形状
 *  - Kyant0 AndroidLiquidGlass(Backdrop)：液态玻璃
 *  - MaterialKolor：种子色动态 Material 3 取色
 */
class ComposeLabActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 修复「组件实验室无效」：
        // 原写法 `MaterialTheme { LabScreen() }` 未指定 colorScheme，Compose 顶层主题走默认值，
        // 配合液态玻璃 backdrop 的运行时着色器，在部分设备上会出现内容不渲染/透明。
        // 这里显式用 MaterialKolor 以种子色生成整套 M3 colorScheme 传入 MaterialTheme，
        // 保证 Surface/背景稳定渲染，再在其上演示三个组件。
        setContent {
            val scheme = rememberDynamicColorScheme(
                seedColor = Color(0xFF2F88FF),
                isDark = false
            )
            MaterialTheme(colorScheme = scheme) {
                LabScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabScreen() {
    Scaffold(
        topBar = { TopAppBar(title = { Text("组件实验室") }) }
    ) { inner ->
        Column(
            Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            SectionTitle("AndroidLiquidGlass 液态玻璃")
            LiquidGlassDemo()

            SectionTitle("Shapes 连续曲率形状")
            ShapesDemo()

            SectionTitle("MaterialKolor 动态取色")
            MaterialKolorDemo()

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/** 彩色风景 + 玻璃卡片（API 31+ 启用模糊，低版本降级半透明） */
@Composable
private fun LiquidGlassDemo() {
    // 玻璃后方“风景”的画布版本（供 Backdrop 录制）
    val backdrop = rememberCanvasBackdrop { drawGlassLandscape() }
    val shape = RoundedRectangle(28.dp, RoundedCornerStyle.Continuous)

    Box(
        Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(shape)
            .background(Color(0xFF6FC9FF))
    ) {
        CanvasLandscapeStatic()

        val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = { blur(26f) },
                onDrawSurface = {
                    drawRect(Color.White.copy(alpha = 0.22f))
                }
            )
        } else {
            Modifier.background(Color.White.copy(alpha = 0.55f))
        }

        Column(
            Modifier
                .align(Alignment.Center)
                .then(glassModifier)
                .padding(horizontal = 34.dp, vertical = 22.dp)
        ) {
            Text(
                "Liquid Glass",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Text(
                "模糊 · 折射 · 高光",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

/** DrawScope 内绘制彩色背景（供 CanvasBackdrop 使用） */
private fun DrawScope.drawGlassLandscape() {
    drawRect(Color(0xFF6FC9FF))
    drawCircle(
        Color(0xFFFFD54F),
        size.minDimension * 0.22f,
        center = Offset(size.width * 0.82f, size.height * 0.20f)
    )
    drawCircle(
        Color(0xFFFF8A80),
        size.minDimension * 0.30f,
        center = Offset(size.width * 0.18f, size.height * 0.78f)
    )
    drawCircle(
        Color(0xFFB388FF),
        size.minDimension * 0.22f,
        center = Offset(size.width * 0.70f, size.height * 0.82f)
    )
}

/** 与 drawGlassLandscape 同构的静态 Compose 版本，作为玻璃卡片真实底图 */
@Composable
private fun CanvasLandscapeStatic() {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 26.dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFD54F))
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 12.dp)
                .size(76.dp)
                .clip(CircleShape)
                .background(Color(0xFFFF8A80))
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 40.dp, bottom = 6.dp)
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFFB388FF))
        )
    }
}

/** 相同圆角半径下，传统圆弧与连续曲率（iOS 风格）对比 */
@Composable
private fun ShapesDemo() {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(104.dp)
                    .clip(RoundedRectangle(26.dp, RoundedCornerStyle.Circular))
                    .background(Color(0xFF4E9BFF))
            )
            Spacer(Modifier.height(8.dp))
            Text("Circular 传统圆角", style = MaterialTheme.typography.bodySmall)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(104.dp)
                    .clip(RoundedRectangle(26.dp, RoundedCornerStyle.Continuous))
                    .background(Color(0xFF18C2A6))
            )
            Spacer(Modifier.height(8.dp))
            Text("Continuous 连续曲率", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** 切换种子色，实时生成整套 Material 3 配色 */
@Composable
private fun MaterialKolorDemo() {
    val seeds = listOf(
        Color(0xFF2F88FF),
        Color(0xFF12B886),
        Color(0xFFFF6B6B),
        Color(0xFF9C57FF),
        Color(0xFFFF9500)
    )
    var seed by remember { mutableStateOf(seeds.first()) }
    val scheme = rememberDynamicColorScheme(seedColor = seed, isDark = false)

    Card {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                seeds.forEach { c ->
                    SeedDot(color = c, selected = c == seed) { seed = c }
                }
            }

            Spacer(Modifier.height(16.dp))
            Swatch("Primary", scheme.primary, scheme.onPrimary)
            Swatch("Secondary", scheme.secondary, scheme.onSecondary)
            Swatch("Tertiary", scheme.tertiary, scheme.onTertiary)
            Swatch("Primary Container", scheme.primaryContainer, scheme.onPrimaryContainer)
        }
    }
}

/** 种子色圆点，无涟漪，选中显示外圈 */
@Composable
private fun SeedDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .then(
                if (selected) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.outline, CircleShape)
                } else Modifier
            )
    )
}

@Composable
private fun Swatch(name: String, bg: Color, fg: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(40.dp)
            .clip(RoundedRectangle(12.dp, RoundedCornerStyle.Continuous))
            .background(bg)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}
