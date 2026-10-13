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

    /**
     * 每次 render 自增，用于作废「上一次 render 期间发起、回调时才返回」的异步加载结果。
     * 例如附近地标 NearbyPoiProvider.fetch：若用户在结果返回前切换了城市/折线-列表，
     * 旧回调不应再往已脱离视图树的容器里写内容。
     */
    private var renderGeneration = 0

    /** 天气页外层 NestedScrollView，供 render 重绘前后保存/恢复滚动位置。 */
    private var weatherScroll: androidx.core.widget.NestedScrollView? = null

    override fun onDestroyView() {
        super.onDestroyView()
        // 释放视图引用，避免视图销毁后 render 仍向已脱离的视图树写入
        weatherScroll = null
        renderGeneration++
    }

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
        // 终末地主题：纯白背景，不要任何天空动画
        if (ThemeController.current().key == com.moyun.weather.dlam.data.PrefsManager.THEME_ENDFIELD) {
            WeatherBackgroundHolder.setBackgroundEnabled(false)
            WeatherBackgroundHolder.stop()
            refresh?.setBackgroundColor(0xFFF5F5F2.toInt())
            view?.findViewById<DynamicWeatherBackground>(R.id.dynamicBg)?.visibility = android.view.View.GONE
            return
        }
        if (MoyunApp.prefs.dynamicBg) {
            // 使用全局背景（MainActivity中共享，切换页面不中断）
            WeatherBackgroundHolder.setBackgroundEnabled(true)
            WeatherBackgroundHolder.updateWeather(lastWeatherText)
            WeatherBackgroundHolder.start()
            refresh?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        } else {
            // 关闭动态背景：仍保留一张「随时间/天气变化」的静态天空底图（Canvas 静态模式），
            // 修复关闭后白天背景仍为固定深色、与当前时段不符的问题。
            WeatherBackgroundHolder.setBackgroundEnabled(false)
            WeatherBackgroundHolder.updateWeather(lastWeatherText)
            WeatherBackgroundHolder.start()
            refresh?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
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
        weatherScroll = scrollView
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

    private fun showMoreMenu() {
        val ctx = requireContext()
        val p = ThemeController.current()
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(ctx)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(20f))
            background = ThemeController.dialogCard(p)
        }
        root.addView(menuRow("分享天气") {
            dialog.dismiss()
            startActivity(android.content.Intent(ctx,
                com.moyun.weather.dlam.ui.share.WeatherShareActivity::class.java))
        })
        root.addView(menuRow("切换城市") {
            dialog.dismiss(); showCitySwitchSheet()
        })
        root.addView(menuRow("添加城市") {
            dialog.dismiss()
            startActivity(com.moyun.weather.dlam.ui.city.CityManageActivity.addIntent(ctx))
        })
        root.addView(menuRow("动态背景特效（当前：${bgStyleName(MoyunApp.prefs.dynamicBgStyle)}）") {
            dialog.dismiss(); showBgStyleSheet()
        })
        dialog.setContentView(root); dialog.show()
        runCatching { dialog.window?.let {
            com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(it, p)
        } }
    }

    private fun bgStyleName(k: String): String = when (k) {
        "coloros17" -> "ColorOS17 动态天空"
        "holographic" -> "全息天气动效"
        "oppo" -> "OPPO 天气风格"
        "natural" -> "自然天气背景"
        "miui" -> "小米天气风格"
        else -> "经典风格"
    }

    /** 主界面「更多 → 动态背景特效」：直接在天气页切换动态背景，不必进设置 */
    private fun showBgStyleSheet() {
        val ctx = requireContext()
        val p = ThemeController.current()
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(ctx)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(20f))
            background = ThemeController.dialogCard(p)
        }
        root.addView(UiKit.tv("动态天气背景", 18f, p.textColor, bold = true).apply {
            setPadding(UiKit.dp(14f), 0, UiKit.dp(14f), UiKit.dp(8f))
        })
        val keys = listOf("coloros17", "holographic", "oppo", "natural", "miui", "default")
        val cur = MoyunApp.prefs.dynamicBgStyle
        keys.forEach { k ->
            val mark = if (k == cur) "● " else "○ "
            root.addView(menuRow(mark + bgStyleName(k)) {
                MoyunApp.prefs.dynamicBgStyle = k
                // 经典风格=静态全彩背景；其余均为动态天气背景，选中即打开总开关
                MoyunApp.prefs.dynamicBg = k != "default"
                dialog.dismiss()
                activity?.recreate()
            })
        }
        dialog.setContentView(root); dialog.show()
        runCatching { dialog.window?.let {
            com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(it, p)
        } }
    }

    private fun menuRow(label: String, onClick: () -> Unit): View {
        val p = ThemeController.current()
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(14f), UiKit.dp(15f), UiKit.dp(14f), UiKit.dp(15f))
            isClickable = true
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKit.dp(12f).toFloat()
            }
            setOnClickListener { onClick() }
            addView(UiKit.tv(label, 16f, p.textColor).apply {
                layoutParams = LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(UiKit.tv("›", 20f, p.subTextColor))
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

    /**
     * 分段切换控件（仿 OPPO 天气 折线/列表 小胶囊）。
     * @param options (显示文案, 值) 列表
     * @param selected 当前选中值
     * @param onSelect 选中回调
     */
    private fun segmentedToggle(
        options: List<Pair<String, String>>,
        selected: String,
        p: Palette,
        onSelect: (String) -> Unit
    ): View {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKit.dp(14f).toFloat()
                setColor(0x22000000)
            }
            setPadding(UiKit.dp(3f), UiKit.dp(3f), UiKit.dp(3f), UiKit.dp(3f))
        }
        options.forEach { (label, value) ->
            val active = value == selected
            val item = UiKit.tv(label, 12f,
                if (active) 0xFF1F2A44.toInt() else p.subTextColor,
                bold = active,
                gravity = Gravity.CENTER).apply {
                setPadding(UiKit.dp(12f), UiKit.dp(5f), UiKit.dp(12f), UiKit.dp(5f))
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = UiKit.dp(11f).toFloat()
                    if (active) setColor(0xFFFFFFFF.toInt()) else setColor(0x00000000)
                }
                isClickable = true
                setOnClickListener { onSelect(value) }
            }
            container.addView(item)
        }
        return container
    }

    /**
     * 生活指数水平滑动轮播（仿 OPPO 天气，每页一个指数 + 圆点指示）。
     */
    private fun lifeIndexCarousel(
        items: List<com.moyun.weather.dlam.data.model.LifeIndex>,
        p: Palette
    ): View {
        val card = UiKit.card(p)
        val rv = RecyclerView(requireContext()).apply {
            layoutManager = LinearLayoutManager(requireContext(),
                RecyclerView.HORIZONTAL, false)
            overScrollMode = View.OVER_SCROLL_NEVER
            isNestedScrollingEnabled = false
            // 水平 RecyclerView 高度需显式给定，否则在垂直卡片里按内容测量塌陷/显示不全
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(104f))
            setHasFixedSize(true)
        }
        val snap = androidx.recyclerview.widget.PagerSnapHelper()
        snap.attachToRecyclerView(rv)

        // 圆点指示
        val dots = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(2f))
        }
        val dotViews = Array(items.size) { i ->
            View(requireContext()).apply {
                val s = UiKit.dp(6f)
                layoutParams = LinearLayout.LayoutParams(s, s).apply {
                    marginStart = UiKit.dp(3f); marginEnd = UiKit.dp(3f)
                }
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(if (i == 0) p.accentColor else p.dividerColor)
                }
            }.also { dots.addView(it) }
        }

        rv.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            inner class Holder(val v: View) : RecyclerView.ViewHolder(v)
            override fun onCreateViewHolder(parent: android.view.ViewGroup, vt: Int): RecyclerView.ViewHolder {
                val page = LinearLayout(parent.context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(UiKit.dp(18f), UiKit.dp(16f), UiKit.dp(18f), UiKit.dp(14f))
                    // 每页占满轮播宽度，PagerSnapHelper 才能整页吸附
                    layoutParams = RecyclerView.LayoutParams(
                        RecyclerView.LayoutParams.MATCH_PARENT,
                        RecyclerView.LayoutParams.MATCH_PARENT)
                }
                val texts = LinearLayout(parent.context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                page.addView(texts)
                return Holder(page)
            }
            override fun getItemCount(): Int = items.size
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val page = holder.itemView as LinearLayout
                val texts = page.getChildAt(0) as LinearLayout
                texts.removeAllViews()
                if (page.childCount > 1) page.removeViewAt(1)
                val item = items[position]
                texts.addView(UiKit.tv(item.name, 17f, p.textColor, bold = true))
                if (item.category.isNotBlank())
                    texts.addView(UiKit.tv(item.category, 13f, p.accentColor, bold = true).apply {
                        setPadding(0, UiKit.dp(3f), 0, 0)
                    })
                texts.addView(UiKit.tv(item.text, 12.5f, p.subTextColor).apply {
                    setPadding(0, UiKit.dp(5f), UiKit.dp(10f), 0)
                })
                // 右侧装饰图标
                val iconRes = lifeIconFor(item.name)
                val iv = ImageView(requireContext()).apply {
                    val s = UiKit.dp(48f)
                    layoutParams = LinearLayout.LayoutParams(s, s)
                    setImageResource(iconRes)
                }
                page.addView(iv)
            }
        }

        fun updateDots(pos: Int) = dotViews.forEachIndexed { i, v ->
            (v.background as android.graphics.drawable.GradientDrawable)
                .setColor(if (i == pos) p.accentColor else p.dividerColor)
        }
        var userDragging = false
        rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(r: RecyclerView, dx: Int, dy: Int) {
                val snapView = snap.findSnapView(r.layoutManager) ?: return
                updateDots(r.layoutManager?.getPosition(snapView) ?: 0)
            }
            override fun onScrollStateChanged(r: RecyclerView, newState: Int) {
                // 用户手动拖动时暂停自动翻页，松手空闲后由定时任务恢复
                userDragging = newState == RecyclerView.SCROLL_STATE_DRAGGING
                val sv = snap.findSnapView(r.layoutManager)
                if (newState == RecyclerView.SCROLL_STATE_IDLE && sv != null)
                    updateDots(r.layoutManager?.getPosition(sv) ?: 0)
            }
        })

        // 自动轮播（多于 1 页时）
        if (items.size > 1) {
            val interval = 4000L
            val auto = object : Runnable {
                override fun run() {
                    if (rv.isAttachedToWindow && !userDragging) {
                        val lm = rv.layoutManager as? LinearLayoutManager
                        val cur = lm?.let { snap.findSnapView(it) }
                            ?.let { lm.getPosition(it) } ?: 0
                        rv.smoothScrollToPosition((cur + 1) % items.size)
                    }
                    rv.postDelayed(this, interval)
                }
            }
            rv.postDelayed(auto, interval)
            // 依附/分离时自动启停，避免离开页面后仍空跑或泄漏
            rv.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    rv.removeCallbacks(auto); rv.postDelayed(auto, interval)
                }
                override fun onViewDetachedFromWindow(v: View) { rv.removeCallbacks(auto) }
            })
        }

        card.addView(rv)
        card.addView(dots)
        return card
    }

    /** 生活指数名称 → 装饰图标。 */
    private fun lifeIconFor(name: String): Int = when {
        name.contains("衣") -> R.drawable.ic_clothes
        name.contains("伞") || name.contains("雨") -> R.drawable.ic_umbrella
        name.contains("紫外线") -> R.drawable.ic_uv
        name.contains("运动") -> R.drawable.ic_sport
        name.contains("洗") -> R.drawable.ic_wash
        name.contains("钓") -> R.drawable.ic_fish
        name.contains("风") -> R.drawable.oppo_ic_hour_wind
        name.contains("雾") -> R.drawable.oppo_ic_hour_fog
        name.contains("雪") -> R.drawable.oppo_ic_hour_snow_light
        name.contains("晒") -> R.drawable.ic_sun
        else -> R.drawable.ic_life_index
    }

    /**
     * 天气页全量重绘入口（幂等）。
     *
     * 本方法用 content.addView(...) 从零构建整棵页面视图树，因此**必须自己先清空 content**，
     * 否则任何非 state 流的调用方（例如 7 天预报「折线 / 列表」分段开关）都会把整页追加一遍，
     * 导致城市行、provider 行、AI 卡片、7 天卡片、空气质量、生活指数等全部重复、数量翻倍并持续累积。
     */
    private fun render(data: WeatherData) {
        // 全量重绘：先清空，保证幂等（视图已销毁时直接返回，避免 lateinit 崩溃）
        if (view == null || !isAdded) return
        // 折线/列表切换时用户正停留在 7 天卡片处，重绘不应把页面弹回顶部，故记录并恢复滚动位置
        val keepScrollY = weatherScroll?.scrollY ?: 0
        content.removeAllViews()
        val generation = ++renderGeneration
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
        // 城市列表/切换（原加号/更多入口）：弹出菜单（分享天气 / 城市切换）
        cityRow.addView(UiKit.glassCircleButton(R.drawable.ic_more, 42f) {
            showMoreMenu()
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
            // 三重校验，避免 render 已重绘/视图已销毁后仍写入已脱离视图树的容器：
            //  1) generation 必须仍是本次 render 的（说明期间没有再次 render）
            //  2) isAdded：Fragment 仍附着
            //  3) nearbyBox.parent != null：容器仍挂在 content 上（未被 removeAllViews 摘掉）
            if (list.isNotEmpty() && generation == renderGeneration &&
                isAdded && nearbyBox.parent != null) {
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
        // ---- 终末地风格装饰头 ----
        if (p.key == com.moyun.weather.dlam.data.PrefsManager.THEME_ENDFIELD) {
            val endfieldHeader = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, UiKit.dp(8f), 0, UiKit.dp(12f))
            }
            // 黄色竖条
            val yellowBar = View(requireContext()).apply {
                setBackgroundColor(0xFFFFF200.toInt())
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(10f), UiKit.dp(72f))
                    .apply { marginEnd = UiKit.dp(12f) }
            }
            endfieldHeader.addView(yellowBar)
            // 右侧文字区
            val textCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
            }
            textCol.addView(UiKit.tv("[ WEATHER TERMINAL ]", 11f, p.textColor, bold = true))
            textCol.addView(UiKit.tv("// SECTOR-07 · OUTPOST", 10f, p.subTextColor))
            endfieldHeader.addView(textCol)
            content.addView(endfieldHeader)
        }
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
            n.windDir?.let {
                chips.addView(UiKit.chip("$it${n.windScale.orEmpty()}", p))
            }
            n.humidity?.let { chips.addView(UiKit.chip("湿度 $it%", p)) }
            n.pressure?.let { chips.addView(UiKit.chip("气压 ${Math.round(it)}hPa", p)) }
            n.visibility?.let { chips.addView(UiKit.chip("能见度 ${Math.round(it)}km", p)) }
            content.addView(chips)

            // ---- 终末地角色占位卡 ----
            if (p.key == com.moyun.weather.dlam.data.PrefsManager.THEME_ENDFIELD) {
                val charCard = android.widget.FrameLayout(requireContext()).apply {
                    setBackgroundColor(0xFFF5F5F2.toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(120f)
                    ).apply { topMargin = UiKit.dp(16f) }
                }
                val charRow = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(UiKit.dp(12f), UiKit.dp(8f), UiKit.dp(12f), UiKit.dp(8f))
                }
                val charImg = View(requireContext()).apply {
                    setBackgroundColor(0xFFFFF200.toInt())
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(64f), UiKit.dp(100f))
                        .apply { marginEnd = UiKit.dp(12f) }
                }
                charRow.addView(charImg)
                val charText = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
                charText.addView(UiKit.tv("YMIR", 16f, p.textColor, bold = true))
                charText.addView(UiKit.tv("// HOLO-MODEL UNIT", 10f, p.subTextColor))
                charText.addView(UiKit.tv("暂无通知，请自由探索世界", 11f, p.subTextColor))
                charRow.addView(charText)
                charCard.addView(charRow)
                content.addView(charCard)
            }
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
        val insight = com.moyun.weather.dlam.data.ai.AiInsightService.generate(data, data.city)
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

        // ---- 7 天（曲线 / 列表 可切换，仿 OPPO 天气）----
        if (data.daily.isNotEmpty()) {
            val headerRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val headerTitle = UiKit.sectionTitle("${data.daily.size} 天预报", p).apply {
                layoutParams = LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            headerRow.addView(headerTitle)
            val mode = MoyunApp.prefs.dailyViewMode
            val seg = segmentedToggle(
                listOf("折线" to com.moyun.weather.dlam.data.PrefsManager.DAILY_VIEW_CURVE,
                       "列表" to com.moyun.weather.dlam.data.PrefsManager.DAILY_VIEW_LIST),
                mode, p
            ) { chosen ->
                MoyunApp.prefs.dailyViewMode = chosen
                render(data)
            }
            headerRow.addView(seg)
            content.addView(headerRow)

            val c = UiKit.card(p)
            if (mode == com.moyun.weather.dlam.data.PrefsManager.DAILY_VIEW_LIST) {
                data.daily.forEachIndexed { idx, d ->
                    val row = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, UiKit.dp(9f), 0, UiKit.dp(9f))
                    }
                    val week = UiKit.tv(if (idx == 0) "今天" else (d.week.ifBlank { d.date }),
                        14f, p.textColor).apply {
                        layoutParams = LinearLayout.LayoutParams(UiKit.dp(52f),
                            ViewGroup.LayoutParams.WRAP_CONTENT)
                    }
                    val day = UiKit.tv(
                        if (d.dayText == d.nightText) d.dayText else "${d.dayText}/${d.nightText}",
                        13f, p.subTextColor).apply {
                        layoutParams = LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    val range = UiKit.tv("${d.tempMin}° ~ ${d.tempMax}°",
                        14f, p.textColor, bold = true)
                    row.addView(week)
                    row.addView(day)
                    row.addView(range)
                    c.addView(row)
                    if (idx != data.daily.lastIndex) c.addView(UiKit.divider(p))
                }
            } else {
                // 兜底：曲线视图构建若抛异常（自定义绘制/系统 Paint 差异等），
                // 不能让整个天气页渲染失败导致进程被 ACRA 判定崩溃退出，
                // 这里直接跳过曲线，其余内容照常展示。
                runCatching {
                    DailyCurveView(requireContext()).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                        setData(data.daily, p.textColor, isNight = true)
                    }
                }.onSuccess { curve -> c.addView(curve) }
                    .onFailure { t ->
                        android.util.Log.w(
                            "WeatherFragment",
                            "多日曲线视图构建失败，已跳过（不影响其它内容）", t
                        )
                    }
            }
            content.addView(c)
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

        // ---- 生活指数 / 生活服务：水平滑动卡片轮播（仿 OPPO 天气，可左右滑动，含圆点指示）----
        val extraIndices = com.moyun.weather.dlam.data.life.LifeIndexService.supplementaryIndices(data, data.city)
        val allLife = data.indices + extraIndices
        if (allLife.isNotEmpty()) {
            content.addView(UiKit.sectionTitle("生活指数", p))
            content.addView(lifeIndexCarousel(allLife, p))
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
        // 统一走 WidgetData.writeSnapshot：此前此处内联维护了第二份字段映射，
        // 与WidgetData 中的那份在 alert / range / aqi 等字段处理上并不一致，
        // 导致「实况天气」与「小时天气 / 灵动天气卡」可能读到不同来源、不同时刻的字段。
        // 收敛为单一写入口后，三个组件的温/天/空气质量必然同源同刻。
        runCatching {
            com.moyun.weather.dlam.ui.widget.WidgetData.writeSnapshot(requireContext(), data)
            // 刷新全部小组件（统一入口：覆盖全部 Provider + 厂商卡片广播）
            com.moyun.weather.dlam.ui.widget.WidgetRefresher.refreshAll(requireContext())
            // 注册兜底刷新 Alarm（每20分钟；系统 updatePeriodMillis 常被厂商裁剪）
            com.moyun.weather.dlam.ui.widget.WidgetRefresher.schedule(requireContext())
        }

        // ---- 重绘后恢复滚动位置 ----
        // 折线/列表切换时用户视线仍在 7 天卡片附近，若被弹回顶部属于明显体验回退；
        // post 让 NestedScrollView 在本轮 measure/layout 完成后按新内容高度再定位。
        if (keepScrollY > 0) {
            weatherScroll?.post {
                // 期间可能又发生了 render / 视图已销毁，避免写入失效的 ScrollView
                if (generation == renderGeneration) {
                    weatherScroll?.scrollTo(0, keepScrollY)
                }
            }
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
}
