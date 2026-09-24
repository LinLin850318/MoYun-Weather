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
        view.background = ThemeController.background(ThemeController.current())
        val content = view.findViewById<LinearLayout>(R.id.content)
        content.post { build(content) }
    }

    private fun build(content: LinearLayout) {
        content.removeAllViews()
        val p = ThemeController.current()
        val prefs = MoyunApp.prefs

        // 图3样式：大号黑色粗体标题 + 灰色副标题
        content.addView(UiKit.tv("天气功能", 24f, 0xFF1A1A1A.toInt(), bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        content.addView(UiKit.tv(
            "选择需要获取与展示的数据模块，关闭后将不再请求对应接口",
            13f, 0xFF8E8E93.toInt()).apply {
            setPadding(0, 0, 0, UiKit.dp(16f))
        })

        // 图3样式：白色圆角卡片 + 大号蓝色椭圆开关
        val card = UiKit.cardWhite()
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
            if (idx != defs.lastIndex) card.addView(UiKit.dividerLight())
        }
        content.addView(card)

        // ---- 城市与地图 ----
        content.addView(UiKit.tv("城市与地图", 18f, 0xFF1A1A1A.toInt(), bold = true).apply {
            setPadding(UiKit.dp(4f), UiKit.dp(8f), 0, UiKit.dp(10f))
        })
        val mapCard = UiKit.cardWhite()
        mapCard.addView(UiKit.actionRowLight("多城市管理", "搜索添加城市、切换当前城市") {
            startActivity(Intent(requireContext(), CityManageActivity::class.java))
        })
        mapCard.addView(UiKit.dividerLight())
        mapCard.addView(UiKit.actionRowLight("双城天气对比", "并排对比两座城市的实况与空气质量") {
            startActivity(Intent(requireContext(), CompareActivity::class.java))
        })
        mapCard.addView(UiKit.dividerLight())
        mapCard.addView(UiKit.actionRowLight("全球雷达降水图", "RainViewer 雷达回波动画 + 临近预报（免 Key）") {
            startActivity(Intent(requireContext(), RadarMapActivity::class.java))
        })
        mapCard.addView(UiKit.dividerLight())
        mapCard.addView(UiKit.actionRowLight("台风路径图", "中央气象台官方：实测路径 + BABJ 预报（免 Key）") {
            startActivity(Intent(requireContext(), TyphoonActivity::class.java))
        })
        mapCard.addView(UiKit.dividerLight())
        mapCard.addView(UiKit.actionRowLight("气象灾害风险预警", "地质灾害/渍涝/中小河流洪水/山洪灾害（原生集成）") {
            startActivity(Intent(requireContext(), com.moyun.weather.dlam.ui.disaster.DisasterAlertActivity::class.java))
        })
        mapCard.addView(UiKit.dividerLight())
        mapCard.addView(UiKit.actionRowLight("中央气象台资讯", "NMC 官网：天气公报/灾害预警/降水气温预报等18栏目") {
            startActivity(Intent(requireContext(), NmcActivity::class.java))
        })
        mapCard.addView(UiKit.dividerLight())
        mapCard.addView(UiKit.actionRowLight("地图图源管理", "切换底图/雷达/卫星，填写 OWM/Tomorrow/Xweather Key") {
            MapSourceDialog.show(requireContext())
        })
        content.addView(mapCard)

        // ---- AI 与工具 ----
        content.addView(UiKit.tv("AI 与工具", 18f, 0xFF1A1A1A.toInt(), bold = true).apply {
            setPadding(UiKit.dp(4f), UiKit.dp(8f), 0, UiKit.dp(10f))
        })
        val aiCard = UiKit.cardWhite()
        aiCard.addView(UiKit.actionRowLight("本地 AI 助手", "魔搭轻量模型，ONNX Runtime 设备端推理，离线可用、不上传数据") {
            startActivity(android.content.Intent(requireContext(), com.moyun.weather.dlam.ui.ai.AiChatActivity::class.java))
        })
        content.addView(aiCard)

        content.addView(UiKit.tv(
            "提示：各服务商支持的数据范围不同，不支持的模块会自动隐藏。",
            12f, 0xFF8E8E93.toInt(), gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(8f), 0, 0)
        })
    }
}
