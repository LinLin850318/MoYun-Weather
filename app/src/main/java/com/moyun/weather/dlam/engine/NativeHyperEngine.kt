package com.moyun.weather.dlam.engine

/**
 * 自研原生渲染引擎 Java 桥（libhyper_opengl.so，完全替代厂商同名库）。
 *
 * 所有 native 方法均带空指针保护；GL 线程调用，失败返回 false 由上层降级。
 */
object NativeHyperEngine {

    @Volatile
    private var loaded = false

    fun ensureLoaded(): Boolean {
        if (loaded) return true
        loaded = runCatching {
            System.loadLibrary("hyper_opengl")
            true
        }.getOrElse { false }
        return loaded
    }

    external fun nativeCreate(): Long
    external fun nativeSurfaceCreated(handle: Long): Boolean
    external fun nativeSurfaceChanged(handle: Long, width: Int, height: Int, density: Float)
    external fun nativeSetWeather(handle: Long, condition: Int, dayPart: Int,
                                  intensity: Float, wind: Float, windDirection: Float)
    external fun nativeDrawFrame(handle: Long, timeMillis: Long)
    external fun nativeSetSpeed(handle: Long, multiplier: Float)
    external fun nativeStats(handle: Long): String
    external fun nativeDestroy(handle: Long)
}
