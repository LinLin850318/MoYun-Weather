package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.moyun.weather.dlam.util.AppLogger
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
 * 系统天气动态背景 —— 原生 COE 引擎真渲染。
 *
 * 渲染链：SurfaceView(Surface) → [COEEngine] native 引擎 → 加载 weather.coz2
 * （MainScene + 天气 prefab + 粒子/材质/shader + Lua 天气状态机）。
 *
 * 宿主必须与系统原版一致使用 SurfaceView：COE 的 EGL 交换链按 SurfaceView
 * 的 BufferQueue 合成，换成 TextureView 时原生层能启动但画面只作为透明层，
 * 下层静态天色会透出来，表现为“流光始终是背景”。
 */
class OppoCoeBgView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    companion object {
        private const val TAG = "MoYunCoe"
        private const val ASSET_COZ2 = "weather.coz2"
        private const val COE_CACHE_DIR = "moyun_coe_weather"
        private const val COE_VERSION = 1
        private const val EVT_ANIM_SCENE = 20001
        private const val EVT_BACKGROUND = 40000
        private const val ANIM_FADE = "0"
        private const val ANIM_CUT = "1"
        private const val WATCHDOG_MS = 18000L

        @Volatile private var engine: COEEngine? = null
        @Volatile private var engineReady = false
        @Volatile private var initInFlight = false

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
            DynamicWeatherBackground.WeatherType.HAIL -> 18
            DynamicWeatherBackground.WeatherType.SLEET -> 16
            DynamicWeatherBackground.WeatherType.SMOKE -> 15
        }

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
    /** App 是否在前台；后台主动停渲染不算故障，避免误触看门狗与三次重试。 */
    @Volatile private var foreground = true

    private var lastType: DynamicWeatherBackground.WeatherType? = null
    private var lastAnim: String? = null
    private var sunriseMin = -1
    private var sunsetMin = -1

    private val uiHandler = Handler(Looper.getMainLooper())
    private val watchdog = Runnable {
        val eng = engine
        val playing = eng != null && runCatching { eng.isPlaying }.getOrDefault(false)
        if (renderStarted || playing) return@Runnable
        reportFatal("COE render did not start within ${WATCHDOG_MS}ms")
    }

    var onFatal: (() -> Unit)? = null
    @Volatile private var fatalReported = false

    init {
        holder.setFormat(PixelFormat.RGBA_8888)
        holder.addCallback(this)
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setZOrderMediaOverlay(true)
    }

    private fun ensureEngine(onReady: (COEEngine) -> Unit) {
        engine?.let { if (engineReady) { AppLogger.info(TAG, "reuse engine, bind surface"); onReady(it); return } }
        if (initInFlight) { AppLogger.info(TAG, "engine init in flight"); return }
        initInFlight = true
        manualStop = false
        val app = context.applicationContext
        val eng = engine ?: synchronized(this) { engine ?: createEngine(app) }
        AppLogger.info(TAG, "engine constructed, extract + load start")
        Thread({
            runCatching {
                NativeObject.loadLibrary()
                val dir = File(app.cacheDir, COE_CACHE_DIR + "_" + COE_VERSION)
                val marker = File(dir, "MainScene")
                if (!marker.exists()) {
                    dir.deleteRecursively()
                    dir.mkdirs()
                    extractZip(app.assets.open(ASSET_COZ2), dir)
                }
                val bound = CountDownLatch(1)
                post { runCatching { bindSurfaceIfReady(eng) }; bound.countDown() }
                runCatching { bound.await(2, TimeUnit.SECONDS) }
                val loadRet = eng.loadCOE2(dir.absolutePath, true, false)
                AppLogger.info(TAG, "loadCOE2 ret=$loadRet dir=${dir.absolutePath}")
                android.util.Log.i(TAG, "loadCOE2 ret=$loadRet")
                if (loadRet != 0) {
                    initInFlight = false
                    engineReady = false
                    reportFatal("loadCOE2 ret=$loadRet")
                    return@runCatching
                }
                engineReady = true
                post {
                    bindSurfaceIfReady(eng)
                    if (running) runCatching { if (!eng.isPlaying) eng.start() }
                    armWatchdog()
                    lastAnim = null
                    applyWeatherInternal(eng)
                    AppLogger.info(TAG, "engine ready, weather=${lastType?.name} surface=${surfaceW}x${surfaceH}")
                    onReady(eng)
                }
            }.onFailure {
                initInFlight = false
                engineReady = false
                AppLogger.error(TAG, "COE engine init failed: ${it.message}")
                android.util.Log.e(TAG, "COE engine init failed", it)
                reportFatal("COE init exception: ${it.message}")
            }
        }, "moyun-coe-init").start()
    }

    private fun createEngine(app: Context): COEEngine =
        COEEngine(app, COEOptions(0, TAG)).also { ce ->
            ce.setEngineListener(object : ICOEEngineListener {
                override fun onDestroyed() {
                    AppLogger.warn(TAG, "onDestroyed")
                    engine = null; engineReady = false
                }
                override fun onInit() { AppLogger.info(TAG, "onInit") }
                override fun onLoaded() { AppLogger.info(TAG, "onLoaded") }
                override fun onRenderQuit() {
                    AppLogger.warn(TAG, "onRenderQuit manual=$manualStop running=$running")
                    if (!manualStop && running && foreground) post { reportFatal("COE render quit unexpectedly") }
                }
                override fun onRenderStart() {
                    renderStarted = true
                    cancelWatchdog()
                    AppLogger.info(TAG, "onRenderStart")
                    android.util.Log.i(TAG, "COE onRenderStart")
                }
                override fun onStart() { AppLogger.info(TAG, "onStart") }
                override fun onSurfaceChange() { AppLogger.info(TAG, "onSurfaceChange") }
            })
        }

    private fun extractZip(input: InputStream, dest: File) {
        ZipInputStream(input.buffered()).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                val out = File(dest, e.name)
                if (e.isDirectory) out.mkdirs() else {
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
        if (s.isValid && surfaceW > 0 && surfaceH > 0) {
            runCatching { eng.onSurfaceAvailable(s, surfaceW, surfaceH, true) }
            runCatching { eng.onSurfaceSizeChanged(s, surfaceW, surfaceH) }
            AppLogger.info(TAG, "surface bind ${surfaceW}x${surfaceH}")
        }
    }

    private fun armWatchdog() {
        if (fatalReported) return
        post {
            if (fatalReported || renderStarted) return@post
            uiHandler.removeCallbacks(watchdog)
            uiHandler.postDelayed(watchdog, WATCHDOG_MS)
        }
    }

    private fun cancelWatchdog() = uiHandler.removeCallbacks(watchdog)

    private fun reportFatal(reason: String) {
        if (fatalReported) return
        fatalReported = true
        cancelWatchdog()
        AppLogger.warn(TAG, "COE unavailable -> system fallback: $reason")
        android.util.Log.w(TAG, "COE unavailable: $reason")
        initInFlight = false
        post { onFatal?.invoke() }
    }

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
        val newAnim = code.toString() + "_" + seg
        val transition = if (newAnim == lastAnim) ANIM_CUT else ANIM_FADE
        lastAnim = newAnim
        runCatching {
            val ev = Event(EVT_ANIM_SCENE, newAnim + "_" + transition)
            EventCenter.postEvent(ev)
            AppLogger.info(TAG, "scene event $newAnim _$transition")
        }.onFailure { AppLogger.error(TAG, "scene event failed: ${it.message}") }
    }

    private fun parseMinutes(s: String?): Int {
        if (s.isNullOrBlank()) return -1
        return runCatching {
            val p = s.trim().split(":")
            if (p.size >= 2) p[0].toInt() * 60 + p[1].toInt() else -1
        }.getOrDefault(-1)
    }

    @Volatile private var speedMul = 1f

    fun setSpeedMultiplier(m: Float) {
        speedMul = m
        runCatching {
            val eng = engine ?: return@runCatching
            val keys = arrayOf("main", "weather", "particle", "cloud", "rain", "snow", "global")
            for (k in keys) runCatching { eng.setAnimSpeed(k, m) }
        }
    }

    fun start() {
        running = true
        manualStop = false
        AppLogger.info(TAG, "start")
        ensureEngine { eng ->
            bindSurfaceIfReady(eng)
            if (running) runCatching { if (!eng.isPlaying) eng.start() }
            if (speedMul != 1f) setSpeedMultiplier(speedMul)
            armWatchdog()
            applyWeatherInternal(eng)
        }
    }

    /** 失败后重试：清掉 fatal 标记，复用已构造的引擎重新绑定 Surface。 */
    fun retryStart() {
        fatalReported = false
        renderStarted = false
        manualStop = false
        start()
    }

    fun stop() {
        running = false
        manualStop = true
        cancelWatchdog()
        runCatching { engine?.let { if (it.isPlaying) it.stop() } }
    }

    fun onForeground(onForeground: Boolean) {
        foreground = onForeground
        runCatching {
            EventCenter.postEvent(Event(EVT_BACKGROUND, if (onForeground) "0" else "1"))
        }
    }

    // ---------- SurfaceHolder 回调 ----------

    override fun surfaceCreated(h: SurfaceHolder) {
        surfaceW = width
        surfaceH = height
        curSurface = h.surface
        attached = true
        AppLogger.info(TAG, "surfaceCreated ${surfaceW}x${surfaceH}")
        ensureEngine {
            bindSurfaceIfReady(it)
            armWatchdog()
        }
    }

    override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, h2: Int) {
        surfaceW = w
        surfaceH = h2
        val s = h.surface.also { curSurface = it }
        engine?.let { runCatching { it.onSurfaceSizeChanged(s, w, h2) } }
        AppLogger.info(TAG, "surfaceChanged ${w}x${h2}")
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        attached = false
        val s = curSurface
        engine?.let { runCatching { if (s != null) it.onSurfaceDestroyed(s) } }
        curSurface = null
        AppLogger.info(TAG, "surfaceDestroyed")
    }

    override fun onDetachedFromWindow() {
        running = false
        manualStop = true
        cancelWatchdog()
        runCatching { engine?.let { if (it.isPlaying) it.stop() } }
        super.onDetachedFromWindow()
    }
}
