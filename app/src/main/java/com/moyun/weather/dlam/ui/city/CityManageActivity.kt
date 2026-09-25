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

            // 扁平列表显示（1.7.3以前样式），按类型排序后直接展示
            val sorted = list.sortedByDescending { typeScore(it.type) }
            val card = UiKit.card(p)
            sorted.take(50).forEach { c ->
                card.addView(UiKit.divider(p))
                card.addView(cityRow(c.display, "＋ 添加") {
                    CityManager.add(c)
                    renderSaved()
                    doSearch(query)
                })
            }
            if (sorted.size > 50) {
                card.addView(UiKit.divider(p))
                card.addView(UiKit.tv("... 还有 ${sorted.size - 50} 条，请缩小搜索范围", 12f, p.subTextColor))
            }
            resultBox.addView(card)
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

    /** 城市类型排序权重：村屯(1) < 乡镇(2) < 街道/地标(3) < 区县(4) < 市(5) < 省(6) < 国家(7) */
    private fun typeScore(t: CityType): Int = when (t) {
        CityType.COUNTRY -> 7
        CityType.PROVINCE -> 6
        CityType.CITY -> 5
        CityType.COUNTY -> 4
        CityType.STREET -> 3
        CityType.LANDMARK -> 3
        CityType.TOWNSHIP -> 2
        CityType.VILLAGE -> 1
        CityType.DEFAULT -> 0
    }
}
