package com.moyun.weather.dlam.ui.weather

import android.content.Context

/**
 * 厂商 COE 原生渲染准入判断。
 *
 * 背景：OPPO 的 vfxsdk COE 引擎由系统私有 Java 类 + libnaiveEngine.so 组成，
 * 通过 JNI 反射回调 `NativeCallback.onRenderStart/onUpdate`。这些方法在
 * AOSP/第三方 ROM 上不存在，COE_Render 线程会抛 NoSuchMethodError 并 SIGABRT。
 *
 * 因此默认关闭：只有用户显式开启「厂商渲染」且机型/类都齐备时才允许创建，
 * 其余情况统一走自研渲染管线，保证任何 ROM 上都不会因厂商引擎崩溃。
 */
object VendorCoeSupport {

    private const val PREF = "moyun_weather_native"
    private const val KEY = "enable_vendor_coe"

    /** 当前设备是否允许使用厂商 COE 渲染。 */
    fun isAvailable(context: Context): Boolean {
        if (runCatching { com.moyun.weather.dlam.MoyunApp.prefs.coeDisabled }.getOrDefault(false)) return false
        if (!isEnabled(context)) return false
        // 只按引擎本体是否可用判断，不再按机型/品牌拦截。
        // 场景引擎的 Java 封装、NativeCallback 与 libnaiveEngine 都在包内，
        // 非特定 ROM 上同样可以尝试加载；失败由渲染看门狗回退，不再提前判死。
        val callback = hasNativeCallback()
        val library = hasNativeLibrary()
        android.util.Log.i(
            "MoYunCoe",
            "isAvailable enabled=${isEnabled(context)} callback=$callback library=$library"
        )
        return callback && library
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, enabled).apply()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY, true)

    private fun hasNativeLibrary(): Boolean = runCatching {
        System.loadLibrary("naiveEngine")
        true
    }.getOrDefault(false)

    /** 反射确认 NativeCallback 的回调方法没有被裁剪或缺失。 */
    private fun hasNativeCallback(): Boolean = runCatching {
        val cls = Class.forName("com.oplus.vfxsdk.naive.coe.engine.NativeCallback")
        cls.getMethod("onRenderStart")
        cls.getMethod("onUpdate", Double::class.javaPrimitiveType)
        cls.getMethod("onStart")
        true
    }.getOrDefault(false)
}
