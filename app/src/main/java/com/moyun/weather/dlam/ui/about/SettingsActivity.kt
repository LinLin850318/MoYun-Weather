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
import android.widget.Toast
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

        // v2.8.0：与一级页面同一套自研天色，不再用旧 Canvas 背景
        com.moyun.weather.dlam.ui.common.WeatherBackdrop.apply(this, root)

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
    }

    override fun onPause() {
        super.onPause()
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

    // ---- 分享卡背景方案 ----
    private fun shareBgName(): String = when (MoyunApp.prefs.shareBgMode) {
        PrefsManager.SHARE_BG_LIVE -> "实时天气显示背景"
        else -> "绝美天气背景"
    }

    private fun showShareBgDialog() {
        val p = ThemeController.current()
        val labels = arrayOf("绝美天气背景", "实时天气显示背景")
        val descs = arrayOf(
            "按当前主题、天气与时辰离屏生成纯天色插画，构图干净、适合发圈",
            "使用主界面此刻的真实画面，所见即所分享，天色与桌面完全一致"
        )
        val modes = arrayOf(PrefsManager.SHARE_BG_ART, PrefsManager.SHARE_BG_LIVE)
        val current = modes.indexOf(MoyunApp.prefs.shareBgMode).let { if (it < 0) 0 else it }
        android.app.AlertDialog.Builder(this)
            .setTitle("分享卡背景生成方案")
            .setSingleChoiceItems(Array(labels.size) { "${labels[it]}\n${descs[it]}" }, current) { d, which ->
                MoyunApp.prefs.shareBgMode = modes[which]
                Toast.makeText(this, "已切换为${labels[which]}", Toast.LENGTH_SHORT).show()
                d.dismiss()
                recreate()
            }
            .setNegativeButton("取消", null)
            .show()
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
        // 分享卡背景双方案：绝美天气背景 / 实时天气显示背景
        card.addView(UiKit.actionRow(p, "分享卡背景", shareBgName()) { showShareBgDialog() })
        card.addView(UiKit.divider(p))
        // 桌面组件双背景：历史动态天色 / 跟随主题（系统整卡）
        card.addView(UiKit.actionRow(p, "桌面组件背景", widgetBgName()) { showWidgetStyleDialog() })
        card.addView(UiKit.divider(p))
        // 跟随系统深浅色：浅色主题 ↔ 深色主题 自动切换（深蓝系主题为全天候深色设计，不参与）
        card.addView(UiKit.switchRow(
            p, "跟随系统深浅色",
            "明暗主题随系统日夜模式自动切换（界面与底栏同步）",
            MoyunApp.prefs.followSystemDark
        ) { enabled ->
            MoyunApp.prefs.followSystemDark = enabled
            restart()
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "悬浮底拦透明度", "${MoyunApp.prefs.navAlpha}%") { showAlphaDialog() })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "底栏样式", navStyleName()) { showNavStyleDialog() })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "底拦UI配色", navUiName()) { showNavUiDialog() })
        card.addView(UiKit.divider(p))
        // 已移除：液态玻璃效果开关（顶栏模糊已去除，底栏玻璃由「底栏样式」控制）、
        //       天气动画样式 / 小组件样式 / 随天气动态背景开关 —— 三者均并入「界面主题」联动。
        card.addView(UiKit.actionRow(p, "大字模式",
            if (MoyunApp.prefs.bigFont) "已开启" else "已关闭") {
            MoyunApp.prefs.bigFont = !MoyunApp.prefs.bigFont
            restart()
        })
        card.addView(UiKit.divider(p))
        card.addView(UiKit.actionRow(p, "渲染引擎",
            if (MoyunApp.prefs.useGLRenderer) "OpenGL ES（GPU加速）" else "Canvas（兼容模式）") {
            MoyunApp.prefs.useGLRenderer = !MoyunApp.prefs.useGLRenderer
            restart()
        })
        card.addView(UiKit.divider(p))
        // 天气振动反馈（v1.9.68）：雨/雷/冰雹/沙尘等天气动效触发仿真振动
        card.addView(UiKit.switchRow(
            p, "天气振动反馈",
            "雨滴、雷电、冰雹、沙尘等天气动效触发仿真振动（默认关闭）",
            MoyunApp.prefs.weatherVibration
        ) { enabled ->
            MoyunApp.prefs.weatherVibration = enabled
        })
        card.addView(UiKit.divider(p))
        // 天气音效（v1.9.68）：程序化合成的天气声，与振动节奏同步
        card.addView(UiKit.switchRow(
            p, "天气音效",
            "程序化合成的雨声/雷声/风声/雪声，与振动节奏同步（默认关闭）",
            MoyunApp.prefs.weatherSound
        ) { enabled ->
            MoyunApp.prefs.weatherSound = enabled
            if (!enabled) {
                // 关闭音效立即静音
                WeatherBackgroundHolder.fxController?.let {
                    // 音效在下一个 tick 不播放；重启控制器以立即生效
                    val type = WeatherBackgroundHolder.currentWeatherType
                    it.stop()
                    if (WeatherBackgroundHolder.bgEnabled) it.start(type)
                }
            } else {
                WeatherBackgroundHolder.fxController?.let {
                    it.stop()
                    it.start(WeatherBackgroundHolder.currentWeatherType)
                }
            }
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
        card.addView(UiKit.divider(p))
        // 弹窗毛玻璃透明度（默认 84%，仅透背景不透视文字，可在个性化设置调整）
        val dlgRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(2f), UiKit.dp(8f), UiKit.dp(2f), UiKit.dp(4f))
        }
        val dlgLabel = UiKit.tv("弹窗毛玻璃透明度：${MoyunApp.prefs.dialogGlassAlpha}%", 14f, p.textColor)
        dlgRow.addView(dlgLabel)
        val dlgSeek = SeekBar(this).apply {
            max = 100
            progress = MoyunApp.prefs.dialogGlassAlpha
            setPadding(0, UiKit.dp(4f), 0, 0)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    val val0 = if (v < 30) 30 else v
                    MoyunApp.prefs.dialogGlassAlpha = val0
                    dlgLabel.text = "弹窗毛玻璃透明度：${val0}%"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        dlgRow.addView(dlgSeek)
        card.addView(dlgRow)
        return card
    }

    // ---- 数据与服务 ----
    private fun buildDataService(p: Palette): LinearLayout {
        val card = UiKit.card(p)
        card.addView(UiKit.tv("数据与服务", 17f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        card.addView(UiKit.divider(p))
        // 1. 数据源管理
        card.addView(UiKit.actionRow(p, "数据源管理", currentProviderName()) {
            DataSourceDialog.show(this@SettingsActivity) { }
        })
        card.addView(UiKit.divider(p))
        // 2. 地图图源管理
        card.addView(UiKit.actionRow(p, "地图图源管理", "底图 / 雷达 / 卫星云图 / Key") {
            MapSourceDialog.show(this@SettingsActivity)
        })
        card.addView(UiKit.divider(p))
        // 3. 城市搜索数据源
        card.addView(UiKit.actionRow(p, "城市搜索数据源", citySearchName()) {
            pickSource(
                "城市搜索数据源",
                listOf(
                    "auto" to "自动（多源聚合）",
                    "qweather" to "和风天气",
                    "cma" to "中国天气网",
                    "caiyun" to "彩云天气",
                    "openmeteo" to "Open-Meteo",
                    "nominatim" to "Nominatim"
                ),
                MoyunApp.prefs.citySearchSource
            ) { MoyunApp.prefs.citySearchSource = it; recreate() }
        })
        card.addView(UiKit.divider(p))
        // 4. TTS 模型源
        card.addView(UiKit.actionRow(p, "TTS模型源", ttsSourceName()) {
            pickSource(
                "TTS模型源",
                listOf(
                    "auto" to "自动（系统优先+离线兜底）",
                    "system" to "仅系统 TTS",
                    "offline" to "仅离线语音"
                ),
                MoyunApp.prefs.ttsModelSource
            ) { MoyunApp.prefs.ttsModelSource = it; recreate() }
        })
        card.addView(UiKit.divider(p))
        // 5. 权限管理
        card.addView(UiKit.actionRow(p, "权限管理", "定位 / 存储 / 相机 / 通知权限") {
            runCatching {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)))
            }
        })
        card.addView(UiKit.divider(p))
        // 6. Live Update 实时通知（实时活动 / 灵动岛样式开关）
        card.addView(UiKit.switchRow(
            p, "Live Update 实时通知",
            "开启后可使用实时活动 / 灵动岛样式通知",
            MoyunApp.prefs.islandEnabled
        ) { enabled ->
            MoyunApp.prefs.islandEnabled = enabled
        })
        card.addView(UiKit.divider(p))
        // 7. 后台保活（开关，真正启停保活服务）
        card.addView(UiKit.switchRow(
            p, "后台保活",
            "常驻前台服务，保证通知推送",
            MoyunApp.prefs.keepAlive
        ) { enabled ->
            MoyunApp.prefs.keepAlive = enabled
            if (enabled) {
                runCatching {
                    com.moyun.weather.dlam.notif.WeatherKeepAliveService.start(this@SettingsActivity)
                }
            } else {
                runCatching {
                    stopService(Intent(this@SettingsActivity,
                        com.moyun.weather.dlam.notif.WeatherKeepAliveService::class.java))
                }
            }
        })
        card.addView(UiKit.divider(p))
        // 7.5 隐藏后台入口（运行时将应用从"最近任务"列表排除）
        card.addView(UiKit.switchRow(
            p, "隐藏后台入口",
            "开启后从最近任务列表移除本应用入口",
            MoyunApp.prefs.hideFromRecents
        ) { enabled ->
            MoyunApp.prefs.hideFromRecents = enabled
            applyHideFromRecents(enabled)
        })
        card.addView(UiKit.divider(p))
        // 8. 保活权限设置
        card.addView(UiKit.actionRow(p, "保活权限设置", "电池优化 / 无障碍 / 通知权限") {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        })
        card.addView(UiKit.divider(p))
        // 9. 每日 7 点天气推送（开关，真正调度/取消闹钟）
        card.addView(UiKit.switchRow(
            p, "每日7点天气推送",
            "每天 7:00 推送当日天气",
            MoyunApp.prefs.dailyNotify
        ) { enabled ->
            MoyunApp.prefs.dailyNotify = enabled
            if (enabled) {
                runCatching {
                    com.moyun.weather.dlam.notif.DailyWeatherReceiver
                        .schedule(this@SettingsActivity)
                }
            } else {
                runCatching {
                    com.moyun.weather.dlam.notif.DailyWeatherReceiver
                        .cancel(this@SettingsActivity)
                }
            }
        })
        return card
    }

    private fun citySearchName(): String = when (MoyunApp.prefs.citySearchSource) {
        "qweather" -> "和风天气"
        "cma" -> "中国天气网"
        "caiyun" -> "彩云天气"
        "openmeteo" -> "Open-Meteo"
        "nominatim" -> "Nominatim"
        else -> "自动（多源聚合）"
    }

    private fun ttsSourceName(): String = when (MoyunApp.prefs.ttsModelSource) {
        "system" -> "仅系统 TTS"
        "offline" -> "仅离线语音"
        else -> "自动（系统优先+离线兜底）"
    }

    /** 单选项弹窗（key→显示名），选中后回调 key。 */
    private fun pickSource(
        title: String,
        options: List<Pair<String, String>>,
        current: String,
        onPick: (String) -> Unit
    ) {
        val labels = options.map { it.second }.toTypedArray()
        val checked = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setSingleChoiceItems(labels, checked) { d, which ->
                onPick(options[which].first)
                d.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }


    /** 主题/底栏/液态等需要重建主界面 */
    private fun restart() {
        startActivity(Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    /** 运行时将应用任务从最近任务列表排除 / 恢复 */
    private fun applyHideFromRecents(enabled: Boolean) {
        runCatching {
            val am = getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            am.appTasks.firstOrNull()?.setExcludeFromRecents(enabled)
            if (enabled) finishAndRemoveTask()
        }
    }

    private fun themeName(): String = when (MoyunApp.prefs.theme) {
        PrefsManager.THEME_NEBULA -> "星云"
        PrefsManager.THEME_FLOW -> "流光"
        PrefsManager.THEME_DAWN -> "晨曦"
        PrefsManager.THEME_DUSK -> "暮霭"
        else -> "墨韵"
    }

    private fun navStyleName(): String = when (MoyunApp.prefs.navStyle) {
        PrefsManager.NAV_STYLE_GLASS -> "液态玻璃"
        PrefsManager.NAV_STYLE_COMPACT -> "紧凑横条"
        PrefsManager.NAV_STYLE_ICON -> "极简图标"
        PrefsManager.NAV_STYLE_CAPSULE -> "果冻液态"
        else -> "浮动胶囊"
    }

    private fun navUiName(): String = when (MoyunApp.prefs.navUiMode) {
        PrefsManager.NAV_UI_DARK -> "深色玻璃（独立）"
        PrefsManager.NAV_UI_LIGHT -> "浅色玻璃（独立）"
        PrefsManager.NAV_UI_ACCENT -> "主题色实心（独立）"
        else -> "跟随全局主题"
    }

    private fun animStyleName(): String = when (WeatherAnimManager.currentStyle()) {
        WeatherAnimManager.STYLE_COLOROS -> "极光动画"
        WeatherAnimManager.STYLE_VIVO -> "暮色动画"
        WeatherAnimManager.STYLE_OPPO -> "云澜动画"
        WeatherAnimManager.STYLE_XIAOMI -> "晨曦动画"
        else -> "静态图标"
    }

    private fun currentProviderName(): String =
        DataSourceDialog.providerName(MoyunApp.prefs.providerId)

    private fun showThemeDialog() {
        val p = ThemeController.current()
        val names = arrayOf("墨韵", "星云", "流光", "晨曦", "暮霭", "朝霞")
        val keys = arrayOf(
            PrefsManager.THEME_CLASSIC, PrefsManager.THEME_NEBULA,
            PrefsManager.THEME_FLOW, PrefsManager.THEME_DAWN, PrefsManager.THEME_DUSK,
            PrefsManager.THEME_SUNRISE
        )
        val checked = keys.indexOf(MoyunApp.prefs.theme).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("界面主题")
            .setSingleChoiceItems(names, checked) { d, which ->
                // 主题联动：一次决定 5 主题 + 天气动画样式 + 小组件样式 + 动态背景
                MoyunApp.prefs.applyThemeLinked(keys[which])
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
                    // 实时刷新底栏（返回 MainActivity 即已生效）
                    com.moyun.weather.dlam.ui.nav.NavBarRefresh.notifyChange()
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
        val names = arrayOf("浮动胶囊", "紧凑横条", "极简图标", "液态玻璃", "果冻液态")
        val keys = arrayOf(
            PrefsManager.NAV_STYLE_PILL, PrefsManager.NAV_STYLE_COMPACT,
            PrefsManager.NAV_STYLE_ICON, PrefsManager.NAV_STYLE_GLASS,
            PrefsManager.NAV_STYLE_CAPSULE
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
        val names = arrayOf("静态图标", "极光动画（雨/雪/暴雨）", "暮色动画（晴/夜间/雾/霾/沙尘/台风）", "云澜动画", "晨曦动画")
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

    private fun widgetBgName(): String =
        if (MoyunApp.prefs.widgetCardMode == PrefsManager.WIGET_CARD_SKY)
            "历史动态天色" else "跟随主题（系统卡片）"

    /** 桌面组件双背景：历史动态天色 / 跟随主题（系统整卡），切换后立即重绘全部组件。 */
    private fun showWidgetStyleDialog() {
        val p = ThemeController.current()
        val names = arrayOf("历史动态天色", "跟随主题（系统卡片）")
        val modes = arrayOf(PrefsManager.WIGET_CARD_SKY, PrefsManager.WIGET_CARD_VENDOR)
        val checked = modes.indexOf(MoyunApp.prefs.widgetCardMode).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("桌面组件背景")
            .setSingleChoiceItems(names, checked) { d, which ->
                MoyunApp.prefs.widgetCardMode = modes[which]
                d.dismiss()
                runCatching {
                    com.moyun.weather.dlam.ui.widget.WidgetRefresher.refreshAll(this@SettingsActivity)
                }
                recreate()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                FrostedGlass.show(this, p)
            }
    }
}
