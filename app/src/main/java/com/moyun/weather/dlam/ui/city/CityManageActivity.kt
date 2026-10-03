package com.moyun.weather.dlam.ui.city

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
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
import com.moyun.weather.dlam.ui.weather.SubPageWeatherBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 城市管理页，支持两种入口模式（互不混淆）：
 *
 * - [MODE_SELECT] 城市选择（默认）：**只列出已收藏城市 + 跟随定位**，点按即切换并返回。
 *   顶部不再出现搜索框，只有「前往添加城市」入口 —— 与添加城市页明显区分。
 * - [MODE_ADD] 添加城市：搜索框 + 搜索结果列表 + 我的城市（可删除）。
 *
 * 通过 Intent extra [EXTRA_MODE] 传入；缺省为 [MODE_SELECT]。
 * 页面背景可选随天气动态背景（与主界面同源效果），由 [SubPageWeatherBackground] 挂载。
 */
class CityManageActivity : BaseActivity() {

    private lateinit var resultBox: LinearLayout
    private lateinit var savedBox: LinearLayout
    private lateinit var root: LinearLayout
    private var mode: String = MODE_SELECT
    private val p get() = ThemeController.current()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeController.applySystemBars(this, p)
        mode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_SELECT
        val isAdd = mode == MODE_ADD

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(16f), UiKit.dp(28f), UiKit.dp(16f), UiKit.dp(20f))
        }
        root.addView(UiKit.tv(if (isAdd) "添加城市" else "选择城市", 22f, p.textColor, bold = true))
        root.addView(
            UiKit.tv(
                if (isAdd) "搜索并添加城市到收藏列表；可在此管理我的城市"
                else "点按城市即可切换当前城市；如需新增城市请点下方「添加城市」",
                12f, p.subTextColor
            ).apply { setPadding(0, UiKit.dp(3f), 0, UiKit.dp(12f)) }
        )

        if (isAdd) {
            // 搜索框（仅添加模式）
            val searchRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            }
            val edit = EditText(this).apply {
                hint = "输入城市名，如：北京 / 上海 / Guangzhou"
                setTextColor(p.textColor)
                setHintTextColor(p.subTextColor)
                setSingleLine(true)
                background = ThemeController.pill(p)
                setPadding(UiKit.dp(14f), UiKit.dp(10f), UiKit.dp(14f), UiKit.dp(10f))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginEnd = UiKit.dp(8f) }
            }
            val searchBtn = UiKit.chip("搜索", p).apply {
                setPadding(UiKit.dp(18f), UiKit.dp(12f), UiKit.dp(18f), UiKit.dp(12f))
                setOnClickListener { doSearch(edit.text.toString()) }
            }
            searchRow.addView(edit); searchRow.addView(searchBtn)
            root.addView(searchRow)

            resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            root.addView(resultBox)
        } else {
            // 选择模式：无搜索框，突出切换；只保留下方「添加城市」入口
            resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        }

        root.addView(UiKit.sectionTitle("我的城市", p))
        savedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(savedBox)

        // 操作区（只建一次；选择模式为「添加城市」，添加模式为「完成」）
        if (!isAdd) {
            root.addView(UiKit.sectionTitle("操作", p))
            val actCard = UiKit.card(p)
            actCard.addView(UiKit.actionRow(p, "添加城市", "搜索并添加新的收藏城市") {
                startActivity(addIntent(this))
            })
            root.addView(actCard)
        } else {
            root.addView(UiKit.sectionTitle("操作", p))
            val actCard = UiKit.card(p)
            actCard.addView(UiKit.actionRow(p, "完成", "返回选择城市") {
                setResult(RESULT_OK); finish()
            })
            root.addView(actCard)
        }

        // 内容滚动容器
        val scroll = ScrollView(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setFillViewport(true)
            addView(root)
        }

        // 外层 FrameLayout：最底层放动态天气背景，上层放滚动内容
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

        // 动态背景由 BaseActivity.setContentView 统一包裹，无需手动 attach

        renderSaved()
    }

    override fun onResume() {
        super.onResume()
        // 背景动画由 BaseActivity 统一恢复；这里仅重渲染已保存城市
        if (::savedBox.isInitialized) renderSaved()
    }

    override fun onPause() {
        super.onPause()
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
            if (mode == MODE_ADD) {
                // 删除按钮：独立可点击、加大热区，防止触摸被父行拦截
                row.addView(UiKit.tv("删除", 12f, 0xFFFF6B6B.toInt()).apply {
                    isClickable = true
                    val vPad = UiKit.dp(8f); val hPad = UiKit.dp(12f)
                    setPadding(hPad, vPad, hPad, vPad)
                    setOnClickListener {
                        CityManager.removeAt(i)
                        renderSaved()
                    }
                })
            }
            card.addView(row)
        }
        if (cities.isEmpty()) {
            card.addView(UiKit.divider(p))
            card.addView(UiKit.tv("还没有收藏城市，点下方「添加城市」开始", 12f, p.subTextColor))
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

    companion object {
        const val EXTRA_MODE = "city_manage_mode"
        const val MODE_SELECT = "select"
        const val MODE_ADD = "add"

        /** 打开城市选择页（只切换，不搜索） */
        fun selectIntent(ctx: Context): Intent =
            Intent(ctx, CityManageActivity::class.java).putExtra(EXTRA_MODE, MODE_SELECT)

        /** 打开添加城市页（搜索 + 管理） */
        fun addIntent(ctx: Context): Intent =
            Intent(ctx, CityManageActivity::class.java).putExtra(EXTRA_MODE, MODE_ADD)
    }
}
