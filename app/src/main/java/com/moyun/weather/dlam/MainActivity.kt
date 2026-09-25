package com.moyun.weather.dlam

import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.data.UpdateChecker
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.notif.WeatherNotifier
import com.moyun.weather.dlam.ui.WeatherViewModel
import com.moyun.weather.dlam.ui.about.AboutFragment
import com.moyun.weather.dlam.ui.details.DetailsFragment
import com.moyun.weather.dlam.ui.features.FeaturesFragment
import com.moyun.weather.dlam.ui.nav.FloatingNavBar
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground
import com.moyun.weather.dlam.ui.weather.GLWeatherView
import com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder
import com.moyun.weather.dlam.ui.weather.WeatherFragment
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private lateinit var navBar: FloatingNavBar
    private lateinit var viewModel: WeatherViewModel
    private val fragments = HashMap<Int, Fragment>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 预热系统 TTS，避免首次点「语音播报」无反应
        try {
            com.moyun.weather.dlam.data.WeatherSpeech.warmUp(this)
        } catch (_: Exception) {}
        // 启动时后台预下载离线TTS模型（从公开TTS模型仓库）
        try {
            kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                com.moyun.weather.dlam.tts.OfflineTtsManager.preloadModels(this@MainActivity)
            }
        } catch (_: Exception) {}

        // 启动时后台检查城市列表在线更新
        try {
            kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                com.moyun.weather.dlam.data.CityListManager.checkUpdate()
            }
        } catch (_: Exception) {}
        val p = ThemeController.current()
        ThemeController.applySystemBars(this, p)

        val root = FrameLayout(this).apply {
            // 动态背景开启时根背景透明，让全局DynamicWeatherBackground显示
            background = if (MoyunApp.prefs.dynamicBg) android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT) else ThemeController.background(p)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 全局随天气动态背景：优先OpenGL ES，初始化失败自动降级Canvas
        val useGL = MoyunApp.prefs.useGLRenderer && MoyunApp.prefs.dynamicBg && GLWeatherView.isSupported(this)
        var glBg: GLWeatherView? = null
        if (useGL) {
            try {
                glBg = GLWeatherView(this).apply {
                    id = R.id.globalDynamicBg
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    visibility = android.view.View.VISIBLE
                }
                root.addView(glBg)
                WeatherBackgroundHolder.glView = glBg
                WeatherBackgroundHolder.currentWeatherText?.let { glBg.setWeatherType(WeatherBackgroundHolder.currentWeatherType) }
            } catch (e: Exception) {
                // GL初始化失败，降级到Canvas
                glBg = null
                WeatherBackgroundHolder.glView = null
                MoyunApp.prefs.useGLRenderer = false
            }
        }

        // Canvas背景（GL不可用或用户选择Canvas时使用）
        val canvasBg = DynamicWeatherBackground(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            visibility = if (glBg == null && MoyunApp.prefs.dynamicBg) android.view.View.VISIBLE else android.view.View.GONE
        }
        root.addView(canvasBg)
        WeatherBackgroundHolder.canvasView = canvasBg
        WeatherBackgroundHolder.currentWeatherText?.let { canvasBg.setWeather(it) }
        if (glBg == null && MoyunApp.prefs.dynamicBg) canvasBg.start()

        val container = FrameLayout(this).apply {
            id = R.id.container
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        root.addView(container)

        navBar = FloatingNavBar(this).apply {
            id = R.id.navBar
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            ).apply {
                marginStart = UiKitDp(14f)
                marginEnd = UiKitDp(14f)
                bottomMargin = UiKitDp(16f)
            }
            layoutParams = lp
        }
        root.addView(navBar)
        setContentView(root)

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            (navBar.layoutParams as FrameLayout.LayoutParams).apply {
                bottomMargin = UiKitDp(14f) + bars.bottom
            }
            insets
        }

        // 启动前台保活服务 + 调度每日7点天气推送
        try {
            if (MoyunApp.prefs.keepAlive) {
                com.moyun.weather.dlam.notif.WeatherKeepAliveService.start(this)
            }
            com.moyun.weather.dlam.notif.DailyWeatherReceiver.schedule(this)
        } catch (_: Exception) {}

        viewModel = ViewModelProvider(this)[WeatherViewModel::class.java]

        citySig = currentCitySig()
        switchTo(0)
        if (savedInstanceState == null) {
            viewModel.refresh()
            // 启动时自动检测公告和更新（延迟1.5秒，避免与首屏加载竞争）
            lifecycleScope.launch {
                kotlinx.coroutines.delay(1500)
                checkStartupUpdates()
            }
        }

        navBar.applyStyle(p, MoyunApp.prefs.navAlpha)
        navBar.onTabSelected = { switchTo(it) }

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                if (state is WeatherViewModel.UiState.Success) {
                    val flags = MoyunApp.prefs.featureFlags()
                    if (flags.notification) {
                        WeatherNotifier.postWeather(this@MainActivity, state.data)
                        if (flags.alert && state.data.alerts.isNotEmpty()) {
                            WeatherNotifier.postAlerts(this@MainActivity, state.data)
                        }
                    }
                }
            }
        }
    }

    fun UiKitDp(v: Float): Int =
        (v * resources.displayMetrics.density).toInt()

    private var citySig = ""

    private fun currentCitySig(): String {
        val c = com.moyun.weather.dlam.data.CityManager
        return c.selectedIndex().toString() + ":" + c.cities().joinToString(";") { it.name }
    }

    override fun onResume() {
        super.onResume()
        try { WeatherBackgroundHolder.start() } catch (_: Exception) {}
        val sig = currentCitySig()
        if (citySig.isNotEmpty() && sig != citySig) {
            viewModel.refresh()
        }
        citySig = sig
    }

    override fun onPause() {
        super.onPause()
        try { WeatherBackgroundHolder.stop() } catch (_: Exception) {}
        // 清理长按加速
        pressRunnable?.let { pressHandler.removeCallbacks(it) }
        pressRunnable = null
        if (isPressAccelerating) {
            WeatherBackgroundHolder.setPressAccelerate(false)
            isPressAccelerating = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            pressRunnable?.let { pressHandler.removeCallbacks(it) }
            pressRunnable = null
            WeatherBackgroundHolder.glView = null
            WeatherBackgroundHolder.canvasView = null
        } catch (_: Exception) {}
    }

    /** 全局触摸拦截：长按1秒后触发背景加速+震动 */
    private val pressHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var pressRunnable: Runnable? = null
    private var isPressAccelerating = false

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        try {
            when (ev.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    pressRunnable = Runnable {
                        isPressAccelerating = true
                        WeatherBackgroundHolder.setPressAccelerate(true)
                        vibrateShort()
                    }
                    pressHandler.postDelayed(pressRunnable!!, 1000)
                }
                android.view.MotionEvent.ACTION_UP,
                android.view.MotionEvent.ACTION_CANCEL -> {
                    pressRunnable?.let { pressHandler.removeCallbacks(it) }
                    pressRunnable = null
                    if (isPressAccelerating) {
                        WeatherBackgroundHolder.setPressAccelerate(false)
                        isPressAccelerating = false
                    }
                }
            }
        } catch (_: Exception) {}
        return super.dispatchTouchEvent(ev)
    }

    fun restyle() {
        recreate()
    }

    fun refreshWeather() = viewModel.refresh()

    fun updateNavAlpha(alphaPercent: Int) {
        navBar.applyStyle(ThemeController.current(), alphaPercent)
    }

    private fun vibrateShort() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vm = getSystemService(VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                vm.defaultVibrator.vibrate(android.os.VibrationEffect.createOneShot(15, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    v.vibrate(android.os.VibrationEffect.createOneShot(15, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(15)
                }
            }
        } catch (_: Exception) {}
    }

    // ---- 启动公告与更新检测 ----

    private val dismissedAnnouncementsKey = "dismissed_announcement_ids"

    private fun getDismissedAnnouncements(): Set<String> {
        return getSharedPreferences("app_prefs", MODE_PRIVATE)
            .getStringSet(dismissedAnnouncementsKey, emptySet()) ?: emptySet()
    }

    private fun markAnnouncementDismissed(id: String) {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val current = getDismissedAnnouncements().toMutableSet()
        current.add(id)
        prefs.edit().putStringSet(dismissedAnnouncementsKey, current).apply()
    }

    private suspend fun checkStartupUpdates() {
        val result = UpdateChecker.check()
        val dismissed = getDismissedAnnouncements()

        // 只提示最新公告，旧公告不提示（自动标记为已读）
        val latestAnnouncement = result.announcements.firstOrNull()
        if (latestAnnouncement != null && latestAnnouncement.id !in dismissed) {
            // 标记旧公告为已读（除了最新的）
            result.announcements.drop(1).forEach { markAnnouncementDismissed(it.id) }
            showAnnouncementDialog(latestAnnouncement) {
                if (result.hasUpdate && result.config != null) {
                    showUpdateDialog(result.config)
                }
            }
        } else if (result.hasUpdate && result.config != null) {
            showUpdateDialog(result.config)
        }
    }

    /** 玻璃态公告弹窗：半透明浅蓝+大圆角+白色文字 */
    private fun showAnnouncementDialog(
        ann: UpdateChecker.Announcement,
        onDismiss: () -> Unit
    ) {
        val ctx = this
        val contentView = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKitDp(24f), UiKitDp(24f), UiKitDp(24f), UiKitDp(12f))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKitDp(28f).toFloat()
                setColor(0xE64A90D9.toInt())
                setStroke(UiKitDp(1f), 0x40FFFFFF.toInt())
            }
        }
        contentView.addView(TextView(ctx).apply {
            text = ann.title.ifBlank { "公告" }
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 20f
            paint.isFakeBoldText = true
        })
        if (ann.date.isNotBlank()) {
            contentView.addView(TextView(ctx).apply {
                text = ann.date
                setTextColor(0xCCFFFFFF.toInt())
                textSize = 12f
                setPadding(0, UiKitDp(6f), 0, 0)
            })
        }
        val contentTv = TextView(ctx).apply {
            text = ann.content
            setTextColor(0xF0FFFFFF.toInt())
            textSize = 14f
            setLineSpacing(UiKitDp(4f).toFloat(), 1.2f)
            setPadding(0, UiKitDp(14f), 0, UiKitDp(14f))
        }
        val scroll = ScrollView(ctx).apply { addView(contentTv) }
        contentView.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = UiKitDp(4f); bottomMargin = UiKitDp(4f) })

        val dialog = AlertDialog.Builder(ctx)
            .setView(contentView)
            .setCancelable(false)
            .create()
        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            addView(TextView(ctx).apply {
                text = "我知道了"
                setTextColor(0xFFFFFFFF.toInt())
                textSize = 16f
                paint.isFakeBoldText = true
                setPadding(UiKitDp(20f), UiKitDp(12f), UiKitDp(20f), UiKitDp(12f))
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = UiKitDp(20f).toFloat()
                    setColor(0x33FFFFFF.toInt())
                }
                setOnClickListener {
                    markAnnouncementDismissed(ann.id)
                    dialog.dismiss()
                    onDismiss()
                }
            })
        }
        contentView.addView(btnRow)
        dialog.show()
    }

    /** 玻璃态更新弹窗：半透明浅蓝+大圆角+白色文字，无图标 */
    private fun showUpdateDialog(config: UpdateChecker.UpdateConfig) {
        val ctx = this
        val contentView = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKitDp(24f), UiKitDp(24f), UiKitDp(24f), UiKitDp(12f))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKitDp(28f).toFloat()
                setColor(0xE64A90D9.toInt())
                setStroke(UiKitDp(1f), 0x40FFFFFF.toInt())
            }
        }
        contentView.addView(TextView(ctx).apply {
            text = "发现新版本 v${config.versionName}"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 20f
            paint.isFakeBoldText = true
        })
        val changelogTv = TextView(ctx).apply {
            text = config.changelog.ifBlank { config.describe }
            setTextColor(0xF0FFFFFF.toInt())
            textSize = 14f
            setLineSpacing(UiKitDp(4f).toFloat(), 1.2f)
            setPadding(0, UiKitDp(14f), 0, UiKitDp(14f))
        }
        val scroll = ScrollView(ctx).apply { addView(changelogTv) }
        contentView.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = UiKitDp(4f); bottomMargin = UiKitDp(4f) })

        val dialog = AlertDialog.Builder(ctx)
            .setView(contentView)
            .setCancelable(!config.force)
            .create()

        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        if (!config.force) {
            btnRow.addView(TextView(ctx).apply {
                text = "稍后"
                setTextColor(0xCCFFFFFF.toInt())
                textSize = 15f
                setPadding(UiKitDp(20f), UiKitDp(12f), UiKitDp(20f), UiKitDp(12f))
                setOnClickListener { dialog.dismiss() }
            })
        }
        btnRow.addView(TextView(ctx).apply {
            text = "立即更新"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 16f
            paint.isFakeBoldText = true
            setPadding(UiKitDp(20f), UiKitDp(12f), UiKitDp(20f), UiKitDp(12f))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKitDp(20f).toFloat()
                setColor(0x33FFFFFF.toInt())
            }
            setOnClickListener {
                val giteeUrl = UpdateChecker.giteeDirectUrl(config.versionName)
                startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(giteeUrl)))
                dialog.dismiss()
            }
        })
        contentView.addView(btnRow)
        dialog.show()
    }

    private val tabNames = arrayOf("天气", "详情", "功能", "关于")
    private var currentTab = -1

    /** 外部跳转回天气页（用于功能页AI助手入口等） */
    fun switchToWeather() { switchTo(0) }

    private fun switchTo(index: Int) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction()
        // 隐藏 FragmentManager 中的全部 Fragment（含 Activity 重建后系统恢复的实例），
        // 只隐藏本地 map 会导致重建后多个页面同时可见、内容重叠
        fm.fragments.forEach { tx.hide(it) }
        var frag = fragments[index] ?: fm.findFragmentByTag("tab$index")
        if (frag == null) {
            frag = when (index) {
                0 -> WeatherFragment()
                1 -> DetailsFragment()
                2 -> FeaturesFragment()
                else -> AboutFragment()
            }
            tx.add(R.id.container, frag, "tab$index")
        }
        fragments[index] = frag
        tx.show(frag)
        tx.commitAllowingStateLoss()
        navBar.select(index)
        if (currentTab != -1 && currentTab != index) {
            com.moyun.weather.dlam.util.AppLogger.logNavigation(
                tabNames.getOrElse(currentTab) { currentTab.toString() },
                tabNames.getOrElse(index) { index.toString() }
            )
        }
        currentTab = index
    }
}
