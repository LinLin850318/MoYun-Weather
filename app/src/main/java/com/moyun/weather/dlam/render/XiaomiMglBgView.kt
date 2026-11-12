package com.moyun.weather.dlam.render

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * HyperOS 天气的 MGL 场景承载层。
 *
 * 通过随包的附加 dex 加载 com.miui.weather2.majesticgl.util.MajesticTextureView，
 * 由它内部的 RenderViewLayout + MGL Scene 完成天空、云层、光照和粒子绘制。
 * 主工程不直接依赖小米类型，避免编译期绑定；失败时由背景栈回退。
 */
class XiaomiMglBgView(context: Context) : FrameLayout(context) {
    companion object {
        private const val TAG = "MoYunMgl"
        private const val WATCHDOG_MS = 10000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var renderView: View? = null
    private var renderer: Any? = null
    private var failed = false
    private var started = false

    var onFatal: (() -> Unit)? = null
    var onStarted: (() -> Unit)? = null

    init {
        runCatching { buildView() }.onFailure {
            failed = true
            Log.e(TAG, "MGL view init failed", it)
        }
        handler.postDelayed({
            if (!started && !failed) {
                failed = true
                Log.w(TAG, "MGL scene did not start in ${WATCHDOG_MS}ms")
                onFatal?.invoke()
            }
        }, WATCHDOG_MS)
    }

    private fun buildView() {
        // 依赖顺序与小米天气一致：事件库 -> 物理 -> MGL。
        System.loadLibrary("mievent")
        System.loadLibrary("mgl-physics")
        System.loadLibrary("mglnative")
        ensureWeatherApplication(context.applicationContext)

        val cls = Class.forName("com.miui.weather2.majesticgl.util.MajesticTextureView")
        val ctor = cls.getConstructor(Context::class.java, AttributeSet::class.java)
        val view = ctor.newInstance(context.applicationContext, null) as View
        renderView = view
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // 先 a() 建立 r1/q0 单例与 Scene，再取 renderer；顺序反了会拿到 null。
        runCatching { cls.getMethod("a").invoke(view) }
        val r = runCatching { cls.getMethod("getRenderer").invoke(view) }.getOrNull()
        renderer = r
        if (r == null) {
            failed = true
            Log.w(TAG, "MajesticTextureView.getRenderer() returned null after a()")
            return
        }
        runCatching { r.javaClass.getMethod("resume")?.invoke(r) }
        started = true
        onStarted?.invoke()
    }

    /**
     * r1/q0 的构造函数依赖 WeatherApplication 单例。主工程不是该 Application，
     * 这里构造一个实例并绑定当前 base context，再写入它的私有静态字段。
     */
    private fun ensureWeatherApplication(ctx: android.content.Context) {
        val appCls = Class.forName("com.miui.weather2.WeatherApplication")
        val current = runCatching { appCls.getMethod("i").invoke(null) }.getOrNull()
        val fresh = current == null
        val app = current ?: appCls.getConstructor().newInstance()
        // 无论单例是否已存在，都重新绑定到当前进程的 base context；
        // 资源管理器 z1.f 依赖 Application 上下文，只有 attach 不够时再补 onCreate。
        runCatching {
            val attach = android.app.Application::class.java
                .getDeclaredMethod("attachBaseContext", android.content.Context::class.java)
            attach.isAccessible = true
            attach.invoke(app, ctx)
        }
        if (fresh) {
            runCatching { appCls.getDeclaredField("f").apply { isAccessible = true }.set(null, app) }
            runCatching { appCls.getMethod("onCreate").invoke(app) }
                .onFailure { Log.w(TAG, "WeatherApplication.onCreate failed", it) }
        }
    }

    fun isUsable(): Boolean = !failed && renderView != null && renderer != null

    fun setScene(weather: String?, night: Boolean) {
        if (failed) return
        runCatching {
            val city = buildCityData(weather, night)
            val renderer = this.renderer ?: return@runCatching
            val cityCls = city.javaClass
            // 小米 Scene 的公开天气更新入口；不同小版本可能只保留其中一个。
            runCatching { renderer.javaClass.getMethod("e", cityCls).invoke(renderer, city) }
                .onFailure { runCatching { renderer.javaClass.getMethod("j", cityCls).invoke(renderer, city) } }
        }.onFailure { Log.e(TAG, "MGL scene update failed", it) }
    }

    fun start() {
        visibility = VISIBLE
        runCatching { renderer?.javaClass?.getMethod("resume")?.invoke(renderer) }
    }

    fun stop() {
        runCatching { renderer?.javaClass?.getMethod("pause")?.invoke(renderer) }
        visibility = GONE
    }

    private fun buildCityData(text: String?, night: Boolean): Any {
        val cityCls = Class.forName("com.miui.weather2.structures.CityData")
        val city = cityCls.getConstructor().newInstance()

        val weatherCls = Class.forName("com.miui.weather2.structures.WeatherData")
        val weather = weatherCls.getConstructor().newInstance()

        val realCls = Class.forName("com.miui.weather2.structures.RealTimeData")
        val real = realCls.getConstructor().newInstance()
        setString(realCls, real, "setWeatherType", weatherCode(text, night))
        setString(realCls, real, "setTemperature", "20")
        setString(realCls, real, "setFeelTemp", "20")
        setString(realCls, real, "setHumidity", "60")
        setString(realCls, real, "setWindDirection", "0")
        setString(realCls, real, "setWindPower", "1")

        // WeatherData 的实时数据字段没有公开 setter，直接填充同包字段。
        weatherCls.getDeclaredField("mRealTimeData").apply { isAccessible = true }.set(weather, real)
        runCatching { weatherCls.getDeclaredField("mCityName").apply { isAccessible = true }.set(weather, "我的位置") }
        runCatching { weatherCls.getDeclaredField("mCityId").apply { isAccessible = true }.set(weather, "moyun_local") }
        runCatching { weatherCls.getDeclaredField("mUpdateTime").apply { isAccessible = true }.set(weather, System.currentTimeMillis()) }
        cityCls.getMethod("setWeatherData", weatherCls).invoke(city, weather)
        runCatching { cityCls.getMethod("setBgGlOpen", Boolean::class.javaPrimitiveType).invoke(city, true) }
        return city
    }

    private fun setString(cls: Class<*>, target: Any, name: String, value: String) {
        runCatching { cls.getMethod(name, String::class.java).invoke(target, value) }
    }

    private fun weatherCode(text: String?, night: Boolean): String {
        val n = text ?: ""
        val code = when {
            n.contains("雷") -> "4"
            n.contains("暴雨") || n.contains("大雨") || n.contains("中雨") || n.contains("雨夹雪") -> "3"
            n.contains("雪") -> "5"
            n.contains("雾") -> "6"
            n.contains("霾") || n.contains("沙") || n.contains("尘") -> "7"
            n.contains("阴") -> "2"
            n.contains("多云") || n.contains("云") -> "1"
            n.contains("风") -> "8"
            n.contains("雨") -> "3"
            else -> "0"
        }
        return if (night && code == "0") "0" else code
    }
}
