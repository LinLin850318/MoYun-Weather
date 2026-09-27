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

        // 底栏 UI 样式：pill 浮动胶囊(图标在上) / compact 紧凑横条(图标左标签右) / icon 极简(仅图标)
        val navStyle = MoyunApp.prefs.navStyle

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
                if (navStyle == PrefsManager.NAV_STYLE_ICON) {
                    visibility = GONE
                }
            }
            if (navStyle == PrefsManager.NAV_STYLE_COMPACT) {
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

        // 只有「液态玻璃」底栏样式才走玻璃模糊；传统三样式（浮动胶囊/紧凑横条/极简图标）
        // 直接应用底栏透明度滑块，避免 glassAlpha 默认值劫持导致透明度无法调节。
        val glassActive = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_GLASS
        // 液态玻璃与底拦透明度协调：玻璃激活时底拦也走磨砂模糊，
        // 并以底拦透明度滑块为主控，避免两个透明度叠加导致滑块失效。
        val resolvedAlpha = if (glassActive) {
            // 玻璃模式下给一个不低于 18% 的可读底，其余由滑块控制
            (alphaPercent.coerceIn(0, 100) * 0.82f + 18f).toInt().coerceIn(0, 100)
        } else alphaPercent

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
        tabs.forEachIndexed { i, tab ->
            val selected = i == selectedIndex
            val color = if (selected) palette.accentColor else palette.subTextColor
            tab.icon.setColorFilter(color)
            tab.label.setTextColor(color)
            tab.label.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tab.item.alpha = if (selected) 1f else 0.75f
        }
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}
