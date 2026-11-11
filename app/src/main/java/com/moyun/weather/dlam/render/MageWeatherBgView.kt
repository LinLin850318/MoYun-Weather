package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * 荣耀天气完整场景承载层。
 *
 * 完整 MageWeatherEngine / MAGESurfaceView / Cocos / Honor UI 类由随包的
 * 附加 dex 提供，这里只做反射装配，避免把整套 UI 资源硬编码到主工程。
 * 场景加载、昼夜阶段、Surface 生命周期都走引擎原实现。
 */
class MageWeatherBgView(context: Context) : FrameLayout(context) {
    companion object {
        private const val TAG = "MageWeather"
        private const val WATCHDOG_MS = 12000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var engine: Any? = null
    private var surface: View? = null
    private var failed = false
    private var started = false
    private var pendingWeather: String? = null
    private var pendingNight = false

    var onFatal: (() -> Unit)? = null
    var onStarted: (() -> Unit)? = null

    init {
        runCatching { buildEngine() }.onFailure {
            failed = true
            Log.e(TAG, "engine init failed", it)
        }
        handler.postDelayed({
            if (!started && !failed) {
                failed = true
                Log.w(TAG, "scene did not start in ${WATCHDOG_MS}ms")
                onFatal?.invoke()
            }
        }, WATCHDOG_MS)
    }

    private fun buildEngine() {
        val engineCls = Class.forName("com.honor.mage.weather.MageWeatherEngine")
        val instance = engineCls.getConstructor(Context::class.java)
            .newInstance(context.applicationContext)
        engine = instance
        val surfaceView = engineCls.getMethod("getWeatherSurfaceView").invoke(instance) as? View
            ?: throw IllegalStateException("weather surface is null")
        surface = surfaceView
        addView(surfaceView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        runCatching { engineCls.getMethod("setWeatherEngineCallback", Class.forName("com.honor.mage.weather.MageWeatherEngine\$WeatherEngineCallback")) }
        started = true
        onStarted?.invoke()
        pendingWeather?.let { loadSceneNow(it, pendingNight) }
    }

    fun isUsable(): Boolean = !failed && engine != null && surface != null

    fun setScene(weather: String?, night: Boolean, phase: String? = null) {
        pendingWeather = weather
        pendingNight = night
        if (engine != null) loadSceneNow(weather, night)
    }

    private fun loadSceneNow(weather: String?, night: Boolean) {
        val e = engine ?: return
        runCatching {
            val engineCls = e.javaClass
            val typeCls = Class.forName("com.honor.mage.weather.MageWeatherEngine\$WeatherType")
            val type = java.lang.Enum.valueOf(typeCls as Class<out Enum<*>>, weatherType(weather))
            val dayCls = Class.forName("com.honor.mage.weather.MageWeatherEngine\$DayPhase")
            val day = java.lang.Enum.valueOf(dayCls as Class<out Enum<*>>, if (night) "NIGHT_PHASE" else "NOON_PHASE")
            val devCls = Class.forName("com.honor.mage.weather.MageWeatherEngine\$DEVICE_STATE")
            val dev = java.lang.Enum.valueOf(devCls as Class<out Enum<*>>, "NOT_FOLDABLE_DEFAULT")
            val listenerCls = Class.forName("com.honor.mage.weather.MageWeatherEngine\$OnDrawListener")
            engineCls.getMethod(
                "loadWeatherScene", typeCls, Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType, Bitmap::class.java, listenerCls, dayCls, devCls
            ).invoke(e, type, false, false, null, null, day, dev)
            runCatching { engineCls.getMethod("resumeRender").invoke(e) }
        }.onFailure { Log.e(TAG, "load scene failed", it) }
    }

    fun start() {
        visibility = VISIBLE
        runCatching { engine?.javaClass?.getMethod("resumeRender")?.invoke(engine) }
        runCatching { engine?.javaClass?.getMethod("onVisibilityChanged", Boolean::class.javaPrimitiveType)?.invoke(engine, true) }
    }

    fun stop() {
        runCatching { engine?.javaClass?.getMethod("pauseRender")?.invoke(engine) }
        runCatching { engine?.javaClass?.getMethod("onVisibilityChanged", Boolean::class.javaPrimitiveType)?.invoke(engine, false) }
        visibility = GONE
    }

    private fun weatherType(text: String?): String {
        val n = text ?: ""
        return when {
            n.contains("雷") -> "THUNDERSHOWER"
            n.contains("暴雨") || n.contains("大雨") -> "HEAVYRAIN"
            n.contains("中雨") -> "MIDDLE_RAIN"
            n.contains("雨夹雪") || n.contains("冻雨") -> "RAINY"
            n.contains("雪") -> "SNOW"
            n.contains("雾") -> "FOG"
            n.contains("霾") -> "HAZE"
            n.contains("沙") || n.contains("尘") -> "DUST"
            n.contains("阴") -> "OVERCAST"
            n.contains("多云") -> "CLOUDY"
            n.contains("风") -> "WIND"
            n.contains("雨") -> "RAINY"
            else -> "SUNNY"
        }
    }
}
