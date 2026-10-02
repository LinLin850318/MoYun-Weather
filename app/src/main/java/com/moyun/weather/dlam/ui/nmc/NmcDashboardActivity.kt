package com.moyun.weather.dlam.ui.nmc

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.data.nmc.NmcRepository
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.PageShell
import com.moyun.weather.dlam.ui.theme.ThemeController
import kotlinx.coroutines.launch

/**
 * 中央气象台（NMC）深度集成仪表盘。
 *
 * 原生展示：天气公报、每日天气提示、重要天气提示、中期天气、全国实况、灾害预警。
 * 地图可视化栏目（降水量/气温/大风/强对流等）保留官方 WebView。
 */
class NmcDashboardActivity : BaseActivity() {

    private lateinit var content: LinearLayout

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.pagePalette()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }

        // 标题栏
        root.addView(UiKit.tv("中央气象台", 24f, p.textColor, bold = true).apply {
            setPadding(UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(4f))
        })
        root.addView(UiKit.tv("NMC 官方数据 · 深度集成", 13f, p.subTextColor).apply {
            setPadding(UiKit.dp(20f), 0, UiKit.dp(20f), UiKit.dp(12f))
        })

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(16f), 0, UiKit.dp(16f), UiKit.dp(24f))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // 与一级页面统一：注入随天气动态背景（PageShell），动态开启时根布局透明露出背景
        setContentView(PageShell.wrap(this, root))
        loadAll()
    }

    private fun loadAll() {
        content.removeAllViews()
        content.addView(loadingCard("加载中央气象台数据…"))

        lifecycleScope.launch {
            val bulletin = NmcRepository.fetchBulletin()
            val daily = NmcRepository.fetchDaily()
            val important = NmcRepository.fetchImportant()
            val medium = NmcRepository.fetchMedium()
            val observations = NmcRepository.fetchObservations()

            content.removeAllViews()

            // 天气公报
            bulletin?.let { content.addView(bulletinCard(it, "📢 天气公报")) }
            // 每日天气提示
            daily?.let { content.addView(bulletinCard(it, "📋 每日天气提示")) }
            // 重要天气提示
            important?.let { content.addView(bulletinCard(it, "⚠️ 重要天气提示")) }
            // 中期天气
            medium?.let { content.addView(bulletinCard(it, "📅 中期天气（10天）")) }

            // 全国主要城市实况
            if (observations.isNotEmpty()) {
                content.addView(observationsCard(observations))
            }

            // 地图可视化栏目入口
            content.addView(mapChannelsCard())

            // 原文链接
            content.addView(UiKit.actionRow(ThemeController.pagePalette(),
                "查看 NMC 官网原文", "www.nmc.cn") {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.nmc.cn/")))
            })
        }
    }

    private fun loadingCard(text: String): LinearLayout {
        val p = ThemeController.pagePalette()
        val card = UiKit.card(p)
        card.addView(UiKit.tv(text, 14f, ThemeController.pagePalette().subTextColor,
            gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(20f), 0, UiKit.dp(20f))
        })
        return card
    }

    private fun bulletinCard(b: NmcRepository.NmcBulletin, header: String): LinearLayout {
        val p = ThemeController.pagePalette()
        val card = UiKit.card(p)
        card.addView(UiKit.tv(header, 16f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        card.addView(UiKit.tv(b.title, 14f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(2f))
        })
        card.addView(UiKit.tv(b.publishTime, 11f, p.subTextColor).apply {
            setPadding(0, 0, 0, UiKit.dp(8f))
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.tv(b.content, 13f, p.textColor).apply {
            setPadding(0, UiKit.dp(8f), 0, 0)
        })
        return card
    }

    private fun observationsCard(list: List<NmcRepository.Observation>): LinearLayout {
        val p = ThemeController.pagePalette()
        val card = UiKit.card(p)
        card.addView(UiKit.tv("🌡️ 全国主要城市实况", 16f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(8f))
        })
        // 表头
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        header.addView(cell("城市", 0, true))
        header.addView(cell("温度", 0, true))
        header.addView(cell("天气", 0, true))
        header.addView(cell("风向", 0, true))
        header.addView(cell("风力", 0, true))
        card.addView(header)
        card.addView(UiKit.divider(p))
        list.take(12).forEach { obs ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(cell(obs.city, 0, false))
            row.addView(cell("${obs.temp}°", 0, false))
            row.addView(cell(obs.weather, 0, false))
            row.addView(cell(obs.windDir, 0, false))
            row.addView(cell(obs.windPower, 0, false))
            card.addView(row)
        }
        return card
    }

    private fun cell(text: String, weight: Int, isHeader: Boolean): TextView {
        val p = ThemeController.pagePalette()
        return UiKit.tv(text, if (isHeader) 11f else 12f,
            if (isHeader) p.subTextColor else p.textColor,
            bold = isHeader).apply {
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(0, UiKit.dp(4f), 0, UiKit.dp(4f))
            gravity = Gravity.CENTER
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun mapChannelsCard(): LinearLayout {
        val p = ThemeController.pagePalette()
        val card = UiKit.card(p)
        card.addView(UiKit.tv("🗺️ 地图可视化预报", 16f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        card.addView(UiKit.tv("降水量/气温/大风/强对流/全球/环境/交通/森林火险/数值预报",
            11f, p.subTextColor).apply {
            setPadding(0, 0, 0, UiKit.dp(8f))
        })
        card.addView(UiKit.divider(p))
        NmcRepository.mapChannels.forEach { (name, url) ->
            card.addView(UiKit.actionRow(p, name, "官方地图可视化") {
                val intent = Intent(this, NmcWebActivity::class.java)
                intent.putExtra("title", name)
                intent.putExtra("url", url)
                startActivity(intent)
            })
        }
        return card
    }
}

/** NMC 地图 WebView 页面 */
class NmcWebActivity : BaseActivity() {
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = intent.getStringExtra("title") ?: "中央气象台"
        val url = intent.getStringExtra("url") ?: "https://www.nmc.cn/"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        root.addView(UiKit.tv(title, 20f,
            ThemeController.pagePalette().textColor, bold = true).apply {
            setPadding(UiKit.dp(16f), UiKit.dp(12f), UiKit.dp(16f), UiKit.dp(8f))
        })
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = WebViewClient()
            loadUrl(url)
        }
        root.addView(web, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        // 与一级页面统一：注入随天气动态背景（PageShell）
        setContentView(PageShell.wrap(this, root))
    }
}
