package com.moyun.weather.dlam.ui.alert

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.notif.AlertVendorHelper
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController

/** 紧急预警详情页：由通知「上岛」全屏意图或列表页点击进入 */
class AlertDetailActivity : BaseActivity() {

    companion object {
        const val EXTRA_ALERT_ID = "alert_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_LEVEL = "level"
        const val EXTRA_TYPE = "type"
        const val EXTRA_CONTENT = "content"
        const val EXTRA_REGION = "region"
        const val EXTRA_PUBLISH = "publish"
        const val EXTRA_EXPIRE = "expire"
        const val EXTRA_URL = "detail_url"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.current()
        ThemeController.applySystemBars(this, p)

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "紧急预警"
        val level = intent.getStringExtra(EXTRA_LEVEL).orEmpty()
        val type = intent.getStringExtra(EXTRA_TYPE).orEmpty()
        val content = intent.getStringExtra(EXTRA_CONTENT).orEmpty()
        val region = intent.getStringExtra(EXTRA_REGION).orEmpty()
        val publish = intent.getStringExtra(EXTRA_PUBLISH).orEmpty()
        val expire = intent.getStringExtra(EXTRA_EXPIRE).orEmpty()
        val detailUrl = intent.getStringExtra(EXTRA_URL).orEmpty()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ThemeController.background(p)
            setPadding(UiKit.dp(16f), UiKit.dp(28f), UiKit.dp(16f), UiKit.dp(20f))
        }

        // 标题栏
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(UiKit.tv("紧急预警详情", 20f, p.textColor, bold = true))
        root.addView(titleRow)

        // 等级色卡
        val levelColor = levelColor(level)
        val badge = UiKit.tv(level.ifBlank { "预警" }, 13f, 0xFFFFFFFF.toInt(), bold = true,
            gravity = Gravity.CENTER).apply {
            background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(99f).toFloat(); setColor(levelColor)
            }
            setPadding(UiKit.dp(14f), UiKit.dp(5f), UiKit.dp(14f), UiKit.dp(5f))
        }
        root.addView(badge)
        (badge.layoutParams as LinearLayout.LayoutParams).gravity = Gravity.START

        val card = UiKit.card(p)
        card.addView(UiKit.tv(title, 18f, p.textColor, bold = true))
        card.addView(UiKit.divider(p))
        card.addView(infoLine("类型", type.ifBlank { "—" }))
        card.addView(infoLine("区域", region.ifBlank { "—" }))
        card.addView(infoLine("发布时间", publish.ifBlank { "—" }))
        card.addView(infoLine("失效时间", expire.ifBlank { "—" }))
        root.addView(card)

        val bodyCard = UiKit.card(p)
        bodyCard.addView(UiKit.tv("预警内容", 15f, p.textColor, bold = true))
        bodyCard.addView(UiKit.tv(content.ifBlank { "暂无详细内容。" }, 14f, p.textColor).apply {
            setLineSpacing(UiKit.dp(3f).toFloat(), 1f)
            setPadding(0, UiKit.dp(8f), 0, 0)
        })
        root.addView(bodyCard)

        if (detailUrl.isNotBlank()) {
            val linkCard = UiKit.card(p)
            linkCard.addView(UiKit.tv("查看官方原文", 15f, p.accentColor, bold = true).apply {
                setOnClickListener {
                    runCatching {
                        startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(detailUrl))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                setPadding(UiKit.dp(2f), UiKit.dp(8f), UiKit.dp(2f), UiKit.dp(8f))
            })
            root.addView(linkCard)
        }

        // 上岛 / 厂商引导
        val islandCard = UiKit.card(p)
        islandCard.addView(UiKit.tv("通知「上岛」", 15f, p.textColor, bold = true))
        islandCard.addView(UiKit.tv(AlertVendorHelper.guideText(), 12.5f, p.subTextColor).apply {
            setLineSpacing(UiKit.dp(2f).toFloat(), 1f)
            setPadding(0, UiKit.dp(6f), 0, UiKit.dp(4f))
        })
        val openBtn = UiKit.tv("前往系统通知设置", 14f, p.accentColor, bold = true).apply {
            setPadding(0, UiKit.dp(10f), 0, 0)
            setOnClickListener { AlertVendorHelper.openNotificationSettings(this@AlertDetailActivity) }
        }
        islandCard.addView(openBtn)
        root.addView(islandCard)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            addView(root)
        }
        setContentView(scroll)
        window.setBackgroundDrawable(ThemeController.background(p))
    }

    private fun infoLine(label: String, value: String): View {
        val p = ThemeController.current()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, UiKit.dp(9f), 0, UiKit.dp(9f))
        }
        row.addView(UiKit.tv(label, 13f, p.subTextColor).apply {
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(UiKit.tv(value, 13f, p.textColor))
        return row
    }

    private fun levelColor(level: String): Int = when {
        level.contains("红") || level.contains("I") -> 0xFFE53935.toInt()
        level.contains("橙") || level.contains("II") -> 0xFFFB8C00.toInt()
        level.contains("黄") || level.contains("III") -> 0xFFFDD835.toInt()
        level.contains("蓝") || level.contains("IV") -> 0xFF1E88E5.toInt()
        level.contains("紫") -> 0xFF8E24AA.toInt()
        else -> 0xFF455A64.toInt()
    }
}
