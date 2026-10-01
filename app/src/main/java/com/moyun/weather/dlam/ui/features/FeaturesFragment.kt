package com.moyun.weather.dlam.ui.features

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.notif.WeatherNotifier
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.WeatherViewModel
import com.moyun.weather.dlam.ui.city.CityManageActivity
import com.moyun.weather.dlam.ui.city.CompareActivity
import com.moyun.weather.dlam.ui.radar.RadarMapActivity
import com.moyun.weather.dlam.ui.typhoon.TyphoonActivity
import com.moyun.weather.dlam.ui.nmc.NmcActivity
import com.moyun.weather.dlam.ui.source.MapSourceDialog
import android.content.Intent
import com.moyun.weather.dlam.ui.theme.ThemeController

class FeaturesFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_features, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // 主题自适应背景（与主页面一致：动态背景开启时为透明，透出天气天空）
        val p = ThemeController.pagePalette()
        view.background = ThemeController.pageBackground(p)
        val content = view.findViewById<LinearLayout>(R.id.content)
        com.moyun.weather.dlam.ui.ScreenUtils.constrainContent(content)
        content.post { build(content) }
    }

    private fun build(content: LinearLayout) {
        content.removeAllViews()
        val p = ThemeController.pagePalette()
        val prefs = MoyunApp.prefs

        // 主题自适应标题
        content.addView(UiKit.tv("天气功能", 24f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        content.addView(UiKit.tv(
            "选择需要获取与展示的数据模块，关闭后将不再请求对应接口",
            13f, p.subTextColor).apply {
            setPadding(0, 0, 0, UiKit.dp(16f))
        })

        // 主题自适应卡片
        val card = UiKit.card(p)
        val defs = listOf(
            Triple("feat_realtime", "实况天气", "当前温度、体感、风向风力、湿度、气压等"),
            Triple("feat_hourly", "24 小时预报", "逐小时温度与降水概率"),
            Triple("feat_daily", "7 天预报", "未来一周高低温与天气趋势"),
            Triple("feat_air", "空气质量", "AQI、PM2.5、PM10、O₃ 等"),
            Triple("feat_indices", "生活指数", "穿衣、洗车、紫外线、舒适度等"),
            Triple("feat_alert", "气象预警", "气象台发布的实时预警信息"),
            Triple("feat_minutely", "分钟级降水", "未来两小时降水强度（部分服务商支持）"),
            Triple("feat_notification", "通知栏天气", "刷新后在通知栏常驻当前天气"),
            Triple("feat_sunmoon", "日出日落 / 月相", "日出日落时间与月相信息")
        )
        defs.forEachIndexed { idx, (key, title, desc) ->
            val checked = prefs.featureFlags().let { flags ->
                when (key) {
                    "feat_realtime" -> flags.realtime
                    "feat_hourly" -> flags.hourly
                    "feat_daily" -> flags.daily
                    "feat_air" -> flags.air
                    "feat_indices" -> flags.indices
                    "feat_alert" -> flags.alert
                    "feat_minutely" -> flags.minutely
                    "feat_notification" -> flags.notification
                    "feat_sunmoon" -> flags.astronomy
                    else -> true
                }
            }
            card.addView(UiKit.switchRow(p, title, desc, checked) { on ->
                MoyunApp.prefs.setFeature(key, on)
                if (key == "feat_notification") {
                    if (!on) WeatherNotifier.cancel(requireContext())
                    ViewModelProvider(requireActivity())[WeatherViewModel::class.java].refresh()
                } else {
                    ViewModelProvider(requireActivity())[WeatherViewModel::class.java].refresh()
                }
            })
            if (idx != defs.lastIndex) card.addView(UiKit.divider(p))
        }
        content.addView(card)

        // ---- 城市与地图 ----
        content.addView(UiKit.tv("城市与地图", 18f, p.textColor, bold = true).apply {
            setPadding(UiKit.dp(4f), UiKit.dp(8f), 0, UiKit.dp(10f))
        })
        val mapCard = UiKit.card(p)
        mapCard.addView(UiKit.actionRow(p, "添加城市", "搜索并添加新的收藏城市") {
            startActivity(CityManageActivity.addIntent(requireContext()))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "选择城市", "在已收藏城市中切换当前城市") {
            startActivity(CityManageActivity.selectIntent(requireContext()))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "双城天气对比", "并排对比两座城市的实况与空气质量") {
            startActivity(Intent(requireContext(), CompareActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "全球雷达降水图", "RainViewer 雷达回波动画 + 临近预报（免 Key）") {
            startActivity(Intent(requireContext(), RadarMapActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "彩云雷达图", "彩云天气v1雷达API：实况+预报动画，单站/拼图切换（需企业Token）") {
            startActivity(Intent(requireContext(), com.moyun.weather.dlam.ui.caiyun.CaiyunRadarActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "台风路径图", "中央气象台官方：实测路径 + BABJ 预报（免 Key）") {
            startActivity(Intent(requireContext(), TyphoonActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "地震预警订阅", "墨迹风格：启用预警/悬浮窗/预警演示/自定义烈度") {
            startActivity(Intent(requireContext(), com.moyun.weather.dlam.ui.earthquake.EarthquakeSubscribeActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "中央气象台", "NMC 深度集成：公报/提示/实况/地图预报") {
            startActivity(Intent(requireContext(), com.moyun.weather.dlam.ui.nmc.NmcDashboardActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "地图图源管理", "切换底图/雷达/卫星，填写 OWM/Tomorrow/Xweather Key") {
            MapSourceDialog.show(requireContext())
        })
        content.addView(mapCard)

        // ---- AI 与工具 ----
        content.addView(UiKit.tv("AI 与工具", 18f, p.textColor, bold = true).apply {
            setPadding(UiKit.dp(4f), UiKit.dp(8f), 0, UiKit.dp(10f))
        })
        val aiCard = UiKit.card(p)
        aiCard.addView(UiKit.actionRow(p, "AI 天气助手（已内置）",
            "首页智能洞察：穿衣/出行/运动/雨伞/空气质量建议，无需对话框") {
            // 跳转到天气页查看AI助手卡片
            (requireActivity() as? com.moyun.weather.dlam.MainActivity)?.switchToWeather()
        })
        content.addView(aiCard)

        content.addView(UiKit.tv(
            "提示：各服务商支持的数据范围不同，不支持的模块会自动隐藏。",
            12f, p.subTextColor, gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(8f), 0, 0)
        })
    }
}
