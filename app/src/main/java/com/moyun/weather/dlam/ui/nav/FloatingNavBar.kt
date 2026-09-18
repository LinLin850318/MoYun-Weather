package com.moyun.weather.dlam.ui.nav

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.R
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

        val icons = intArrayOf(
            R.drawable.ic_tab_weather,
            R.drawable.ic_tab_details,
            R.drawable.ic_tab_features,
            R.drawable.ic_tab_about
        )
        val labels = arrayOf("天气", "详情", "功能", "关于")
        for (i in icons.indices) {
            val item = LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER
                val lp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                layoutParams = lp
                isClickable = true
                setOnClickListener { select(i, fromUser = true) }
            }
            val icon = ImageView(context).apply {
                setImageResource(icons[i])
                val lp = LayoutParams(24.dp(), 24.dp())
                layoutParams = lp
            }
            val label = TextView(context).apply {
                text = labels[i]
                textSize = 11f
                gravity = Gravity.CENTER
                setPadding(0, 4.dp(), 0, 0)
            }
            item.addView(icon)
            item.addView(label)
            addView(item)
            tabs.add(Tab(item, icon, label))
        }
    }

    fun applyStyle(palette: Palette, alphaPercent: Int) {
        this.palette = palette
        background = ThemeController.navBackground(palette, alphaPercent)
        val lp = layoutParams as? MarginLayoutParams
        // 外部容器设置边距，这里仅刷新子项颜色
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
