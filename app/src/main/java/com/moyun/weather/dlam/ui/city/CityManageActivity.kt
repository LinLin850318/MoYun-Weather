package com.moyun.weather.dlam.ui.city

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.CityType
import com.moyun.weather.dlam.data.SavedCity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 多城市管理：搜索（Open-Meteo 免 Key 中文地理编码）、收藏、选择、删除。 */
class CityManageActivity : BaseActivity() {

    private lateinit var resultBox: LinearLayout
    private lateinit var savedBox: LinearLayout
    private val p get() = ThemeController.current()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeController.applySystemBars(this, p)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ThemeController.background(p)
            setPadding(UiKit.dp(16f), UiKit.dp(28f), UiKit.dp(16f), UiKit.dp(20f))
        }
        root.addView(UiKit.tv("城市管理", 22f, p.textColor, bold = true))
        root.addView(UiKit.tv("搜索并添加城市，点按城市即可切换；支持多城与双城对比", 12f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(3f), 0, UiKit.dp(12f))
        })

        // 搜索框
        val searchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val edit = EditText(this).apply {
            hint = "输入城市名，如：北京 / 上海 / Guangzhou"
            setTextColor(p.textColor)
            setHintTextColor(p.subTextColor)
            setSingleLine(true)
            background = ThemeController.pill(p)
            setPadding(UiKit.dp(14f), UiKit.dp(10f), UiKit.dp(14f), UiKit.dp(10f))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(8f) }
        }
        val searchBtn = UiKit.chip("搜索", p).apply {
            setPadding(UiKit.dp(18f), UiKit.dp(12f), UiKit.dp(18f), UiKit.dp(12f))
            setOnClickListener { doSearch(edit.text.toString()) }
        }
        searchRow.addView(edit); searchRow.addView(searchBtn)
        root.addView(searchRow)

        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(resultBox)

        root.addView(UiKit.sectionTitle("我的城市", p))
        savedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(savedBox)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            addView(root)
        })
        window.setBackgroundDrawable(ThemeController.background(p))
        renderSaved()
    }

    private fun doSearch(query: String) {
        resultBox.removeAllViews()
        if (query.isBlank()) return
        val loading = UiKit.card(p).apply { addView(UiKit.tv("搜索中…", 13f, p.subTextColor)) }
        resultBox.addView(loading)
        lifecycleScope.launch {
            val source = com.moyun.weather.dlam.MoyunApp.prefs.citySearchSource
            val list = withContext(Dispatchers.IO) { CityManager.search(query, source) }
            resultBox.removeAllViews()
            if (list.isEmpty()) {
                resultBox.addView(UiKit.card(p).apply {
                    addView(UiKit.tv("未找到城市，请检查名称或网络", 13f, p.subTextColor))
                })
                return@launch
            }

            // 按类型分组
            val cities = list.filter { it.type == CityType.CITY || it.type == CityType.DEFAULT }
            val counties = list.filter { it.type == CityType.COUNTY }
            val townships = list.filter { it.type == CityType.TOWNSHIP }
            val streets = list.filter { it.type == CityType.STREET }
            val landmarks = list.filter { it.type == CityType.LANDMARK }

            // 城市/区县：默认展开
            if (cities.isNotEmpty() || counties.isNotEmpty()) {
                val card = UiKit.card(p)
                card.addView(UiKit.tv("城市 / 区县", 13f, p.subTextColor))
                (cities + counties).take(10).forEach { c ->
                    card.addView(UiKit.divider(p))
                    card.addView(cityRow(c.display, "＋ 添加") {
                        CityManager.add(c)
                        renderSaved()
                        doSearch(query)
                    })
                }
                resultBox.addView(card)
            }

            // 街道/乡镇/村屯：默认折叠
            if (townships.isNotEmpty() || streets.isNotEmpty()) {
                val sectionTitle = "街道 / 乡镇 / 村屯 (${townships.size + streets.size})"
                val collapsed = booleanArrayOf(true)
                val toggleRow = LinearLayout(this@CityManageActivity).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    isClickable = true
                    setPadding(UiKit.dp(4f), UiKit.dp(8f), UiKit.dp(4f), UiKit.dp(4f))
                }
                val arrow = UiKit.tv("▶", 12f, p.subTextColor).apply {
                    setPadding(0, 0, UiKit.dp(6f), 0)
                }
                toggleRow.addView(arrow)
                toggleRow.addView(UiKit.tv(sectionTitle, 13f, p.subTextColor, bold = true))
                val contentCard = UiKit.card(p)
                (townships + streets).take(15).forEach { c ->
                    contentCard.addView(UiKit.divider(p))
                    contentCard.addView(cityRow(c.display, "＋ 添加") {
                        CityManager.add(c)
                        renderSaved()
                        doSearch(query)
                    })
                }
                contentCard.visibility = View.GONE
                toggleRow.setOnClickListener {
                    collapsed[0] = !collapsed[0]
                    contentCard.visibility = if (collapsed[0]) View.GONE else View.VISIBLE
                    arrow.text = if (collapsed[0]) "▶" else "▼"
                }
                resultBox.addView(toggleRow)
                resultBox.addView(contentCard)
            }

            // 地标/POI：默认折叠
            if (landmarks.isNotEmpty()) {
                val sectionTitle = "地标 / POI (${landmarks.size})"
                val collapsed = booleanArrayOf(true)
                val toggleRow = LinearLayout(this@CityManageActivity).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    isClickable = true
                    setPadding(UiKit.dp(4f), UiKit.dp(8f), UiKit.dp(4f), UiKit.dp(4f))
                }
                val arrow = UiKit.tv("▶", 12f, p.subTextColor).apply {
                    setPadding(0, 0, UiKit.dp(6f), 0)
                }
                toggleRow.addView(arrow)
                toggleRow.addView(UiKit.tv(sectionTitle, 13f, p.subTextColor, bold = true))
                val contentCard = UiKit.card(p)
                landmarks.take(15).forEach { c ->
                    contentCard.addView(UiKit.divider(p))
                    contentCard.addView(cityRow(c.display, "＋ 添加") {
                        CityManager.add(c)
                        renderSaved()
                        doSearch(query)
                    })
                }
                contentCard.visibility = View.GONE
                toggleRow.setOnClickListener {
                    collapsed[0] = !collapsed[0]
                    contentCard.visibility = if (collapsed[0]) View.GONE else View.VISIBLE
                    arrow.text = if (collapsed[0]) "▶" else "▼"
                }
                resultBox.addView(toggleRow)
                resultBox.addView(contentCard)
            }
        }
    }

    private fun renderSaved() {
        savedBox.removeAllViews()
        val card = UiKit.card(p)
        val sel = CityManager.selectedIndex()

        // 跟随定位
        card.addView(cityRow(
            "📍 跟随设备定位",
            if (sel == -1) "✓ 当前" else "选择",
            highlight = sel == -1
        ) {
            CityManager.setSelected(-1); renderSaved(); setResultAndFinish()
        })

        val cities = CityManager.cities()
        cities.forEachIndexed { i, c ->
            card.addView(UiKit.divider(p))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                setOnClickListener { CityManager.setSelected(i); renderSaved(); setResultAndFinish() }
            }
            val label = UiKit.tv(c.display, 15f, if (i == sel) p.accentColor else p.textColor, bold = i == sel).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(label)
            row.addView(UiKit.tv(if (i == sel) "✓ 当前" else "选择", 12f, if (i == sel) p.accentColor else p.subTextColor).apply {
                setPadding(UiKit.dp(10f), 0, UiKit.dp(10f), 0)
            })
            row.addView(UiKit.tv("删除", 12f, 0xFFFF6B6B.toInt()).apply {
                setOnClickListener { CityManager.removeAt(i); renderSaved() }
            })
            card.addView(row)
        }
        if (cities.isEmpty()) {
            card.addView(UiKit.divider(p))
            card.addView(UiKit.tv("还没有收藏城市，搜索添加吧", 12f, p.subTextColor))
        }
        savedBox.addView(card)
    }

    private fun cityRow(title: String, action: String, highlight: Boolean = false, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            isClickable = true; setOnClickListener { onClick() }
            setPadding(UiKit.dp(2f), UiKit.dp(10f), UiKit.dp(2f), UiKit.dp(10f))
        }
        row.addView(UiKit.tv(title, 15f, if (highlight) p.accentColor else p.textColor, bold = highlight).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(UiKit.tv(action, 13f, p.accentColor))
        return row
    }

    private fun setResultAndFinish() {
        setResult(RESULT_OK)
        finish()
    }
}
