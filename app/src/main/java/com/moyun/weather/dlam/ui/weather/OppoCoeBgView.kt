package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Surface
import android.view.TextureView
import com.oplus.vfxsdk.naive.COEEngine
import com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
import com.oplus.vfxsdk.naive.coe.engine.Event.Event
import com.oplus.vfxsdk.naive.coe.engine.Event.EventCenter
import com.oplus.vfxsdk.naive.coe.engine.NativeObject
import com.oplus.vfxsdk.naive.coe.model.COEOptions
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * ColorOS 风格动态天气背景 —— 原生 COE 引擎真渲染。
 *
 * 渲染链：TextureView(Surface) → [COEEngine] native 引擎 → 加载 weather.coz2
 * （MainScene + 天气 prefab + 粒子/材质/shader + Lua 天气状态机）。
 *
 * 天气切换：向全局 [EventCenter] 发送 type=20001(ANIM_SCENE) 事件，
 * args[0] 为 "{天气编号}_{时段编号}_{过渡状态}"，Lua 侧匹配 prefab 并交叉淡入淡出。
 * 昼夜由日出日落时间决定（白天 _2 / 夜间 _6，覆盖全部天气 prefab，避免缺资源白屏）。
 *
 * 健壮性（不依赖抛异常）：
 *  - 初始化 / 资源异常 → 立即降级；
 *  - 【渲染看门狗】start + 绑定 Surface 后，若在 [WATCHDOG_MS] 内没有收到 onRenderStart，
 *    且引擎也未处于 isPlaying，说明 native 运行期黑屏（初始化返回成功但画面不出），
 *    主动降级到 Canvas 全彩动态背景，绝不把黑屏留给用户。
 */
class OppoCoeBgView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : TextureView(context, attrs), TextureView.SurfaceTextureListener {

    companion object {
        private const val TAG = "MoYunCoe"
        private const val ASSET_COZ2 = "weather.coz2"
        private const val COE_CACHE_DIR = "moyun_coe_weather"
        private const val COE_VERSION = 1
        private const val EVT_ANIM_SCENE = 20001
        private const val EVT_BACKGROUND = 40000
        private const val ANIM_FADE = "0"      // 过渡动画
        private const val ANIM_CUT = "1"       // 一帧切
        private const val WATCHDOG_MS = 18000L // 首次编译 shader 可能较慢，避免误判回退

        /** 引擎全局单例，跨页面复用，避免反复初始化 native 引擎 */
        @Volatile private var engine: COEEngine? = null
        @Volatile private var engineReady = false
        @Volatile private var initInFlight = false

        /** 墨云天气 → COE 天气编号（与天气 prefab 第一段一致） */
        fun coeWeatherCode(t: DynamicWeatherBackground.WeatherType): Int = when (t) {
            DynamicWeatherBackground.WeatherType.SUNNY -> 1
            DynamicWeatherBackground.WeatherType.CLOUDY -> 56
            DynamicWeatherBackground.WeatherType.OVERCAST -> 5
            DynamicWeatherBackground.WeatherType.RAIN -> 7
            DynamicWeatherBackground.WeatherType.SNOW -> 11
            DynamicWeatherBackground.WeatherType.THUNDER -> 21
            DynamicWeatherBackground.WeatherType.FOG -> 17
            DynamicWeatherBackground.WeatherType.HAZE -> 15
            DynamicWeatherBackground.WeatherType.WIND -> 19
            DynamicWeatherBackground.WeatherType.SAND -> 14
            DynamicWeatherBackground.WeatherType.HAIL -> 2
            DynamicWeatherBackground.WeatherType.SLEET -> 16
            DynamicWeatherBackground.WeatherType.SMOKE -> 15
        }

        /** 按小时与日出日落判定 prefab 时段：白天统一 _2(noon)，夜间 _6(night)。 */
        fun timeSegment(nowMinutes: Int, sunriseMin: Int, sunsetMin: Int): Int {
            val sr = if (sunriseMin >= 0) sunriseMin else 6 * 60
            val ss = if (sunsetMin >= 0) sunsetMin else 18 * 60 + 30
            return if (nowMinutes in sr until ss) 2 else 6
        }
    }

    private var curSurface: Surface? = null
    private var surfaceW = 0
    private var surfaceH = 0
    @Volatile private var attached = false
    @Volatile private var running = false
    @Volatile private var renderStarted = false
    @Volatile private var manualStop = false

    private var lastType: DynamicWeatherBackground.WeatherType? = null
    private var lastAnim: String? = null
    private var sunriseMin = -1
    private var sunsetMin = -1

    private val uiHandler = Handler(Looper.getMainLooper())
    private val watchdog = Runnable {
        val eng = engine
        val playing = eng != null && runCatching { eng.isPlaying }.getOrDefault(false)
        if (renderStarted || playing) {
            // 已确认在渲染（含 Activity 重建后复用旧引擎的情况），无需处理
            return@Runnable
        }
        reportFatal("COE render did not start within ${WATCHDOG_MS}ms")
    }

    /** 引擎初始化/加载彻底失败、或渲染看门狗超时时回调（主线程，仅一次），由背景栈降级 Canvas。 */
    var onFatal: (() -> Unit)? = null
    @Volatile private var fatalReported = false

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    // ---------- 资源解压（在后台线程，只做一次） ----------

    private fun ensureEngine(onReady: (COEEngine) -> Unit) {
        engine?.let { if (engineReady) { onReady(it); return } }
        if (initInFlight) return
        initInFlight = true
        manualStop = false
        val app = context.applicationContext
        // 厂商实现是在主线程构造 COEEngine（NativeEngine 内部会建渲染线程与回调），
        // 只有解压/loadCOE2 放到 IO 线程。放在无 Looper 的后台线程构造会导致
        // native 回调没有消息循环，表现为 load 成功但 onRenderStart 永不触发。
        val eng = engine ?: synchronized(this) { engine ?: createEngine(app) }
        Thread({
            runCatching {
                // 显式预加载 native 引擎（幂等），避免首次 native 调用时序问题
                NativeObject.loadLibrary()
                val dir = File(app.cacheDir, COE_CACHE_DIR + "_" + COE_VERSION)
                val marker = File(dir, "MainScene")
                if (!marker.exists()) {
                    dir.deleteRecursively()
                    dir.mkdirs()
                    extractZip(app.assets.open(ASSET_COZ2), dir)
                }
                // 厂商的 onSurfaceAvailable 是在 SurfaceHolder 回调（主线程）里调的。
                // native 侧会在这个调用里建 EGL/交换链，必须在主线程执行；
                // 后台线程只负责解压与 loadCOE2。
                val bound = CountDownLatch(1)
                post { runCatching { bindSurfaceIfReady(eng) }; bound.countDown() }
                runCatching { bound.await(2, TimeUnit.SECONDS) }
                // loadCOE2 接收解压后的场景目录；true=加载完成即渲染
                val loadRet = eng.loadCOE2(dir.absolutePath, true, false)
                android.util.Log.i(TAG, "loadCOE2 ret=$loadRet dir=${dir.absolutePath}")
                if (loadRet != 0) {
                    // 加载失败不能继续当成功，否则只会空等看门狗再回退自研层。
                    initInFlight = false
                    engineReady = false
                    reportFatal("loadCOE2 ret=$loadRet")
                    return@runCatching
                }
                engineReady = true
                // 资源就绪后回主线程补绑 Surface、启动与天气事件
                post {
                    bindSurfaceIfReady(eng)
                    if (running) runCatching { if (!eng.isPlaying) eng.start() }
                    armWatchdog()
                    lastAnim = null
                    applyWeatherInternal(eng)
                    onReady(eng)
                }
            }.onFailure {
                initInFlight = false
                engineReady = false
                android.util.Log.e(TAG, "COE engine init failed, fallback", it)
                reportFatal("COE init exception: ${it.message}")
            }
        }, "moyun-coe-init").start()
    }

    /** 必须在主线程调用：构造 native 引擎并挂监听。 */
    private fun createEngine(app: Context): COEEngine =
        COEEngine(app, COEOptions(0, TAG)).also { ce ->
            ce.setEngineListener(object : ICOEEngineListener {
                override fun onDestroyed() {
                    engine = null; engineReady = false
                }
                override fun onInit() {}
                override fun onLoaded() {}
                override fun onRenderQuit() {
                    // 非主动停止下渲染退出，视为运行期失败，降级兜底
                    if (!manualStop && running) {
                        post { reportFatal("COE render quit unexpectedly") }
                    }
                }
                override fun onRenderStart() {
                    renderStarted = true
                    cancelWatchdog()
                    android.util.Log.i(TAG, "COE onRenderStart")
                }
                override fun onStart() {
                    android.util.Log.i(TAG, "COE onStart")
                }
                override fun onSurfaceChange() {}
            })
        }

    /** 解压 coz2（标准 zip）到目标目录，按目录结构还原。 */
    private fun extractZip(input: InputStream, dest: File) {
        ZipInputStream(input.buffered()).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                val out = File(dest, e.name)
                if (e.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    FileOutputStream(out).use { zis.copyTo(it) }
                }
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
    }

    @Synchronized
    private fun bindSurfaceIfReady(eng: COEEngine) {
        val s = curSurface ?: return
        if (surfaceW > 0 && surfaceH > 0) {
            runCatching { eng.onSurfaceAvailable(s, surfaceW, surfaceH, true) }
            // 厂商在 surfaceChanged 里还会补一次尺寸，native 侧据此创建/重建交换链。
            runCatching { eng.onSurfaceSizeChanged(s, surfaceW, surfaceH) }
            android.util.Log.i(TAG, "surface bind ${surfaceW}x${surfaceH} valid=${s.isValid}")
        }
    }

    // ---------- 看门狗 ----------

    private fun armWatchdog() {
        if (fatalReported) return
        post {
            if (fatalReported) return@post
            if (renderStarted) return@post
            uiHandler.removeCallbacks(watchdog)
            uiHandler.postDelayed(watchdog, WATCHDOG_MS)
        }
    }

    private fun cancelWatchdog() {
        uiHandler.removeCallbacks(watchdog)
    }

    private fun reportFatal(reason: String) {
        if (fatalReported) return
        fatalReported = true
        cancelWatchdog()
        android.util.Log.w(TAG, "COE unavailable → fallback Canvas: $reason")
        initInFlight = false
        post { onFatal?.invoke() }
    }

    // ---------- 天气事件 ----------

    fun setWeather(text: String?, sunrise: String? = null, sunset: String? = null) {
        if (sunrise != null) sunriseMin = parseMinutes(sunrise)
        if (sunset != null) sunsetMin = parseMinutes(sunset)
        val type = DynamicWeatherBackground.parseWeatherType(text)
        lastType = type
        engine?.let { applyWeatherInternal(it) }
    }

    private fun applyWeatherInternal(eng: COEEngine) {
        val type = lastType ?: return
        val cal = java.util.Calendar.getInstance()
        val now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val seg = timeSegment(now, sunriseMin, sunsetMin)
        val code = coeWeatherCode(type)
        // 相同天气用一帧切，否则过渡
        val newAnim = code.toString() + "_" + seg
        val transition = if (newAnim == lastAnim) ANIM_CUT else ANIM_FADE
        lastAnim = newAnim
        runCatching {
            val ev = Event(EVT_ANIM_SCENE, newAnim + "_" + transition)
            EventCenter.postEvent(ev)
        }
    }

    private fun parseMinutes(s: String?): Int {
        if (s.isNullOrBlank()) return -1
        return runCatching {
            val p = s.trim().split(":")
            if (p.size >= 2) p[0].toInt() * 60 + p[1].toInt() else -1
        }.getOrDefault(-1)
    }

    // ---------- 按压加速（长按背景时提升时间流速/粒子速度） ----------

    @Volatile private var speedMul = 1f

    /**
     * 按压加速倍率：长按时由 [WeatherBackgroundHolder.setPressAccelerate] 推入 6f，
     * 松手恢复 1f。COE 原生引擎按帧驱动，这里通过对全局动画器设置速度倍率实现加速；
     * 若引擎未暴露对应动画器键，则静默降级为无操作（不崩溃、不黑屏）。
     */
    fun setSpeedMultiplier(m: Float) {
        speedMul = m
        runCatching {
            val eng = engine ?: return@runCatching
            // 对常见全局动画器键设置速度倍率（引擎内部按键名查找，未命中自动忽略）
            val keys = arrayOf("main", "weather", "particle", "cloud", "rain", "snow", "global")
            for (k in keys) runCatching { eng.setAnimSpeed(k, m) }
        }
    }

    // ---------- 生命周期 ----------

    fun start() {
        running = true
        manualStop = false
        ensureEngine { eng ->
            if (running) runCatching { if (!eng.isPlaying) eng.start() }
            // 补一次当前倍率，避免引擎初始化后倍率丢失
            if (speedMul != 1f) setSpeedMultiplier(speedMul)
            armWatchdog()
        }
    }

    fun stop() {
        running = false
        manualStop = true
        cancelWatchdog()
        runCatching { engine?.let { if (it.isPlaying) it.stop() } }
    }

    /** 前后台：0=前台恢复渲染，1=后台挂起资源（Lua 协议）。 */
    fun onForeground(onForeground: Boolean) {
        runCatching {
            EventCenter.postEvent(Event(EVT_BACKGROUND, if (onForeground) "0" else "1"))
        }
    }

    // ---------- TextureView 回调 ----------

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        surfaceW = width; surfaceH = height
        curSurface = Surface(surface)
        attached = true
        ensureEngine {
            bindSurfaceIfReady(it)
            armWatchdog()
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        surfaceW = width; surfaceH = height
        val s = curSurface ?: Surface(surface).also { curSurface = it }
        engine?.let { runCatching { it.onSurfaceSizeChanged(s, width, height) } }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        attached = false
        val s = curSurface
        engine?.let { runCatching { it.onSurfaceDestroyed(s ?: return@let) } }
        runCatching { s?.release() }
        curSurface = null
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}

    override fun onDetachedFromWindow() {
        running = false
        manualStop = true
        cancelWatchdog()
        runCatching { engine?.let { if (it.isPlaying) it.stop() } }
        super.onDetachedFromWindow()
    }
}
