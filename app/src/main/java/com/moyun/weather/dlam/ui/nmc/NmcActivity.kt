package com.moyun.weather.dlam.ui.nmc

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
import com.moyun.weather.dlam.ui.theme.PageShell
import com.moyun.weather.dlam.ui.theme.ThemeController

/**
 * 中央气象台（NMC）气象资讯。
 * 集成 NMC 官网天气预报、气象灾害预警、天气实况、数值预报等栏目，
 * 底部导航栏快速切换各栏目，WebView 内展示官方内容。
 */
class NmcActivity : BaseActivity() {

    private lateinit var web: WebView

    private data class Channel(val name: String, val url: String)

    private val channels = listOf(
        Channel("首页", "https://www.nmc.cn/"),
        Channel("天气公报", "https://www.nmc.cn/publish/bulletin.htm"),
        Channel("每日天气提示", "https://www.nmc.cn/publish/daily.htm"),
        Channel("气象灾害预警", "https://www.nmc.cn/publish/alarm.html"),
        Channel("重要天气提示", "https://www.nmc.cn/publish/important.htm"),
        Channel("降水量预报", "https://www.nmc.cn/publish/precipitation.htm"),
        Channel("气温预报", "https://www.nmc.cn/publish/temperature.htm"),
        Channel("大风预报", "https://www.nmc.cn/publish/wind.htm"),
        Channel("强对流预报", "https://www.nmc.cn/publish/severe.htm"),
        Channel("中期天气", "https://www.nmc.cn/publish/medium.htm"),
        Channel("全球预报", "https://www.nmc.cn/publish/global.htm"),
        Channel("环境气象", "https://www.nmc.cn/publish/environment.htm"),
        Channel("山洪预警", "https://www.nmc.cn/publish/mountain.htm"),
        Channel("地质灾害", "https://www.nmc.cn/publish/geology.htm"),
        Channel("交通气象", "https://www.nmc.cn/publish/traffic.htm"),
        Channel("森林火险", "https://www.nmc.cn/publish/forest.htm"),
        Channel("天气实况", "https://www.nmc.cn/publish/observations.htm"),
        Channel("数值预报", "https://www.nmc.cn/publish/nwp.htm")
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // v1.9.16：与一级页面统一 —— pagePalette（动态背景白字）+ PageShell 注入动态背景
        val pal = ThemeController.pagePalette()
        // 顶部标题
        val titleBar = UiKit.card(pal).apply {
            setPadding(UiKit.dp(16f), UiKit.dp(12f), UiKit.dp(16f), UiKit.dp(12f))
        }
        titleBar.addView(TextView(this).apply {
            text = "中央气象台 · 气象资讯"
            textSize = 18f
            setTextColor(pal.textColor)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        titleBar.addView(TextView(this).apply {
            text = "数据来源：国家气象中心 NMC（www.nmc.cn）"
            textSize = 11f
            setTextColor(pal.subTextColor)
            setPadding(0, UiKit.dp(2f), 0, 0)
        })
        root.addView(titleBar)

        // 栏目导航（横向滚动）
        val navScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(UiKit.dp(8f), UiKit.dp(4f), UiKit.dp(8f), UiKit.dp(4f))
        }
        val navBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        channels.forEachIndexed { idx, ch ->
            val btn = TextView(this).apply {
                text = ch.name
                textSize = 12.5f
                // 选中态用半透明 chip 底 + 强调色字，避免 pagePalette 下「白底白字」
                setTextColor(if (idx == 0) pal.accentColor else pal.subTextColor)
                setBackgroundColor(if (idx == 0) pal.chipColor else 0x00000000)
                setTypeface(typeface, if (idx == 0) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                setPadding(UiKit.dp(10f), UiKit.dp(6f), UiKit.dp(10f), UiKit.dp(6f))
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(UiKit.dp(2f), 0, UiKit.dp(2f), 0) }
                layoutParams = lp
                setOnClickListener {
                    // 更新选中状态
                    for (i in 0 until navBar.childCount) {
                        val b = navBar.getChildAt(i) as TextView
                        val selected = (i == idx)
                        b.setTextColor(if (selected) pal.accentColor else pal.subTextColor)
                        b.setBackgroundColor(if (selected) pal.chipColor else 0x00000000)
                        b.setTypeface(typeface, if (selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                    }
                    web.loadUrl(ch.url)
                }
            }
            navBar.addView(btn)
        }
        navScroll.addView(navBar)
        root.addView(navScroll)

        // WebView
        web = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0, 1f
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.userAgentString = settings.userAgentString + " MoYunWeather/1.0"
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
        root.addView(web)

        setContentView(PageShell.wrap(this, root))
        web.loadUrl(channels[0].url)
    }

    override fun onDestroy() {
        runCatching {
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
