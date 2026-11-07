package com.moyun.weather.dlam.engine

/** 自研天气业务核心（libweather_app.so），替代厂商同名业务库。 */
object NativeWeatherCore {

    @Volatile
    private var loaded = false

    fun ensureLoaded(): Boolean {
        if (loaded) return true
        loaded = runCatching {
            System.loadLibrary("weather_app")
            true
        }.getOrElse { false }
        return loaded
    }

    external fun nativeClassify(text: String, temperature: Float): Int
    external fun nativeConditionName(condition: Int): String
    external fun nativeHeatIndex(temperature: Float, humidity: Int): Float
    external fun nativeWindChill(temperature: Float, windKmh: Float): Float
    external fun nativeMoonPhase(timestampSeconds: Long): Float
    external fun nativeWarmUp()
}
