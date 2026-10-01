package com.moyun.weather.dlam.ui.lab

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import com.moyun.weather.dlam.ui.BaseActivity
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.materialkolor.rememberDynamicColorScheme
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp

/**
 * 组件实验室：Shapes 连续曲率、AndroidLiquidGlass 液态玻璃、MaterialKolor 动态取色。
 * 三项均可实时调节，并一键应用到全 App（写入偏好，由 ThemeController 全局生效）。
 */
class ComposeLabActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scheme = rememberDynamicColorScheme(seedColor = Color(0xFF2F88FF), isDark = false)
            MaterialTheme(colorScheme = scheme) { LabScreen() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text("组件实验室") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(2.dp))
            ApplyPanel()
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

/** 全局应用 / 重置面板 */
@Composable
private fun ApplyPanel() {
    val ctx = LocalContext.current
    val prefs = MoyunApp.prefs
    var radius by remember { mutableFloatStateOf(if (prefs.shapeRadius > 0) prefs.shapeRadius.toFloat() else 22f) }
    var glass by remember { mutableFloatStateOf(if (prefs.glassAlpha >= 0) prefs.glassAlpha.toFloat() else 40f) }
    var continuous by remember { mutableStateOf(prefs.shapeMode == 1) }

    fun restart() {
        ctx.startActivity(Intent(ctx, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("全局外观调节（应用后全 App 生效）", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Text("卡片圆角：${radius.toInt()} dp")
            Slider(value = radius, onValueChange = { radius = it }, valueRange = 6f..36f)
            Text("玻璃不透明度：${glass.toInt()}%（越小越透）")
            Slider(value = glass, onValueChange = { glass = it }, valueRange = 5f..100f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("连续曲率形状", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Switch(checked = continuous, onCheckedChange = { continuous = it })
            }
            Text("开启后全 App Compose 卡片使用连续曲率（View 端传统圆角不变）",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    prefs.shapeRadius = radius.toInt()
                    prefs.glassAlpha = glass.toInt()
                    prefs.shapeMode = if (continuous) 1 else 0
                    restart()
                }) { Text("应用形状与玻璃") }
                OutlinedButton(onClick = {
                    prefs.shapeRadius = 0
                    prefs.glassAlpha = -1
                    prefs.dynamicSeed = 0
                    restart()
                }) { Text("全部重置") }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun LiquidGlassDemo() {
    val prefs = MoyunApp.prefs
    val backdrop = rememberCanvasBackdrop { drawGlassLandscape() }
    var blurAmt by remember { mutableFloatStateOf(prefs.glassBlur.coerceIn(0, 60).toFloat()) }
    var alpha by remember { mutableFloatStateOf(prefs.glassHighlight.coerceIn(0, 60).toFloat() / 100f) }
    val shape = RoundedRectangle(28.dp, RoundedCornerStyle.Continuous)
    Column {
        Box(
            Modifier.fillMaxWidth().height(180.dp).clip(shape).background(Color(0xFF6FC9FF))
        ) {
            CanvasLandscapeStatic()
            val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.drawBackdrop(
                    backdrop = backdrop, shape = { shape },
                    effects = { blur(blurAmt) },
                    onDrawSurface = { drawRect(Color.White.copy(alpha = alpha)) }
                )
            } else {
                Modifier.background(Color.White.copy(alpha = (alpha + 0.35f).coerceAtMost(0.9f)))
            }
            Column(
                Modifier.align(Alignment.Center).then(glassModifier)
                    .padding(horizontal = 34.dp, vertical = 22.dp)
            ) {
                Text("Liquid Glass", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("模糊 · 折射 · 高光", style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f))
            }
        }
        Text("模糊强度：${blurAmt.toInt()}")
        Slider(value = blurAmt, onValueChange = { blurAmt = it; prefs.glassBlur = it.toInt() }, valueRange = 0f..60f)
        Text("高光透明度：${"%.2f".format(alpha)}")
        Slider(value = alpha, onValueChange = { alpha = it; prefs.glassHighlight = (it * 100).toInt() }, valueRange = 0f..0.6f)
    }
}

private fun DrawScope.drawGlassLandscape() {
    drawRect(Color(0xFF6FC9FF))
    drawCircle(Color(0xFFFFD54F), size.minDimension * 0.22f, center = Offset(size.width * 0.82f, size.height * 0.20f))
    drawCircle(Color(0xFFFF8A80), size.minDimension * 0.30f, center = Offset(size.width * 0.18f, size.height * 0.78f))
    drawCircle(Color(0xFFB388FF), size.minDimension * 0.22f, center = Offset(size.width * 0.70f, size.height * 0.82f))
}

@Composable
private fun CanvasLandscapeStatic() {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 26.dp).size(54.dp)
            .clip(CircleShape).background(Color(0xFFFFD54F)))
        Box(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 12.dp).size(76.dp)
            .clip(CircleShape).background(Color(0xFFFF8A80)))
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 40.dp, bottom = 6.dp).size(56.dp)
            .clip(CircleShape).background(Color(0xFFB388FF)))
    }
}

@Composable
private fun ShapesDemo() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(104.dp).clip(RoundedRectangle(26.dp, RoundedCornerStyle.Circular))
                .background(Color(0xFF4E9BFF)))
            Spacer(Modifier.height(8.dp))
            Text("Circular 传统圆角", style = MaterialTheme.typography.bodySmall)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(104.dp).clip(RoundedRectangle(26.dp, RoundedCornerStyle.Continuous))
                .background(Color(0xFF18C2A6)))
            Spacer(Modifier.height(8.dp))
            Text("Continuous 连续曲率", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MaterialKolorDemo() {
    val seeds = listOf(
        Color(0xFF2F88FF), Color(0xFF12B886), Color(0xFFFF6B6B),
        Color(0xFF9C57FF), Color(0xFFFF9500)
    )
    var seed by remember { mutableStateOf(seeds.first()) }
    var dark by remember { mutableStateOf(false) }
    val scheme = rememberDynamicColorScheme(seedColor = seed, isDark = dark)
    val prefs = MoyunApp.prefs
    Card {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                seeds.forEach { c -> SeedDot(color = c, selected = c == seed) { seed = c } }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("深色方案", Modifier.padding(end = 8.dp))
                Switch(checked = dark, onCheckedChange = { dark = it })
            }
            Spacer(Modifier.height(6.dp))
            Swatch("Primary", scheme.primary, scheme.onPrimary)
            Swatch("Secondary", scheme.secondary, scheme.onSecondary)
            Swatch("Tertiary", scheme.tertiary, scheme.onTertiary)
            Swatch("Primary Container", scheme.primaryContainer, scheme.onPrimaryContainer)
            Spacer(Modifier.height(10.dp))
            val ctx = LocalContext.current
            var showConflict by remember { mutableStateOf(false) }
            Button(onClick = {
                // 动态强调色会覆盖当前主题的强调色：若当前并非默认主题，先弹窗确认，
                // 用户同意后再落地，避免与现有主题/UI 冲突导致观感突变。
                val customTheme = prefs.theme != com.moyun.weather.dlam.data.PrefsManager.THEME_NOTIF
                if (customTheme && prefs.dynamicSeed == 0) {
                    showConflict = true
                } else {
                    applySeed(ctx, prefs, seed)
                }
            }) { Text("应用该强调色到全 App") }
            if (showConflict) {
                AlertDialog(
                    onDismissRequest = { showConflict = false },
                    title = { Text("与当前主题冲突") },
                    text = { Text("动态强调色将覆盖「${themeLabel(prefs.theme)}」主题原有的强调色。确认后全 App 强调色与图标着色会随之改变。") },
                    confirmButton = { TextButton(onClick = {
                        showConflict = false
                        applySeed(ctx, prefs, seed)
                    }) { Text("仍要应用") } },
                    dismissButton = { TextButton(onClick = { showConflict = false }) { Text("取消") } }
                )
            }
        }
    }
}

@Composable
private fun SeedDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(color)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.outline, CircleShape) else Modifier)
    )
}

@Composable
private fun Swatch(name: String, bg: Color, fg: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).height(40.dp)
            .clip(RoundedRectangle(12.dp, RoundedCornerStyle.Continuous))
            .background(bg).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { Text(name, color = fg, style = MaterialTheme.typography.labelLarge) }
}

private fun applySeed(ctx: android.content.Context, prefs: com.moyun.weather.dlam.data.PrefsManager, seed: androidx.compose.ui.graphics.Color) {
    prefs.dynamicSeed = seed.toArgb()
    ctx.startActivity(Intent(ctx, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    })
}

private fun themeLabel(theme: String): String = when (theme) {
    com.moyun.weather.dlam.data.PrefsManager.THEME_BILIPAI -> "BiliPai 原生"
    com.moyun.weather.dlam.data.PrefsManager.THEME_COLOROS -> "ColorOS 17"
    com.moyun.weather.dlam.data.PrefsManager.THEME_NOTIF -> "实况通知"
    else -> "OPPO 天气"
}
