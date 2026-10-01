package com.moyun.weather.dlam.ui.city

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.SavedCity
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.provider.Credentials
import com.moyun.weather.dlam.data.provider.OpenMeteoProvider
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.weather.SubPageWeatherBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 双城天气对比：并排展示两座城市的实况、今日高低温、风、湿度、空气质量（Open-Meteo 免 Key）。 */
class CompareActivity : BaseActivity() {

    private val baseP get() = ThemeController.current()

    // v1.9.14：与主页面 WeatherFragment.render() 同款逻辑 —— 动态背景开启时强制白色系文字，
    // 修复浅色主题+夜间天空组合下二级页文字/卡片与主页面观感割裂的问题。
    private val p get() = if (com.moyun.weather.dlam.MoyunApp.prefs.dynamicBg) baseP.copy(
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xCCFFFFFF.toInt(),
        accentColor = 0xFFFFFFFF.toInt(),
        dividerColor = 0x33FFFFFF,
        chipColor = 0x26FFFFFF
    ) else baseP
    private var idxA = 0
    private var idxB = 1
    private lateinit var slotA: TextView
    private lateinit var slotB: TextView
    private lateinit var grid: LinearLayout
    private var bgView: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeController.applySystemBars(this, p)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(16f), UiKit.dp(28f), UiKit.dp(16f), UiKit.dp(20f))
        }
        root.addView(UiKit.tv("双城天气对比", 22f, p.textColor, bold = true))
        root.addView(UiKit.tv("选择两座城市并排对比，数据来自 Open-Meteo（免费免 Key）", 12f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(3f), 0, UiKit.dp(12f))
        })

        val pickCard = UiKit.card(p)
        slotA = UiKit.tv("城市 A", 15f, p.accentColor, bold = true)
        slotB = UiKit.tv("城市 B", 15f, p.accentColor, bold = true)
        slotA.setOnClickListener { pick(true) }; slotB.setOnClickListener { pick(false) }
        pickCard.addView(slotA)
        pickCard.addView(UiKit.divider(p))
        pickCard.addView(slotB)
        root.addView(pickCard)

        grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(grid)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setFillViewport(true)
            addView(root)
        }
        val frame = FrameLayout(this).apply {
            setBackgroundDrawable(ThemeController.pageBackground(p))
            addView(
                scroll,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
        setContentView(frame)
        window.setBackgroundDrawable(ThemeController.pageBackground(p))
        bgView = SubPageWeatherBackground.attach(this, frame)

        val cities = CityManager.cities()
        if (cities.size < 2) {
            grid.removeAllViews()
            grid.addView(UiKit.card(p).apply {
                addView(UiKit.tv("请先在「添加城市」中至少添加两座城市", 14f, p.textColor))
                addView(UiKit.divider(p))
                addView(UiKit.tv("前往添加城市", 14f, p.accentColor, bold = true).apply {
                    setOnClickListener {
                        startActivity(CityManageActivity.addIntent(this@CompareActivity))
                    }
                    setPadding(UiKit.dp(2f), UiKit.dp(10f), UiKit.dp(2f), UiKit.dp(10f))
                })
            })
            slotA.text = "城市 A（未选择）"; slotB.text = "城市 B（未选择）"
            return
        }
        idxA = CityManager.selectedIndex().takeIf { it in cities.indices } ?: 0
        idxB = cities.indices.firstOrNull { it != idxA } ?: 1
        refresh()
    }

    override fun onResume() {
        super.onResume()
        SubPageWeatherBackground.resume(bgView)
        if (CityManager.cities().size >= 2) refresh()
    }

    override fun onPause() {
        super.onPause()
        SubPageWeatherBackground.pause(bgView)
    }

    override fun onDestroy() {
        super.onDestroy()
        // v1.9.14：从全局背景同步注册表反注册，避免持有已销毁页面的 View
        SubPageWeatherBackground.detach(bgView)
    }

    private fun pick(isA: Boolean) {
        val cities = CityManager.cities()
        if (cities.size < 2) return
        val names = cities.mapIndexed { i, c -> "${i + 1}. ${c.display}" }.toTypedArray()
        val cur = if (isA) idxA else idxB
        MaterialAlertDialogBuilder(this)
            .setTitle(if (isA) "选择城市 A" else "选择城市 B")
            .setSingleChoiceItems(names, cur) { d, which ->
                if (isA) idxA = which else idxB = which
                d.dismiss(); refresh()
            }.show()
    }

    private fun refresh() {
        val cities = CityManager.cities()
        if (idxA !in cities.indices || idxB !in cities.indices || idxA == idxB) return
        val a = cities[idxA]; val b = cities[idxB]
        slotA.text = "城市 A：${a.display}（点击切换）"
        slotB.text = "城市 B：${b.display}（点击切换）"
        grid.removeAllViews()
        grid.addView(UiKit.card(p).apply { addView(UiKit.tv("加载中…", 13f, p.subTextColor)) })
        lifecycleScope.launch {
            val da = runCatching { withContext(Dispatchers.IO) { OpenMeteoProvider.fetch(a.geo(), FeatureFlags(), Credentials("", "", "", "")) } }.getOrNull()
            val db = runCatching { withContext(Dispatchers.IO) { OpenMeteoProvider.fetch(b.geo(), FeatureFlags(), Credentials("", "", "", "")) } }.getOrNull()
            grid.removeAllViews()
            if (da == null || db == null) {
                grid.addView(UiKit.card(p).apply { addView(UiKit.tv("加载失败，请检查网络后重试", 13f, p.subTextColor)) })
                return@launch
            }
            grid.addView(buildCompare(a, da, b, db))
        }
    }

    private fun buildCompare(
        ca: SavedCity, da: com.moyun.weather.dlam.data.model.WeatherData,
        cb: SavedCity, db: com.moyun.weather.dlam.data.model.WeatherData
    ): LinearLayout {
        val card = UiKit.card(p)
        fun headerRow() {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(cell("对比项", p.subTextColor, bold = true))
            row.addView(cell(ca.name, p.accentColor, bold = true))
            row.addView(cell(cb.name, p.accentColor, bold = true))
            card.addView(row); card.addView(UiKit.divider(p))
        }
        headerRow()
        val na = da.now; val nb = db.now
        val ta = da.daily.firstOrNull(); val tb = db.daily.firstOrNull()
        val rows = listOf(
            Triple("天气", na?.text ?: "--", nb?.text ?: "--"),
            Triple("当前气温", na?.temp?.let { "$it°" } ?: "--", nb?.temp?.let { "$it°" } ?: "--"),
            Triple("体感", na?.feelsLike?.let { "$it°" } ?: "--", nb?.feelsLike?.let { "$it°" } ?: "--"),
            Triple("今日高/低温", ta?.let { "${it.tempMax}°/${it.tempMin}°" } ?: "--", tb?.let { "${it.tempMax}°/${it.tempMin}°" } ?: "--"),
            Triple("风向风力", listOfNotNull(na?.windDir, na?.windScale).joinToString(" "), listOfNotNull(nb?.windDir, nb?.windScale).joinToString(" ")),
            Triple("湿度", na?.humidity?.let { "$it%" } ?: "--", nb?.humidity?.let { "$it%" } ?: "--"),
            Triple("气压", na?.pressure?.let { "${Math.round(it)}hPa" } ?: "--", nb?.pressure?.let { "${Math.round(it)}hPa" } ?: "--"),
            Triple("能见度", na?.visibility?.let { "${Math.round(it)}km" } ?: "--", nb?.visibility?.let { "${Math.round(it)}km" } ?: "--"),
            Triple("AQI", da.air?.aqi?.let { "$it ${da.air.category}" } ?: "--", db.air?.aqi?.let { "$it ${db.air.category}" } ?: "--")
        )
        rows.forEachIndexed { i, (label, va, vb) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(cell(label, p.subTextColor))
            row.addView(cell(va, p.textColor))
            row.addView(cell(vb, p.textColor))
            card.addView(row)
            if (i != rows.lastIndex) card.addView(UiKit.divider(p))
        }
        return card
    }

    private fun cell(text: String, color: Int, bold: Boolean = false): TextView {
        return UiKit.tv(text, 13f, color, bold = bold, gravity = Gravity.CENTER).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(UiKit.dp(2f), UiKit.dp(8f), UiKit.dp(2f), UiKit.dp(8f))
        }
    }
}
