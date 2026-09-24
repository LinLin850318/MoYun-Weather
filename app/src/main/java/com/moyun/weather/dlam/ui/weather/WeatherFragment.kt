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
        val dynamicBg = view?.findViewById<DynamicWeatherBackground>(R.id.dynamicBg)
        val refresh = view?.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(R.id.refresh)
        if (MoyunApp.prefs.dynamicBg) {
            dynamicBg?.visibility = android.view.View.VISIBLE
            dynamicBg?.setWeather(lastWeatherText)
            refresh?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        } else {
            dynamicBg?.visibility = android.view.View.GONE
            refresh?.background = ThemeController.background(ThemeController.current())
        }
    }

    override fun onPause() {
        super.onPause()
        bgAnimator?.cancel()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_weather, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // 动态天气背景（底层View，参考OPPO天气全息渲染）
        val dynamicBg = view.findViewById<DynamicWeatherBackground>(R.id.dynamicBg)
        val refresh = view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(R.id.refresh)
        if (MoyunApp.prefs.dynamicBg) {
            dynamicBg.visibility = android.view.View.VISIBLE
            dynamicBg.setWeather(null)
            refresh.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        } else {
            dynamicBg.visibility = android.view.View.GONE
            refresh.background = ThemeController.background(ThemeController.current())
        }
        content = view.findViewById(R.id.content)
        refresh.setColorSchemeColors(0xFFFFFFFF.toInt(), 0xFFFFD400.toInt())
        refresh.setOnRefreshListener {
            viewModel().refresh()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel().state.collect { state ->
                    refresh.isRefreshing = state is WeatherViewModel.UiState.Loading
                    content.removeAllViews()
                    when (state) {
                        is WeatherViewModel.UiState.Loading -> {
                            content.addView(
                                UiKit.tv("正在获取天气数据…", 14f,
                                    ThemeController.current().subTextColor,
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

    private fun buildError(message: String): View {
        val p = ThemeController.current()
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
        val p = ThemeController.current()
        // 应用随天气动态背景（底层DynamicWeatherBackground）
        lastWeatherText = data.now?.text
        view?.findViewById<DynamicWeatherBackground>(R.id.dynamicBg)?.setWeather(lastWeatherText)
        // 大字模式：整体放大头部关键文字（参考准雨天气大字版）
        val fs = if (MoyunApp.prefs.bigFont) 1.35f else 1f

        // ---- 头部：城市（点击进入多城管理） / 更新时间 ----
        val cityRow = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        cityRow.addView(UiKit.tv(data.city.ifBlank { "当前位置" }, 22f * fs, p.textColor, bold = true).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val cityBtn = UiKit.chip("🏙 城市", p)
        cityBtn.setOnClickListener {
            startActivity(android.content.Intent(requireContext(), com.moyun.weather.dlam.ui.city.CityManageActivity::class.java))
        }
        cityRow.addView(cityBtn)
        content.addView(cityRow)
        content.addView(UiKit.tv(
            "${data.providerName} · 更新于 ${WeatherUtils.nowTime()}",
            12f * fs, p.subTextColor
        ).apply { setPadding(0, UiKit.dp(4f), 0, UiKit.dp(14f)) })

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
            // 尝试加载天气动画，失败则显示静态图标
            val hasAnim = WeatherAnimManager.loadInto(lottieIcon, n.text, n.isDay)
            if (hasAnim) staticIcon.visibility = View.GONE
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

            // ---- 信息 chips ----
            val chips = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, UiKit.dp(16f), 0, UiKit.dp(2f))
            }
            // 语音播报（系统 TTS）
            chips.addView(UiKit.chip("🔊 语音播报", p).apply {
                setOnClickListener {
                    runCatching {
                        com.moyun.weather.dlam.data.WeatherSpeech.speak(requireContext(), data)
                    }
                }
            })
            n.windDir?.let {
                chips.addView(UiKit.chip("$it${n.windScale.orEmpty()}", p))
            }
            n.humidity?.let { chips.addView(UiKit.chip("湿度 $it%", p)) }
            n.pressure?.let { chips.addView(UiKit.chip("气压 ${Math.round(it)}hPa", p)) }
            n.visibility?.let { chips.addView(UiKit.chip("能见度 ${Math.round(it)}km", p)) }
            content.addView(chips)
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

        // ---- 7 天 ----
        if (data.daily.isNotEmpty()) {
            content.addView(UiKit.sectionTitle("${data.daily.size} 天预报", p))
            val c = UiKit.card(p)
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
            // 刷新全部小组件
            com.moyun.weather.dlam.ui.widget.WeatherWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.CompareWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.RealtimeTinyWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.RealtimeSmallWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.RealtimeMediumWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.RealtimeLargeWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.DailyWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.SunriseMediumWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.SunriseSmallWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.UvWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.AlertWidget.refreshAll(requireContext())
            com.moyun.weather.dlam.ui.widget.TyphoonWidget.refreshAll(requireContext())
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

    /**
     * 应用首页背景：动态天气背景（默认）或主题背景。
     * 动态背景根据天气状况显示对应渐变：晴=蓝天、多云=浅蓝、阴=灰蓝、
     * 雨=深蓝灰、雪=浅蓝白、雾/霾=灰、雷暴=深蓝紫。
     */
    private fun applyBackground(view: View, weatherText: String?) {
        if (!MoyunApp.prefs.dynamicBg) {
            view.background = ThemeController.background(ThemeController.current())
            view.tag = null
            return
        }
        // 鲜明的天气配色：每种天气有独特的渐变色调，避免与主题背景雷同
        val (top, bottom) = when {
            weatherText == null -> 0xFF1565C0.toInt() to 0xFF42A5F5.toInt()
            weatherText.contains("雷") -> 0xFF1A237E.toInt() to 0xFF3949AB.toInt()
            weatherText.contains("雪") -> 0xFF81D4FA.toInt() to 0xFFE1F5FE.toInt()
            weatherText.contains("雨") -> 0xFF263238.toInt() to 0xFF455A64.toInt()
            weatherText.contains("雾") || weatherText.contains("霾") -> 0xFF546E7A.toInt() to 0xFF78909C.toInt()
            weatherText.contains("阴") -> 0xFF455A64.toInt() to 0xFF607D8B.toInt()
            weatherText.contains("多云") || weatherText.contains("云") -> 0xFF1976D2.toInt() to 0xFF64B5F6.toInt()
            weatherText.contains("晴") -> 0xFF0288D1.toInt() to 0xFF4FC3F7.toInt() // 晴天：明亮天蓝
            else -> 0xFF1565C0.toInt() to 0xFF42A5F5.toInt()
        }
        val gradient = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(top, bottom)
        )
        view.background = gradient
        // 启动缓慢的背景色呼吸动画（动态效果）
        view.tag = top to bottom
        startBgAnimation(view, top, bottom)
    }

    private var bgAnimator: android.animation.ValueAnimator? = null
    private fun startBgAnimation(view: View, top: Int, bottom: Int) {
        bgAnimator?.cancel()
        // 计算略亮的中间色用于呼吸效果
        val lighten = { c: Int ->
            val r = ((c shr 16) and 0xFF).coerceAtMost(255)
            val g = ((c shr 8) and 0xFF).coerceAtMost(255)
            val b = (c and 0xFF).coerceAtMost(255)
            android.graphics.Color.rgb(
                (r + 20).coerceAtMost(255),
                (g + 20).coerceAtMost(255),
                (b + 20).coerceAtMost(255)
            )
        }
        val top2 = lighten(top)
        val bottom2 = lighten(bottom)
        bgAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 4000
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.REVERSE
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                val t = blendColor(top, top2, f)
                val b = blendColor(bottom, bottom2, f)
                (view.background as? android.graphics.drawable.GradientDrawable)?.let { gd ->
                    gd.colors = intArrayOf(t, b)
                }
            }
            start()
        }
    }

    private fun blendColor(c1: Int, c2: Int, f: Float): Int {
        val r = (android.graphics.Color.red(c1) * (1 - f) + android.graphics.Color.red(c2) * f).toInt()
        val g = (android.graphics.Color.green(c1) * (1 - f) + android.graphics.Color.green(c2) * f).toInt()
        val b = (android.graphics.Color.blue(c1) * (1 - f) + android.graphics.Color.blue(c2) * f).toInt()
        return android.graphics.Color.rgb(r, g, b)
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
