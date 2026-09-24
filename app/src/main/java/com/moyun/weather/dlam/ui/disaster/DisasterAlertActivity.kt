package com.moyun.weather.dlam.ui.disaster

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController

/**
 * 气象灾害风险预警（原生集成）。
 * 集成中央气象台发布的四类灾害预警：地质灾害气象风险、渍涝风险、
 * 中小河流洪水气象风险、山洪灾害气象预警。
 * 顶部原生标签栏切换，WebView 加载对应预警详情页。
 */
class DisasterAlertActivity : BaseActivity() {

    private lateinit var web: WebView

    private data class Tab(val name: String, val url: String, val color: Int)

    private val tabs = listOf(
        Tab("地质灾害", "https://www.nmc.cn/publish/geology.htm", 0xFFE65100.toInt()),
        Tab("渍涝风险", "https://www.nmc.cn/publish/waterlogging.htm", 0xFF1565C0.toInt()),
        Tab("中小河流洪水", "https://www.nmc.cn/publish/river.htm", 0xFF00695C.toInt()),
        Tab("山洪灾害", "https://www.nmc.cn/publish/mountain.htm", 0xFFB71C1C.toInt())
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.current()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFFF5F5F7.toInt())
        }

        // 顶部标题栏
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(8f))
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        header.addView(TextView(this).apply {
            text = "气象灾害风险预警"
            textSize = 22f
            setTextColor(0xFF1A1A1A.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        header.addView(TextView(this).apply {
            text = "中央气象台官方发布 · 实时预警信息"
            textSize = 13f
            setTextColor(0xFF8E8E93.toInt())
            setPadding(0, UiKit.dp(4f), 0, 0)
        })
        root.addView(header)

        // 标签栏（横向滚动）
        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(0xFFFFFFFF.toInt())
            setPadding(UiKit.dp(16f), 0, UiKit.dp(16f), UiKit.dp(12f))
        }
        val tabBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tabViews = mutableListOf<TextView>()
        tabs.forEachIndexed { idx, tab ->
            val tv = TextView(this).apply {
                text = tab.name
                textSize = 14f
                setTextColor(if (idx == 0) 0xFFFFFFFF.toInt() else 0xFF666666.toInt())
                setBackgroundColor(if (idx == 0) tab.color else 0xFFF0F0F2.toInt())
                setPadding(UiKit.dp(16f), UiKit.dp(8f), UiKit.dp(16f), UiKit.dp(8f))
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(UiKit.dp(4f), 0, UiKit.dp(4f), 0) }
                layoutParams = lp
                (background as? android.graphics.drawable.GradientDrawable)?.cornerRadius = UiKit.dp(18f).toFloat()
                setOnClickListener {
                    tabViews.forEachIndexed { i, t ->
                        t.setTextColor(if (i == idx) 0xFFFFFFFF.toInt() else 0xFF666666.toInt())
                        t.setBackgroundColor(if (i == idx) tabs[i].color else 0xFFF0F0F2.toInt())
                    }
                    web.loadUrl(tab.url)
                }
            }
            // 圆角背景
            tv.background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKit.dp(18f).toFloat()
                setColor(if (idx == 0) tab.color else 0xFFF0F0F2.toInt())
            }
            tabViews.add(tv)
            tabBar.addView(tv)
        }
        tabScroll.addView(tabBar)
        root.addView(tabScroll)

        // 分隔线
        root.addView(android.view.View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(1f)
            )
            setBackgroundColor(0xFFE5E5EA.toInt())
        })

        // WebView
        web = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
        root.addView(web)

        setContentView(root)
        web.loadUrl(tabs[0].url)
    }

    override fun onDestroy() {
        runCatching {
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
