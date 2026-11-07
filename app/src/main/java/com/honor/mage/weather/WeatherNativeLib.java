package com.honor.mage.weather;

import android.graphics.Bitmap;
import android.view.Surface;

/**
 * Mage 天气场景原生入口（与随包 libmage-weather.so 的 JNI 符号一一对应）：
 *
 *   Java_com_honor_mage_weather_WeatherNativeLib_entryPoint
 *   Java_com_honor_mage_weather_WeatherNativeLib_exitPoint
 *   Java_com_honor_mage_weather_WeatherNativeLib_setBgBitmap
 *
 * 说明：三个方法都声明为 native 但默认不被调用。原生引擎需要真实 EGL/Surface 环境
 * 与厂商配置资源，只有在真机验证通过（由 NativeEngines 探针 + 渲染后端开关控制）后
 * 才会使用；未验证前保持静默，避免在非目标 ROM 上触发段错误。
 */
public final class WeatherNativeLib {

    private WeatherNativeLib() {}

    /** 进入天气场景渲染。 */
    public static native void entryPoint(Surface surface, int width, int height, String config);

    /** 退出并释放场景资源。 */
    public static native void exitPoint();

    /** 设置背景位图（用于云层/天空底图）。 */
    public static native void setBgBitmap(Bitmap bitmap);
}
