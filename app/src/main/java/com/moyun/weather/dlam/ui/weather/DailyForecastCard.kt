package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.data.model.DailyItem
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.Palette

/**
 * 多日天气预报卡（v1.9.15，参考 ColorOS「多日天气预报」）。
 *
 * 卡片右上角「折线 / 列表」双 pill 切换：
 * - 折线：每天一列（日期/天气），下方 [DailyTempCurveView] 温度双折线；
 * - 列表：传统行式列表（日期 + 天气 + 温度范围）。
 *
 * 供主天气页与详情页复用；所有状态（含 pill 引用）都是 build 局部变量，
 * 多个卡片实例同时存活互不干扰。切换状态不持久化，页面重建后回到「折线」。
 */
object DailyForecastCard {

    /** 构建完整卡片（含标题行与切换按钮） */
    fun build(ctx: Context, p: Palette, days: List<DailyItem>): View {
        val card = UiKit.card(p)

        // ---- 标题 + 切换 ----
        val head = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(UiKit.tv("多日天气预报", 15f, p.textColor, bold = true).apply {
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })

        // ---- 两种视图容器 ----
        val curveBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val listBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        buildCurveContent(ctx, p, days, curveBox)
        buildListContent(ctx, p, days, listBox)

        // ---- 切换 pill（局部引用，多实例安全）----
        var showCurve = true
        val curvePill = pill(ctx, "折线", p)
        val listPill = pill(ctx, "列表", p)
        (listPill.layoutParams as? LinearLayout.LayoutParams)
            ?.marginStart = UiKit.dp(6f)

        fun applyMode() {
            curveBox.visibility = if (showCurve) View.VISIBLE else View.GONE
            listBox.visibility = if (showCurve) View.GONE else View.VISIBLE
            style(curvePill, p, showCurve)
            style(listPill, p, !showCurve)
        }
        curvePill.setOnClickListener { if (!showCurve) { showCurve = true; applyMode() } }
        listPill.setOnClickListener { if (showCurve) { showCurve = false; applyMode() } }

        val toggleRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        toggleRow.addView(curvePill)
        toggleRow.addView(listPill)
        head.addView(toggleRow)

        card.addView(head)
        card.addView(curveBox)
        card.addView(listBox)
        applyMode()
        return card
    }

    private fun pill(ctx: Context, text: String, p: Palette): TextView =
        TextView(ctx).apply {
            this.text = text
            textSize = 12f
            gravity = Gravity.CENTER
            isClickable = true
            style(this, p, false)
        }

    private fun style(tv: TextView, p: Palette, selected: Boolean) {
        tv.background = GradientDrawable().apply {
            cornerRadius = UiKit.dp(14f).toFloat()
            setColor(if (selected) p.chipColor else 0x00000000)
        }
        tv.setTextColor(if (selected) p.accentColor else p.subTextColor)
        tv.setPadding(UiKit.dp(12f), UiKit.dp(5f), UiKit.dp(12f), UiKit.dp(5f))
    }

    /** 折线内容：日期列 + 温度曲线 */
    private fun buildCurveContent(
        ctx: Context, p: Palette, days: List<DailyItem>, box: LinearLayout
    ) {
        if (days.isEmpty()) return
        val cols = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        days.take(7).forEachIndexed { idx, d ->
            val col = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(UiKit.dp(2f), UiKit.dp(8f), UiKit.dp(2f), 0)
            }
            col.addView(UiKit.tv(if (idx == 0) "今天" else d.week.ifBlank { d.date },
                12f, if (idx == 0) p.accentColor else p.textColor, bold = (idx == 0),
                gravity = Gravity.CENTER))
            col.addView(UiKit.tv(d.dayText, 10f, p.subTextColor,
                gravity = Gravity.CENTER).apply {
                maxLines = 1
                setPadding(0, UiKit.dp(2f), 0, 0)
            })
            cols.addView(col)
        }
        box.addView(cols)
        box.addView(DailyTempCurveView(ctx).apply { setData(days.take(7), p) })
    }

    /** 列表内容：传统行式（与旧版一致） */
    private fun buildListContent(
        ctx: Context, p: Palette, days: List<DailyItem>, box: LinearLayout
    ) {
        days.forEachIndexed { idx, d ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, UiKit.dp(9f), 0, UiKit.dp(9f))
            }
            val week = UiKit.tv(if (idx == 0) "今天" else (d.week.ifBlank { d.date }),
                14f, p.textColor).apply {
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(52f),
                    ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            val day = UiKit.tv(
                if (d.dayText == d.nightText) d.dayText else "${d.dayText}/${d.nightText}",
                13f, p.subTextColor).apply {
                layoutParams = LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val range = UiKit.tv("${d.tempMin}° ~ ${d.tempMax}°",
                14f, p.textColor, bold = true)
            row.addView(week)
            row.addView(day)
            row.addView(range)
            box.addView(row)
            if (idx != days.lastIndex) box.addView(UiKit.divider(p))
        }
    }
}
