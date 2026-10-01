package com.moyun.weather.dlam.ui.weather

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.FrameLayout
import com.airbnb.lottie.LottieAnimationView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.WeatherViewModel
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.util.WeatherUtils
import kotlinx.coroutines.launch

class WeatherFragment : Fragment() {

    private lateinit var content: LinearLayout
    private var lastWeatherText: String? = null

    override fun onResume() {
        super.onResume()
        // 动态背景开关切换后返回页面时即时生效
        applyDynamicBg()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) applyDynamicBg()
    }

    private fun applyDynamicBg() {
        val refresh = view?.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(R.id.refresh)
        if (MoyunApp.prefs.dynamicBg) {
            // 使用全局背景（MainActivity中共享，切换页面不中断）
            WeatherBackgroundHolder.setBackgroundEnabled(true)
            WeatherBackgroundHolder.updateWeather(lastWeatherText)
            WeatherBackgroundHolder.start()
            refresh?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        } else {
            WeatherBackgroundHolder.setBackgroundEnabled(false)
            WeatherBackgroundHolder.stop()
            refresh?.background = ThemeController.background(ThemeController.current())
        }
        // 隐藏Fragment内的独立背景（避免重复渲染）
        view?.findViewById<DynamicWeatherBackground>(R.id.dynamicBg)?.visibility = android.view.View.GONE
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_weather, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // 动态天气背景（底层View，参考OPPO天气全息渲染）
        applyDynamicBg()
        content = view.findViewById(R.id.content)
        com.moyun.weather.dlam.ui.ScreenUtils.constrainContent(content)
        val refresh = view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(R.id.refresh)
        refresh.setColorSchemeColors(0xFFFFFFFF.toInt(), 0xFFFFD400.toInt())
        refresh.setOnRefreshListener {
            viewModel().refresh()
        }

        // 左右滑动（fling）切换城市：在「定位 + 已保存城市」序列上移动。
        // GestureDetector 只识别水平 fling，onTouch 返回 false 不影响 NestedScrollView 垂直滚动。
        val scrollView = refresh.getChildAt(0) as? androidx.core.widget.NestedScrollView
        val flingDetector = android.view.GestureDetector(requireContext(),
            object : android.view.GestureDetector.SimpleOnGestureListener() {
                // 【修复滑动切城无效】GestureDetector 的约定：onDown 返回 false 时
                // 后续手势序列不会被视为"候选手势"，onFling 将永不回调。
                // 之前未重写 onDown（默认 false）→ fling 检测整体失效。
                // 必须返回 true 才能让 onFling 生效；且 onTouch 本身仍返回 false，
                // 不拦截事件，NestedScrollView 垂直滚动不受影响。
                override fun onDown(e: android.view.MotionEvent): Boolean = true

                override fun onFling(
                    e1: android.view.MotionEvent?, e2: android.view.MotionEvent,
                    velocityX: Float, velocityY: Float
                ): Boolean {
                    if (e1 == null) return false
                    val dx = e2.x - e1.x
                    if (kotlin.math.abs(dx) > UiKit.dp(60f) &&
                        kotlin.math.abs(velocityX) > kotlin.math.abs(velocityY) * 1.2f
                    ) {
                        moveCity(if (dx < 0) 1 else -1)
                        return true
                    }
                    return false
                }
            })
        scrollView?.setOnTouchListener { _, ev ->
            flingDetector.onTouchEvent(ev)
            false
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // 修复冷启动天气页不加载：首次/每次可见且尚无成功数据时主动加载。
                // （避免依赖 MainActivity 里 refresh 的时序，防止首屏一直停在 Loading/空白，
                //   需切换到其他页面返回后才加载的问题。）
                if (viewModel().latest == null) viewModel().refresh()
                viewModel().state.collect { state ->
                    refresh.isRefreshing = state is WeatherViewModel.UiState.Loading
                    content.removeAllViews()
                    when (state) {
                        is WeatherViewModel.UiState.Loading -> {
                            val loadingP = ThemeController.current()
                            val loadingColor = if (MoyunApp.prefs.dynamicBg) 0xCCFFFFFF.toInt() else loadingP.subTextColor
                            content.addView(
                                UiKit.tv("正在获取天气数据…", 14f,
                                    loadingColor,
                                    gravity = Gravity.CENTER).apply {
                                    setPadding(0, UiKit.dp(80f), 0, 0)
                                })
                        }
                        is WeatherViewModel.UiState.Error -> {
                            content.addView(buildError(state.message))
                        }
                        is WeatherViewModel.UiState.Success -> {
                            render(state.data)
                        }
                    }
                }
            }
        }
    }

    private fun viewModel(): WeatherViewModel =
        ViewModelProvider(requireActivity())[WeatherViewModel::class.java]

    /** 可切换位置序列：第 0 个 = 跟随定位(-1)，其后为已保存城市下标。 */
    private fun citySequence(): List<Int> =
        listOf(-1) + com.moyun.weather.dlam.data.CityManager.cities().indices.toList()

    private fun currentCityPosition(): Int {
        val seq = citySequence()
        val idx = seq.indexOf(com.moyun.weather.dlam.data.CityManager.selectedIndex())
        return if (idx < 0) 0 else idx
    }

    /** 附近地标查询坐标：选中城市优先，否则设备定位缓存。 */
    private fun currentCoord(): Pair<Double, Double>? {
        com.moyun.weather.dlam.data.CityManager.selected()?.let {
            return it.lat to it.lng
        }
        val prefs = MoyunApp.prefs
        if (prefs.lastLat != 0f || prefs.lastLng != 0f)
            return prefs.lastLat.toDouble() to prefs.lastLng.toDouble()
        return null
    }

    /** 左右滑动切换：delta +1=下一个位置，-1=上一个位置。 */
    private fun moveCity(delta: Int) {
        val seq = citySequence()
        if (seq.size <= 1) return
        val np = (currentCityPosition() + delta).coerceIn(0, seq.lastIndex)
        com.moyun.weather.dlam.data.CityManager.setSelected(seq[np])
        viewModel().refresh()
    }

    /**
     * 城市切换 BottomSheet：列出「当前定位 + 已保存城市」供快速切换；
     * 添加/搜索城市在 CityManageActivity（搜索与切换分离）。
     */
    private fun showCitySwitchSheet() {
        val ctx = requireContext()
        val p = ThemeController.current()
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(ctx)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(20f))
            // 【修复弹窗字体硬编码】BottomSheetDialog 默认自带 Material 浅色 surface 背景，
            // 与应用自定义调色板的文字颜色（如深色主题/动态背景白字）互相踩踏。
            // 这里把弹窗底色换成与应用主题同源的不透明等效色（cardColor 合成到 bgBottom），
            // 文字色、选中色、分割线全部取自同一 Palette，保证任何主题下都可读。
            background = ThemeController.dialogCard(p)
        }
        root.addView(UiKit.tv("切换城市", 18f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(10f))
        })
        val cm = com.moyun.weather.dlam.data.CityManager
        val sel = cm.selectedIndex()
        root.addView(sheetCityRow("📍 当前定位", sel == -1) {
            cm.setSelected(-1); dialog.dismiss(); viewModel().refresh()
        })
        cm.cities().forEachIndexed { i, c ->
            root.addView(sheetCityRow(c.display, sel == i) {
                cm.setSelected(i); dialog.dismiss(); viewModel().refresh()
            })
        }
        root.addView(UiKit.tv("添加城市", 14f, p.accentColor, bold = true).apply {
            setPadding(UiKit.dp(14f), UiKit.dp(16f), UiKit.dp(14f), UiKit.dp(6f))
            setOnClickListener {
                dialog.dismiss()
                startActivity(com.moyun.weather.dlam.ui.city.CityManageActivity.addIntent(ctx))
            }
        })
        dialog.setContentView(root)
        dialog.show()
        // 统一磨砂玻璃弹窗效果：窗口背后内容实时模糊 + 主题玻璃底色
        runCatching { dialog.window?.let { w ->
            com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(w, p)
        } }
    }

    private fun sheetCityRow(label: String, selected: Boolean, onClick: () -> Unit): View {
        val p = ThemeController.current()
        val bg = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = UiKit.dp(12f).toFloat()
            setColor(if (selected) p.chipColor else 0x00000000)
        }
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(14f), UiKit.dp(12f), UiKit.dp(14f), UiKit.dp(12f))
            isClickable = true
            background = bg
            setOnClickListener { onClick() }
            addView(UiKit.tv(if (selected) "● $label" else "○ $label", 15f,
                if (selected) p.accentColor else p.textColor, bold = selected))
        }
    }

    private fun buildError(message: String): View {
        val baseP = ThemeController.current()
        val p = if (MoyunApp.prefs.dynamicBg) baseP.copy(
            textColor = 0xFFFFFFFF.toInt(),
            subTextColor = 0xCCFFFFFF.toInt(),
            accentColor = 0xFFFFFFFF.toInt()
        ) else baseP
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        box.addView(UiKit.tv("天气加载失败", 18f, p.textColor, bold = true).apply {
            setPadding(0, UiKit.dp(70f), 0, UiKit.dp(10f))
        })
        box.addView(UiKit.tv(message, 13f, p.subTextColor, gravity = Gravity.CENTER))
        val retry = UiKit.tv("点击重新加载", 14f, p.accentColor, bold = true,
            gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(24f), 0, 0)
            setOnClickListener { viewModel().refresh() }
        }
        box.addView(retry)
        return box
    }

    private fun render(data: WeatherData) {
        val baseP = ThemeController.current()
        // 动态背景开启时：动态背景为深色/彩色，强制使用白色文字确保可读
        val p = if (MoyunApp.prefs.dynamicBg) baseP.copy(
            textColor = 0xFFFFFFFF.toInt(),
            subTextColor = 0xCCFFFFFF.toInt(),
            accentColor = 0xFFFFFFFF.toInt(),
            dividerColor = 0x33FFFFFF,
            chipColor = 0x26FFFFFF
        ) else baseP
        // 应用随天气动态背景（底层DynamicWeatherBackground）
        lastWeatherText = data.now?.text
        // 同步更新全局背景（所有页面共享）
        WeatherBackgroundHolder.updateWeather(lastWeatherText)
        view?.findViewById<DynamicWeatherBackground>(R.id.dynamicBg)?.setWeather(lastWeatherText)
        // 大字模式：整体放大头部关键文字（参考准雨天气大字版）
        val fs = if (MoyunApp.prefs.bigFont) 1.35f else 1f

        // ---- 头部：城市（点击进入多城管理） / OPPO风格玻璃按钮 ----
        val cityRow = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val cityTexts = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        cityTexts.addView(UiKit.tv(data.city.ifBlank { "当前位置" }, 24f * fs, p.textColor, bold = true))
        cityTexts.addView(UiKit.tv(
            "实时定位 · ${data.providerName}",
            12f * fs, p.subTextColor
        ).apply { setPadding(0, UiKit.dp(2f), 0, 0) })
        cityRow.addView(cityTexts)
        // 点击城市名 → 城市切换列表（在已保存城市间切换，与搜索添加分离）
        cityTexts.isClickable = true
        cityTexts.setOnClickListener { showCitySwitchSheet() }
        // OPPO风格圆形玻璃按钮：语音播报
        cityRow.addView(UiKit.glassCircleButton(R.drawable.ic_volume, 42f) {
            com.moyun.weather.dlam.data.WeatherSpeech.speak(requireContext(), data)
        })
        // 天气页右侧城市列表按钮：直达城市切换面板（OPPO 天气同款右侧入口）
        cityRow.addView(UiKit.glassCircleButton(R.drawable.ic_location, 42f) {
            showCitySwitchSheet()
        })
        // 城市列表/切换（原加号/更多入口）：弹出城市切换面板
        cityRow.addView(UiKit.glassCircleButton(R.drawable.ic_more, 42f) {
            showCitySwitchSheet()
        })
        content.addView(cityRow)
        content.addView(UiKit.tv(
            "${data.providerName} · 更新于 ${WeatherUtils.nowTime()}",
            12f * fs, p.subTextColor
        ).apply { setPadding(0, UiKit.dp(6f), 0, UiKit.dp(14f)) })

        // ---- 附近地标 / 道路（异步加载，失败静默）----
        val nearbyBox = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(nearbyBox)
        viewLifecycleOwner.lifecycleScope.launch {
            val coord = currentCoord() ?: return@launch
            val list = com.moyun.weather.dlam.location.NearbyPoiProvider
                .fetch(coord.first, coord.second)
            if (list.isNotEmpty() && isAdded) {
                nearbyBox.removeAllViews()
                nearbyBox.addView(UiKit.tv("附近地标 · 道路", 15f, p.textColor, bold = true).apply {
                    setPadding(0, UiKit.dp(2f), 0, UiKit.dp(8f))
                })
                list.forEach { item ->
                    val distText = if (item.distanceMeters > 0) "  ·  ${item.distanceMeters}m" else ""
                    nearbyBox.addView(UiKit.tv(
                        "${item.kindLabel}　${item.name}$distText",
                        13f, p.subTextColor
                    ).apply { setPadding(0, 0, 0, UiKit.dp(5f)) })
                }
                nearbyBox.setPadding(0, 0, 0, UiKit.dp(10f))
            }
        }

        val n = data.now
        // ---- 大温度块 ----
        if (n != null) {
            val head = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val iconSize = UiKit.dp((104f * fs).coerceAtLeast(104f))
            val iconContainer = FrameLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize)
                    .apply { marginEnd = UiKit.dp(10f) }
            }
            val staticIcon = ImageView(requireContext()).apply {
                setImageResource(WeatherUtils.iconFor(n.text, n.isDay))
                p.bigIconTint?.let { setColorFilter(it) }
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            }
            val lottieIcon = LottieAnimationView(requireContext()).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                visibility = View.GONE
            }
            iconContainer.addView(staticIcon)
            iconContainer.addView(lottieIcon)
            // 异步加载天气动画；仅在真正加载成功后隐藏静态图标（避免加载失败导致空白）
            WeatherAnimManager.loadInto(lottieIcon, n.text, n.isDay) {
                staticIcon.visibility = View.GONE
            }
            val temps = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
            }
            temps.addView(UiKit.tv(
                if (n.temp != null) "${n.temp}°" else "--°",
                62f * fs, p.textColor, bold = true))
            temps.addView(UiKit.tv(
                buildString {
                    append(n.text)
                    n.feelsLike?.let { append(" · 体感 $it°") }
                },
                14f * fs, p.subTextColor
            ))
            head.addView(iconContainer)
            head.addView(temps)
            content.addView(head)

            // ---- 信息 chips ----（语音播报已移至右上角玻璃按钮）
            val chips = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, UiKit.dp(16f), 0, UiKit.dp(2f))
            }
            // v1.9.15：空气质量等级徽章（参考「空气优 21」圆徽章样式）
            data.air?.let { air ->
                air.aqi?.let { aqi ->
                    chips.addView(aqiBadge(p, air.category, aqi))
                }
            }
            n.windDir?.let {
                chips.addView(UiKit.chip("$it${n.windScale.orEmpty()}", p))
            }
            n.humidity?.let { chips.addView(UiKit.chip("湿度 $it%", p)) }
            n.pressure?.let { chips.addView(UiKit.chip("气压 ${Math.round(it)}hPa", p)) }
            n.visibility?.let { chips.addView(UiKit.chip("能见度 ${Math.round(it)}km", p)) }
            content.addView(chips)
        }

        // ---- 生活建议轮播卡（v1.9.15，参考 ColorOS：自动轮播+圆点指示器+右侧插画）----
        val insight = com.moyun.weather.dlam.data.ai.AiInsightService.generate(data, data.city)
        val tips = buildLifeTips(data, insight)
        if (tips.isNotEmpty()) {
            content.addView(UiKit.card(p).apply {
                addView(LifeTipsCarouselView(requireContext()).apply { setData(tips, p) })
            })
        }

        // ---- 预警 ----
        data.alerts.forEach { alert ->
            val c = UiKit.card(p)
            val titleRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val ic = ImageView(requireContext()).apply {
                setImageResource(R.drawable.ic_warning)
                setColorFilter(0xFFFF9F0A.toInt())
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(20f), UiKit.dp(20f))
                    .apply { marginEnd = UiKit.dp(8f) }
            }
            titleRow.addView(ic)
            titleRow.addView(UiKit.tv(alert.title.ifBlank { "气象${alert.level}预警" },
                15f, p.textColor, bold = true))
            c.addView(titleRow)
            if (alert.content.isNotBlank()) {
                c.addView(UiKit.tv(alert.content, 13f, p.subTextColor).apply {
                    setPadding(0, UiKit.dp(8f), 0, 0)
                })
            }
            content.addView(c)
        }

        // ---- 分钟降水 ----
        data.minutely?.let { m ->
            if (m.description.isNotBlank() || m.summary.isNotBlank()) {
                val c = UiKit.card(p)
                c.addView(UiKit.tv(m.summary.ifBlank { "分钟级降水" }, 15f, p.textColor, bold = true))
                c.addView(UiKit.tv(m.description.ifBlank { m.summary }, 13f,
                    p.subTextColor).apply {
                    setPadding(0, UiKit.dp(6f), 0, 0)
                })
                if (m.intensity.isNotEmpty()) {
                    c.addView(IntensityChart(requireContext()).apply {
                        setData(m.intensity, p)
                    })
                }
                content.addView(c)
            }
        }

        // ---- AI 天气助手（内置服务，墨迹天气风格）----
        // insight 已在生活建议轮播卡处生成，此处直接复用
        content.addView(UiKit.sectionTitle("AI 天气助手", p))
        val aiCard = UiKit.card(p)
        // 今日概述
        aiCard.addView(UiKit.tv(insight.summary, 14f, p.textColor).apply {
            setPadding(0, 0, 0, UiKit.dp(10f))
        })
        aiCard.addView(UiKit.divider(p))
        // 各项建议
        aiCard.addView(insightRow("👕 穿衣", insight.clothing, p))
        aiCard.addView(insightRow("🚗 出行", insight.travel, p))
        aiCard.addView(insightRow("🏃 运动", insight.exercise, p))
        aiCard.addView(insightRow("☂️ 雨伞", insight.umbrella, p))
        aiCard.addView(insightRow("🌬️ 空气", insight.airQuality, p))
        aiCard.addView(UiKit.divider(p))
        aiCard.addView(UiKit.tv("💡 ${insight.tip}", 12f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(6f), 0, 0)
        })
        content.addView(aiCard)

        // ---- 24 小时 ----
        if (data.hourly.isNotEmpty()) {
            content.addView(UiKit.sectionTitle("24 小时预报", p))
            val c = UiKit.card(p)
            val rv = RecyclerView(requireContext()).apply {
                layoutManager = LinearLayoutManager(requireContext(),
                    RecyclerView.HORIZONTAL, false)
                adapter = HourlyAdapter(data.hourly, p)
                isNestedScrollingEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
            }
            c.addView(rv)
            content.addView(c)
        }

        // ---- 多日天气预报（v1.9.15：折线/列表切换 + 温度双折线，参考 ColorOS）----
        if (data.daily.isNotEmpty()) {
            content.addView(DailyForecastCard.build(requireContext(), p, data.daily))
        }

        // ---- 空气质量 ----
        data.air?.let { air ->
            content.addView(UiKit.sectionTitle("空气质量", p))
            val c = UiKit.card(p)
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(UiKit.tv(air.aqi?.toString() ?: "--", 40f, p.textColor, bold = true))
            val cat = UiKit.tv(air.category.ifBlank { "" }, 16f, p.accentColor, bold = true).apply {
                setPadding(UiKit.dp(14f), 0, 0, 0)
            }
            row.addView(cat)
            c.addView(row)
            val components = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, UiKit.dp(10f), 0, 0)
            }
            components.weightSum = 4f
            components.addView(airComp(p, "PM2.5", air.pm25))
            components.addView(airComp(p, "PM10", air.pm10))
            components.addView(airComp(p, "O₃", air.o3))
            components.addView(airComp(p, "NO₂", air.no2))
            c.addView(components)
            content.addView(c)
        }

        // ---- 生活指数 ----
        if (data.indices.isNotEmpty()) {
            content.addView(UiKit.sectionTitle("生活指数", p))
            val c = UiKit.card(p)
            val grid = LinearLayout(requireContext())
            data.indices.chunked(3).forEach { chunk ->
                val r = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    weightSum = 3f
                }
                chunk.forEach { idx ->
                    val cell = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        setPadding(UiKit.dp(4f), UiKit.dp(6f), UiKit.dp(4f), UiKit.dp(6f))
                    }
                    cell.addView(UiKit.tv(idx.name, 12f, p.subTextColor))
                    cell.addView(UiKit.tv(idx.category.ifBlank { idx.text.take(6) },
                        14f, p.textColor, bold = true).apply {
                        setPadding(0, UiKit.dp(4f), 0, 0)
                    })
                    r.addView(cell)
                }
                c.addView(r)
            }
            content.addView(c)
        }

        // ---- 补充生活服务（限行/钓鱼/过敏/晾晒/潮汐）----
        val extraIndices = com.moyun.weather.dlam.data.life.LifeIndexService.supplementaryIndices(data, data.city)
        if (extraIndices.isNotEmpty()) {
            content.addView(UiKit.sectionTitle("生活服务", p))
            val ec = UiKit.card(p)
            extraIndices.chunked(2).forEach { chunk ->
                val r = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    weightSum = 2f
                }
                chunk.forEach { idx ->
                    val cell = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        setPadding(UiKit.dp(8f), UiKit.dp(8f), UiKit.dp(8f), UiKit.dp(8f))
                    }
                    cell.addView(UiKit.tv(idx.name, 12f, p.subTextColor))
                    cell.addView(UiKit.tv(idx.category, 15f, p.textColor, bold = true).apply {
                        setPadding(0, UiKit.dp(3f), 0, 0)
                    })
                    cell.addView(UiKit.tv(idx.text, 10f, p.subTextColor).apply {
                        setPadding(0, UiKit.dp(2f), 0, 0)
                    })
                    r.addView(cell)
                }
                ec.addView(r)
            }
            content.addView(ec)
        }

        // ---- 日出日落 ----
        data.astronomy?.let { ast ->
            if (ast.sunrise != null || ast.sunset != null) {
                content.addView(UiKit.sectionTitle("日出日落", p))
                val c = UiKit.card(p)
                val row = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                row.addView(UiKit.metric(p, "日出", ast.sunrise ?: "--"))
                row.addView(UiKit.metric(p, "日落", ast.sunset ?: "--"))
                ast.moonPhase?.let { row.addView(UiKit.metric(p, "月相", it)) }
                c.addView(row)
                content.addView(c)
            }
        }

        // ---- 刷新桌面小组件快照 ----
        runCatching {
            val prefs = MoyunApp.prefs
            prefs.widgetCity = data.city.ifBlank { "当前位置" }
            prefs.widgetTemp = n?.temp?.toString().orEmpty()
            prefs.widgetText = n?.text.orEmpty()
            val d0 = data.daily.firstOrNull()
            prefs.widgetRange = if (d0 != null) "${d0.tempMin}° ~ ${d0.tempMax}°" else ""
            prefs.widgetAqi = data.air?.aqi?.toString().orEmpty()
            prefs.widgetAqiCategory = data.air?.category.orEmpty()
            // 逐小时：time,temp,text 用 | 分隔
            prefs.widgetHourly = data.hourly.take(6).joinToString("|") { h ->
                "${h.time},${h.temp},${h.text}"
            }
            // 多日：date,week,dayText,min~max 用 | 分隔
            prefs.widgetDaily = data.daily.take(5).joinToString("|") { d ->
                "${d.date},${d.week},${d.dayText},${d.tempMin}°/${d.tempMax}°"
            }
            prefs.widgetSunrise = data.astronomy?.sunrise.orEmpty()
            prefs.widgetSunset = data.astronomy?.sunset.orEmpty()
            val uv = n?.uvIndex ?: d0?.uvIndex
            prefs.widgetUv = uv?.let { Math.round(it).toString() }.orEmpty()
            prefs.widgetUvLevel = when {
                (uv ?: 0.0) >= 11 -> "极强"
                (uv ?: 0.0) >= 8 -> "很强"
                (uv ?: 0.0) >= 6 -> "强"
                (uv ?: 0.0) >= 3 -> "中等"
                else -> "很弱"
            }
            // 预警
            val alert = data.alerts?.firstOrNull()
            if (alert != null) {
                prefs.widgetAlertTitle = alert.title
                prefs.widgetAlertContent = alert.content
                prefs.widgetAlertLevel = alert.level
                prefs.widgetAlertTime = alert.time
                prefs.widgetAlertRegion = data.city
            } else {
                prefs.widgetAlertTitle = ""
            }
            // 刷新全部小组件（统一入口：覆盖全部13个 Provider + 厂商卡片广播）
            com.moyun.weather.dlam.ui.widget.WidgetRefresher.refreshAll(requireContext())
            // 注册兜底刷新 Alarm（每20分钟；系统 updatePeriodMillis 常被厂商裁剪）
            com.moyun.weather.dlam.ui.widget.WidgetRefresher.schedule(requireContext())
        }
    }

    private fun airComp(p: Palette, label: String, v: Double?): View {
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        box.addView(UiKit.tv(v?.let { Math.round(it).toString() } ?: "--",
            15f, p.textColor, bold = true))
        box.addView(UiKit.tv(label, 11f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(3f), 0, 0)
        })
        return box
    }

    /** AI 助手卡片中的建议行 */
    private fun insightRow(label: String, value: String, p: Palette): android.widget.LinearLayout {
        val row = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, UiKit.dp(5f), 0, UiKit.dp(5f))
        }
        row.addView(UiKit.tv(label, 12f, p.subTextColor, bold = true).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                UiKit.dp(60f), android.widget.LinearLayout.LayoutParams.WRAP_CONTENT)
        })
        row.addView(UiKit.tv(value, 12f, p.textColor).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(0,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        return row
    }

    /**
     * 生活建议轮播卡数据（v1.9.15，参考 ColorOS 轮播卡）：
     * 穿衣 / 降雨提醒 / 洗车 / 紫外线 / 运动，按数据可用性裁剪，最多 5 条。
     */
    private fun buildLifeTips(
        data: WeatherData,
        insight: com.moyun.weather.dlam.data.ai.AiInsightService.WeatherInsight
    ): List<LifeTipsCarouselView.Tip> {
        val tips = mutableListOf<LifeTipsCarouselView.Tip>()

        // 1) 穿衣建议（按实况温度分级，文案复用 AI 建议）
        val temp = data.now?.temp
            ?: data.daily.firstOrNull()?.let { (it.tempMax + it.tempMin) / 2 }
        if (temp != null) {
            val title = when {
                temp <= -5 -> "宜穿羽绒服"
                temp <= 5 -> "宜穿厚外套"
                temp <= 12 -> "宜穿大衣"
                temp <= 20 -> "携带外套"
                temp <= 28 -> "宜穿薄衫"
                else -> "宜穿短袖"
            }
            tips.add(LifeTipsCarouselView.Tip(
                "🧥", title,
                insight.clothing.ifBlank { "根据当前气温搭配着装，舒适出行。" }
            ))
        }

        // 2) 降雨提醒（未来 12 小时逐小时降水概率）
        val next12 = data.hourly.take(12)
        val maxProb = next12.mapNotNull { it.precipProb }.maxOrNull()
        val firstRainHour = next12.firstOrNull { (it.precipProb ?: 0) >= 30 }
        when {
            maxProb != null && maxProb >= 30 ->
                tips.add(LifeTipsCarouselView.Tip(
                    "☂️", "降雨提醒",
                    "未来12小时降水概率最高 $maxProb%" +
                        (firstRainHour?.let { "（${it.time.takeLast(5)} 前后）" } ?: "") +
                        "，出门建议带伞。"
                ))
            data.minutely?.description?.isNotBlank() == true ->
                tips.add(LifeTipsCarouselView.Tip("☂️", "降雨提醒", data.minutely!!.description))
            else ->
                tips.add(LifeTipsCarouselView.Tip(
                    "☂️", "降雨提醒", "未来12小时无明显降雨，暂无需带伞。"
                ))
        }

        // 3) 洗车指数（优先服务端生活指数，缺省按降雨推导）
        val carWash = data.indices.firstOrNull { it.name.contains("洗车") }
        tips.add(LifeTipsCarouselView.Tip(
            "🚗", "洗车指数",
            carWash?.let {
                listOf(it.category, it.text).filter { s -> s.isNotBlank() }
                    .joinToString(" · ").ifBlank { "适宜洗车" }
            } ?: if ((maxProb ?: 0) >= 30) "未来有雨，不宜洗车。" else "近期无雨，适宜洗车。"
        ))

        // 4) 紫外线（实况优先，回退今日）
        val uv = data.now?.uvIndex ?: data.daily.firstOrNull()?.uvIndex
        if (uv != null) {
            val (cat, advice) = when {
                uv < 3 -> "弱" to "紫外线较弱，外出无需特别防护。"
                uv < 6 -> "中等" to "紫外线中等，长时间外出建议涂防晒霜。"
                uv < 8 -> "强" to "紫外线较强，外出请做好防晒。"
                uv < 10 -> "很强" to "紫外线很强，尽量避免正午长时间户外活动。"
                else -> "极强" to "紫外线极强，务必防晒并减少外出。"
            }
            tips.add(LifeTipsCarouselView.Tip(
                "☀️", "紫外线$cat",
                "当前紫外线指数 ${Math.round(uv)}，$advice"
            ))
        }

        // 5) 运动建议（AI 文案）
        if (insight.exercise.isNotBlank()) {
            tips.add(LifeTipsCarouselView.Tip("🏃", "运动建议", insight.exercise))
        }

        return tips.take(5)
    }

    /**
     * 空气质量等级徽章（v1.9.15，参考「空气优 21」）：
     * 等级色文字 + 数值实心圆徽章，置于信息 chips 行首位。
     */
    private fun aqiBadge(p: Palette, category: String, aqi: Int): View {
        val color = aqiLevelColor(category)
        val row = android.widget.LinearLayout(requireContext()).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKit.dp(16f).toFloat()
                setColor((color and 0x00FFFFFF) or 0x2E000000)
            }
            setPadding(UiKit.dp(10f), UiKit.dp(5f), UiKit.dp(5f), UiKit.dp(5f))
        }
        row.addView(UiKit.tv("空气${category.ifBlank { "—" }}", 12f, color, bold = true))
        row.addView(android.widget.TextView(requireContext()).apply {
            text = "$aqi"
            textSize = 10f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(color)
            }
            layoutParams = android.widget.LinearLayout.LayoutParams(
                UiKit.dp(24f), UiKit.dp(24f)
            ).apply { marginStart = UiKit.dp(6f) }
        })
        return row
    }

    /** AQI 等级 → 主题色（优绿/良黄/轻度橙/中度红/重度紫/严重灰） */
    private fun aqiLevelColor(category: String): Int = when {
        category.contains("优") -> 0xFF34C759.toInt()
        category.contains("良") -> 0xFFFFC400.toInt()
        category.contains("轻度") -> 0xFFFF9500.toInt()
        category.contains("中度") -> 0xFFFF6B6B.toInt()
        category.contains("重度") -> 0xFFAF52DE.toInt()
        else -> 0xFF8E8E93.toInt()
    }
}
