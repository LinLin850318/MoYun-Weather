package com.moyun.weather.dlam

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.activity.compose.setContent
import com.materialkolor.rememberDynamicColorScheme
import com.moyun.weather.dlam.ui.BaseActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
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
import com.moyun.weather.dlam.ui.glass.LiquidGlassHost
import com.moyun.weather.dlam.ui.glass.createGlassContentHost
import com.moyun.weather.dlam.ui.nav.FloatingNavBar
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground
import com.moyun.weather.dlam.ui.weather.GLWeatherView
import com.moyun.weather.dlam.ui.weather.NaturalWeatherBackground
import com.moyun.weather.dlam.ui.weather.OppoCoeBgView
import com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.weather.WeatherFxController
import com.moyun.weather.dlam.ui.weather.WeatherFragment
import com.moyun.weather.dlam.ui.weather.WeatherOverlayFxView
// `launch` 是 CoroutineScope 的扩展函数：`GlobalScope.launch` / `lifecycleScope.launch`
// 只限定了**接收者**，函数本身仍需这个导入，不能删。
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private lateinit var viewModel: WeatherViewModel
    private val fragments = HashMap<Int, Fragment>()

    /**
     * 外部请求切换到的 tab 索引；-1 表示无请求。
     *
     * 供 [switchToWeather] 等入口使用：底栏选中态由 Compose 侧持有，
     * Activity 只能通过这个信号请求同步，不能直接改 Compose 的 state。
     */
    private var glassTabRequest by mutableIntStateOf(-1)

    /** 页面容器（Compose AndroidView 复用，不能依赖 findViewById，因可能被移出视图树） */
    private var contentContainer: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 原生引擎自愈：若上次进程在引擎初始化后 15s 内死亡（多为 ROM 侧原生闪退），
        // 本次直接跳过该引擎并回退自研渲染，避免同一机型反复崩溃。
        runCatching {
            val p = com.moyun.weather.dlam.MoyunApp.prefs
            // 旧版把“15 秒内正常退出”误判成原生崩溃，置位后永久跳过 COE，
            // 结果流光一直落到自研大气层。这里清掉旧标记，恢复厂商引擎尝试；
            // 真正的运行期失败仍由 8 秒渲染看门狗回退。
            p.coePending = false
            p.coeDisabled = false
        }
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

        // Android 13+ 运行时请求通知权限（不请求则所有通知静默失败）
        ensureNotificationPermission()

        // 用户设置：隐藏后台入口（从最近任务列表排除应用任务）
        runCatching {
            if (MoyunApp.prefs.hideFromRecents) {
                val am = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
                am.appTasks.firstOrNull()?.setExcludeFromRecents(true)
            }
        }

        val p = ThemeController.current()
        ThemeController.applySystemBars(this, p)

        // Holder 是全局单例：Activity 重建（切换样式）后，先清掉上一实例按需创建的旧层引用，
        // 避免本实例未创建某层时仍误操作已销毁的旧 TextureView。
        WeatherBackgroundHolder.glView = null
        WeatherBackgroundHolder.naturalView = null
        WeatherBackgroundHolder.coeView = null

        // Canvas 背景（GL 不可用或用户选择 Canvas 时使用）。
        // 先声明为可空 var，供上面的 GL 致命错误回调引用（回调运行时机晚于本声明，安全）。
        var canvasBg: DynamicWeatherBackground? = null

        // 全局随天气动态背景：由 Aurora 极光融合渲染引擎统一决策后端（GL/Canvas/Natural），
        // GL 初始化失败自动降级 Canvas
        val useGL = MoyunApp.prefs.dynamicBg &&
            com.moyun.weather.dlam.engine.AuroraRenderer.selectBackend(
                glSupported = com.moyun.weather.dlam.engine.AuroraRenderer.glAvailable(this)
            ) == com.moyun.weather.dlam.engine.AuroraRenderer.Backend.GL
        var glBg: GLWeatherView? = null
        if (useGL) {
            try {
                glBg = GLWeatherView(this).apply {
                    id = R.id.globalDynamicBg
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    visibility = android.view.View.VISIBLE
                    // 夜间长按星空触发流星雨（仿 OPPO 天气）；白天不响应
                    setOnLongClickListener {
                        triggerMeteorShowerIfNight()
                        true
                    }
                    // 渲染期致命错误回调（在 GL 线程触发，Java 层可感知的异常路径）：
                    // GLWeatherView 已在 GL 线程 try/catch 并暂停渲染后回调至此。
                    // 必须切回主线程才能操作视图层级；逻辑上「永久降级」——
                    // 持久化标记避免下次启动再触发 GL（含原生 GPU fault 反复秒退），
                    // 并就地隐藏 GL 背景、显示并启动 Canvas 背景，保证当前进程不崩、画面不空。
                    onFatalRenderError = { _ ->
                        runOnUiThread {
                            android.util.Log.w("MainActivity", "GL 渲染致命错误，降级 Canvas")
                            MoyunApp.prefs.weatherGlBroken = true
                            MoyunApp.prefs.useGLRenderer = false
                            glBg?.visibility = android.view.View.GONE
                            WeatherBackgroundHolder.glView = null
                            canvasBg?.visibility = android.view.View.VISIBLE
                            if (MoyunApp.prefs.dynamicBg) canvasBg?.start()
                        }
                    }
                }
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
        canvasBg = DynamicWeatherBackground(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = if (glBg == null && MoyunApp.prefs.dynamicBg) android.view.View.VISIBLE else android.view.View.GONE
        }
        WeatherBackgroundHolder.canvasView = canvasBg
        WeatherBackgroundHolder.currentWeatherText?.let { canvasBg?.setWeather(it) }
        if (glBg == null && MoyunApp.prefs.dynamicBg) canvasBg?.start()

        // 自然天气背景：仅 natural 样式创建（切换样式会 recreate，未创建的层 Holder 字段为 null）
        val naturalBg: NaturalWeatherBackground? = if (MoyunApp.prefs.dynamicBg &&
            MoyunApp.prefs.dynamicBgStyle == "natural"
        ) {
            NaturalWeatherBackground(this).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                visibility = android.view.View.GONE
            }.also { nb ->
                WeatherBackgroundHolder.naturalView = nb
                WeatherBackgroundHolder.currentWeatherText?.let { nb.setWeather(it) }
            }
        } else null

        // 旧 shader 后备层（OppoEngineBgView）已移除：COE 不可用时统一回退 Canvas 全彩动态
        // 背景，链路更短、不再有一层永远 GONE 的视图。

        // v1.9.71 内核级重构：COE 原生引擎真渲染（weather.coz2 全量天气 prefab，
        // 流星雨/云/雨/雪/雾/冰雹/风沙/晚霞），coloros17 样式优先走此路径，
        // 旧 weathereffect shader 方案作为后备。
        // v2.9.0：厂商 COE 原生引擎不再受「动态背景样式」限制——六主题都要走厂商后端，
        // 流光/朝霞直接由 COE 的 weather.coz2 prefab 渲染；初始化失败时 Holder 自动回退。
        // 不再用准入判断直接拦截创建：先建出来，由引擎自己加载并在看门狗超时后回退。
        // 否则一旦某个 ROM 上反射/库判断偏保守，流光会直接没有 COE 视图可用。
        com.moyun.weather.dlam.ui.weather.VendorCoeSupport.isAvailable(this)
        val coeBg: OppoCoeBgView? = if (MoyunApp.prefs.dynamicBg) {
            OppoCoeBgView(this).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                visibility = android.view.View.GONE
            }.also { cb ->
                WeatherBackgroundHolder.coeView = cb
                cb.onFatal = { WeatherBackgroundHolder.fallbackFromCoe() }
                WeatherBackgroundHolder.currentWeatherText?.let {
                    cb.setWeather(it,
                        WeatherBackgroundHolder.sunriseText,
                        WeatherBackgroundHolder.sunsetText)
                }
            }
        } else null
        val mageBg: com.moyun.weather.dlam.render.MageWeatherBgView? = if (MoyunApp.prefs.dynamicBg) runCatching {
            com.moyun.weather.dlam.render.MageWeatherBgView(this).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                visibility = android.view.View.GONE
                onFatal = {
                    WeatherBackgroundHolder.vendorFailedFor("dawn")
                    WeatherBackgroundHolder.applyVisibility()
                }
            }
        }.getOrNull() else null
        WeatherBackgroundHolder.mageView = mageBg

        // v1.9.68：雨滴击打控件卡片的粒子覆盖层（叠加在 UI 之上，触摸穿透）
        val overlayFx = WeatherOverlayFxView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        WeatherBackgroundHolder.overlayFx = overlayFx
        // v2.6.0：卡片级雨滴层（雨丝经过卡片、落到卡片边缘时溅起水花与涟漪）
        val rainOverlay = com.moyun.weather.dlam.render.RainOverlayView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        WeatherBackgroundHolder.rainOverlay = rainOverlay
        // v1.9.68：天气振动 + 程序化天气音效（可选开启，默认关）
        WeatherBackgroundHolder.fxController = WeatherFxController(applicationContext)

        // v2.1.0：五主题专用渲染后端 —— 流光/晨曦走 GLES 天空+云 shader，暮霭走真实天气背景图。
        // 只创建视图挂到 Holder；显隐由 Holder.applyThemeBackend(themeKey) 按当前主题统一决策。
        val themeGL: com.moyun.weather.dlam.render.WeatherGLSurfaceView? = runCatching {
            com.moyun.weather.dlam.render.WeatherGLSurfaceView(this).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                visibility = android.view.View.GONE
            }
        }.getOrNull()
        val duskBg: com.moyun.weather.dlam.render.DuskBackgroundView? = runCatching {
            com.moyun.weather.dlam.render.DuskBackgroundView(this).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                visibility = android.view.View.GONE
            }
        }.getOrNull()
        // v2.2.0：经典 / 暮霭 实景动态背景（软件 Canvas 渲染，天然规避 FBO/GL 上下文失败）
        val meizuBg = com.moyun.weather.dlam.render.ScenicBackgroundView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            style = com.moyun.weather.dlam.render.ScenicBackgroundView.Style.MEIZU
            visibility = android.view.View.GONE
        }
        val meizuVideo = com.moyun.weather.dlam.render.VendorVideoBackgroundView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = android.view.View.GONE
        }
        val vivoBg = com.moyun.weather.dlam.render.ScenicBackgroundView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            style = com.moyun.weather.dlam.render.ScenicBackgroundView.Style.VIVO
            visibility = android.view.View.GONE
        }
        // v2.2.1：晨曦主题天气引擎（随包渲染资源 + 自研驱动）
        val xiaomiBg = com.moyun.weather.dlam.render.XiaomiCloudView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = android.view.View.GONE
        }
        // v2.10：HyperOS 天气 MGL 场景（随包附加 dex + 原生库；失败自动回退）
        val xiaomiMglBg = com.moyun.weather.dlam.render.XiaomiMglBgView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = android.view.View.GONE
            onFatal = {
                com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder.applyThemeBackend(
                    com.moyun.weather.dlam.MoyunApp.prefs.theme
                )
            }
            onStarted = {
                com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder.applyThemeBackend(
                    com.moyun.weather.dlam.MoyunApp.prefs.theme
                )
            }
        }
        // v2.5.4：星云主题自研背景（纯 Canvas，取代厂商 COE 星云场景）
        val nebulaBg = com.moyun.weather.dlam.render.NebulaBackgroundView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = android.view.View.GONE
        }
        // v2.7.0：六主题统一自研大气引擎（普通 View，无 Surface，无厂商依赖）
        val atmosphereBg = com.moyun.weather.dlam.render.SkyAtmosphereView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = android.view.View.GONE
        }
        WeatherBackgroundHolder.atmosphereView = atmosphereBg
        WeatherBackgroundHolder.weatherGLView = themeGL
        WeatherBackgroundHolder.duskBgView = duskBg
        WeatherBackgroundHolder.meizuBgView = meizuBg
        WeatherBackgroundHolder.meizuVideoView = meizuVideo
        WeatherBackgroundHolder.vivoBgView = vivoBg
        WeatherBackgroundHolder.xiaomiView = xiaomiBg
        WeatherBackgroundHolder.xiaomiMglView = xiaomiMglBg
        WeatherBackgroundHolder.nebulaView = nebulaBg
        // v2.3.0：晨曦原生渲染（自研 libhyper_opengl），失败回退 Canvas 引擎
        val nativeBg = com.moyun.weather.dlam.render.NativeWeatherSurfaceView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = android.view.View.GONE
            onUnavailable = {
                // 原生库缺失时不要永久标记 dawn 失败：让 showVendorFor 回退到厂商场景，
                // 而不是掉到自研大气层。
                com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder.applyThemeBackend(
                    com.moyun.weather.dlam.MoyunApp.prefs.theme
                )
            }
            onReady = {
                com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder.applyThemeBackend(
                    com.moyun.weather.dlam.MoyunApp.prefs.theme
                )
            }
        }
        WeatherBackgroundHolder.nativeView = nativeBg
        // v2.4.0：朝霞/晚霞体积光层（每主题独立配色，置于背景之上、内容之下）
        val sunriseGlow = com.moyun.weather.dlam.render.SunriseGlowView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = android.view.View.GONE
        }
        WeatherBackgroundHolder.sunriseGlow = sunriseGlow
        // 分享图背景：截取当前真实渲染的动态背景，而不是另画一层渐变
        com.moyun.weather.dlam.ui.share.BackgroundSnapshot.install {
            // 优先截当前真实后端；SurfaceView 抓帧失败时按主题回退到同主题的 Canvas/贴图后端，
            // 保证分享卡背景与主页看到的一致，而不是退回另画的渐变。
            var bmp = com.moyun.weather.dlam.ui.share.BackgroundSnapshot.captureView(
                WeatherBackgroundHolder.activeBackgroundView()
            )
            if (bmp == null) {
                bmp = runCatching {
                    val v = WeatherBackgroundHolder.atmosphereView
                    if (v != null && v.width > 0 && v.height > 0) v.snapBitmap(v.width, v.height) else null
                }.getOrNull()
            }
            if (bmp == null) {
                val theme = MoyunApp.prefs.theme
                val fallback = when (theme) {
                    "dawn" -> WeatherBackgroundHolder.xiaomiView ?: WeatherBackgroundHolder.weatherGLView
                    "dusk" -> WeatherBackgroundHolder.xiaomiView ?: WeatherBackgroundHolder.vivoBgView
                    "flow" -> WeatherBackgroundHolder.canvasView
                    "nebula" -> WeatherBackgroundHolder.xiaomiMglView ?: WeatherBackgroundHolder.nebulaView ?: WeatherBackgroundHolder.canvasView
                    else -> WeatherBackgroundHolder.meizuBgView ?: WeatherBackgroundHolder.canvasView
                }
                bmp = com.moyun.weather.dlam.ui.share.BackgroundSnapshot.captureView(fallback)
            }
            bmp
        }
        // 按当前主题启用对应后端（经典/星云沿用原有 COE/Canvas 路径）
        WeatherBackgroundHolder.applyThemeBackend(MoyunApp.prefs.theme)
        // 推送一次当前昼夜状态（由当前时间推算，保证 GL 天空色/暮霭 jpg 昼夜正确）
        runCatching {
            val cal = java.util.Calendar.getInstance()
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            WeatherBackgroundHolder.setDayNight(hour in 6..18)
        }
        WeatherBackgroundHolder.applyVisibility()

        val container = createGlassContentHost(this).apply {
            id = R.id.container
        }
        contentContainer = container

        // 解耦：液态玻璃总开关只控制【顶栏】玻璃；【底栏】玻璃由底栏样式 navStyle==glass 独立控制。
        // 二者任一开启即走 LiquidGlassHost（玻璃渲染/录制），否则回退传统 View 底栏。
        val liquidEnabled = MoyunApp.prefs.liquidGlassEnabled
        val glassNav = MoyunApp.prefs.navStyle == com.moyun.weather.dlam.data.PrefsManager.NAV_STYLE_GLASS
        val useGlassHost = liquidEnabled || glassNav
        val legacyNavBar = FloatingNavBar(this).apply {
            id = R.id.legacyNavBar
            onTabSelected = { switchTo(it) }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        legacyNavBar.applyStyle(p, MoyunApp.prefs.navAlpha)
        if (!useGlassHost) {
            // 传统模式：内容底部让出底栏高度（底栏约 68dp + 导航栏 inset 余量），避免被底栏遮挡
            container.setPadding(0, 0, 0, UiKitDp(76f))
        }

        // 底栏透明度的 Compose 镜像 + 统一刷新：滑块变化 → NavBarRefresh → 更新 state
        // （玻璃底栏实时重组）并重应用传统 View 底栏，无需重启。
        var navAlphaState by mutableIntStateOf(MoyunApp.prefs.navAlpha)
        val navRefreshAction: () -> Unit = {
            navAlphaState = MoyunApp.prefs.navAlpha
            legacyNavBar.applyStyle(
                com.moyun.weather.dlam.ui.theme.ThemeController.current(),
                MoyunApp.prefs.navAlpha
            )
        }
        com.moyun.weather.dlam.ui.nav.NavBarRefresh.register(navRefreshAction)

        // ---- 液态玻璃顶栏 + 底栏 ----
        // 把 View 体系的 container 通过 AndroidView 嵌进 Compose 绘制子树，
        // 这样 layerBackdrop 才能真正录到页面像素；玻璃组件写在录制层之外，
        // 是它的兄弟节点，绝不包含 container（否则玻璃会采样到自己 → 纯色块，坑 1）。
        //
        // 【重要】动态背景（GL/Canvas）也必须放进 Compose 树复用：
        // setContent 内部会 setContentView(ComposeView)，若背景还挂在旧的 root
        // FrameLayout 上会被整体移出视图树 → 动态背景永久不可见。
        setContent {
            var showBrandWelcome by remember {
                mutableStateOf(com.moyun.weather.dlam.ui.shouldPlayBrandWelcome(applicationContext))
            }
            val dark = resolveIsDarkTheme()
            // 与项目现有 material-kolor 动态取色保持一致（ComposeLabActivity 同款写法）。
            // isDark 跟随项目自己的主题判定，不各自读系统状态（坑 10）。
            // 物光引擎种子色（按天气提取）优先，否则用主题强调色
            val engineSeed = com.moyun.weather.dlam.oppo.MaterialEngineHelper.liveSeed
            val seed = if (engineSeed != 0) engineSeed else p.accentColor
            val scheme = rememberDynamicColorScheme(
                seedColor = androidx.compose.ui.graphics.Color(seed),
                isDark = dark
            )
            // 组件实验室：卡片圆角在 Compose 全局生效（连续曲率在显式调用 composeShape 处生效）
            val labRadius = with(MoyunApp.prefs) { if (shapeRadius > 0) shapeRadius else 18 }
            val labShape = androidx.compose.foundation.shape.RoundedCornerShape(labRadius.dp)
            val appShapes = androidx.compose.material3.Shapes(
                small = labShape, medium = labShape, large = labShape,
                extraSmall = labShape, extraLarge = labShape
            )
            Box(Modifier.fillMaxSize()) {
                if (useGlassHost) {
                    MaterialTheme(colorScheme = scheme, shapes = appShapes) {
                        LiquidGlassHost(
                            contentView = container,
                            isDarkTheme = dark,
                            onTabSelected = { switchTo(it) },
                            tabRequest = glassTabRequest,
                            // 顶栏模糊/液态玻璃顶栏已去除（随天气背景清晰透出），仅底栏保留可选玻璃样式
                            showGlassTopBar = false,
                            showGlassBottomBar = glassNav,
                            // 接入透明度滑块（Compose 镜像 state，拖动实时生效）
                            navAlpha = navAlphaState,
                            navUiMode = MoyunApp.prefs.navUiMode,
                            legacyNavBar = legacyNavBar,
                            // 修复：玻璃模式下把动态天气背景（GL/Canvas）放进录制层，
                            // 让 layerBackdrop 能真正采样到背景（顶栏/底栏玻璃实时反映天气背景），
                            // 同时背景对用户可见（图3 雾蒙效果）。
                            backgroundViews = listOfNotNull(atmosphereBg, glBg, canvasBg, naturalBg, coeBg, mageBg, themeGL, duskBg, meizuBg, meizuVideo, vivoBg, xiaomiBg, xiaomiMglBg, nebulaBg, nativeBg, sunriseGlow)
                        )
                    }
                    // v1.9.68：雨滴击打卡片粒子层（玻璃模式同样叠加在 UI 之上）
                    AndroidView(factory = { overlayFx }, modifier = Modifier.fillMaxSize())
                    // v2.6.0：卡片级雨滴与涟漪（星云/流光等主题同样可见）
                    AndroidView(factory = { rainOverlay }, modifier = Modifier.fillMaxSize())
                } else {
                    // 传统模式：统一大气引擎在最底，其余旧后端保留但始终 GONE
                    AndroidView(factory = { atmosphereBg }, modifier = Modifier.fillMaxSize())
                    if (glBg != null) {
                        AndroidView(factory = { glBg!! }, modifier = Modifier.fillMaxSize())
                    }
                    AndroidView(factory = { canvasBg!! }, modifier = Modifier.fillMaxSize())
                    naturalBg?.let { nb -> AndroidView(factory = { nb }, modifier = Modifier.fillMaxSize()) }
                    coeBg?.let { cb -> AndroidView(factory = { cb }, modifier = Modifier.fillMaxSize()) }
                    mageBg?.let { mb -> AndroidView(factory = { mb }, modifier = Modifier.fillMaxSize()) }
                    themeGL?.let { gl -> AndroidView(factory = { gl }, modifier = Modifier.fillMaxSize()) }
                    duskBg?.let { db -> AndroidView(factory = { db }, modifier = Modifier.fillMaxSize()) }
                    AndroidView(factory = { meizuBg }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { meizuVideo }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { vivoBg }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { xiaomiBg }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { xiaomiMglBg }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { nebulaBg }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { nativeBg }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { sunriseGlow }, modifier = Modifier.fillMaxSize())
                    AndroidView(factory = { container }, modifier = Modifier.fillMaxSize())
                    // v1.9.68：雨滴击打卡片粒子层（最顶层、透明、触摸穿透）
                    AndroidView(factory = { overlayFx }, modifier = Modifier.fillMaxSize())
                    // v2.6.0：卡片级雨滴与涟漪
                    AndroidView(factory = { rainOverlay }, modifier = Modifier.fillMaxSize())
                    AndroidView(
                        factory = { legacyNavBar },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .then(legacyNavPadding())
                    )
                }
                if (showBrandWelcome) {
                    com.moyun.weather.dlam.ui.BrandWelcomeVideo {
                        com.moyun.weather.dlam.ui.markBrandWelcomePlayed(applicationContext)
                        showBrandWelcome = false
                    }
                }
            }
        }

        // 启动前台保活服务 + 调度每日7点天气推送
        try {
            if (MoyunApp.prefs.keepAlive) {
                com.moyun.weather.dlam.notif.WeatherKeepAliveService.start(this)
            }
            com.moyun.weather.dlam.notif.DailyWeatherReceiver.schedule(this)
            // 跨端设备协同服务（手机/平板/手表/电视天气同步）
            startService(Intent(this,
                com.moyun.weather.dlam.oppo.CrossDeviceService::class.java))
        } catch (_: Exception) {}

        viewModel = ViewModelProvider(this)[WeatherViewModel::class.java]

        citySig = currentCitySig()
        if (savedInstanceState == null) {
            switchTo(0)
            viewModel.refresh()
            // 修复：首次启动时城市/定位可能尚未就绪，refresh 可能加载为空，
            // 导致"需要切到其他页再切回才显示天气"。这里延迟重试直至加载成功。
            lifecycleScope.launch {
                var attempts = 0
                while (attempts < 5) {
                    kotlinx.coroutines.delay(2000)
                    attempts++
                    val st = viewModel.state.value
                    if (st is WeatherViewModel.UiState.Success) break
                    if (st is WeatherViewModel.UiState.Error) {
                        // 错误态也重试，网络/城市恢复后自动成功
                    }
                    viewModel.refresh()
                }
            }
            // 启动时自动检测公告和更新（延迟1.5秒，避免与首屏加载竞争）
            lifecycleScope.launch {
                kotlinx.coroutines.delay(1500)
                checkStartupUpdates()
            }
        } else {
            // 进程被系统杀死后恢复：FragmentManager 会自动恢复 tab 容器内的 fragment。
            // 此处若再手动 switchTo(0) 添加同 tag fragment，会与恢复的实例冲突，
            // 在 onStart 恢复阶段抛 "No view found for id container" 崩溃。
            // 仅同步底栏选中态到已恢复的可见 fragment。
            val restoredTab = supportFragmentManager.fragments
                .firstOrNull { !it.isHidden }
                ?.tag?.removePrefix("tab")?.toIntOrNull()
                ?: 0
            glassTabRequest = restoredTab
            // 修复：进程恢复后 WeatherViewModel 重建为初始 Loading，
            // 若不刷新则天气主页/详情一直停留在"正在加载"或空白。
            // 这里主动触发一次数据加载（幂等，成功前保持 Loading 并渲染）。
            viewModel.refresh()
        }

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                if (state is WeatherViewModel.UiState.Success) {
                    val flags = MoyunApp.prefs.featureFlags()
                    // 物光引擎：按当前天气提取种子色并驱动动态取色
                    try {
                        state.data.now?.text?.let {
                            com.moyun.weather.dlam.oppo.MaterialEngineHelper
                                .applyTheme(this@MainActivity, it)
                        }
                    } catch (_: Exception) {}
                    if (flags.notification) {
                        WeatherNotifier.postWeather(this@MainActivity, state.data)
                        if (flags.alert && state.data.alerts.isNotEmpty()) {
                            WeatherNotifier.postAlerts(this@MainActivity, state.data)
                        }
                        com.moyun.weather.dlam.notif.WeatherChangeDetector
                            .detect(this@MainActivity, state.data)
                    }
                }
            }
        }
    }

    fun UiKitDp(v: Float): Int =
        (v * resources.displayMetrics.density).toInt()

    private var citySig = ""

    /** 请求通知权限（Android 13+）。被拒绝后每次启动仍会尝试，直到用户选择"不再询问"。 */
    private fun ensureNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        try {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
        } catch (_: Exception) {}
    }

    private fun currentCitySig(): String {
        val c = com.moyun.weather.dlam.data.CityManager
        return c.selectedIndex().toString() + ":" + c.cities().joinToString(";") { it.name }
    }

    override fun onResume() {
        super.onResume()
        try { WeatherBackgroundHolder.resume() } catch (_: Exception) {}
        val sig = currentCitySig()
        if (citySig.isNotEmpty() && sig != citySig) {
            viewModel.refresh()
        }
        citySig = sig
        // v2.9.1：打开 APP 立即强制刷新一次小组件数据（后台每 30 分钟兜底），
        // 避免桌面组件停在几小时前的快照。服务不可用时静默，不影响主页。
        runCatching {
            startService(android.content.Intent(this,
                com.moyun.weather.dlam.ui.widget.WidgetUpdateService::class.java))
        }
        runCatching {
            com.moyun.weather.dlam.ui.widget.WidgetRefresher.schedule(this)
        }
    }

    override fun onPause() {
        super.onPause()
        try { WeatherBackgroundHolder.pause() } catch (_: Exception) {}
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
                    pressDownX = ev.rawX
                    pressDownY = ev.rawY
                    pressRunnable = Runnable {
                        isPressAccelerating = true
                        WeatherBackgroundHolder.setPressAccelerate(true)
                        vibrateShort()
                    }
                    // 0.55s 触发：比原来的 1s 更跟手，长按加速更明显
                    pressHandler.postDelayed(pressRunnable!!, 550)
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    // 滑动列表/卡片时取消加速，避免"一滑就加速"的误触
                    val dx = kotlin.math.abs(ev.rawX - pressDownX)
                    val dy = kotlin.math.abs(ev.rawY - pressDownY)
                    if ((dx > UiKit.dp(14f) || dy > UiKit.dp(14f)) && !isPressAccelerating) {
                        pressRunnable?.let { pressHandler.removeCallbacks(it) }
                        pressRunnable = null
                    }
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

    private var pressDownX = 0f
    private var pressDownY = 0f

    fun restyle() {
        recreate()
    }

    fun refreshWeather() = viewModel.refresh()

    fun updateNavAlpha(alphaPercent: Int) {
        // 走统一刷新通道：更新 Compose 镜像 state（玻璃底栏实时重组）并重应用传统 View 底栏。
        com.moyun.weather.dlam.ui.nav.NavBarRefresh.notifyChange()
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

    /** 公告弹窗：主题自适应卡片样式，无白边 */
    private fun showAnnouncementDialog(
        ann: UpdateChecker.Announcement,
        onDismiss: () -> Unit
    ) {
        val ctx = this
        val p = ThemeController.current()
        val scroll = ScrollView(ctx).apply { setBackgroundColor(android.graphics.Color.TRANSPARENT) }
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKitDp(18f), UiKitDp(14f), UiKitDp(18f), UiKitDp(14f))
        }
        if (ann.date.isNotBlank()) {
            container.addView(TextView(ctx).apply {
                text = ann.date
                setTextColor(p.subTextColor)
                textSize = 12f
                setPadding(0, 0, 0, UiKitDp(6f))
            })
        }
        container.addView(TextView(ctx).apply {
            text = ann.content
            setTextColor(p.textColor)
            textSize = 14f
            setLineSpacing(UiKitDp(4f).toFloat(), 1.2f)
        })
        scroll.addView(container)
        val dialog = MaterialAlertDialogBuilder(ctx)
            .setTitle(ann.title.ifBlank { "公告" })
            .setView(scroll)
            .setPositiveButton("我知道了") { _, _ ->
                markAnnouncementDismissed(ann.id)
                onDismiss()
            }
            .setCancelable(false)
            .create()
        dialog.show()
        com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dialog.window, p)
    }

    /** 更新弹窗：主题自适应卡片样式，无白边 */
    private fun showUpdateDialog(config: UpdateChecker.UpdateConfig) {
        val ctx = this
        val p = ThemeController.current()
        val scroll = ScrollView(ctx).apply { setBackgroundColor(android.graphics.Color.TRANSPARENT) }
        val tv = TextView(ctx).apply {
            text = config.changelog.ifBlank { config.describe }
            setTextColor(p.textColor)
            textSize = 14f
            setLineSpacing(UiKitDp(4f).toFloat(), 1.2f)
            setPadding(UiKitDp(18f), UiKitDp(14f), UiKitDp(18f), UiKitDp(14f))
        }
        scroll.addView(tv)
        val builder = MaterialAlertDialogBuilder(ctx)
            .setTitle("发现新版本 v${config.versionName}")
            .setView(scroll)
            .setPositiveButton("立即更新") { _, _ ->
                // 必须使用服务端清单里的真实下载地址；旧实现按 versionName 自行拼
                // MoYun-Releases 的 -signedRelease.apk，实际附件不存在，必然下载失败。
                val link = config.downloadLinks.firstOrNull { it.url.contains("gitee.com") }
                    ?: config.downloadLinks.firstOrNull()
                val url = link?.url?.takeIf { it.isNotBlank() }
                    ?: config.downloadUrl.takeIf { it.isNotBlank() }
                    ?: UpdateChecker.giteeDirectUrl(config.versionName)
                if (url.contains("gitee.com")) {
                    startInAppUpdate(ctx, url, config.versionName, config.sha256)
                } else {
                    runCatching {
                        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                    }
                }
            }
        if (!config.force) {
            builder.setNegativeButton("稍后", null)
        }
        val dialog = builder.setCancelable(!config.force).create()
        dialog.show()
        com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dialog.window, p)
    }

    /** 应用内直链下载更新：显示进度，完成后自动唤起安装（不跳浏览器） */
    private fun startInAppUpdate(
        ctx: android.content.Context,
        url: String,
        versionName: String,
        expectedSha256: String? = null
    ) {
        val p = ThemeController.current()
        val progressTextView = TextView(ctx).apply {
            text = "正在下载更新包…"
            setTextColor(p.textColor)
            textSize = 14f
            setPadding(UiKitDp(18f), UiKitDp(16f), UiKitDp(18f), UiKitDp(16f))
        }
        val progressBar = android.widget.ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            setPadding(UiKitDp(18f), 0, UiKitDp(18f), UiKitDp(18f))
        }
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            addView(progressTextView)
            addView(progressBar)
        }
        val dlg = MaterialAlertDialogBuilder(ctx)
            .setTitle("应用内更新")
            .setView(container)
            .setCancelable(false)
            .setNegativeButton("后台下载") { _, _ -> }
            .create()
        dlg.show()
        com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dlg.window, p)

        lifecycleScope.launch {
            val ok = com.moyun.weather.dlam.data.InAppDownloader.download(
                ctx, url, versionName, expectedSha256
            ) { state ->
                when (state) {
                    is com.moyun.weather.dlam.data.InAppDownloader.State.Progress -> {
                        runOnUiThread {
                            progressBar.isIndeterminate = false
                            progressBar.progress = state.percent
                            progressTextView.text = "正在下载更新包… ${state.percent}%"
                        }
                    }
                    is com.moyun.weather.dlam.data.InAppDownloader.State.Completed -> {
                        runOnUiThread {
                            progressTextView.text = "下载完成，正在唤起安装…"
                        }
                    }
                    is com.moyun.weather.dlam.data.InAppDownloader.State.Failed -> {
                        runOnUiThread {
                            progressTextView.text = "下载失败：${state.reason}\n可到「关于→下载渠道」手动获取。"
                        }
                    }
                    else -> {}
                }
            }
            runOnUiThread {
                if (ok) dlg.dismiss()
            }
        }
    }

    private val tabNames = arrayOf("天气", "详情", "功能", "关于")
    private var currentTab = -1

    /** 外部跳转回天气页（用于功能页AI助手入口等） */
    fun switchToWeather() { switchTo(0) }

    /**
     * 项目自己的深色主题判定。
     *
     * 液态玻璃的取色/淡化曲线依赖它（坑 10）。这里以**主题调色板**为准而不是系统
     * `uiMode`，因为墨云有「通知深色 / 浅色 / ColorOS」等**应用内独立主题**，
     * 与系统日夜模式可以不一致；若用 `isSystemInDarkTheme()`，
     * 应用内切到深色主题时玻璃仍按浅色取色，指示器会在深色底上变成一块灰斑。
     */
    private fun resolveIsDarkTheme(): Boolean {
        // 【优先按「真实背景」判断】动态天气背景（GL / Canvas）是全局绘制在页面最底层的，
        // 它的明暗由「天气类型 + 时段」决定，与主题调色板无关。
        // 旧实现只看 ThemeController.bgTop：在「浅色主题 + 夜间/阴雨天空」这类组合下
        // 会把深色天空误判成浅色，于是底栏取浅色玻璃 → 在深色天空上是一块突兀的浅灰板
        // （用户反馈「底栏颜色不对」）。
        if (MoyunApp.prefs.dynamicBg) {
            WeatherBackgroundHolder.currentSkyTopColor()?.let { sky ->
                return androidx.core.graphics.ColorUtils.calculateLuminance(sky) < 0.5
            }
        }
        val bg = ThemeController.current().bgTop
        val luminance = androidx.core.graphics.ColorUtils.calculateLuminance(bg)
        return luminance < 0.5
    }

    private fun switchTo(index: Int, attempt: Int = 0) {
        val fm = supportFragmentManager
        // 修复：容器被 Compose AndroidView 复用，可能短暂不在视图树中。
        // 此时直接执行事务会失败（页面打不开），但**更不能静默丢弃**：
        // 底栏点击时 Compose 已经把指示器乐观地移到了新位置，如果这里 return 掉，
        // 就会出现「指示器移了、页面没换」的错位（用户反馈「点击不会切换」）。
        // 因此改成有上限的延迟重试，容器一挂载就立刻补上切换；超时仍失败时再回退指示器。
        val container = contentContainer ?: findViewById<View>(R.id.container)
        if (container == null || !container.isAttachedToWindow) {
            if (attempt < 20) {
                android.os.Handler(android.os.Looper.getMainLooper())
                    .postDelayed({ switchTo(index, attempt + 1) }, 50L)
            } else {
                // 彻底失败：把指示器拉回真实页面，避免长期错位。
                glassTabRequest = currentTab
            }
            return
        }
        val tx = fm.beginTransaction()
        // 隐藏 FragmentManager 中的全部 Fragment（含 Activity 重建后系统恢复的实例），
        // 只隐藏本地 map 会导致重建后多个页面同时可见、内容重叠
        fm.fragments.forEach { tx.hide(it) }
        var frag = fragments[index] ?: fm.findFragmentByTag("tab$index")
        // 若缓存的 fragment 已被系统移除/销毁，则重建，避免 show 已 detached 实例导致页面打不开
        if (frag != null && (frag.isRemoving || frag.isDetached)) {
            frag = null
        }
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
        // 底栏选中态由 Compose 侧持有；这里只发请求信号，由 LaunchedEffect 消费。
        glassTabRequest = index
        if (currentTab != -1 && currentTab != index) {
            com.moyun.weather.dlam.util.AppLogger.logNavigation(
                tabNames.getOrElse(currentTab) { currentTab.toString() },
                tabNames.getOrElse(index) { index.toString() }
            )
        }
        currentTab = index
    }
}

/**
 * 传统 View 底栏（非玻璃 host）的悬浮边距：让「浮动胶囊 / 极简图标」真正浮起
 * （左右、底部留白，圆角不被屏幕裁切）；紧凑横条通栏、仅让出导航栏 inset。
 */
@androidx.compose.runtime.Composable
private fun legacyNavPadding(): Modifier {
    val bi = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return when (MoyunApp.prefs.navStyle) {
        com.moyun.weather.dlam.data.PrefsManager.NAV_STYLE_COMPACT ->
            Modifier.padding(bottom = bi)
        com.moyun.weather.dlam.data.PrefsManager.NAV_STYLE_ICON ->
            Modifier.padding(horizontal = 20.dp).padding(bottom = bi + 14.dp)
        com.moyun.weather.dlam.data.PrefsManager.NAV_STYLE_CAPSULE ->
            Modifier.padding(horizontal = 28.dp).padding(bottom = bi + 16.dp)
        else ->
            Modifier.padding(horizontal = 16.dp).padding(bottom = bi + 14.dp)
    }
}
