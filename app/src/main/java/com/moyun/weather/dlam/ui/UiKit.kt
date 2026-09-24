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

    /** 图3样式白色卡片：白底 + 大圆角 + 阴影，用于功能开关页 */
    fun cardWhite(block: (LinearLayout.() -> Unit)? = null): LinearLayout {
        val v = LinearLayout(MoyunApp.instance).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(20f).toFloat()
                setColor(0xFFFFFFFF.toInt())
            }
            elevation = dp(2f).toFloat()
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

    /** 图3样式白色卡片内分隔线（浅灰） */
    fun dividerLight(): View = View(MoyunApp.instance).apply {
        setBackgroundColor(0xFFF0F0F2.toInt())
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
        texts.addView(tv(title, 16f, 0xFF1A1A1A.toInt()).apply {
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        if (!subtitle.isNullOrBlank()) {
            texts.addView(tv(subtitle, 13f, 0xFF8E8E93.toInt()).apply {
                setPadding(0, dp(3f), 0, 0)
            })
        }
        val arrow = tv("›", 24f, 0xFFC7C7CC.toInt())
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
        // 图3样式：大号粗体标题（18sp）+ 灰色副标题（14sp）
        texts.addView(tv(title, 17f, 0xFF1A1A1A.toInt()).apply {
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        if (!subtitle.isNullOrBlank()) {
            texts.addView(tv(subtitle, 13.5f, 0xFF8E8E93.toInt()).apply {
                setPadding(0, dp(4f), 0, 0)
            })
        }
        // MaterialSwitch 校验 AppCompat 主题，Application 上下文不满足，
        // 必须用 ContextThemeWrapper 包装，否则功能页闪退
        val swCtx = android.view.ContextThemeWrapper(MoyunApp.instance, R.style.Theme_MoYun)
        val sw = MaterialSwitch(swCtx).apply {
            isChecked = checked
            // 图3样式：蓝色椭圆开关（#007AFF），白色圆形滑块
            trackTintList = android.content.res.ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF007AFF.toInt(), 0xFFE0E0E0.toInt())
            )
            thumbTintList = android.content.res.ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())
            )
            // 增大开关尺寸
            switchMinWidth = dp(52f)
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
}
