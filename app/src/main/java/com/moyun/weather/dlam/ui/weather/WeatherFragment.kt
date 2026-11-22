package com.moyun.weather.dlam.ui.weather

import android.os.Bundle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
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
import com.moyun.weather.dlam.data.PrefsManager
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
        // 不用 BottomSheetDialog：其 peek/measure 会在部分 ROM 上把内容压到底部并留出大片空白，
        // 这里改用底部锚定的 Dialog，高度随内容自适应，圆角卡片贴底显示。
        val dialog = android.app.Dialog(ctx, android.R.style.Theme_Translucent_NoTitleBar)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(20f), UiKit.dp(18f), UiKit.dp(20f), UiKit.dp(24f))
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
        val scroll = android.widget.ScrollView(ctx).apply {
            isFillViewport = false
            addView(root)
        }
        val outer = android.widget.FrameLayout(ctx).apply {
            setBackgroundColor(0x55000000)
            setOnClickListener { dialog.dismiss() }
            addView(scroll, android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.BOTTOM })
        }
        dialog.setContentView(outer)
        dialog.show()
        runCatching {
            dialog.window?.let { w ->
                w.setBackgroundDrawableResource(android.R.color.transparent)
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                w.setGravity(Gravity.BOTTOM)
                w.setDimAmount(0f)
                val lp = w.attributes
                lp.windowAnimations = 0
                w.attributes = lp
            }
        }
        runCatching { com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dialog.window, p) }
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

    private fun showMoreMenu(anchor: View) {
        val ctx = requireContext()
        val items = listOf("界面主题", "编辑卡片", "反馈当前天气", "分享天气", "城市管理", "设置")
        val popup = android.widget.ListPopupWindow(ctx).apply {
            this.anchorView = anchor
            width = UiKit.dp(176f)
            height = android.widget.ListPopupWindow.WRAP_CONTENT
            isModal = true
            verticalOffset = UiKit.dp(10f)
            setBackgroundDrawable(android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKit.dp(18f).toFloat()
                setColor(0xF21E222B.toInt())
            })
            setAdapter(object : android.widget.BaseAdapter() {
                override fun getCount() = items.size
                override fun getItem(pos: Int) = items[pos]
                override fun getItemId(pos: Int) = pos.toLong()
                override fun getView(pos: Int, cv: View?, parent: android.view.ViewGroup?): View {
                    val tv = (cv as? android.widget.TextView) ?: android.widget.TextView(ctx)
                    tv.text = items[pos]
                    tv.setTextColor(0xFFFFFFFF.toInt())
                    tv.textSize = 15f
                    tv.setPadding(UiKit.dp(18f), UiKit.dp(13f), UiKit.dp(18f), UiKit.dp(13f))
                    return tv
                }
            })
            setOnItemClickListener { _, _, pos, _ ->
                dismiss()
                when (items[pos]) {
                    "界面主题" -> showThemePicker()
                    "编辑卡片" -> openCardEditorMenu()
                    "反馈当前天气" -> showWeatherFeedback()
                    "分享天气" -> {
                        // 先抓取主页当前真实渲染的背景帧并缓存，分享页读取同一张，
                        // 保证分享卡背景与用户此刻看到的天气背景一致。
                        runCatching {
                            val cache = java.io.File(ctx.cacheDir, "share_bg.png")
                            // 先删旧帧：本次抓取失败时宁可让分享卡走实时天色，也不能拿上一次
                            // 的旧背景，否则会出现“分享卡背景与当前天气不符”。
                            cache.delete()
                            val snap = com.moyun.weather.dlam.ui.share.BackgroundSnapshot.capture()
                            if (snap != null) {
                                val targetW = 720
                                val scaled = if (snap.width > targetW) {
                                    android.graphics.Bitmap.createScaledBitmap(
                                        snap, targetW,
                                        (snap.height * targetW / snap.width).coerceAtLeast(1), true
                                    )
                                } else snap
                                cache.outputStream().use { out ->
                                    scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 92, out)
                                }
                                if (scaled !== snap) scaled.recycle()
                                snap.recycle()
                            }
                        }
                        startActivity(android.content.Intent(ctx,
                            com.moyun.weather.dlam.ui.share.WeatherShareActivity::class.java))
                    }
                    "城市管理" -> startActivity(
                        com.moyun.weather.dlam.ui.city.CityManageActivity.addIntent(ctx))
                    "设置" -> startActivity(android.content.Intent(ctx,
                        com.moyun.weather.dlam.ui.about.SettingsActivity::class.java))
                }
            }
        }
        popup.show()
    }

    /** 当前天气实况反馈（对应 OPPO WeatherAccuracyFeedback），本地记录并提示，不依赖网络 */
    private fun showWeatherFeedback() {
        val ctx = requireContext()
        val opts = arrayOf("晴", "多云", "阴", "小雨", "中雨", "大雨", "雪", "雾", "霾")
        androidx.appcompat.app.AlertDialog.Builder(ctx)
            .setTitle("当前实际天气是？")
            .setItems(opts) { d, w ->
                android.widget.Toast.makeText(ctx, "已收到反馈：${opts[w]}，感谢！",
                    android.widget.Toast.LENGTH_SHORT).show()
                d.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /** 主界面「更多 → 主题换肤」：直接在天气页切换界面主题（与设置页同一入口，随主题联动动画/小组件/动态背景） */
    private fun showThemePicker() {
        val ctx = requireContext()
        val p = ThemeController.current()
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(ctx)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(20f))
            background = ThemeController.dialogCard(p)
        }
        root.addView(UiKit.tv("界面主题", 18f, p.textColor, bold = true).apply {
            setPadding(UiKit.dp(14f), 0, UiKit.dp(14f), UiKit.dp(8f))
        })
        val names = com.moyun.weather.dlam.ui.theme.ThemeCatalog.names
        val keys = com.moyun.weather.dlam.ui.theme.ThemeCatalog.keys
        val cur = MoyunApp.prefs.theme
        keys.forEachIndexed { i, k ->
            val mark = if (k == cur) "● " else "○ "
            root.addView(menuRow(mark + names[i]) {
                // 主题联动：一次决定 主题 + 天气动画样式 + 小组件样式 + 动态背景
                MoyunApp.prefs.applyThemeLinked(k)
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
                // 类型小标签（如"穿衣指数"），建议等级（category，如"宜穿大衣"）作大标题，贴合实景
                if (item.category.isNotBlank()) {
                    texts.addView(UiKit.tv(item.name, 12f, p.subTextColor))
                    texts.addView(UiKit.tv(item.category, 17f, p.textColor, bold = true).apply {
                        setPadding(0, UiKit.dp(2f), 0, 0)
                    })
                } else {
                    texts.addView(UiKit.tv(item.name, 17f, p.textColor, bold = true))
                }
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
        // 同步更新全局背景（所有页面共享）；v1.9.68 传入风向/风力驱动引擎粒子强度与倾斜
        WeatherBackgroundHolder.updateWeather(
            lastWeatherText,
            data.astronomy?.sunrise,
            data.astronomy?.sunset,
            data.now?.windDir,
            data.now?.windScale
        )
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
        // 右上角三点菜单（OPPO 同款：主题换肤 / 反馈当前天气 / 分享天气 / 城市管理 / 设置）
        val moreBtn = UiKit.glassCircleButton(R.drawable.ic_more, 42f) {}
        moreBtn.setOnClickListener { showMoreMenu(moreBtn) }
        cityRow.addView(moreBtn)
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
        // ---- 大温度块（ColorOS 风格：居中超大温度 + 描述行；动态背景本身就是天气画面，不再放巨大图标）----
        if (n != null) {
            val head = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, UiKit.dp(16f * fs), 0, UiKit.dp(4f))
            }
            // 大温度：数字 100sp + 度号 65sp 右上角（与真实布局一致），动态背景上叠加柔和阴影保证可读
            val tempText = android.text.SpannableStringBuilder().apply {
                val num = if (n.temp != null) "${n.temp}" else "--"
                append(num)
                val numLen = length
                append("°")
                setSpan(android.text.style.RelativeSizeSpan(0.65f), numLen, length,
                    android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(android.text.style.SuperscriptSpan(), numLen, length,
                    android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            head.addView(UiKit.tv(tempText, 100f * fs, p.textColor, bold = false).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setShadowLayer(14f, 0f, 2f, 0x66000000)
            })
            // 描述行：天气 + 今日高低温 + 空气质量（对齐：晴 0°/12° 空气优 22）
            val desc = buildString {
                append(n.text.orEmpty())
                val today = data.daily.firstOrNull()
                if (today != null) append("  ${today.tempMin}°/${today.tempMax}°")
                val air = data.air
                if (air != null && (air.aqi != null || air.category.isNotBlank())) {
                    append("  空气")
                    if (air.category.isNotBlank()) append(air.category)
                    air.aqi?.let { append(" $it") }
                }
            }
            if (desc.isNotBlank()) {
                head.addView(UiKit.tv(desc, 16f * fs, p.subTextColor).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(0, UiKit.dp(2f), 0, 0)
                    setShadowLayer(10f, 0f, 1f, 0x55000000)
                })
            }
            content.addView(head)
            // 风/湿度/气压/能见度等实况指标收进「详情」页，主页按 ColorOS 原生样式不铺指标胶囊。
        }

        // ---- 预警胶囊（ColorOS 原生：单行圆角 pill，完整预警内容点击展开）----
        if (data.alerts.isNotEmpty()) {
            val alertRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, UiKit.dp(4f), 0, UiKit.dp(6f))
            }
            data.alerts.forEach { alert ->
                val alertTitle = alert.title.ifBlank { "气象${alert.level}预警" }
                val pill = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = ThemeController.pill(p, 0xFF2F6BFF.toInt())
                    setPadding(UiKit.dp(16f), UiKit.dp(9f), UiKit.dp(16f), UiKit.dp(9f))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = UiKit.dp(10f) }
                    isClickable = true
                    setOnClickListener {
                        if (alert.content.isBlank()) return@setOnClickListener
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle(alertTitle)
                            .setMessage(alert.content)
                            .setPositiveButton("知道了", null)
                            .show()
                    }
                }
                val ic = ImageView(requireContext()).apply {
                    setImageResource(R.drawable.ic_warning)
                    setColorFilter(0xFFFFFFFF.toInt())
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(18f), UiKit.dp(18f))
                        .apply { marginEnd = UiKit.dp(8f) }
                }
                pill.addView(ic)
                pill.addView(UiKit.tv(alertTitle, 14f, 0xFFFFFFFF.toInt(), bold = true))
                alertRow.addView(pill)
            }
            alertRow.tag = "alert"
            content.addView(alertRow)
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
                c.tag = "minutely"
                content.addView(c)
            }
        }

        // ---- AI 天气助手（内置服务，墨迹天气风格）----
        val insight = com.moyun.weather.dlam.data.ai.AiInsightService.generate(data, data.city)
        content.addView(UiKit.sectionTitle("天气建议", p))
        val aiCard = UiKit.card(p)
        // 今日概述
        aiCard.addView(UiKit.tv(insight.summary, 14f, p.textColor).apply {
            setPadding(0, 0, 0, UiKit.dp(10f))
        })
        aiCard.addView(UiKit.divider(p))
        // 智能穿搭配图：按天气 / 温度 / 季节 / 位置实时生成，并非静态占位图
        runCatching {
            if (!MoyunApp.prefs.cardOption("ai", "outfit")) return@runCatching
            val now = data.now
            val month = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1
            val lat = com.moyun.weather.dlam.location.LocationHelper
                .lastLatitude(requireContext())
            val outfitInput = com.moyun.weather.dlam.data.outfit.OutfitPainter.Input(
                condition = now?.text ?: "",
                tempC = now?.temp ?: 20,
                windLevel = now?.windScale?.filter { it.isDigit() }?.toIntOrNull() ?: 0,
                rainy = (now?.precipitation ?: 0.0) > 0.0 ||
                    (now?.text?.contains("雨") == true),
                snowy = now?.text?.contains("雪") == true,
                night = now?.isDay == false,
                month = month,
                latitude = lat ?: 45.0,
            )
            val width = (resources.displayMetrics.widthPixels * 0.9f).toInt()
            // 成套穿搭图：主图 + 外套/下装/鞋/配件，横向滑动查看
            val set = com.moyun.weather.dlam.data.outfit.OutfitPainter.renderSet(
                requireContext(), outfitInput, width, (width * 0.5f).toInt())
            val row = android.widget.LinearLayout(requireContext()).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                setPadding(0, UiKit.dp(4f), 0, UiKit.dp(8f))
            }
            set.forEach { (label, bmp) ->
                // v2.9.1：此前每张图都被强行塞进 62% 屏宽 × 36% 屏高的同一格，
                // 单品图被横向拉扁、主图被压窄，看起来像"图片显示坏了"。
                // 现在按位图自身比例排版：主图占 60% 宽，其余单品占 30%，高度按原比例换算。
                val frac = if (label == "今日穿搭") 0.60f else 0.30f
                val vw = (width * frac).toInt()
                val vh = (vw * bmp.height / bmp.width.coerceAtLeast(1)).toInt()
                row.addView(android.widget.ImageView(requireContext()).apply {
                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                    adjustViewBounds = true
                    setImageBitmap(bmp)
                    contentDescription = label
                    layoutParams = android.widget.LinearLayout.LayoutParams(vw, vh).apply {
                        marginEnd = UiKit.dp(6f)
                    }
                })
            }
            aiCard.addView(android.widget.HorizontalScrollView(requireContext()).apply {
                isHorizontalScrollBarEnabled = false
                addView(row)
            })
            aiCard.addView(UiKit.tv(com.moyun.weather.dlam.data.outfit.OutfitPainter
                .describe(outfitInput), 12f, p.subTextColor))
        }
        // 各项建议（长按卡片可逐项开关）
        if (MoyunApp.prefs.cardOption("ai", "clothing")) {
            aiCard.addView(insightRow("👕 穿衣", insight.clothing, p))
        }
        if (MoyunApp.prefs.cardOption("ai", "travel")) {
            aiCard.addView(insightRow("🚗 出行", insight.travel, p))
        }
        if (MoyunApp.prefs.cardOption("ai", "exercise")) {
            aiCard.addView(insightRow("🏃 运动", insight.exercise, p))
        }
        if (MoyunApp.prefs.cardOption("ai", "umbrella")) {
            aiCard.addView(insightRow("☂️ 雨伞", insight.umbrella, p))
        }
        if (MoyunApp.prefs.cardOption("ai", "air")) {
            aiCard.addView(insightRow("🌬️ 空气", insight.airQuality, p))
        }
        if (MoyunApp.prefs.cardOption("ai", "tip")) {
            aiCard.addView(UiKit.divider(p))
            aiCard.addView(UiKit.tv("💡 ${insight.tip}", 12f, p.subTextColor).apply {
                setPadding(0, UiKit.dp(6f), 0, 0)
            })
        }
        aiCard.tag = "ai"
        content.addView(aiCard)

        // ---- 朝霞 / 晚霞预告（基于日出日落与云量，仅在临近时段出现）----
        data.sunGlow?.let { glow ->
            val c = UiKit.card(p)
            val icon = if (glow.type == "sunset") "🌇" else "🌅"
            val name = if (glow.type == "sunset") "晚霞" else "朝霞"
            // ColorOS 主题沿用系统天气的朝霞分享卡辉光原图，不另画天空。
            if (MoyunApp.prefs.theme == com.moyun.weather.dlam.data.PrefsManager.THEME_FLOW) {
                runCatching {
                    val asset = if (glow.type == "sunset")
                        "vendor_ui/oppo/evening_sky.png" else "vendor_ui/oppo/morning_sky.png"
                    val bmp = requireContext().assets.open(asset).use {
                        android.graphics.BitmapFactory.decodeStream(it)
                    }
                    c.addView(android.widget.ImageView(requireContext()).apply {
                        setImageBitmap(bmp)
                        scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                        alpha = 0.92f
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                            UiKit.dp(96f)
                        ).apply { bottomMargin = UiKit.dp(4f) }
                    })
                }
            }
            val headline = when {
                glow.probability >= 80 -> "很大机会有绝美$name"
                glow.probability >= 65 -> "很大机会有美丽$name"
                glow.probability >= 40 -> "${name}可能出现"
                else -> "${if (glow.type == "sunset") "今晚" else "明早"}${name}几乎不出现"
            }
            c.addView(UiKit.tv(
                "$icon $headline（${glow.probability}%）",
                16f, p.textColor, bold = true))
            val spotScore = runCatching {
                com.moyun.weather.dlam.astro.ViewingSpots.score(
                    type = glow.type,
                    cloudCover = -1,
                    humidity = -1,
                    visibilityKm = -1.0,
                    aqi = -1,
                    sunrise = data.astronomy?.sunrise ?: "06:00",
                    sunset = data.astronomy?.sunset ?: "18:00"
                )
            }.getOrNull()
            spotScore?.let { sc ->
                c.addView(UiKit.tv(
                    "最佳观赏时段 ${sc.window} · 朝${com.moyun.weather.dlam.astro.ViewingSpots.azimuthText(sc.azimuth)}看 · 出现概率 ${glow.probability}%",
                    12f, p.subTextColor).apply { setPadding(0, UiKit.dp(6f), 0, 0) })
                c.addView(UiKit.tv("点此查看观景建议与地图方位", 11f, p.subTextColor).apply {
                    setPadding(0, UiKit.dp(4f), 0, 0)
                    alpha = 0.8f
                })
                c.isClickable = true
                c.setOnClickListener {
                    val ctx = requireContext()
                    val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(ctx)
                        .setTitle(if (glow.type == "sunset") "晚霞观景建议" else "朝霞观景建议")
                        .setMessage(
                            "${glow.tip}\n\n最佳时段：${sc.window}\n推荐朝向：朝" +
                                com.moyun.weather.dlam.astro.ViewingSpots.azimuthText(sc.azimuth) +
                                "（方位角 ${sc.azimuth}°）\n观景指数：${sc.percent}%\n建议：${sc.advice}"
                        )
                        .setPositiveButton("在地图中打开") { _, _ ->
                            val lat = com.moyun.weather.dlam.location.LocationHelper
                                .lastLatitude(ctx)
                            com.moyun.weather.dlam.astro.ViewingSpots.openMap(ctx, lat, null, sc)
                        }
                        .setNegativeButton("知道了", null)
                        .create()
                    dialog.show()
                    com.moyun.weather.dlam.ui.theme.FrostedGlass.show(dialog, p)
                }
            }
            c.tag = "glow"
            content.addView(c)
        }

        // ---- 生活指数 / 生活服务：水平滑动卡片轮播（ColorOS 布局，紧贴大温度，可左右滑动，含圆点指示）----
        val extraIndices = com.moyun.weather.dlam.data.life.LifeIndexService.supplementaryIndices(data, data.city)
        val allLife = data.indices + extraIndices
        if (allLife.isNotEmpty()) {
            val lifeView = lifeIndexCarousel(allLife, p)
            lifeView.tag = "life"
            content.addView(lifeView)
        }

        // ---- 24 小时 ----（真实布局为无标题圆角卡，RecyclerView 直接承载）
        if (data.hourly.isNotEmpty()) {
            val c = UiKit.card(p)
            val rv = RecyclerView(requireContext()).apply {
                layoutManager = LinearLayoutManager(requireContext(),
                    RecyclerView.HORIZONTAL, false)
                adapter = HourlyAdapter(data.hourly, p)
                isNestedScrollingEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
            }
            c.addView(rv)
            c.tag = "hourly"
            content.addView(c)
        }

        // ---- 多日预报（卡内 header：12sp 标题 + 折线/列表分段，对齐真实 future_day_header）----
        if (data.daily.isNotEmpty()) {
            val c = UiKit.card(p)
            val headerRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val headerTitle = UiKit.tv("多日天气预报", 12f * fs, p.subTextColor).apply {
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
            c.addView(headerRow)
            c.addView(UiKit.divider(p))
            if (mode == com.moyun.weather.dlam.data.PrefsManager.DAILY_VIEW_LIST) {
                data.daily.forEachIndexed { idx, d ->
                    val row = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, UiKit.dp(9f), 0, UiKit.dp(9f))
                    }
                    val week = UiKit.tv(WeatherUtils.dayColumnLabel(idx, d.date, d.week),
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
                    val manyDays = data.daily.size > 6
                    val colW = UiKit.dp(if (manyDays) 92f else 0f)
                    val curve = DailyCurveView(requireContext()).apply {
                        if (manyDays) setColumnWidth(colW)
                        setData(data.daily, p.textColor, isNight = true)
                    }
                    if (manyDays) {
                        // 15 天数据等宽铺满会互相叠压：改为固定列宽 + 横向滑动查看
                        val hsv = android.widget.HorizontalScrollView(requireContext()).apply {
                            isHorizontalScrollBarEnabled = false
                            overScrollMode = View.OVER_SCROLL_NEVER
                            addView(curve, android.widget.FrameLayout.LayoutParams(
                                colW * data.daily.size, ViewGroup.LayoutParams.WRAP_CONTENT))
                        }
                        c.addView(hsv)
                        c.addView(UiKit.tv("左右滑动查看 ${data.daily.size} 天预报", 10.5f * fs,
                            p.subTextColor, gravity = Gravity.CENTER).apply {
                            setPadding(0, UiKit.dp(4f), 0, 0)
                        })
                    } else {
                        curve.layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                        c.addView(curve)
                    }
                }.onFailure { t ->
                    android.util.Log.w(
                        "WeatherFragment",
                        "多日曲线视图构建失败，已跳过（不影响其它内容）", t
                    )
                }
            }
            c.tag = "daily"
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
            c.tag = "air"
            content.addView(c)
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
                c.tag = "sun"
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

        // ---- 可编辑卡片：按用户保存的顺序/隐藏项重排（长按卡片可编辑） ----
        applyCardLayout(content)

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

    /**
     * 可编辑卡片布局：按偏好里的顺序与隐藏项重排主页卡片。
     * 卡片通过 tag 标识（hourly/daily/air/life/ai/glow/minutely/alert/sun），
     * 紧邻卡片的区块小标题会随卡片一起移动；长按卡片进入编辑菜单。
     */
    private fun applyCardLayout(content: LinearLayout) {
        val order = MoyunApp.prefs.cardOrder.split(",").filter { it.isNotBlank() }
        val hidden = MoyunApp.prefs.cardHidden.split(",").filter { it.isNotBlank() }.toSet()
        val firstCardIdx = (0 until content.childCount).firstOrNull { content.getChildAt(it).tag != null } ?: return
        val tail = (firstCardIdx until content.childCount).map { content.getChildAt(it) }
        content.removeViews(firstCardIdx, content.childCount - firstCardIdx)

        val groups = mutableListOf<Triple<String, View?, View>>()
        val leftovers = mutableListOf<View>()
        var pendingTitle: View? = null
        for (v in tail) {
            val tag = v.tag as? String
            if (tag == null) {
                if (v is android.widget.TextView) pendingTitle = v else leftovers.add(v)
            } else {
                groups.add(Triple(tag, pendingTitle, v))
                pendingTitle = null
            }
        }
        pendingTitle?.let { leftovers.add(it) }

        val sorted = groups.sortedBy { g ->
            val i = order.indexOf(g.first)
            if (i >= 0) i else 100 + groups.indexOf(g)
        }
        sorted.forEach { g ->
            if (g.first in hidden) return@forEach
            g.second?.let { content.addView(it) }
            content.addView(g.third)
            g.third.setOnLongClickListener {
                showCardEditor(g.first)
                true
            }
        }
        leftovers.forEach { content.addView(it) }
        // 把卡片上下边界交给雨滴层：雨丝落到卡片边缘时才会产生水花与涟漪
        content.post {
            val lines = ArrayList<Float>()
            for (i in 0 until content.childCount) {
                val v = content.getChildAt(i)
                if (v.visibility == View.VISIBLE && v.height > 0) {
                    lines.add(v.top.toFloat())
                    lines.add(v.bottom.toFloat())
                }
            }
            WeatherBackgroundHolder.rainOverlay?.setHitLines(lines)
        }
    }

    /** 长按卡片：上移 / 下移 / 隐藏 / 恢复默认。 */
    private fun showCardEditor(key: String) {
        val p = ThemeController.current()
        val order = MoyunApp.prefs.cardOrder.split(",").filter { it.isNotBlank() }
            .let { if (it.isEmpty()) defaultCardOrder() else it }
        val idx = order.indexOf(key)
        val dlg = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("编辑卡片")
            .setItems(arrayOf("上移", "下移", "自定义展示内容", "隐藏此卡片", "恢复默认布局")) { _, which ->
                val next = order.toMutableList()
                when (which) {
                    0 -> if (idx > 0) { next.removeAt(idx); next.add(idx - 1, key) }
                    1 -> if (idx in 0 until next.lastIndex) { next.removeAt(idx); next.add(idx + 1, key) }
                    2 -> {
                        showCardContentEditor(key)
                        return@setItems
                    }
                    3 -> {
                        val hidden = MoyunApp.prefs.cardHidden.split(",")
                            .filter { it.isNotBlank() }.toMutableSet()
                        hidden.add(key)
                        MoyunApp.prefs.cardHidden = hidden.joinToString(",")
                    }
                    4 -> {
                        MoyunApp.prefs.cardOrder = ""
                        MoyunApp.prefs.cardHidden = ""
                    }
                }
                if (which == 0 || which == 1) {
                    // 必须写回"完整顺序"，否则未列出的卡片会掉到 100+ 的兜底位置，
                    // 出现"上移一格却跳到末尾"的错乱。
                    // 归一化：去掉重复项、补齐未列出的卡片，避免刷新时顺序回退
                    val normalized = LinkedHashSet<String>()
                    next.forEach { if (it.isNotBlank()) normalized.add(it) }
                    defaultCardOrder().forEach { normalized.add(it) }
                    MoyunApp.prefs.cardOrder = normalized.joinToString(",")
                    (weatherScroll?.getChildAt(0) as? android.widget.LinearLayout)
                        ?.let { applyCardLayout(it) }
                }
                if (which == 3 || which == 4) {
                    (weatherScroll?.getChildAt(0) as? android.widget.LinearLayout)
                        ?.let { applyCardLayout(it) }
                }
                viewModel().refresh()
                // 刷新会重建卡片树，等重建完成后再按已保存顺序排一次，
                // 否则用户看到的仍是默认顺序（表现为“排序不生效”）
                weatherScroll?.post {
                    (weatherScroll?.getChildAt(0) as? android.widget.LinearLayout)
                        ?.let { applyCardLayout(it) }
                }
            }
            .create()
        com.moyun.weather.dlam.ui.theme.FrostedGlass.show(dlg, p)
    }

    /** 卡片内容自定义：按卡片类型给出可开关的展示项，逐项即时生效。 */
    private fun showCardContentEditor(key: String) {
        val items = when (key) {
            "ai" -> arrayOf("outfit" to "智能穿搭配图", "clothing" to "穿衣建议",
                "travel" to "出行建议", "exercise" to "运动建议",
                "umbrella" to "雨伞提醒", "air" to "空气质量", "tip" to "每日贴士")
            "hourly" -> arrayOf("temp" to "温度", "precip" to "降水概率", "wind" to "风力")
            "daily" -> arrayOf("range" to "温度区间", "precip" to "降水概率", "wind" to "风力")
            else -> arrayOf("full" to "完整内容", "summary" to "精简内容")
        }
        val labels = items.map { it.second }
        val checked = items.map { MoyunApp.prefs.cardOption(key, it.first) }
        val p = ThemeController.current()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("自定义卡片内容")
            .setMultiChoiceItems(labels.toTypedArray(), checked.toBooleanArray()) { _, which, isChecked ->
                MoyunApp.prefs.setCardOption(key, items[which].first, isChecked)
            }
            .setPositiveButton("完成") { _, _ ->
                (weatherScroll?.getChildAt(0) as? android.widget.LinearLayout)
                    ?.let { applyCardLayout(it) }
                viewModel().refresh()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                com.moyun.weather.dlam.ui.theme.FrostedGlass.show(this, p)
            }
    }

    private fun defaultCardOrder(): List<String> =
        listOf("life", "hourly", "daily", "alert", "minutely", "ai", "glow", "air", "sun")

    /** 卡片编辑入口（更多菜单调用）。 */
    fun openCardEditorMenu() {
        val p = ThemeController.current()
        val hidden = MoyunApp.prefs.cardHidden.split(",").filter { it.isNotBlank() }.toSet()
        val names = mapOf(
            "life" to "生活指数", "hourly" to "逐时预报", "daily" to "多日预报",
            "alert" to "气象预警", "minutely" to "分钟降水", "ai" to "天气建议",
            "glow" to "朝霞/晚霞", "air" to "空气质量", "sun" to "日出日落"
        )
        val keys = defaultCardOrder()
        val labels = keys.map { (if (it in hidden) "＋ " else "✓ ") + (names[it] ?: it) }
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("可编辑卡片")
            .setMultiChoiceItems(labels.toTypedArray<CharSequence>(),
                BooleanArray(keys.size) { keys[it] !in hidden }) { _, which, checked ->
                val set = hidden.toMutableSet()
                if (checked) set.remove(keys[which]) else set.add(keys[which])
                MoyunApp.prefs.cardHidden = set.joinToString(",")
            }
            .setPositiveButton("完成") { _, _ -> viewModel().refresh() }
            .setNeutralButton("恢复默认") { _, _ ->
                MoyunApp.prefs.cardOrder = ""; MoyunApp.prefs.cardHidden = ""
                viewModel().refresh()
            }
            .create()
            .also { com.moyun.weather.dlam.ui.theme.FrostedGlass.show(it, p) }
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
