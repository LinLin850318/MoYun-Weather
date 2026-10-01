package com.moyun.weather.dlam.ui.details

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.WeatherViewModel
import com.moyun.weather.dlam.ui.weather.DailyForecastCard
import com.moyun.weather.dlam.ui.theme.ThemeController
import kotlinx.coroutines.launch

class DetailsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_details, container, false)

    override fun onViewCreated(view: View, savedInstanceState:Bundle?) {
        view.background = ThemeController.pageBackground(ThemeController.pagePalette())
        val content = view.findViewById<LinearLayout>(R.id.content)
        com.moyun.weather.dlam.ui.ScreenUtils.constrainContent(content)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                ViewModelProvider(requireActivity())[WeatherViewModel::class.java].state.collect { state ->
                    content.removeAllViews()
                    val p = ThemeController.pagePalette()
                    content.addView(UiKit.tv("详细天气数据", 22f, p.textColor, bold = true))
                    content.addView(UiKit.tv("Detailed Weather Information",
                        12f, p.subTextColor).apply {
                        setPadding(0, UiKit.dp(4f), 0, UiKit.dp(12f))
                    })
                    val data = (state as? WeatherViewModel.UiState.Success)?.data
                    if (data == null) {
                        content.addView(UiKit.tv(
                            if (state is WeatherViewModel.UiState.Loading) "正在加载详细数据…"
                            else "暂无数据，请回到天气页刷新",
                            14f, p.subTextColor, gravity = Gravity.CENTER).apply {
                            setPadding(0, UiKit.dp(60f), 0, 0)
                        })
                        return@collect
                    }
                    render(data)
                }
            }
        }
    }

    private fun render(data: WeatherData) {
        val content = requireView().findViewById<LinearLayout>(R.id.content)
        val p = ThemeController.pagePalette()
        val n = data.now

        // ---- 实况详情 3 列网格 ----
        content.addView(UiKit.sectionTitle("实况详情", p))
        val items = listOf(
            "天气" to (n?.text ?: "--"),
            "温度" to (n?.temp?.let { "$it℃" } ?: "--"),
            "体感温度" to (n?.feelsLike?.let { "$it℃" } ?: "--"),
            "湿度" to (n?.humidity?.let { "$it%" } ?: "--"),
            "风向" to (n?.windDir ?: "--"),
            "风力" to (n?.windScale ?: "--"),
            "风速" to (n?.windSpeed?.let { "${Math.round(it)}km/h" } ?: "--"),
            "气压" to (n?.pressure?.let { "${Math.round(it)}hPa" } ?: "--"),
            "能见度" to (n?.visibility?.let { "${Math.round(it)}km" } ?: "--"),
            "云量" to (n?.cloud?.let { "$it%" } ?: "--"),
            "露点温度" to (n?.dewPoint?.let { "$it℃" } ?: "--"),
            "紫外线指数" to (n?.uvIndex?.let { Math.round(it).toString() } ?: "--"),
            "降水量" to (n?.precipitation?.let { "${Math.round(it)}mm" } ?: "--")
        )
        content.addView(buildGrid(p, items))

        // ---- 空气质量 ----
        data.air?.let { air ->
            content.addView(UiKit.sectionTitle("空气质量详情", p))
            val airItems = listOf(
                "AQI" to (air.aqi?.toString() ?: "--"),
                "等级" to (air.category.ifBlank { "--" }),
                "PM2.5" to (air.pm25?.let { Math.round(it).toString() } ?: "--"),
                "PM10" to (air.pm10?.let { Math.round(it).toString() } ?: "--"),
                "二氧化硫" to (air.so2?.let { Math.round(it).toString() } ?: "--"),
                "二氧化氮" to (air.no2?.let { Math.round(it).toString() } ?: "--"),
                "臭氧" to (air.o3?.let { Math.round(it).toString() } ?: "--"),
                "一氧化碳" to (air.co?.let { "$it" } ?: "--")
            )
            content.addView(buildGrid(p, airItems))
        }

        // ---- 日出日落 / 月相 ----
        data.astronomy?.let { ast ->
            content.addView(UiKit.sectionTitle("天文信息", p))
            val astroItems = listOf(
                "日出" to (ast.sunrise ?: "--"),
                "日落" to (ast.sunset ?: "--"),
                "月出" to (ast.moonrise ?: "--"),
                "月落" to (ast.moonset ?: "--"),
                "月相" to (ast.moonPhase ?: "--")
            )
            content.addView(buildGrid(p, astroItems))
        }

        // ---- 今日指数明细 ----
        if (data.indices.isNotEmpty()) {
            content.addView(UiKit.sectionTitle("生活指数明细", p))
            val c = UiKit.card(p)
            data.indices.forEach { idx ->
                c.addView(UiKit.tv(idx.name, 14f, p.textColor, bold = true).apply {
                    setPadding(0, UiKit.dp(6f), 0, UiKit.dp(2f))
                })
                c.addView(UiKit.tv(
                    listOf(idx.category, idx.text).filter { it.isNotBlank() }
                        .joinToString(" · "),
                    13f, p.subTextColor).apply {
                    setPadding(0, 0, 0, UiKit.dp(8f))
                })
            }
            content.addView(c)
        }

        // ---- 多日天气预报（v1.9.15：折线/列表切换 + 温度双折线，与主页面一致）----
        if (data.daily.isNotEmpty()) {
            content.addView(DailyForecastCard.build(requireContext(), p, data.daily))
        }

        content.addView(UiKit.tv(
            "数据来源：${data.providerName} · 更新于 ${com.moyun.weather.dlam.util.WeatherUtils.nowTime()}",
            11f, p.subTextColor, gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(10f), 0, 0)
        })
    }

    private fun buildGrid(
        p: com.moyun.weather.dlam.ui.theme.Palette,
        items: List<Pair<String, String>>
    ): View {
        val c = UiKit.card(p)
        items.chunked(3).forEach { chunk ->
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 3f
            }
            chunk.forEach { (label, value) ->
                val cell = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    setPadding(UiKit.dp(4f), UiKit.dp(9f), UiKit.dp(4f), UiKit.dp(9f))
                }
                cell.addView(UiKit.tv(value, 17f, p.textColor, bold = true,
                    gravity = Gravity.CENTER))
                cell.addView(UiKit.tv(label, 11f, p.subTextColor,
                    gravity = Gravity.CENTER).apply {
                    setPadding(0, UiKit.dp(4f), 0, 0)
                })
                row.addView(cell)
            }
            c.addView(row)
        }
        return c
    }
}
