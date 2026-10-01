package com.moyun.weather.dlam.ui.nav

import android.content.Context
import android.os.Build
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController

class FloatingNavBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private data class Tab(val item: LinearLayout, val icon: ImageView, val label: TextView)

    private val tabs = ArrayList<Tab>()
    private var selectedIndex = 0
    var onTabSelected: ((Int) -> Unit)? = null
    private lateinit var palette: Palette

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(8.dp(), 10.dp(), 8.dp(), 10.dp())
        elevation = 18f

        // 底栏 UI 样式：pill 浮动胶囊(图标在上) / compact 紧凑横条(图标左标签右) / icon 极简(仅图标) / capsule 灵动胶囊
        val navStyle = MoyunApp.prefs.navStyle
        // 灵动胶囊：仿灵动岛/流体云的深色悬浮胶囊，默认仅显示图标，选中项展开胶囊高亮
        val isCapsule = navStyle == PrefsManager.NAV_STYLE_CAPSULE
        val iconOnly = navStyle == PrefsManager.NAV_STYLE_ICON || isCapsule

        val icons = intArrayOf(
            R.drawable.ic_tab_weather,
            R.drawable.ic_tab_details,
            R.drawable.ic_tab_features,
            R.drawable.ic_tab_about
        )
        val labels = arrayOf("天气", "详情", "功能", "关于")
        for (i in icons.indices) {
            val item = LinearLayout(context).apply {
                orientation = if (navStyle == PrefsManager.NAV_STYLE_COMPACT) HORIZONTAL else VERTICAL
                gravity = Gravity.CENTER
                val lp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                layoutParams = lp
                isClickable = true
                setOnClickListener { select(i, fromUser = true) }
                if (navStyle == PrefsManager.NAV_STYLE_COMPACT) {
                    setPadding(0, 0, 0, 0)
                }
            }
            val icon = ImageView(context).apply {
                setImageResource(icons[i])
                val lp = LayoutParams(24.dp(), 24.dp())
                if (navStyle == PrefsManager.NAV_STYLE_COMPACT) {
                    lp.marginEnd = 6.dp()
                }
                layoutParams = lp
            }
            val label = TextView(context).apply {
                text = labels[i]
                textSize = 11f
                gravity = Gravity.CENTER
                setPadding(0, 4.dp(), 0, 0)
                if (iconOnly) {
                    visibility = GONE
                }
            }
            if (navStyle == PrefsManager.NAV_STYLE_COMPACT || isCapsule) {
                item.addView(icon)
                item.addView(label)
            } else {
                item.addView(icon)
                item.addView(label)
            }
            addView(item)
            tabs.add(Tab(item, icon, label))
        }
    }

    fun applyStyle(palette: Palette, alphaPercent: Int) {
        // 底拦 UI 可独立于全局主题：navUiMode != theme 时使用固定配色
        val effective = ThemeController.navBarPalette(palette, MoyunApp.prefs.navUiMode)
        this.palette = effective

        val isCapsule = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_CAPSULE
        if (isCapsule) {
            // 灵动胶囊：固定深色胶囊底（透明度滑块只控底色 alpha），不随全局主题翻色，
            // 观感对齐 iOS 灵动岛 / OPPO 流体云的常驻深色胶囊。
            val a = (alphaPercent.coerceIn(0, 100) * 2.55f).toInt().coerceIn(24, 246)
            val bg = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 999f.dp2px().toFloat()
                setColor((a shl 24) or 0x0E1013)
                setStroke(
                    1.dp2px().coerceAtLeast(1),
                    android.graphics.Color.parseColor("#33FFFFFF")
                )
            }
            background = bg
            elevation = 0f
            refreshTabs()
            return
        }

        // 只有「液态玻璃」底栏样式才走玻璃模糊；传统三样式（浮动胶囊/紧凑横条/极简图标）
        // 直接应用底栏透明度滑块，避免 glassAlpha 默认值劫持导致透明度无法调节。
        val glassActive = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_GLASS
        // 【修复滑块失真】此前 glassActive 时做 alpha*0.82+18 的映射：
        // 滑块 0→18、50→59，前段拖动几乎无变化，用户感知"调节无效"。
        // 现在所有样式都直接 1:1 应用滑块值（玻璃模式的面板不透明度由
        // GlassTokens.glassSurfaceAlpha 单独控制，两套参数互不劫持）。
        val resolvedAlpha = alphaPercent.coerceIn(0, 100)

        background = ThemeController.navBackground(effective, resolvedAlpha)

        // 低透明度 / 玻璃模式下关闭 elevation 投影，避免透明底上出现黑斑
        elevation = if (resolvedAlpha < 35 || glassActive) 0f else 18f

        refreshTabs()
    }

    fun select(index: Int, fromUser: Boolean = false) {
        if (index == selectedIndex && fromUser) return
        selectedIndex = index
        refreshTabs()
        if (fromUser) onTabSelected?.invoke(index)
    }

    private fun refreshTabs() {
        if (!::palette.isInitialized) return
        val isCapsule = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_CAPSULE
        tabs.forEachIndexed { i, tab ->
            val selected = i == selectedIndex
            if (isCapsule) {
                // 灵动胶囊：图标恒白，选中项加半透明白胶囊高亮 + 轻微放大观感
                val color = if (selected) 0xFFFFFFFF.toInt() else 0xB3FFFFFF.toInt()
                tab.icon.setColorFilter(color)
                tab.label.setTextColor(color)
                tab.item.background = if (selected) {
                    android.graphics.drawable.GradientDrawable().apply {
                        cornerRadius = 999f.dp2px().toFloat()
                        setColor(0x2EFFFFFF)
                    }
                } else null
                tab.item.setPadding(
                    if (selected) 18.dp2px() else 14.dp2px(),
                    8.dp2px(),
                    if (selected) 18.dp2px() else 14.dp2px(),
                    8.dp2px()
                )
                tab.item.alpha = 1f
            } else {
                val color = if (selected) palette.accentColor else palette.subTextColor
                tab.icon.setColorFilter(color)
                tab.label.setTextColor(color)
                tab.label.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                tab.item.alpha = if (selected) 1f else 0.75f
            }
        }
    }

    private fun Int.dp(): Int = dp2px()
    private fun Int.dp2px(): Int = (this * resources.displayMetrics.density).toInt()
    private fun Float.dp2px(): Int = (this * resources.displayMetrics.density).toInt()
}
