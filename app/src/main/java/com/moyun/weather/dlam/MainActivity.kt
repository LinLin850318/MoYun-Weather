package com.moyun.weather.dlam

import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.notif.WeatherNotifier
import com.moyun.weather.dlam.ui.WeatherViewModel
import com.moyun.weather.dlam.ui.about.AboutFragment
import com.moyun.weather.dlam.ui.details.DetailsFragment
import com.moyun.weather.dlam.ui.features.FeaturesFragment
import com.moyun.weather.dlam.ui.nav.FloatingNavBar
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.weather.WeatherFragment
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private lateinit var navBar: FloatingNavBar
    private lateinit var viewModel: WeatherViewModel
    private val fragments = HashMap<Int, Fragment>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 预热系统 TTS，避免首次点「语音播报」无反应
        com.moyun.weather.dlam.data.WeatherSpeech.warmUp(this)
        val p = ThemeController.current()
        ThemeController.applySystemBars(this, p)

        val root = FrameLayout(this).apply {
            background = ThemeController.background(p)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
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

        viewModel = ViewModelProvider(this)[WeatherViewModel::class.java]

        citySig = currentCitySig()
        switchTo(0)
        if (savedInstanceState == null) {
            viewModel.refresh()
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
        val sig = currentCitySig()
        if (citySig.isNotEmpty() && sig != citySig) {
            viewModel.refresh()
        }
        citySig = sig
    }

    fun restyle() {
        recreate()
    }

    fun refreshWeather() = viewModel.refresh()

    fun updateNavAlpha(alphaPercent: Int) {
        navBar.applyStyle(ThemeController.current(), alphaPercent)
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
