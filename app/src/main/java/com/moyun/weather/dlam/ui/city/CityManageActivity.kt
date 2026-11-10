package com.moyun.weather.dlam.ui.city

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.CityType
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.data.SavedCity
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.data.provider.Credentials
import com.moyun.weather.dlam.data.provider.ProviderFactory
import com.moyun.weather.dlam.location.LocationHelper
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 城市管理页（对齐 OPPO 天气城市管理）：
 * 深色背景 + 顶部圆角搜索框「搜索城市或景点」+ 独立渐变城市卡
 * （城市名 + 定位/爱心标记，右侧大温度，下方空气/天气），右下角圆形 + 按钮添加。
 *
 * 模式：
 * - [MODE_SELECT] 城市选择（默认）：点按卡片即切换并返回。
 * - [MODE_ADD] 添加城市：搜索结果一键收藏，并可删除卡片。
 *
 * 城市天气通过 provider 按坐标独立拉取，不改变全局选中城市；失败仅显示「--」，不影响页面。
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
            setPadding(UiKit.dp(16f), UiKit.dp(26f), UiKit.dp(16f), UiKit.dp(96f))
        }

        // 顶部栏：返回 + 标题
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bar.addView(UiKit.tv("‹", 30f, Color.WHITE, bold = true).apply {
            setPadding(0, 0, UiKit.dp(12f), 0)
            isClickable = true
            setOnClickListener { finish() }
        })
        bar.addView(UiKit.tv("城市管理", 20f, Color.WHITE, bold = true))
        root.addView(bar)

        // 圆角搜索框（常驻）
        val searchBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(26f).toFloat()
                setColor(0x24FFFFFF)
            }
            setPadding(UiKit.dp(16f), UiKit.dp(2f), UiKit.dp(14f), UiKit.dp(2f))
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = UiKit.dp(14f); lp.bottomMargin = UiKit.dp(10f)
            layoutParams = lp
        }
        val edit = EditText(this).apply {
            hint = "搜索城市或景点"
            setTextColor(Color.WHITE)
            setHintTextColor(0x99FFFFFF.toInt())
            setSingleLine(true)
            textSize = 15f
            background = null
            setPadding(UiKit.dp(6f), UiKit.dp(12f), UiKit.dp(6f), UiKit.dp(12f))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                    doSearch(text.toString()); true
                } else false
            }
        }
        searchBox.addView(UiKit.tv("🔍", 16f, Color.WHITE).apply {
            setPadding(0, 0, UiKit.dp(2f), 0)
        })
        searchBox.addView(edit)
        root.addView(searchBox)

        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(resultBox)

        savedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(savedBox)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setFillViewport(true)
            addView(root)
        }

        // 右下角圆形 + 悬浮按钮（添加城市）
        val fab = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF2E86FF.toInt())
                setElevation(UiKit.dp(6f).toFloat())
            }
            addView(UiKit.tv("+", 30f, Color.WHITE).apply {
                gravity = Gravity.CENTER
            })
            isClickable = true
            setOnClickListener {
                if (isAdd) {
                    edit.requestFocus()
                } else {
                    startActivity(addIntent(this@CityManageActivity))
                }
            }
            val s = UiKit.dp(56f)
            val flp = FrameLayout.LayoutParams(s, s).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                bottomMargin = UiKit.dp(24f); marginEnd = UiKit.dp(20f)
            }
            layoutParams = flp
        }

        val frame = FrameLayout(this).apply {
            setBackgroundColor(0xFF0E1220.toInt())
            addView(scroll, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT))
            addView(fab)
        }
        setContentView(frame)
        // v2.8.0：城市页与主页同一套天色
        com.moyun.weather.dlam.ui.common.WeatherBackdrop.apply(this, frame)
        frame.setBackgroundColor(Color.TRANSPARENT)
        // 首次数据加载统一由 onResume 触发，避免 onCreate + onResume 各拉一次造成并发竞态
    }

    override fun onResume() {
        super.onResume()
        if (::savedBox.isInitialized) refresh()
    }

    /** 每次 refresh 自增，作废上一次尚未返回的异步结果，防止快速连续刷新时竞态/重复卡。 */
    private var refreshVersion = 0

    /** 拉取各城市天气并渲染渐变卡（跟随定位卡 + 已收藏城市）。 */
    private fun refresh() {
        val ver = ++refreshVersion
        resultBox.removeAllViews()
        savedBox.removeAllViews()
        val sel = CityManager.selectedIndex()
        val cities = CityManager.cities()

        // 先渲染骨架卡（温度占位 --），网络返回后整体刷新
        renderLocatedCard(null, sel == -1)
        cities.forEachIndexed { i, c -> renderCityCard(c, null, i == sel) }

        lifecycleScope.launch {
            // 跟随定位：实时设备定位后独立拉取（不再用可能属于其它城市的全局缓存）
            val located = withContext(Dispatchers.IO) {
                runCatching { fetchLocatedWeather() }.getOrNull()
            }
            // 各城市按坐标独立拉取
            val result = cities.map { c ->
                async(Dispatchers.IO) { c to runCatching { fetchCityWeather(c) }.getOrNull() }
            }.awaitAll()

            // 已有更新的 refresh 发起，本次结果作废，避免写乱
            if (ver != refreshVersion) return@launch
            val curSel = CityManager.selectedIndex()
            val curCities = CityManager.cities()
            savedBox.removeAllViews()
            renderLocatedCard(located, curSel == -1)
            result.forEach { (c, w) ->
                // 按城市对象在当前列表重新定位 index，避免删除/添加后闭包 index 错位
                val idx = curCities.indexOfFirst {
                    it.name == c.name && kotlin.math.abs(it.lat - c.lat) < 0.05
                }
                if (idx >= 0) renderCityCard(c, w, idx == curSel)
            }
        }
    }

    /** 实时设备定位并拉取该位置天气；定位失败返回 null（卡片提示点击使用当前位置）。 */
    private suspend fun fetchLocatedWeather(): WeatherData? {
        val geo = LocationHelper.current(this) ?: return null
        val data = fetchWithFallback(geo) ?: return null
        val name = geo.city.ifBlank { geo.district }
        return if (data.city.isBlank() && name.isNotBlank()) data.copy(city = name) else data
    }

    /** 按坐标拉取某城市天气，不改变全局选中城市 */
    private suspend fun fetchCityWeather(city: SavedCity): WeatherData =
        fetchWithFallback(city.geo())
            ?: throw RuntimeException("城市天气加载失败：${city.display}")

    /**
     * 带兜底的天气拉取：先用用户选定的数据源，失败（境外城市如雅典 / 国内源站点解析失败 /
     * 网络抖动）自动回退到全球免 Key 的 Open-Meteo，保证每张城市卡都能拿到真实温度与天气文案。
     */
    private suspend fun fetchWithFallback(geo: com.moyun.weather.dlam.data.model.GeoPoint): WeatherData? {
        val prefs = MoyunApp.prefs
        val providerId = prefs.providerId.ifBlank { PrefsManager.PROVIDER_CMA }
        val effectiveKey = if (providerId == PrefsManager.PROVIDER_QWEATHER && prefs.apiKey.isBlank())
            PrefsManager.BUILTIN_QWEATHER_KEY else prefs.apiKey
        val cred = Credentials(
            key = effectiveKey,
            baseUrl = prefs.baseUrl,
            user = prefs.apiUser,
            customName = prefs.customName
        )
        // 1) 用户选定数据源
        runCatching {
            return ProviderFactory.get(providerId).fetch(geo, prefs.featureFlags(), cred)
        }.onFailure {
            com.moyun.weather.dlam.util.AppLogger.logErrorWithStack(
                "CityManage", "主数据源($providerId)拉取失败，回退 Open-Meteo", it)
        }
        // 2) 兜底：Open-Meteo（全球覆盖、免 Key，雅典等境外城市必需）
        return runCatching {
            ProviderFactory.get(PrefsManager.PROVIDER_OPENMETEO)
                .fetch(geo, prefs.featureFlags(), cred)
        }.onFailure {
            com.moyun.weather.dlam.util.AppLogger.logErrorWithStack(
                "CityManage", "Open-Meteo 兜底仍失败", it)
        }.getOrNull()
    }

    /** 跟随定位卡（渐变，带定位标记） */
    private fun renderLocatedCard(w: WeatherData?, selected: Boolean) {
        val name = w?.city?.takeIf { it.isNotBlank() } ?: "跟随设备定位"
        savedBox.addView(gradientCityCard(
            title = name,
            mark = "📍",
            temp = w?.now?.temp,
            sub = locatedSub(w),
            weather = w?.now?.text,
            selected = selected,
            deletable = false,
            onClick = {
                CityManager.setSelected(-1); setResultAndFinish()
            },
            onDelete = null
        ))
    }

    /** 已收藏城市渐变卡 */
    private fun renderCityCard(c: SavedCity, w: WeatherData?, selected: Boolean) {
        savedBox.addView(gradientCityCard(
            title = c.display,
            mark = if (selected) "📍" else "",
            temp = w?.now?.temp,
            sub = airSub(w),
            weather = w?.now?.text,
            selected = selected,
            // 关注状态以持久化的 favorites() 集合为准，避免闭包捕获的旧对象 favorite 字段未刷新
            fav = CityManager.favorites().any { it.name == c.name },
            onToggleFavorite = {
                CityManager.toggleFavorite(c)
                val on = CityManager.favorites().any { it.name == c.name }
                android.widget.Toast.makeText(
                    this,
                    if (on) "已特别关注「${c.name}」，异常天气将提醒" else "已取消关注「${c.name}」",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                refresh()
            },
            deletable = mode == MODE_ADD,
            onClick = {
                CityManager.setSelectedCity(c); setResultAndFinish()
            },
            onDelete = {
                CityManager.removeCity(c); refresh()
            }
        ))
    }

    private fun locatedSub(w: WeatherData?): String {
        if (w == null) return "点击使用当前位置"
        return airSub(w)
    }

    private fun airSub(w: WeatherData?): String {
        if (w == null) return "天气加载中…"
        val air = w.air
        return when {
            air != null && (air.aqi != null || air.category.isNotBlank()) ->
                "空气${air.category}${air.aqi?.let { " $it" } ?: ""}"
            else -> w.now?.text ?: ""
        }
    }

    /**
     * 城市卡渐变：按当前城市天气 + 当前主题取色。
     * 天气族给出主调（雨/雪/雷/雾霾/晴暮/默认），再与主题 bgTop/bgBottom 融合，
     * 保证切主题时卡片背景联动、且随天气动态变化；未加载到天气时回退主题渐变。
     */
    private fun cardGradientColors(weather: String?, theme: com.moyun.weather.dlam.ui.theme.Palette): IntArray {
        val t = weather.orEmpty()
        val base = intArrayOf(theme.bgTop, theme.bgBottom)
        val topBottom = when {
            t.contains("雷") -> 0xFF26314F.toInt() to 0xFF121725.toInt()
            t.contains("雨") -> 0xFF2C3E57.toInt() to 0xFF17202C.toInt()
            t.contains("雪") -> 0xFF41556B.toInt() to 0xFF243040.toInt()
            t.contains("雾") || t.contains("霾") -> 0xFF3A4555.toInt() to 0xFF202835.toInt()
            t.contains("阴") -> 0xFF3A4A5E.toInt() to 0xFF202A38.toInt()
            t.contains("多云") || t.contains("云") -> 0xFF2E5A8F.toInt() to 0xFF4A6FA5.toInt()
            t.isNotBlank() -> 0xFF2E4B7F.toInt() to 0xFFE8937A.toInt() // 晴/暖
            else -> return base // 未加载到天气：纯主题渐变
        }
        // 与主题色各按 65% 天气 / 35% 主题混合，兼顾天气辨识度与主题统一性
        fun mix(a: Int, b: Int): Int {
            val ar = android.graphics.Color.red(a); val ag = android.graphics.Color.green(a); val ab = android.graphics.Color.blue(a)
            val br = android.graphics.Color.red(b); val bg = android.graphics.Color.green(b); val bb = android.graphics.Color.blue(b)
            return android.graphics.Color.rgb(
                (ar * 0.65f + br * 0.35f).toInt().coerceIn(0, 255),
                (ag * 0.65f + bg * 0.35f).toInt().coerceIn(0, 255),
                (ab * 0.65f + bb * 0.35f).toInt().coerceIn(0, 255)
            )
        }
        return intArrayOf(mix(topBottom.first, theme.bgTop), mix(topBottom.second, theme.bgBottom))
    }

    /** OPPO 风格渐变城市卡 */
    private fun gradientCityCard(
        title: String,
        mark: String,
        temp: Int?,
        sub: String,
        weather: String?,
        selected: Boolean,
        deletable: Boolean,
        onClick: () -> Unit,
        onDelete: (() -> Unit)?,
        fav: Boolean = false,
        onToggleFavorite: (() -> Unit)? = null
    ): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                cardGradientColors(weather, p)).apply {
                cornerRadius = UiKit.dp(20f).toFloat()
                if (selected) setStroke(UiKit.dp(2f), 0xCCFFFFFF.toInt())
            }
            setPadding(UiKit.dp(18f), UiKit.dp(18f), UiKit.dp(16f), UiKit.dp(18f))
            isClickable = true
            setOnClickListener { onClick() }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = UiKit.dp(12f)
            layoutParams = lp
        }

        // 左列：标题 + 标记 / 副标题
        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(6f, 0f, 1f, 0x55000000)
        })
        if (mark.isNotBlank()) {
            titleRow.addView(TextView(this).apply {
                text = " $mark"
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(UiKit.dp(4f), 0, 0, 0)
            })
        }
        left.addView(titleRow)
        left.addView(TextView(this).apply {
            text = sub
            setTextColor(0xCCFFFFFF.toInt())
            textSize = 13f
            setPadding(0, UiKit.dp(8f), 0, 0)
        })
        card.addView(left)

        // 右列：大温度 + 天气
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }
        right.addView(TextView(this).apply {
            text = if (temp != null) "$temp°" else "--°"
            setTextColor(Color.WHITE)
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
            setShadowLayer(8f, 0f, 1f, 0x55000000)
        })
        right.addView(TextView(this).apply {
            text = weather ?: ""
            setTextColor(0xDDFFFFFF.toInt())
            textSize = 13f
            gravity = Gravity.END
            setPadding(0, UiKit.dp(2f), 0, 0)
        })
        card.addView(right)

        // 特别关注按钮（♥ 关注 / ♡ 未关注；独立点击，不触发卡片整体的选中）
        if (onToggleFavorite != null) {
            card.addView(TextView(this).apply {
                text = if (fav) "♥" else "♡"
                setTextColor(if (fav) 0xFFFF5A7E.toInt() else 0xDDFFFFFF.toInt())
                textSize = 22f
                setPadding(UiKit.dp(10f), UiKit.dp(8f), UiKit.dp(2f), UiKit.dp(8f))
                isClickable = true
                contentDescription = if (fav) "取消特别关注" else "特别关注该城市"
                setOnClickListener { onToggleFavorite() }
            })
        }

        // 删除按钮（添加模式）
        if (deletable && onDelete != null) {
            card.addView(TextView(this).apply {
                text = "✕"
                setTextColor(0xDDFFFFFF.toInt())
                textSize = 15f
                setPadding(UiKit.dp(10f), UiKit.dp(8f), UiKit.dp(4f), UiKit.dp(8f))
                isClickable = true
                setOnClickListener { onDelete() }
            })
        }
        return card
    }

    private fun doSearch(query: String) {
        resultBox.removeAllViews()
        if (query.isBlank()) return
        val loading = GradientDrawable().apply {
            cornerRadius = UiKit.dp(16f).toFloat(); setColor(0x18FFFFFF)
        }
        resultBox.addView(TextView(this).apply {
            text = "搜索中…"
            setTextColor(0xCCFFFFFF.toInt()); textSize = 13f
            setPadding(UiKit.dp(8f), UiKit.dp(10f), UiKit.dp(8f), UiKit.dp(10f))
            background = loading
        })
        lifecycleScope.launch {
            val source = MoyunApp.prefs.citySearchSource
            val list = withContext(Dispatchers.IO) { CityManager.search(query, source) }
            resultBox.removeAllViews()
            if (list.isEmpty()) {
                resultBox.addView(TextView(this@CityManageActivity).apply {
                    text = "未找到城市，请检查名称或网络"
                    setTextColor(0xCCFFFFFF.toInt()); textSize = 13f
                    setPadding(UiKit.dp(8f), UiKit.dp(10f), UiKit.dp(8f), UiKit.dp(10f))
                })
                return@launch
            }
            val sorted = list.sortedByDescending { typeScore(it.type) }
            sorted.take(30).forEach { c ->
                val already = CityManager.cities().any { it.name == c.name }
                resultBox.addView(LinearLayout(this@CityManageActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(UiKit.dp(8f), UiKit.dp(12f), UiKit.dp(8f), UiKit.dp(12f))
                    isClickable = true
                    setOnClickListener {
                        if (already) {
                            Toast.makeText(this@CityManageActivity, "该城市已在列表中",
                                Toast.LENGTH_SHORT).show()
                        } else {
                            CityManager.add(c); refresh()
                            Toast.makeText(this@CityManageActivity, "已添加 ${c.display}",
                                Toast.LENGTH_SHORT).show()
                        }
                    }
                    addView(TextView(this@CityManageActivity).apply {
                        text = c.display
                        setTextColor(Color.WHITE); textSize = 15f
                        layoutParams = LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    addView(TextView(this@CityManageActivity).apply {
                        text = if (already) "已添加" else "＋ 添加"
                        setTextColor(if (already) 0x99FFFFFF.toInt() else 0xFF7AB8FF.toInt())
                        textSize = 13f
                    })
                })
            }
        }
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
