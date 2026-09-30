package com.moyun.weather.dlam.ui

import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.materialswitch.MaterialSwitch
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController

object UiKit {

    fun dp(v: Float): Int =
        (v * MoyunApp.instance.resources.displayMetrics.density).toInt()

    fun tv(
        text: CharSequence = "",
        sizeSp: Float = 14f,
        color: Int,
        bold: Boolean = false,
        gravity: Int = Gravity.START
    ): TextView = TextView(MoyunApp.instance).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        this.gravity = gravity
    }

    fun card(p: Palette, block: (LinearLayout.() -> Unit)? = null): LinearLayout {
        val v = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.VERTICAL
            background = ThemeController.card(p)
            setPadding(dp(16f), dp(15f), dp(16f), dp(15f))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(12f)
            layoutParams = lp
        }
        block?.invoke(v)
        return v
    }

    /** 图2玻璃态卡片：半透明蓝色 + 大圆角 + 细边框，用于功能开关页 */
    fun cardWhite(block: (LinearLayout.() -> Unit)? = null): LinearLayout {
        val v = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(24f).toFloat()
                setColor(0x33FFFFFF.toInt()) // 半透明白色玻璃态
                setStroke(dp(1f), 0x22FFFFFF.toInt()) // 细边框
            }
            setPadding(dp(20f), dp(18f), dp(20f), dp(18f))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(14f)
            layoutParams = lp
        }
        block?.invoke(v)
        return v
    }

    fun sectionTitle(text: String, p: Palette): TextView =
        tv(text, 15f, p.textColor, bold = true).apply {
            setPadding(dp(4f), dp(16f), 0, dp(8f))
        }

    fun chip(text: String, p: Palette): TextView = tv(text, 12f, p.textColor).apply {
        background = ThemeController.pill(p)
        setPadding(dp(12f), dp(6f), dp(12f), dp(6f))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(8f) }
        layoutParams = lp
    }

    fun metric(p: Palette, label: String, value: String, accent: Int? = null): LinearLayout {
        val box = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6f), dp(10f), dp(6f), dp(10f))
        }
        box.addView(tv(value, 19f, accent ?: p.textColor, bold = true, gravity = Gravity.CENTER))
        box.addView(tv(label, 12f, p.subTextColor, gravity = Gravity.CENTER).apply {
            setPadding(0, dp(5f), 0, 0)
        })
        return box
    }

    fun divider(p: Palette): View = View(MoyunApp.instance).apply {
        setBackgroundColor(p.dividerColor)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(1f)
        ).apply { topMargin = dp(8f); bottomMargin = dp(8f) }
    }

    /** 图2玻璃态卡片内分隔线（半透明白色） */
    fun dividerLight(): View = View(MoyunApp.instance).apply {
        setBackgroundColor(0x1FFFFFFF.toInt())
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(1f)
        ).apply { topMargin = dp(10f); bottomMargin = dp(10f) }
    }

    /** 图3样式白色卡片内操作行（黑色粗体标题 + 灰色副标题 + 右侧箭头） */
    fun actionRowLight(
        title: String,
        subtitle: String?,
        onClick: () -> Unit
    ): LinearLayout {
        val row = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2f), dp(12f), dp(2f), dp(12f))
            setOnClickListener { onClick() }
            isClickable = true
        }
        val texts = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(tv(title, 16f, 0xFFFFFFFF.toInt()).apply {
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        if (!subtitle.isNullOrBlank()) {
            texts.addView(tv(subtitle, 13f, 0xCCFFFFFF.toInt()).apply {
                setPadding(0, dp(3f), 0, 0)
            })
        }
        val arrow = tv("›", 24f, 0x99FFFFFF.toInt())
        row.addView(texts)
        row.addView(arrow)
        return row
    }

    fun switchRow(
        p: Palette,
        title: String,
        subtitle: String?,
        checked: Boolean,
        onChange: (Boolean) -> Unit
    ): LinearLayout {
        val row = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4f), dp(14f), dp(4f), dp(14f))
        }
        val texts = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        // 标题/副标题跟随当前 palette（避免硬编码白色在浅色背景下看不清）
        texts.addView(tv(title, 17f, p.textColor).apply {
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        if (!subtitle.isNullOrBlank()) {
            texts.addView(tv(subtitle, 13.5f, p.subTextColor).apply {
                setPadding(0, dp(4f), 0, 0)
            })
        }
        // 使用标准 Switch + 自定义 drawable，去掉 MaterialSwitch 关闭状态的灰色边框
        val sw = android.widget.Switch(MoyunApp.instance).apply {
            isChecked = checked
            trackDrawable = MoyunApp.instance.getDrawable(R.drawable.switch_track)
            thumbDrawable = MoyunApp.instance.getDrawable(R.drawable.switch_thumb)
            switchMinWidth = dp(52f)
            switchPadding = dp(2f)
            setOnClickListener { onChange(isChecked) }
        }
        row.addView(texts)
        row.addView(sw)
        return row
    }

    fun actionRow(
        p: Palette,
        title: String,
        subtitle: String?,
        onClick: () -> Unit
    ): LinearLayout {
        val row = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            setPadding(dp(2f), dp(15f), dp(2f), dp(15f))
            setOnClickListener { onClick() }
        }
        val texts = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(tv(title, 15f, p.textColor))
        if (!subtitle.isNullOrBlank()) {
            texts.addView(tv(subtitle, 12f, p.subTextColor).apply {
                setPadding(0, dp(3f), 0, 0)
            })
        }
        val arrow = android.widget.ImageView(MoyunApp.instance).apply {
            setImageResource(R.drawable.ic_chevron)
            setColorFilter(p.subTextColor)
            layoutParams = LinearLayout.LayoutParams(dp(20f), dp(20f))
        }
        row.addView(texts)
        row.addView(arrow)
        return row
    }

    /** OPPO天气风格圆形玻璃按钮：半透明白底+细边框+居中图标 */
    fun glassCircleButton(iconRes: Int, sizeDp: Float = 40f, onClick: (() -> Unit)? = null): android.widget.FrameLayout {
        val box = android.widget.FrameLayout(MoyunApp.instance).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0x33FFFFFF)
                setStroke(dp(1f), 0x40FFFFFF.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)).apply {
                marginStart = dp(8f)
            }
            isClickable = true
            onClick?.let { setOnClickListener { it() } }
        }
        box.addView(android.widget.ImageView(MoyunApp.instance).apply {
            setImageResource(iconRes)
            setColorFilter(0xFFFFFFFF.toInt())
            layoutParams = android.widget.FrameLayout.LayoutParams(dp(sizeDp * 0.5f), dp(sizeDp * 0.5f)).apply {
                gravity = android.view.Gravity.CENTER
            }
        })
        return box
    }
}
