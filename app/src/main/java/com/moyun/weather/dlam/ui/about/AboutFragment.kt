package com.moyun.weather.dlam.ui.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.blankj.utilcode.util.AppUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.data.UpdateChecker
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.lab.ComposeLabActivity
import com.moyun.weather.dlam.ui.log.LogViewerActivity
import com.moyun.weather.dlam.ui.source.DataSourceDialog
import com.moyun.weather.dlam.ui.source.MapSourceDialog
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.weather.WeatherAnimManager
import com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.launch

class AboutFragment : Fragment() {

    /** 远程完整更新日志（Gitee MoYun-UpdateService），拉取成功后覆盖内置 */
    private var remoteChangelog: String? = null

    /** 公告列表（从Gitee拉取） */
    private var announcements: List<com.moyun.weather.dlam.data.UpdateChecker.Announcement> = emptyList()

    private val remoteChangelogUrl =
        "https://gitee.com/Xie-2010/MoYun-UpdateService/raw/master/changelog/moyun-weather.md"

    /** 当前使用的完整日志：远程优先，失败回退内置 raw */
    private fun fullChangelog(): String {
        remoteChangelog?.let { return it }
        return try {
            resources.openRawResource(R.raw.changelog)
                .bufferedReader(Charsets.UTF_8).use { r -> r.readText() }
        } catch (_: Exception) {
            "暂无更新日志"
        }
    }

    /** 仅最新一个版本的日志段（从第一个 `## v` 到第二个 `## v`） */
    private fun latestChangelog(): String {
        val all = fullChangelog()
        val lines = all.split("\n")
        val idx = ArrayList<Int>()
        for (i in lines.indices) {
            if (lines[i].trimStart().startsWith("## v") ||
                lines[i].trimStart().matches(Regex("^#*\\s*v?[0-9]+\\.[0-9].*"))
            ) {
                idx.add(i)
            }
        }
        if (idx.isEmpty()) return all
        val start = idx[0]
        val end = if (idx.size > 1) idx[1] else lines.size
        return lines.subList(start, end).joinToString("\n").trim()
    }

    /** 统一磨砂玻璃弹窗：背景模糊 + 单选按钮主题色 + 文字主题色 */
    private fun glassify(dialog: androidx.appcompat.app.AlertDialog?) {
        if (dialog == null) return
        val p = ThemeController.current()
        com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dialog.window, p)
        // 修复弹窗字体看不清：玻璃背景若为深色，Material 默认深色文字会"深字+深底"不可读。
        // 统一递归把弹窗内所有 TextView 按主题色着色（跟随全局主题，而非硬编码颜色）。
        try {
            fun color(view: android.view.View) {
                when (view) {
                    is android.widget.TextView -> view.setTextColor(p.textColor)
                    is android.view.ViewGroup ->
                        for (i in 0 until view.childCount) color(view.getChildAt(i))
                }
            }
            dialog.window?.decorView?.let { color(it) }
        } catch (_: Exception) {}
    }

    /** “全部日志”弹窗：完整滚动日志 */
    private fun showFullChangelog() {
        val p = ThemeController.current()
        val scroll = android.widget.ScrollView(requireContext()).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            // 去除右侧滚动条
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
        }
        val tv = UiKit.tv(fullChangelog(), 13f, p.textColor).apply {
            setPadding(UiKit.dp(18f), UiKit.dp(14f), UiKit.dp(18f), UiKit.dp(14f))
        }
        scroll.addView(tv)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("全部更新日志")
            .setView(scroll)
            .setPositiveButton("关闭", null)
            .create()
        dialog.show()
        // 弹窗窗口背景设为主题卡片色，避免 ColorOS 等白字主题下白字白底
        com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dialog.window, p)
    }

    /** "全部公告"弹窗：显示所有历史公告 */
    private fun showAllAnnouncements() {
        val p = ThemeController.current()
        val scroll = android.widget.ScrollView(requireContext()).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            // 去除右侧滚动条
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
        }
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(18f), UiKit.dp(14f), UiKit.dp(18f), UiKit.dp(14f))
        }
        if (announcements.isEmpty()) {
            container.addView(UiKit.tv("暂无公告", 13f, p.textColor))
        } else {
            announcements.forEach { ann ->
                container.addView(UiKit.tv("【${ann.date}】${ann.title}", 14f, p.textColor, bold = true).apply {
                    setPadding(0, UiKit.dp(8f), 0, UiKit.dp(2f))
                })
                container.addView(UiKit.tv(ann.content, 12f, p.textColor).apply {
                    setLineSpacing(UiKit.dp(2f).toFloat(), 1f)
                    setPadding(0, UiKit.dp(2f), 0, UiKit.dp(8f))
                })
                container.addView(UiKit.divider(p))
            }
        }
        scroll.addView(container)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("全部公告")
            .setView(scroll)
            .setPositiveButton("关闭", null)
            .create()
        dialog.show()
        com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dialog.window, p)
    }

    /** 开启保活时自动申请所需权限 */
    private fun requestKeepAlivePermissions() {
        val ctx = requireContext()
        // 1. 请求电池优化白名单
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                val pm = ctx.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                if (!pm.isIgnoringBatteryOptimizations(ctx.packageName)) {
                    val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    intent.data = android.net.Uri.parse("package:${ctx.packageName}")
                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(intent)
                }
            }
        } catch (_: Exception) {}
        // 2. 请求通知权限（Android 13+）
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                val nm = ctx.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                if (!nm.areNotificationsEnabled()) {
                    val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(intent)
                }
            }
        } catch (_: Exception) {}
    }

    /** 保活权限设置弹窗：引导用户开启电池优化、无障碍、通知权限 */
    private fun showKeepAlivePermissionDialog() {
        val p = ThemeController.current()
        val ctx = requireContext()
        val items = arrayOf(
            "电池优化白名单（避免被系统杀死）",
            "无障碍服务（增强保活，可选）",
            "通知权限（保证天气推送）",
            "自启动权限（厂商系统设置）"
        )
        MaterialAlertDialogBuilder(ctx)
            .setTitle("保活权限设置")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        // 电池优化
                        try {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                            intent.data = android.net.Uri.parse("package:${ctx.packageName}")
                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                    1 -> {
                        // 无障碍服务设置
                        try {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                    2 -> {
                        // 通知设置
                        try {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                    3 -> {
                        // 自启动设置（厂商）
                        try {
                            val intent = android.content.Intent()
                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            intent.action = "android.settings.APPLICATION_DETAILS_SETTINGS"
                            intent.data = android.net.Uri.fromParts("package", ctx.packageName, null)
                            ctx.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                }
            }
            .setPositiveButton("关闭", null)
            .create().apply {
                show()
                glassify(this)
            }
    }

    /** 城市搜索数据源名称 */
    private fun citySearchSourceName(): String = when (MoyunApp.prefs.citySearchSource) {
        "auto" -> "自动（多源聚合）"
        "cma" -> "中国天气网"
        "qweather" -> "和风天气"
        "caiyun" -> "彩云天气"
        "openmeteo" -> "Open-Meteo"
        "nominatim" -> "Nominatim"
        else -> "自动"
    }

    /** TTS模型源名称 */
    private fun ttsModelSourceName(): String = when (MoyunApp.prefs.ttsModelSource) {
        "auto" -> "自动（系统优先+离线兜底）"
        "offline" -> "仅离线TTS"
        "system" -> "仅系统TTS"
        else -> "自动"
    }

    /** 城市搜索数据源选择弹窗 */
    private fun showCitySearchSourceDialog() {
        val p = ThemeController.current()
        val options = listOf(
            "auto" to "自动（多源聚合，推荐）",
            "cma" to "中国天气网（中国气象台）",
            "qweather" to "和风天气",
            "caiyun" to "彩云天气",
            "openmeteo" to "Open-Meteo",
            "nominatim" to "Nominatim（POI/街道）"
        )
        val current = MoyunApp.prefs.citySearchSource
        val items = options.map { (_, label) -> label }.toTypedArray()
        val checked = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("城市搜索数据源")
            .setSingleChoiceItems(items, checked) { dialog, which ->
                MoyunApp.prefs.citySearchSource = options[which].first
                dialog.dismiss()
                view?.findViewById<LinearLayout>(R.id.content)?.let { build(it) }
            }
            .setPositiveButton("关闭", null)
            .create().apply {
                show()
                com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(window, p)
            }
    }

    /** TTS模型源选择弹窗 */
    private fun showTtsModelSourceDialog() {
        val p = ThemeController.current()
        val options = listOf(
            "auto" to "自动（系统优先，离线兜底）",
            "system" to "仅系统TTS",
            "offline" to "仅离线TTS（内置OPPO引擎）"
        )
        val current = MoyunApp.prefs.ttsModelSource
        val items = options.map { (_, label) -> label }.toTypedArray()
        val checked = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("TTS模型源")
            .setSingleChoiceItems(items, checked) { dialog, which ->
                MoyunApp.prefs.ttsModelSource = options[which].first
                dialog.dismiss()
                view?.findViewById<LinearLayout>(R.id.content)?.let { build(it) }
            }
            .setPositiveButton("关闭", null)
            .create().apply {
                show()
                com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(window, p)
            }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_about, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.background = ThemeController.pageBackground(ThemeController.current())
        val content = view.findViewById<LinearLayout>(R.id.content)
        com.moyun.weather.dlam.ui.ScreenUtils.constrainContent(content)
        content.post { build(content) }
    }

    private fun build(content: LinearLayout) {
        content.removeAllViews()
        val p = ThemeController.current()
        val prefs = MoyunApp.prefs

        // ---- 头部卡片（主题自适应渐变）----
        content.addView(buildHeaderCard(p))

        // ---- 基本信息 ----
        val infoCard = UiKit.card(p)
        infoCard.addView(badgeTitle(p, R.drawable.ic_bd_info, "基本信息"))
        infoCard.addView(UiKit.divider(p))
        infoCard.addView(infoRow(p, "应用名称", "墨云天气"))
        infoCard.addView(infoRow(p, "作者", "DLAM"))
        infoCard.addView(infoRow(p, "版本", "v${BuildConfig.VERSION_NAME}"))
        // AppUtils（AndroidUtilCode）读取真实内部版本号
        infoCard.addView(infoRow(p, "内部版本号", AppUtils.getAppVersionCode().toString()))
        content.addView(infoCard)

        // ---- 个性化设置 ----
        val persCard = UiKit.card(p)
        persCard.addView(badgeTitle(p, R.drawable.ic_bd_palette, "个性化设置"))
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "界面主题", themeName()) {
            AppLogger.logUserAction("关于页", "切换界面主题")
            showThemeDialog()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "悬浮底拦透明度", "${prefs.navAlpha}%") {
            showAlphaDialog()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "底栏样式", navStyleName()) {
            showNavStyleDialog()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "底拦UI配色", navUiName()) {
            showNavUiDialog()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "液态玻璃效果",
            if (prefs.liquidGlassEnabled) "已开启（动态模糊顶栏+底栏）" else "已关闭（传统底栏）") {
            AppLogger.logUserAction("关于页", "切换液态玻璃效果")
            prefs.liquidGlassEnabled = !prefs.liquidGlassEnabled
            activity?.recreate()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "天气动画样式", animStyleName()) {
            showAnimStyleDialog()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "大字模式",
            if (prefs.bigFont) "已开启" else "已关闭") {
            AppLogger.logUserAction("关于页", "切换大字模式")
            prefs.bigFont = !prefs.bigFont
            // 基类 BaseActivity.attachBaseContext 会按 fontScale 重建资源，
            // recreate 后所有页面整体放大；不再在已销毁视图上 post build（避免闪退）
            activity?.recreate()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "随天气动态背景",
            if (prefs.dynamicBg) "已开启（默认）" else "已关闭（主题背景）") {
            AppLogger.logUserAction("关于页", "切换动态背景")
            prefs.dynamicBg = !prefs.dynamicBg
            // 立即应用：同步背景视图可见性 + 窗口背景，再自动重建（无需手动关闭重开）
            com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder
                .setBackgroundEnabled(prefs.dynamicBg)
            activity?.recreate()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "背景风格", bgStyleName()) {
            showBgStyleDialog()
        })
        persCard.addView(UiKit.actionRow(p, "渲染引擎",
            if (prefs.useGLRenderer) "OpenGL ES（GPU加速）" else "Canvas（兼容模式）") {
            AppLogger.logUserAction("关于页", "切换渲染引擎")
            prefs.useGLRenderer = !prefs.useGLRenderer
            WeatherBackgroundHolder.setRenderer(prefs.useGLRenderer)
            activity?.recreate()
        })
        persCard.addView(UiKit.divider(p))
        // 卡片背景透明度调节
        val alphaRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(2f), UiKit.dp(8f), UiKit.dp(2f), UiKit.dp(4f))
        }
        val alphaLabel = UiKit.tv("卡片背景透明度：${prefs.cardAlpha}%", 14f, p.textColor)
        alphaRow.addView(alphaLabel)
        val alphaSeek = android.widget.SeekBar(requireContext()).apply {
            max = 100
            progress = prefs.cardAlpha
            setPadding(0, UiKit.dp(4f), 0, 0)
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: android.widget.SeekBar?, v: Int, fromUser: Boolean) {
                    prefs.cardAlpha = v
                    alphaLabel.text = "卡片背景透明度：${v}%"
                }
                override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {
                    content.post { build(content) }
                }
            })
        }
        alphaRow.addView(alphaSeek)
        persCard.addView(alphaRow)
        content.addView(persCard)

        // ---- 数据与服务 ----
        val svcCard = UiKit.card(p)
        svcCard.addView(badgeTitle(p, R.drawable.ic_bd_cloud, "数据与服务"))
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "数据源管理", currentProviderName()) {
            AppLogger.logUserAction("关于页", "打开数据源管理")
            DataSourceDialog.show(requireContext()) {
                (activity as? MainActivity)?.refreshWeather()
                content.post { build(content) }
            }
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "地图图源管理", "底图 / 雷达 / 卫星云图 / Key") {
            AppLogger.logUserAction("关于页", "打开地图图源管理")
            MapSourceDialog.show(requireContext())
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "城市搜索数据源", citySearchSourceName()) {
            AppLogger.logUserAction("关于页", "切换城市搜索数据源")
            showCitySearchSourceDialog()
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "TTS模型源", ttsModelSourceName()) {
            AppLogger.logUserAction("关于页", "切换TTS模型源")
            showTtsModelSourceDialog()
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "权限管理", "定位、通知权限") {
            AppLogger.logUserAction("关于页", "打开系统权限设置")
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", requireContext().packageName, null)
            }
            startActivity(intent)
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "Live Update 实时通知",
            "开启通知提升后可使用实时活动/灵动岛样式通知") {
            AppLogger.logUserAction("关于页", "打开Live Update通知提升设置")
            com.moyun.weather.dlam.notif.WeatherLiveUpdateService.openPromotionSettings(requireContext())
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "后台保活",
            if (prefs.keepAlive) "已开启（保证通知推送）" else "已关闭") {
            AppLogger.logUserAction("关于页", "切换后台保活")
            prefs.keepAlive = !prefs.keepAlive
            if (prefs.keepAlive) {
                com.moyun.weather.dlam.notif.WeatherKeepAliveService.start(requireContext())
                // 开启保活时申请所需权限
                requestKeepAlivePermissions()
            } else {
                com.moyun.weather.dlam.notif.WeatherKeepAliveService.stop(requireContext())
            }
            content.post { build(content) }
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "保活权限设置", "电池优化/无障碍/通知权限") {
            AppLogger.logUserAction("关于页", "打开保活权限设置")
            showKeepAlivePermissionDialog()
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "每日7点天气推送",
            if (prefs.dailyNotify) "已开启（早安天气播报）" else "已关闭") {
            AppLogger.logUserAction("关于页", "切换每日7点推送")
            prefs.dailyNotify = !prefs.dailyNotify
            com.moyun.weather.dlam.notif.DailyWeatherReceiver.schedule(requireContext())
            content.post { build(content) }
        })
        content.addView(svcCard)

        // ---- 更新日志：默认仅显示最新版，右上角“全部日志”查看完整 ----
        val changelogCard = UiKit.card(p)
        // 标题行：左标题 + 右“全部日志”按钮
        val titleRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(badgeTitle(p, R.drawable.ic_bd_history, "更新日志"))
        titleRow.addView(android.widget.Space(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        })
        val allBtn = UiKit.tv("全部日志", 13f, p.textColor, bold = true)
        allBtn.setOnClickListener {
            showFullChangelog()
        }
        titleRow.addView(allBtn)
        changelogCard.addView(titleRow)
        changelogCard.addView(UiKit.divider(p))
        changelogCard.addView(UiKit.tv(latestChangelog(), 12f, p.textColor).apply {
            setLineSpacing(UiKit.dp(2f).toFloat(), 1f)
            setPadding(UiKit.dp(4f), UiKit.dp(12f), UiKit.dp(4f), UiKit.dp(4f))
        })
        content.addView(changelogCard)
        // 异步从 Gitee MoYun-UpdateService 拉取最新日志，成功后刷新
        if (remoteChangelog == null) {
            lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val remote = com.moyun.weather.dlam.data.net.Http.get(remoteChangelogUrl)
                    if (remote.isNotBlank()) {
                        remoteChangelog = remote
                        content.post { build(content) }
                    }
                } catch (_: Exception) { }
            }
        }

        // ---- 公告内容：默认显示最新公告，点击"全部公告"查看全部 ----
        val announceCard = UiKit.card(p)
        val annTitleRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        annTitleRow.addView(badgeTitle(p, R.drawable.ic_bd_info, "公告内容"))
        annTitleRow.addView(android.widget.Space(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        })
        val allAnnBtn = UiKit.tv("全部公告", 13f, p.textColor, bold = true)
        allAnnBtn.setOnClickListener { showAllAnnouncements() }
        annTitleRow.addView(allAnnBtn)
        announceCard.addView(annTitleRow)
        announceCard.addView(UiKit.divider(p))
        // 显示最新公告
        val latestAnn = announcements.firstOrNull()
        if (latestAnn != null) {
            announceCard.addView(UiKit.tv("【${latestAnn.date}】${latestAnn.title}", 13f, p.textColor, bold = true).apply {
                setPadding(UiKit.dp(4f), UiKit.dp(10f), UiKit.dp(4f), UiKit.dp(2f))
            })
            announceCard.addView(UiKit.tv(latestAnn.content, 12f, p.textColor).apply {
                setLineSpacing(UiKit.dp(2f).toFloat(), 1f)
                setPadding(UiKit.dp(4f), UiKit.dp(4f), UiKit.dp(4f), UiKit.dp(8f))
            })
        } else {
            announceCard.addView(UiKit.tv("暂无公告", 12f, p.textColor).apply {
                setPadding(UiKit.dp(4f), UiKit.dp(12f), UiKit.dp(4f), UiKit.dp(12f))
            })
        }
        content.addView(announceCard)
        // 异步拉取公告
        if (announcements.isEmpty()) {
            lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val result = com.moyun.weather.dlam.data.UpdateChecker.check()
                    if (result.announcements.isNotEmpty()) {
                        announcements = result.announcements
                        content.post { build(content) }
                    }
                } catch (_: Exception) { }
            }
        }

        // ---- 下载渠道 ----
        val dlCard = UiKit.card(p)
        dlCard.addView(badgeTitle(p, R.drawable.ic_bd_cloud, "下载渠道"))
        dlCard.addView(UiKit.divider(p))
        // 先显示本地兜底链接，再异步从服务端拉取最新配置替换
        val dlLinksContainer = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        fun renderDownloadLinks(links: List<UpdateChecker.DownloadLink>) {
            dlLinksContainer.removeAllViews()
            links.forEachIndexed { idx, link ->
                val isGitee = link.label.contains("Gitee") || link.url.contains("gitee.com")
                val subtitle = when {
                    isGitee -> link.password?.let { "提取码: $it" } ?: "官方直链，实时同步最新版"
                    else -> link.password?.let { "提取码: $it · 备用下载源，更新可能延迟" } ?: "备用下载源，更新可能存在延迟"
                }
                dlLinksContainer.addView(badgeRow(p, R.drawable.ic_bd_cloud, link.label, subtitle) {
                    AppLogger.logUserAction("关于页", "打开下载渠道: ${link.label}")
                    link.password?.let { pwd ->
                        val cb = requireContext()
                            .getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("提取码", pwd))
                    }
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                    } catch (_: Exception) { }
                })
                if (idx < links.size - 1) dlLinksContainer.addView(UiKit.divider(p))
            }
        }
        renderDownloadLinks(UpdateChecker.LOCAL_DOWNLOAD_LINKS)
        dlCard.addView(dlLinksContainer)
        // 异步拉取服务端最新下载链接
        lifecycleScope.launch {
            try {
                val result = UpdateChecker.check()
                result.config?.downloadLinks?.takeIf { it.isNotEmpty() }?.let { links ->
                    renderDownloadLinks(links)
                }
            } catch (_: Exception) { }
        }
        content.addView(dlCard)

        // ---- 更新 / 日志 / 许可 ----
        val moreCard = UiKit.card(p)
        moreCard.addView(badgeRow(p, R.drawable.ic_warning, "紧急预警", "气象预警信号 · 地震速报 · 上岛推送") {
            AppLogger.logUserAction("关于页", "打开紧急预警")
            requestNotifPermissionIfNeeded()
            startActivity(Intent(requireContext(),
                com.moyun.weather.dlam.ui.alert.AlertListActivity::class.java))
        })
        moreCard.addView(UiKit.divider(p))
        moreCard.addView(badgeRow(p, R.drawable.ic_warning, "地震预警订阅", "墨迹风格：启用预警/悬浮窗/预警演示/自定义烈度") {
            AppLogger.logUserAction("关于页", "打开地震预警订阅")
            startActivity(Intent(requireContext(),
                com.moyun.weather.dlam.ui.earthquake.EarthquakeSubscribeActivity::class.java))
        })
        moreCard.addView(UiKit.divider(p))
        moreCard.addView(badgeRow(p, R.drawable.ic_bd_history, "检查更新") {
            checkUpdate()
        })
        moreCard.addView(UiKit.divider(p))
        moreCard.addView(badgeRow(p, R.drawable.ic_bd_log, "运行日志") {
            AppLogger.logUserAction("关于页", "打开运行日志")
            startActivity(Intent(requireContext(), LogViewerActivity::class.java))
        })
        moreCard.addView(UiKit.divider(p))
        moreCard.addView(badgeRow(p, R.drawable.ic_bd_sliders, "组件实验室") {
            AppLogger.logUserAction("关于页", "打开组件实验室")
            startActivity(Intent(requireContext(), ComposeLabActivity::class.java))
        })
        moreCard.addView(UiKit.divider(p))
        moreCard.addView(badgeRow(p, R.drawable.ic_bd_license, "开源许可") {
            showOssDialog()
        })
        content.addView(moreCard)

        content.addView(UiKit.tv(
            "墨云天气 MoYun Weather\n" +
                "一款纯净、可扩展的多源天气客户端\n" +
                "支持彩云 / 和风 / 墨迹 / 中国气象局 / 自定义服务\n" +
                "签名：MoYun By DLAM · By DLAM 2026",
            12f, p.subTextColor, gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(14f), 0, UiKit.dp(8f))
        })
    }

    /** LLPower 风格头部：蓝色渐变 + 图标 + 名称 + 版本胶囊 */
    private fun buildHeaderCard(p: Palette): LinearLayout {
        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // 主题自适应渐变：使用主题bgTop→bgBottom，与页面背景统一
            background = GradientDrawable(
                p.gradientOrientation,
                intArrayOf(p.bgTop, p.bgBottom)
            ).apply { cornerRadius = UiKit.dp(20f).toFloat() }
            setPadding(UiKit.dp(20f), UiKit.dp(22f), UiKit.dp(18f), UiKit.dp(22f))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = UiKit.dp(14f) }
        }

        // 主题自适应图标底
        val iconBox = LinearLayout(requireContext()).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(15f).toFloat()
                setColor(p.bigIconBg)
            }
        }
        iconBox.addView(ImageView(requireContext()).apply {
            setImageResource(R.mipmap.ic_launcher)
            setPadding(UiKit.dp(5f), UiKit.dp(5f), UiKit.dp(5f), UiKit.dp(5f))
        })
        card.addView(iconBox, LinearLayout.LayoutParams(UiKit.dp(60f), UiKit.dp(60f)))

        val texts = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(14f), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(UiKit.tv("墨云天气", 20f, p.textColor, bold = true))
        texts.addView(UiKit.tv("墨染天际，云知冷暖", 12f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(3f), 0, UiKit.dp(9f))
        })
        val chipRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        chipRow.addView(headerChip(p, "Version ${BuildConfig.VERSION_NAME}"))
        chipRow.addView(headerChip(p, "Release"), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = UiKit.dp(8f) })
        texts.addView(chipRow)
        card.addView(texts)
        return card
    }

    private fun headerChip(p: Palette, text: String): TextView = TextView(requireContext()).apply {
        this.text = text
        setTextColor(p.textColor)
        textSize = 11f
        background = GradientDrawable().apply {
            cornerRadius = UiKit.dp(999f).toFloat()
            setColor(p.chipColor)
        }
        setPadding(UiKit.dp(12f), UiKit.dp(5f), UiKit.dp(12f), UiKit.dp(5f))
    }

    /** 卡片标题行：圆形浅蓝图标徽章 + 粗体标题 */
    private fun badgeTitle(p: Palette, iconRes: Int, title: String): LinearLayout {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(2f), UiKit.dp(2f), UiKit.dp(2f), UiKit.dp(2f))
        }
        row.addView(ImageBadge(p, iconRes))
        row.addView(UiKit.tv(title, 16f, p.textColor, bold = true).apply {
            setPadding(UiKit.dp(11f), 0, 0, 0)
        })
        return row
    }

    /** 带头像徽章的可点击行 */
    private fun badgeRow(p: Palette, iconRes: Int, title: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            setPadding(UiKit.dp(2f), UiKit.dp(13f), UiKit.dp(2f), UiKit.dp(13f))
            setOnClickListener { onClick() }
        }
        row.addView(ImageBadge(p, iconRes, sizeDp = 38f, iconDp = 19f))
        row.addView(UiKit.tv(title, 15f, p.textColor).apply {
            setPadding(UiKit.dp(11f), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_chevron)
            setColorFilter(p.subTextColor)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(20f), UiKit.dp(20f))
        })
        return row
    }

    /** 带头像徽章和副标题的可点击行 */
    private fun badgeRow(
        p: Palette, iconRes: Int, title: String, subtitle: String, onClick: () -> Unit
    ): LinearLayout {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            setPadding(UiKit.dp(2f), UiKit.dp(13f), UiKit.dp(2f), UiKit.dp(13f))
            setOnClickListener { onClick() }
        }
        row.addView(ImageBadge(p, iconRes, sizeDp = 38f, iconDp = 19f))
        val textCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(11f), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(UiKit.tv(title, 15f, p.textColor))
        textCol.addView(UiKit.tv(subtitle, 12f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(2f), 0, 0)
        })
        row.addView(textCol)
        row.addView(ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_chevron)
            setColorFilter(p.subTextColor)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(20f), UiKit.dp(20f))
        })
        return row
    }

    /** 主题自适应圆形图标徽章 */
    private fun ImageBadge(p: Palette, iconRes: Int, sizeDp: Float = 34f, iconDp: Float = 18f): View {
        val size = UiKit.dp(sizeDp)
        val box = LinearLayout(requireContext()).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = sizeDp.dp() / 2
                setColor(p.bigIconBg)
            }
            layoutParams = LinearLayout.LayoutParams(size, size)
        }
        box.addView(ImageView(requireContext()).apply {
            setImageResource(iconRes)
            if (p.bigIconTint != null) setColorFilter(p.bigIconTint)
        }, LinearLayout.LayoutParams(UiKit.dp(iconDp), UiKit.dp(iconDp)))
        return box
    }

    private fun Float.dp(): Float =
        this * resources.displayMetrics.density

    private fun infoRow(p: Palette, label: String, value: String): LinearLayout {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(2f), UiKit.dp(13f), UiKit.dp(2f), UiKit.dp(13f))
        }
        row.addView(UiKit.tv(label, 14f, p.subTextColor).apply {
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(UiKit.tv(value, 14f, p.textColor))
        return row
    }

    private fun themeName() = when (MoyunApp.prefs.theme) {
        PrefsManager.THEME_NOTIF -> "实况通知"
        PrefsManager.THEME_BILIPAI -> "BiliPai 原生"
        PrefsManager.THEME_COLOROS -> "ColorOS 17（参考）"
        else -> "OPPO 天气"
    }

    private fun navUiName(): String = when (MoyunApp.prefs.navUiMode) {
        PrefsManager.NAV_UI_DARK -> "深色玻璃（独立）"
        PrefsManager.NAV_UI_LIGHT -> "浅色玻璃（独立）"
        PrefsManager.NAV_UI_ACCENT -> "主题色实心（独立）"
        else -> "跟随全局主题"
    }

    private fun bgStyleName(): String = when (MoyunApp.prefs.dynamicBgStyle) {
        "oppo" -> "OPPO 天气风格"
        "miui" -> "小米天气风格"
        else -> "经典风格"
    }

    private fun showBgStyleDialog() {
        val names = arrayOf(
            "经典风格（现有）",
            "OPPO 天气风格（鲜艳通透）",
            "小米天气风格（柔和写实）"
        )
        val keys = arrayOf("default", "oppo", "miui")
        val checked = keys.indexOf(MoyunApp.prefs.dynamicBgStyle).coerceAtLeast(0)
        val p = ThemeController.pagePalette()
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("背景风格")
            .setSingleChoiceItems(names, checked) { d, which ->
                MoyunApp.prefs.dynamicBgStyle = keys[which]
                d.dismiss()
                activity?.recreate()
            }
            .setPositiveButton("关闭", null)
            .create()
        com.moyun.weather.dlam.ui.theme.FrostedGlass.show(dialog, p)
    }

    private fun animStyleName(): String = when (WeatherAnimManager.currentStyle()) {
        WeatherAnimManager.STYLE_COLOROS -> "ColorOS 天气动画"
        WeatherAnimManager.STYLE_VIVO -> "vivo 天气动画"
        WeatherAnimManager.STYLE_OPPO -> "OPPO 天气动画"
        WeatherAnimManager.STYLE_XIAOMI -> "小米天气动画"
        else -> "静态图标"
    }

    private fun showAnimStyleDialog() {
        val names = arrayOf("静态图标", "ColorOS 天气动画（雨/雪/暴雨）", "vivo 天气动画（晴/夜间/雾/霾/沙尘/台风）", "OPPO 天气动画", "小米天气动画")
        val keys = arrayOf(
            WeatherAnimManager.STYLE_STATIC,
            WeatherAnimManager.STYLE_COLOROS,
            WeatherAnimManager.STYLE_VIVO,
            WeatherAnimManager.STYLE_OPPO,
            WeatherAnimManager.STYLE_XIAOMI
        )
        val checked = keys.indexOf(WeatherAnimManager.currentStyle()).coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("天气动画样式")
            .setSingleChoiceItems(names, checked) { d, which ->
                WeatherAnimManager.setStyle(keys[which])
                d.dismiss()
                (activity as? MainActivity)?.recreate()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                glassify(this)
            }
    }

    private fun showNavUiDialog() {
        val names = arrayOf("跟随全局主题", "深色玻璃（独立）", "浅色玻璃（独立）", "主题色实心（独立）")
        val keys = arrayOf(
            PrefsManager.NAV_UI_THEME, PrefsManager.NAV_UI_DARK,
            PrefsManager.NAV_UI_LIGHT, PrefsManager.NAV_UI_ACCENT
        )
        val checked = keys.indexOf(MoyunApp.prefs.navUiMode).coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("底拦UI配色（不跟随全局主题）")
            .setSingleChoiceItems(names, checked) { dialog, which ->
                MoyunApp.prefs.navUiMode = keys[which]
                dialog.dismiss()
                (activity as? MainActivity)?.restyle()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                glassify(this)
            }
    }

    private fun navStyleName(): String = when (MoyunApp.prefs.navStyle) {
        PrefsManager.NAV_STYLE_GLASS -> "液态玻璃"
        PrefsManager.NAV_STYLE_COMPACT -> "紧凑横条"
        PrefsManager.NAV_STYLE_ICON -> "极简图标"
        else -> "浮动胶囊"
    }

    private fun showNavStyleDialog() {
        // 底栏样式：浮动胶囊 / 紧凑横条 / 极简图标 / 液态玻璃
        val names = arrayOf("浮动胶囊", "紧凑横条", "极简图标", "液态玻璃")
        val keys = arrayOf(
            PrefsManager.NAV_STYLE_PILL,
            PrefsManager.NAV_STYLE_COMPACT,
            PrefsManager.NAV_STYLE_ICON,
            PrefsManager.NAV_STYLE_GLASS
        )
        val checked = keys.indexOf(MoyunApp.prefs.navStyle).coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("底栏样式")
            .setSingleChoiceItems(names, checked) { dialog, which ->
                MoyunApp.prefs.navStyle = keys[which]
                dialog.dismiss()
                (activity as? MainActivity)?.restyle()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                glassify(this)
            }
    }

    private fun currentProviderName(): String =
        DataSourceDialog.providerName(MoyunApp.prefs.providerId)

    private fun showThemeDialog() {
        val names = arrayOf("OPPO 天气（蓝白渐变）", "ColorOS 17（参考·#0066FF）", "实况通知（深色通知卡）", "BiliPai 原生（Material 粉）")
        val keys = arrayOf(
            PrefsManager.THEME_OPPO, PrefsManager.THEME_COLOROS,
            PrefsManager.THEME_NOTIF, PrefsManager.THEME_BILIPAI
        )
        val checked = keys.indexOf(MoyunApp.prefs.theme).coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("界面主题")
            .setSingleChoiceItems(names, checked) { dialog, which ->
                MoyunApp.prefs.theme = keys[which]
                dialog.dismiss()
                (activity as? MainActivity)?.restyle()
            }
            .setNegativeButton("取消", null)
            .create().apply {
                show()
                glassify(this)
            }
    }

    private fun showAlphaDialog() {
        val p = ThemeController.current()
        val prefs = MoyunApp.prefs
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(24f), UiKit.dp(16f), UiKit.dp(24f), 0)
        }
        val value = UiKit.tv("${prefs.navAlpha}%", 16f, p.textColor, bold = true,
            gravity = Gravity.CENTER)
        val seek = SeekBar(requireContext()).apply {
            max = 100
            progress = prefs.navAlpha
            setPadding(0, UiKit.dp(12f), 0, 0)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                value.text = "$progress%"
                prefs.navAlpha = progress
                (activity as? MainActivity)?.updateNavAlpha(progress)
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        box.addView(value)
        box.addView(seek)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("悬浮底拦透明度")
            .setView(box)
            .setPositiveButton("完成", null)
            .create().apply {
                show()
                glassify(this)
            }
    }

    /** Android 13+ 请求通知权限（上岛推送前提） */
    private fun requestNotifPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                requireContext(), android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 20260919)
            }
        }
    }

    private fun checkUpdate() {
        AppLogger.logUserAction("关于页", "检查更新")
        val loading = MaterialAlertDialogBuilder(requireContext())
            .setTitle("检查更新")
            .setMessage("正在检查更新，请稍候...")
            .setCancelable(false)
            .create().apply {
                show()
                glassify(this)
            }

        lifecycleScope.launch {
            val result = UpdateChecker.check()
            loading.dismiss()

            if (result.error != null) {
                // 网络失败
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("检查更新")
                    .setMessage(
                        "检查更新失败：${result.error}\n\n" +
                            "当前版本：v${BuildConfig.VERSION_NAME}\n" +
                            "请稍后重试，或在「下载渠道」中手动获取最新版本。"
                    )
                    .setPositiveButton("确定", null)
                    .create().apply {
                        show()
                        glassify(this)
                    }
                return@launch
            }

            val config = result.config
            if (result.hasUpdate && config != null) {
                // 有新版本
                val sb = StringBuilder()
                sb.append("发现新版本：v${config.versionName}\n")
                sb.append("当前版本：v${BuildConfig.VERSION_NAME}\n\n")
                sb.append(config.describe.ifBlank { config.changelog })
                sb.append("\n\n下载渠道：\n")
                config.downloadLinks.forEach { link ->
                    sb.append("• ${link.label}")
                    link.password?.let { sb.append("（提取码: $it）") }
                    sb.append("\n")
                }

                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("发现新版本")
                    .setMessage(sb.toString())
                    .setPositiveButton("前往下载") { _, _ ->
                        // 打开第一个下载链接
                        val firstLink = config.downloadLinks.firstOrNull()
                        firstLink?.let { link ->
                            link.password?.let { pwd ->
                                val cb = requireContext()
                                    .getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("提取码", pwd))
                            }
                            try {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                            } catch (_: Exception) { }
                        }
                    }
                    .setNegativeButton("稍后", null)
                    .create().apply {
                        show()
                        glassify(this)
                    }
            } else {
                // 已是最新
                val sb = StringBuilder()
                sb.append("当前版本：v${BuildConfig.VERSION_NAME}\n")
                sb.append("状态：已是最新版本\n\n")
                sb.append("墨云天气 MoYun Weather 为免费天气客户端，")
                sb.append("天气数据来自用户自行配置的服务提供商，")
                sb.append("数据版权归原服务商所有。\n\n")
                sb.append("UI 风格参考 OPPO 天气、实况通知及 BiliPai。")

                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("检查更新")
                    .setMessage(sb.toString())
                    .setPositiveButton("确定", null)
                    .create().apply {
                        show()
                        glassify(this)
                    }
            }
        }
    }

    private fun showOssDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("开源许可")
            .setMessage(
                "ACRA 5.13.1 · Apache 2.0\n" +
                    "XXPermissions 28.3 · Apache 2.0\n" +
                    "AndroidUtilCode 1.30.7 · Apache 2.0\n" +
                    "LitePal 3.2.3 · Apache 2.0\n" +
                    "MMKV 2.4.2 · BSD 3-Clause\n" +
                    "Net 3.7.0 · Apache 2.0\n" +
                    "OkHttp 4.12.0 · Apache 2.0\n" +
                    "Shapes 1.2.0 · Apache 2.0\n" +
                    "AndroidLiquidGlass / Backdrop 1.0.6 · Apache 2.0\n" +
                    "MaterialKolor 4.1.1 · MIT\n" +
                    "Material Components 1.13.0 · Apache 2.0\n" +
                    "AndroidX (core/appcompat/activity/compose) · Apache 2.0\n" +
                    "Jetpack Compose · Apache 2.0\n" +
                    "Kotlin Coroutines · Apache 2.0\n" +
                    "Gson · Apache 2.0\n\n" +
                    "天气数据版权归各服务商所有。\n" +
                    "BiliPai UI 风格灵感源自 github.com/jay3-yy/BiliPai"
            )
            .setPositiveButton("确定", null)
            .create().apply {
                show()
                glassify(this)
            }
    }
}
