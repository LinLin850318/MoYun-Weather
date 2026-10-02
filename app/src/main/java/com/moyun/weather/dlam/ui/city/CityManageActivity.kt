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
 * 城市管理页，支持两种入口模式（v1.9.14 进一步拉开两页差异，修复「指向同一UI页面」）：
 *
 * - [MODE_SELECT] 城市选择（默认）：**纯切换页** —— 只列出已收藏城市 + 跟随定位，
 *   点按即切换并返回；行内可删除。底部提供「添加城市」入口跳转 [MODE_ADD]。
 * - [MODE_ADD] 添加城市：**纯搜索页** —— 搜索框（自动聚焦）+ 搜索结果列表 +
 *   「完成」。不再重复渲染「我的城市」切换列表（此前两页都列城市、点按行为也一样，
 *   用户感知为同一个页面）；已收藏的结果显示「✓ 已添加」。
 *
 * 通过 Intent extra [EXTRA_MODE] 传入；缺省为 [MODE_SELECT]。
 * 页面背景随天气动态渲染（与主界面同源同状态），由 [SubPageWeatherBackground] 挂载，
 * 并注册进 [com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder] 全局同步。
 */
class CityManageActivity : BaseActivity() {

    private lateinit var resultBox: LinearLayout
    private lateinit var savedBox: LinearLayout
    private lateinit var root: LinearLayout
    private var bgView: View? = null
    private var mode: String = MODE_SELECT

    private val baseP get() = ThemeController.current()

    // v1.9.14：与主页面 WeatherFragment.render() 同款逻辑 —— 动态背景开启时，
    // 天空就是页面真实底色，强制白色系文字/强调色/分割线，保证与主页面观感一致。
    // 修复浅色主题 + 夜间/阴雨天空组合下，二级页出现深色文字、浅色卡片的割裂感。
    private val p get() = if (com.moyun.weather.dlam.MoyunApp.prefs.dynamicBg) baseP.copy(
        textColor = 0xFFFFFFFF.toInt(),
        subTextColor = 0xCCFFFFFF.toInt(),
        accentColor = 0xFFFFFFFF.toInt(),
        dividerColor = 0x33FFFFFF,
        chipColor = 0x26FFFFFF
    ) else baseP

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
                if (isAdd) "搜索并收藏城市；城市切换请用「选择城市」页或主界面天气页"
                else "点按城市即可切换当前城市；如需新增城市请点下方「添加城市」",
                12f, p.subTextColor
            ).apply { setPadding(0, UiKit.dp(3f), 0, UiKit.dp(12f)) }
        )

        if (isAdd) {
            // ── 添加模式：纯搜索页（不再渲染「我的城市」切换列表，与选择页明确区分）──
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

            // 首次进入的引导卡片（搜索后移除）
            resultBox.addView(UiKit.card(p).apply {
                addView(UiKit.tv("输入城市名搜索，点「＋ 添加」收藏", 13f, p.subTextColor))
                addView(UiKit.divider(p))
                addView(UiKit.tv("收藏后可在「选择城市」页或主界面左右滑动切换", 13f, p.subTextColor))
            })

            // 操作区：完成
            root.addView(UiKit.sectionTitle("操作", p))
            val actCard = UiKit.card(p)
            actCard.addView(UiKit.actionRow(p, "完成", "收藏完成，返回上一页") {
                setResult(RESULT_OK); finish()
            })
            root.addView(actCard)

            // 搜索框自动聚焦并弹出输入法
            edit.requestFocus()
            edit.post {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                imm?.showSoftInput(edit, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        } else {
            // ── 选择模式：纯切换页 ──
            resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            root.addView(UiKit.sectionTitle("我的城市", p))
            savedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            root.addView(savedBox)

            // 操作区：添加城市入口
            root.addView(UiKit.sectionTitle("操作", p))
            val actCard = UiKit.card(p)
            actCard.addView(UiKit.actionRow(p, "添加城市", "搜索并添加新的收藏城市") {
                startActivity(addIntent(this))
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

        // 随天气动态背景（与主界面同源效果；挂载后注册进全局同步）
        bgView = SubPageWeatherBackground.attach(this, frame)

        if (!isAdd) renderSaved()
    }

    override fun onResume() {
        super.onResume()
        SubPageWeatherBackground.resume(bgView)
        // 从其它页返回时数据可能已变化，重渲染
        if (::savedBox.isInitialized) renderSaved()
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

    /** 结果行当前是否已收藏（名称一致且坐标基本重合）。 */
    private fun isAlreadySaved(c: SavedCity): Boolean =
        CityManager.cities().any {
            it.name == c.name &&
                kotlin.math.abs(it.lat - c.lat) < 5e-4 &&
                kotlin.math.abs(it.lng - c.lng) < 5e-4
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
                val added = isAlreadySaved(c)
                card.addView(cityRow(c.display, if (added) "✓ 已添加" else "＋ 添加") {
                    if (added) return@cityRow
                    CityManager.add(c)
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
                setPadding(UiKit.dp(10f), UiKit.dp(12f), UiKit.dp(10f), UiKit.dp(12f))
            })
            // v1.9.16 修复「已添加城市无法删除」：原「删除」文字 12sp 且无内边距，
            // 触摸目标仅约 30×18dp，极易点偏命中整行的「选择并返回」，用户感知为删不掉。
            // 现扩大点击热区（12dp 垂直 + 14dp 水平内边距）并显式 clickable，
            // 删除成功给 Toast 反馈，避免误触时静默切城返回。
            row.addView(UiKit.tv("删除", 13f, 0xFFFF6B6B.toInt()).apply {
                setPadding(UiKit.dp(14f), UiKit.dp(12f), UiKit.dp(4f), UiKit.dp(12f))
                isClickable = true
                setOnClickListener {
                    val name = c.display
                    CityManager.removeAt(i)
                    android.widget.Toast.makeText(
                        this@CityManageActivity, "已删除「$name」", android.widget.Toast.LENGTH_SHORT
                    ).show()
                    renderSaved()
                }
            })
            // v1.9.17：长按已收藏城市 → 城市详情页（返回栏 + 温度旁语音按钮 + 底部添加/特别关注双按钮）
            row.setOnLongClickListener {
                Intent(this@CityManageActivity, CityDetailActivity::class.java).apply {
                    putExtra("city", c.display)
                    putExtra("lat", c.lat.toFloat())
                    putExtra("lng", c.lng.toFloat())
                }.also { startActivity(it) }
                true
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

        /** 打开添加城市页（搜索 + 收藏） */
        fun addIntent(ctx: Context): Intent =
            Intent(ctx, CityManageActivity::class.java).putExtra(EXTRA_MODE, MODE_ADD)
    }
}
