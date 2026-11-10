package com.moyun.weather.dlam.ui.features

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.city.CityManageActivity
import com.moyun.weather.dlam.ui.city.CompareActivity
import com.moyun.weather.dlam.ui.earthquake.EarthquakeSubscribeActivity
import com.moyun.weather.dlam.ui.nmc.NmcDashboardActivity
import com.moyun.weather.dlam.ui.radar.RadarMapActivity
import com.moyun.weather.dlam.ui.source.MapSourceDialog
import com.moyun.weather.dlam.ui.theme.PageShell
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.typhoon.TyphoonActivity

/**
 * 「城市与地图」统一入口。
 *
 * 旧功能页把添加城市/选择城市/双城对比/雷达/台风/地震/中央气象台/图源管理
 * 平铺成七八行，同类入口重复且内置城市也混在列表里。这里合并为一个入口，
 * 二级页内再按「城市」「地图与预警」两组呈现；内置城市不再出现在可选列表，
 * 只保留用户自己添加的城市。
 */
class CityMapHubActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.current()
        ThemeController.applySystemBars(this, p)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(16f), UiKit.dp(8f), UiKit.dp(16f), UiKit.dp(24f))
        }
        content.addView(UiKit.tv("城市与地图", 24f, p.textColor, bold = true).apply {
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(4f))
        })
        content.addView(UiKit.tv("城市、雷达、台风与官方预警统一在这里", 13f, p.subTextColor).apply {
            setPadding(0, 0, 0, UiKit.dp(10f))
        })

        content.addView(sectionTitle("城市", p))
        val cityCard = UiKit.card(p)
        cityCard.addView(UiKit.actionRow(p, "添加城市", "搜索并添加新的收藏城市，内置示例城市不再显示") {
            startActivity(CityManageActivity.addIntent(this@CityMapHubActivity))
        })
        cityCard.addView(UiKit.divider(p))
        cityCard.addView(UiKit.actionRow(p, "切换城市", "只在你自己添加的城市之间切换") {
            startActivity(CityManageActivity.selectIntent(this@CityMapHubActivity))
        })
        cityCard.addView(UiKit.divider(p))
        cityCard.addView(UiKit.actionRow(p, "双城对比", "并排对比两座城市的实况与空气质量") {
            startActivity(Intent(this@CityMapHubActivity, CompareActivity::class.java))
        })
        content.addView(cityCard)

        content.addView(sectionTitle("地图与预警", p))
        val mapCard = UiKit.card(p)
        mapCard.addView(UiKit.actionRow(p, "降水雷达", "雷达回波动画 + 临近预报，可切换多数据源") {
            startActivity(Intent(this@CityMapHubActivity, RadarMapActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "台风路径", "官方实测路径与预报路径") {
            startActivity(Intent(this@CityMapHubActivity, TyphoonActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "地震预警订阅", "预警开关、悬浮窗、演示与自定义烈度") {
            startActivity(Intent(this@CityMapHubActivity, EarthquakeSubscribeActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "中央气象台", "公报、提示、实况与地图预报") {
            startActivity(Intent(this@CityMapHubActivity, NmcDashboardActivity::class.java))
        })
        mapCard.addView(UiKit.divider(p))
        mapCard.addView(UiKit.actionRow(p, "地图图源", "底图、雷达、卫星与第三方 Key") {
            MapSourceDialog.show(this@CityMapHubActivity)
        })
        content.addView(mapCard)

        content.addView(UiKit.tv(
            "内置城市已从可选列表移除，仅保留你主动添加的城市。",
            12f, p.subTextColor, gravity = Gravity.CENTER
        ).apply { setPadding(0, UiKit.dp(12f), 0, 0) })

        val scroll = ScrollView(this).apply { addView(content) }
        setContentView(PageShell.wrap(this, scroll))
    }

    private fun sectionTitle(text: String, p: com.moyun.weather.dlam.ui.theme.Palette): android.widget.TextView =
        UiKit.tv(text, 17f, p.textColor, bold = true).apply {
            setPadding(UiKit.dp(4f), UiKit.dp(12f), 0, UiKit.dp(6f))
        }
}
