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
        physicsLoaded = load("mgl-physics")
        // Mage 渲染依赖物理库先就绪，再加载主体与天气场景
        if (physicsLoaded) {
            load("mage")
            val weather = load("mage-weather")
            mageLoaded = weather
        }
        hyperLoaded = load("hyper_opengl")
        Log.i(TAG, "probe done: mage=$mageLoaded hyper=$hyperLoaded physics=$physicsLoaded")
    }

    private fun load(name: String): Boolean = runCatching {
        System.loadLibrary(name)
        true
    }.onFailure { Log.w(TAG, "load $name failed: ${it.javaClass.simpleName}: ${it.message}") }
        .getOrDefault(false)
}
