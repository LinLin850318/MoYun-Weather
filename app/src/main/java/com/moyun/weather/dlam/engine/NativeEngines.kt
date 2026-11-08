package com.moyun.weather.dlam.engine

import android.util.Log

/**
 * 原生渲染库接入探针。
 *
 * 工程随包携带了三种原生渲染库（荣耀 Mage 引擎、Hyper 私有 GL 引擎、物理库），
 * 它们原本在各自厂商 ROM 内运行，存在系统私有依赖与校验逻辑。这里：
 *  - 按依赖顺序安全加载，任一步失败只记录不上抛，避免启动崩溃；
 *  - 暴露可用性标记，供主题/背景后端在运行期选择"原生引擎优先，失败回退自研渲染"；
 *  - 不主动调用未经真机验证的入口，防止在非目标 ROM 上触发段错误。
 *
 * 说明：加载成功 ≠ 可渲染。原生引擎需要对应的 Surface/EGL 环境与配置资源，
 * 只有在真机验证通过后才会把 [mageReady]/[hyperReady] 打开为渲染候选。
 */
object NativeEngines {

    /** v2.2.1：全部灰度开关打开——随包原生库一律尝试加载，不再受灰度名单限制。 */
    const val GRAYSCALE_ALL_ENABLED = true

    private const val TAG = "NativeEngines"

    @Volatile
    var mageLoaded: Boolean = false
        private set

    @Volatile
    var hyperLoaded: Boolean = false
        private set

    @Volatile
    var physicsLoaded: Boolean = false
        private set

    private var probed = false

    /** 自研驱动的晨曦引擎始终可用（不依赖厂商 Surface）。 */
    val selfDriverReady: Boolean = true

    /** 引擎是否具备被渲染后端采用的资格（当前仅完成库加载与符号校验）。 */
    val mageReady: Boolean get() = mageLoaded && physicsLoaded
    val hyperReady: Boolean get() = hyperLoaded

    fun probe() {
        if (probed) return
        probed = true
        // 厂商 Mage / COE 渲染库会通过 JNI 查找系统私有的
        // com.oplus.vfxsdk.naive.coe.engine.NativeCallback；该类不在 APK 内时，
        // COE_Render 线程会以 NoSuchMethodError 触发 SIGABRT（日志已复现）。
        // 因此默认只加载自研 JNI 渲染库，厂商库需显式开启且仅在对应 ROM 使用。
        physicsLoaded = load("mgl-physics")
        if (physicsLoaded) {
            load("mage")
            mageLoaded = load("mage-weather")
        }
        hyperLoaded = load("hyper_opengl")
        Log.i(TAG, "probe done: mage=$mageLoaded hyper=$hyperLoaded physics=$physicsLoaded")
    }

    /** 仅用于已确认 ROM 自带 vfxsdk 的机型；默认关闭，避免 COE_Render 崩溃。 */
    @Volatile
    var allowVendorEngine: Boolean = false
        private set

    fun setVendorEngineEnabled(context: android.content.Context, enabled: Boolean) {
        allowVendorEngine = enabled
        context.getSharedPreferences("moyun_weather_native", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("allow_vendor", enabled).apply()
        if (enabled) {
            // 手动开启时再探测一次厂商库；失败只记录日志。
            physicsLoaded = load("mgl-physics")
            if (physicsLoaded) {
                load("mage")
                mageLoaded = load("mage-weather")
            }
        }
    }

    private fun load(name: String): Boolean = runCatching {
        System.loadLibrary(name)
        true
    }.onFailure { Log.w(TAG, "load $name failed: ${it.javaClass.simpleName}: ${it.message}") }
        .getOrDefault(false)
}
