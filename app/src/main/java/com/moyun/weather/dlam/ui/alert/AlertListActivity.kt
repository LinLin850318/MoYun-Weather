package com.moyun.weather.dlam.ui.alert

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.alert.AlertRepository
import com.moyun.weather.dlam.data.alert.EmergencyAlert
import com.moyun.weather.dlam.notif.AlertVendorHelper
import com.moyun.weather.dlam.notif.WeatherNotifier
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController
import kotlinx.coroutines.launch

/** 紧急预警列表页：气象预警信号 + 地震速报（含预留接入说明）+ 上岛开关 */
class AlertListActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.pagePalette()
        ThemeController.applySystemBars(this, p)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setPadding(UiKit.dp(16f), UiKit.dp(28f), UiKit.dp(16f), UiKit.dp(20f))
        }

        root.addView(UiKit.tv("紧急天气预警", 22f, p.textColor, bold = true))
        root.addView(UiKit.tv("气象预警信号 · 地震速报 · 上岛推送", 12f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(3f), 0, UiKit.dp(14f))
        })

        // —— 上岛设置卡片 ——
        val islandCard = UiKit.card(p)
        islandCard.addView(UiKit.switchRow(
            p,
            title = "通知上岛",
            subtitle = "紧急预警以横幅 heads-up / 锁屏 / 全屏意图弹出（" +
                AlertVendorHelper.detect().displayName + "）",
            checked = MoyunApp.prefs.islandEnabled
        ) { on ->
            MoyunApp.prefs.islandEnabled = on
        })
        islandCard.addView(UiKit.divider(p))
        islandCard.addView(UiKit.tv(AlertVendorHelper.guideText(), 12f, p.subTextColor).apply {
            setLineSpacing(UiKit.dp(2f).toFloat(), 1f)
            setPadding(UiKit.dp(2f), UiKit.dp(8f), UiKit.dp(2f), UiKit.dp(6f))
        })
        islandCard.addView(UiKit.actionRow(p, "前往系统通知设置", "开启悬浮/横幅/锁屏通知") {
            AlertVendorHelper.openNotificationSettings(this)
        })
        root.addView(islandCard)

        // —— 同步与筛选卡片 ——
        val filterCard = UiKit.card(p)
        filterCard.addView(UiKit.switchRow(
            p,
            title = "仅关注区域",
            subtitle = "默认只提示定位城市与收藏城市；关闭后显示全国",
            checked = MoyunApp.prefs.warnRegionOnly
        ) { on ->
            MoyunApp.prefs.warnRegionOnly = on
            rerender()
        })
        filterCard.addView(UiKit.divider(p))
        // 横向可滚动标签栏，避免标签被截断
        val chipScroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, UiKit.dp(6f), 0, UiKit.dp(2f))
        }
        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val cats = listOf(
            AlertRepository.CAT_ALL to "全部",
            AlertRepository.CAT_METEO to "气象",
            AlertRepository.CAT_GEO to "地质山洪",
            AlertRepository.CAT_OCEAN to "海洋海事",
            AlertRepository.CAT_EQ to "地震"
        )
        cats.forEach { (cat, label) ->
            val c = UiKit.chip(label, p)
            c.setOnClickListener {
                MoyunApp.prefs.warnCategory = cat
                refreshChips(chipRow, cats)
                rerender()
            }
            c.tag = cat
            chipRow.addView(c)
        }
        chipScroll.addView(chipRow)
        filterCard.addView(chipScroll)
        filterCard.addView(UiKit.actionRow(p, "立即同步", "与官方数据源实时同步，预警 12 小时后自动失效") {
            loadData()
        })
        syncText = UiKit.tv("尚未同步", 12f, p.subTextColor).apply {
            setPadding(UiKit.dp(2f), UiKit.dp(2f), UiKit.dp(2f), 0)
        }
        filterCard.addView(syncText)
        root.addView(filterCard)
        this.chipRow = chipRow
        this.cats = cats

        listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listContainer)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            addView(root)
        }
        setContentView(com.moyun.weather.dlam.ui.theme.PageShell.wrap(this, scroll))
        refreshChips(chipRow, cats)
        loadData()
    }

    private var listContainer: LinearLayout? = null
    private var chipRow: LinearLayout? = null
    private var cats: List<Pair<String, String>> = emptyList()
    private lateinit var syncText: TextView
    private var rawNmc: List<EmergencyAlert> = emptyList()
    private var rawEq: List<EmergencyAlert> = emptyList()

    override fun onResume() {
        super.onResume()
        if (::syncText.isInitialized) rerender()
    }

    private fun loadData() {
        syncText.text = "同步中…"
        lifecycleScope.launch {
            rawNmc = AlertRepository.fetchNmc()
            rawEq = AlertRepository.fetchEarthquake()
            syncText.text = "已同步：" + java.text.SimpleDateFormat(
                "MM-dd HH:mm", java.util.Locale.getDefault()
            ).format(java.util.Date()) + "（预警发布 12 小时后自动清除）"
            rerender()
        }
    }

    private fun refreshChips(row: LinearLayout, list: List<Pair<String, String>>) {
        val cur = MoyunApp.prefs.warnCategory
        for (i in 0 until row.childCount) {
            val v = row.getChildAt(i) as? TextView ?: continue
            val active = v.tag == cur
            v.alpha = if (active) 1f else 0.55f
            v.typeface = if (active) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        }
    }

    private fun rerender() {
        val container = listContainer ?: return
        val prefs = MoyunApp.prefs
        val official = AlertRepository.applyFilter(
            rawNmc + rawEq, prefs.warnCategory, prefs.warnRegionOnly
        )
        // ICL 说明仅在“全部/地震”分类下展示
        val extras = if (prefs.warnCategory == AlertRepository.CAT_ALL ||
            prefs.warnCategory == AlertRepository.CAT_EQ) AlertRepository.reservedPlaceholders() else emptyList()
        render(container, official + extras)
    }

    private fun render(container: LinearLayout, alerts: List<EmergencyAlert>) {
        container.removeAllViews()
        if (alerts.isEmpty()) {
            container.addView(UiKit.tv(
                "暂无官方预警与地震速报，请检查网络后下拉重进。",
                13f, ThemeController.current().subTextColor, gravity = Gravity.CENTER).apply {
                setPadding(0, UiKit.dp(16f), 0, 0)
            })
            return
        }
        alerts.forEach { alert ->
            container.addView(alertCard(alert))
        }
    }

    private fun alertCard(alert: EmergencyAlert): View {
        val p = ThemeController.current()
        val card = UiKit.card(p)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            setOnClickListener { openDetail(alert) }
        }
        // 左侧等级色块
        val block = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(12f).toFloat()
                setColor(levelColor(alert.level))
            }
            setPadding(UiKit.dp(10f), UiKit.dp(12f), UiKit.dp(10f), UiKit.dp(12f))
        }
        block.addView(UiKit.tv(shortLevel(alert.level), 13f, 0xFFFFFFFF.toInt(), bold = true,
            gravity = Gravity.CENTER))
        row.addView(block)

        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(12f), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(UiKit.tv(alert.title, 15f, p.textColor, bold = true))
        // 四级气象台标签：中央 / 省级 / 市级 / 县(区)级
        val levelTag = if (alert.stationLevel.isNotBlank()) "${alert.stationLevel} · " else ""
        texts.addView(UiKit.tv("${levelTag}${alert.source.displayName} · ${alert.publishTime}",
            12f, p.subTextColor).apply { setPadding(0, UiKit.dp(2f), 0, 0) })
        row.addView(texts)
        card.addView(row)
        // ColorOS 风格入场：淡入 + 上移 + 轻微缩放
        card.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.alert_card_in))
        return card
    }

    private fun openDetail(a: EmergencyAlert) {
        // 地震预警跳转到地震详情页（墨迹天气风格）
        if (a.source == EmergencyAlert.Source.CEA || a.source == EmergencyAlert.Source.ICL
            || a.type.contains("地震") || a.magnitude != null) {
            val i = Intent(this, com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity::class.java).apply {
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_ID, a.id)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_TITLE, a.title)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_MAG, a.magnitude ?: 0.0)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_PLACE, a.region)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_TIME, a.publishTime)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_DEPTH, a.depthKm ?: 0.0)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_LAT, a.latitude ?: 0.0)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_LNG, a.longitude ?: 0.0)
                putExtra(com.moyun.weather.dlam.ui.earthquake.EarthquakeDetailActivity.EXTRA_SOURCE, a.source.displayName)
            }
            startActivity(i)
            return
        }
        val i = Intent(this, AlertDetailActivity::class.java).apply {
            putExtra(AlertDetailActivity.EXTRA_ALERT_ID, a.id)
            putExtra(AlertDetailActivity.EXTRA_TITLE, a.title)
            putExtra(AlertDetailActivity.EXTRA_LEVEL, a.level)
            putExtra(AlertDetailActivity.EXTRA_TYPE, a.type)
            putExtra(AlertDetailActivity.EXTRA_CONTENT, a.content)
            putExtra(AlertDetailActivity.EXTRA_REGION, a.region)
            putExtra(AlertDetailActivity.EXTRA_PUBLISH, a.publishTime)
            putExtra(AlertDetailActivity.EXTRA_EXPIRE, a.expireTime)
            putExtra(AlertDetailActivity.EXTRA_URL, a.detailUrl)
        }
        startActivity(i)
    }

    private fun shortLevel(level: String): String = when {
        level.contains("红") -> "红"
        level.contains("橙") -> "橙"
        level.contains("黄") -> "黄"
        level.contains("蓝") -> "蓝"
        else -> level.take(2).ifBlank { "预" }
    }

    private fun levelColor(level: String): Int = when {
        level.contains("红") -> 0xFFE53935.toInt()
        level.contains("橙") -> 0xFFFB8C00.toInt()
        level.contains("黄") -> 0xFFF9A825.toInt()
        level.contains("蓝") -> 0xFF1E88E5.toInt()
        level.contains("预留") -> 0xFF607D8B.toInt()
        else -> 0xFF455A64.toInt()
    }

    @Suppress("unused")
    private fun testIsland(a: EmergencyAlert) = WeatherNotifier.postIslandAlert(this, a)
}
