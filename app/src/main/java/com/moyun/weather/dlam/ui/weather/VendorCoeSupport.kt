package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.os.Build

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
        if (!isVendorRom()) return false
        if (!isEnabled(context)) return false
        return hasNativeCallback()
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, enabled).apply()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY, true)

    /** 只认 OPPO/OnePlus/realme 系 ROM，其它品牌直接拒绝。 */
    private fun isVendorRom(): Boolean {
        val brand = (Build.BRAND + " " + Build.MANUFACTURER).lowercase()
        return brand.contains("oppo") || brand.contains("oneplus") ||
            brand.contains("realme") || brand.contains("oplus")
    }

    /** 反射确认 NativeCallback 的回调方法没有被裁剪或缺失。 */
    private fun hasNativeCallback(): Boolean = runCatching {
        val cls = Class.forName("com.oplus.vfxsdk.naive.coe.engine.NativeCallback")
        cls.getMethod("onRenderStart")
        cls.getMethod("onUpdate", Double::class.javaPrimitiveType)
        cls.getMethod("onStart")
        true
    }.getOrDefault(false)
}
