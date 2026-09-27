package com.moyun.weather.dlam.ui.about

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.weather.WeatherAnimManager
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground
import com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.source.DataSourceDialog
import com.moyun.weather.dlam.ui.source.MapSourceDialog
import com.moyun.weather.dlam.ui.theme.FrostedGlass
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController

/**
 * 墨云天气「设置」二级页面。
 * 把原关于页内展开的「个性化设置」与「数据与服务」收纳为独立页面入口，
 * 关于页只保留「个性化设置」「数据与服务」两个跳转入口。
 */
class SettingsActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.current()
        ThemeController.applySystemBars(this, p)

        // 二级页面同样显示随天气动态背景（复用 Canvas 渲染，轻量无 GL 资源竞争）。
        val root = FrameLayout(this).apply { setBackgroundColor(p.bgTop) }
        setContentView(root)

        weatherBg = DynamicWeatherBackground(this)
        root.addView(weatherBg, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        weatherBg?.setWeather(WeatherBackgroundHolder.currentWeatherText)

        val sv = ScrollView(this).apply { isVerticalScrollBarEnabled = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(12f), UiKit.dp(8f), UiKit.dp(12f), UiKit.dp(80f))
        }
        sv.addView(content, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(sv, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        content.addView(titleBar(p))
        val section = intent?.getStringExtra("section") ?: "personal"
        if (section == "data") {
            content.addView(buildDataService(p))
        } else {
            content.addView(buildPersonalization(p))
        }
    }

    private var weatherBg: DynamicWeatherBackground? = null

    override fun onResume() {
        super.onResume()
        weatherBg?.start()
    }

    override fun onPause() {
        super.onPause()
        weatherBg?.stop()
    }

    private fun titleBar(p: Palette): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, UiKit.dp(20f), 0, UiKit.dp(6f))
        }
        bar.addView(UiKit.tv("设置", 22f, p.textColor, bold = true, gravity = Gravity.CENTER))
        bar.addView(UiKit.tv("个性化设置 · 数据与服务", 13f, p.subTextColor, gravity = Gravity.CENTER))
        return bar
    }

    // ---- 个性化设置 ----
    private fun buildPersonalization(p: Palette): LinearLayout {
        val card = UiKit.card(p)
        card.addView(UiKit.tv("个性化设置", 17f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        card.addView(UiKit.divider(p))

        card.addView(UiKit.actionRow(p, "界面主题", themeName()) { showThemeDialog() })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "悬浮底拦透明度", "${MoyunApp.prefs.navAlpha}%") { showAlphaDialog() })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "底栏样式", navStyleName()) { showNavStyleDialog() })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "底拦UI配色", navUiName()) { showNavUiDialog() })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "液态玻璃效果",
            if (MoyunApp.prefs.liquidGlassEnabled) "已开启（动态模糊顶栏+底栏）" else "已关闭（传统底栏）") {
            MoyunApp.prefs.liquidGlassEnabled = !MoyunApp.prefs.liquidGlassEnabled
            restart()
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "天气动画样式", animStyleName()) { showAnimStyleDialog() })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "大字模式",
            if (MoyunApp.prefs.bigFont) "已开启" else "已关闭") {
            MoyunApp.prefs.bigFont = !MoyunApp.prefs.bigFont
            restart()
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "随天气动态背景",
            if (MoyunApp.prefs.dynamicBg) "已开启（默认）" else "已关闭（主题背景）") {
            MoyunApp.prefs.dynamicBg = !MoyunApp.prefs.dynamicBg
            restart()
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "渲染引擎",
            if (MoyunApp.prefs.useGLRenderer) "OpenGL ES（GPU加速）" else "Canvas（兼容模式）") {
            MoyunApp.prefs.useGLRenderer = !MoyunApp.prefs.useGLRenderer
            restart()
        })
        card.addView(UiKit.divider(p))

        // 卡片背景透明度
        val alphaRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(2f), UiKit.dp(8f), UiKit.dp(2f), UiKit.dp(4f))
        }
        val alphaLabel = UiKit.tv("卡片背景透明度：${MoyunApp.prefs.cardAlpha}%", 14f, p.textColor)
        alphaRow.addView(alphaLabel)
        val alphaSeek = SeekBar(this).apply {
            max = 100
            progress = MoyunApp.prefs.cardAlpha
            setPadding(0, UiKit.dp(4f), 0, 0)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    MoyunApp.prefs.cardAlpha = v
                    alphaLabel.text = "卡片背景透明度：${v}%"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        alphaRow.addView(alphaSeek)
        card.addView(alphaRow)
        return card
    }

    // ---- 数据与服务 ----
    private fun buildDataService(p: Palette): LinearLayout {
        val card = UiKit.card(p)
        card.addView(UiKit.tv("数据与服务", 17f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "数据源管理", currentProviderName()) {
            DataSourceDialog.show(this@SettingsActivity) { }
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "地图图源管理", "底图 / 雷达 / 卫星云图 / Key") {
            MapSourceDialog.show(this@SettingsActivity)
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "权限管理", "定位 / 存储 / 相机 / 通知权限") {
            runCatching {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)))
            }
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "通知设置", "天气预警 / 实况通知 / 桌面角标") {
            runCatching {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            }
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "后台保活", "忽略电池优化 / 自启动 / 常驻后台") {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        })
        return card
    }

    /** 主题/底栏/液态等需要重建主界面 */
    private fun restart() {
        startActivity(Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    private fun themeName(): String = when (MoyunApp.prefs.theme) {
        PrefsManager.THEME_COLOROS -> "ColorOS 17（参考·#0066FF）"
        PrefsManager.THEME_NOTIF -> "实况通知（深色通知卡）"
        PrefsManager.THEME_BILIPAI -> "BiliPai 原生（Material 粉）"
        else -> "OPPO 天气（蓝白渐变）"
    }

    private fun navStyleName(): String = when (MoyunApp.prefs.navStyle) {
        PrefsManager.NAV_STYLE_GLASS -> "液态玻璃"
        PrefsManager.NAV_STYLE_COMPACT -> "紧凑横条"
        PrefsManager.NAV_STYLE_ICON -> "极简图标"
        else -> "浮动胶囊"
    }

    private fun navUiName(): String = when (MoyunApp.prefs.navUiMode) {
        PrefsManager.NAV_UI_DARK -> "深色玻璃（独立）"
        PrefsManager.NAV_UI_LIGHT -> "浅色玻璃（独立）"
        PrefsManager.NAV_UI_ACCENT -> "主题色实心（独立）"
        else -> "跟随全局主题"
    }

    private fun animStyleName(): String = when (WeatherAnimManager.currentStyle()) {
        WeatherAnimManager.STYLE_COLOROS -> "ColorOS 天气动画"
        WeatherAnimManager.STYLE_VIVO -> "vivo 天气动画"
        WeatherAnimManager.STYLE_OPPO -> "OPPO 天气动画"
        WeatherAnimManager.STYLE_XIAOMI -> "小米天气动画"
        else -> "静态图标"
    }

    private fun currentProviderName(): String =
        DataSourceDialog.providerName(MoyunApp.prefs.providerId)

    private fun showThemeDialog() {
        val p = ThemeController.current()
        val names = arrayOf("OPPO 天气（蓝白渐变）", "ColorOS 17（参考·#0066FF）", "实况通知（深色通知卡）", "BiliPai 原生（Material 粉）")
        val keys = arrayOf(
            PrefsManager.THEME_OPPO, PrefsManager.THEME_COLOROS,
            PrefsManager.THEME_NOTIF, PrefsManager.THEME_BILIPAI
        )
        val checked = keys.indexOf(MoyunApp.prefs.theme).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("界面主题")
            .setSingleChoiceItems(names, checked) { d, which ->
                MoyunApp.prefs.theme = keys[which]
                d.dismiss()
                restart()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                FrostedGlass.show(this, p)
            }
    }

    private fun showAlphaDialog() {
        val p = ThemeController.current()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(24f), UiKit.dp(16f), UiKit.dp(24f), 0)
        }
        val value = UiKit.tv("${MoyunApp.prefs.navAlpha}%", 16f, p.textColor, bold = true,
            gravity = Gravity.CENTER)
        val seek = SeekBar(this).apply {
            max = 100
            progress = MoyunApp.prefs.navAlpha
            setPadding(0, UiKit.dp(12f), 0, 0)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    value.text = "$progress%"
                    MoyunApp.prefs.navAlpha = progress
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        box.addView(value)
        box.addView(seek)
        MaterialAlertDialogBuilder(this)
            .setTitle("悬浮底拦透明度")
            .setView(box)
            .setPositiveButton("完成", null)
            .create().apply {
                show()
                FrostedGlass.show(this, p)
            }
    }

    private fun showNavStyleDialog() {
        val p = ThemeController.current()
        val names = arrayOf("浮动胶囊", "紧凑横条", "极简图标", "液态玻璃")
        val keys = arrayOf(
            PrefsManager.NAV_STYLE_PILL, PrefsManager.NAV_STYLE_COMPACT,
            PrefsManager.NAV_STYLE_ICON, PrefsManager.NAV_STYLE_GLASS
        )
        val checked = keys.indexOf(MoyunApp.prefs.navStyle).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("底栏样式")
            .setSingleChoiceItems(names, checked) { d, which ->
                MoyunApp.prefs.navStyle = keys[which]
                d.dismiss()
                restart()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                FrostedGlass.show(this, p)
            }
    }

    private fun showNavUiDialog() {
        val p = ThemeController.current()
        val names = arrayOf("跟随全局主题", "深色玻璃（独立）", "浅色玻璃（独立）", "主题色实心（独立）")
        val keys = arrayOf(
            PrefsManager.NAV_UI_THEME, PrefsManager.NAV_UI_DARK,
            PrefsManager.NAV_UI_LIGHT, PrefsManager.NAV_UI_ACCENT
        )
        val checked = keys.indexOf(MoyunApp.prefs.navUiMode).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("底拦UI配色（不跟随全局主题）")
            .setSingleChoiceItems(names, checked) { d, which ->
                MoyunApp.prefs.navUiMode = keys[which]
                d.dismiss()
                restart()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                FrostedGlass.show(this, p)
            }
    }

    private fun showAnimStyleDialog() {
        val p = ThemeController.current()
        val names = arrayOf("静态图标", "ColorOS 天气动画（雨/雪/暴雨）", "vivo 天气动画（晴/夜间/雾/霾/沙尘/台风）", "OPPO 天气动画", "小米天气动画")
        val keys = arrayOf(
            WeatherAnimManager.STYLE_STATIC, WeatherAnimManager.STYLE_COLOROS,
            WeatherAnimManager.STYLE_VIVO, WeatherAnimManager.STYLE_OPPO,
            WeatherAnimManager.STYLE_XIAOMI
        )
        val checked = keys.indexOf(WeatherAnimManager.currentStyle()).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("天气动画样式")
            .setSingleChoiceItems(names, checked) { d, which ->
                WeatherAnimManager.setStyle(keys[which])
                d.dismiss()
                restart()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                FrostedGlass.show(this, p)
            }
    }
}
