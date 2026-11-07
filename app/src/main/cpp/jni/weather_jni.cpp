// =============================================================================
//  JNI 桥：libweather_app.so（自研天气业务核心）
//  提供现象判定、生活指数与数据校验，不依赖任何厂商库。
// =============================================================================
#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>

#include "weather.h"

#define LOG_TAG "MoyunWeatherNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

extern "C" JNIEXPORT jint JNICALL
Java_com_moyun_weather_dlam_engine_NativeWeatherCore_nativeClassify(
        JNIEnv* env, jclass, jstring text, jfloat temperature) {
    if (!text) return static_cast<jint>(moyun::weather::Condition::Cloudy);
    const char* raw = env->GetStringUTFChars(text, nullptr);
    if (!raw) return static_cast<jint>(moyun::weather::Condition::Cloudy);
    std::string value(raw);
    env->ReleaseStringUTFChars(text, raw);
    return static_cast<jint>(moyun::weather::classify(value, temperature));
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_moyun_weather_dlam_engine_NativeWeatherCore_nativeConditionName(
        JNIEnv* env, jclass, jint condition) {
    auto cond = static_cast<moyun::weather::Condition>(condition);
    return env->NewStringUTF(moyun::weather::conditionName(cond));
}

extern "C" JNIEXPORT jfloat JNICALL
Java_com_moyun_weather_dlam_engine_NativeWeatherCore_nativeHeatIndex(
        JNIEnv*, jclass, jfloat temperature, jint humidity) {
    return moyun::weather::heatIndex(temperature, humidity);
}

extern "C" JNIEXPORT jfloat JNICALL
Java_com_moyun_weather_dlam_engine_NativeWeatherCore_nativeWindChill(
        JNIEnv*, jclass, jfloat temperature, jfloat windKmh) {
    return moyun::weather::windChill(temperature, windKmh);
}

extern "C" JNIEXPORT jfloat JNICALL
Java_com_moyun_weather_dlam_engine_NativeWeatherCore_nativeMoonPhase(
        JNIEnv*, jclass, jlong timestampSeconds) {
    return moyun::weather::moonPhaseFraction(timestampSeconds);
}

extern "C" JNIEXPORT void JNICALL
Java_com_moyun_weather_dlam_engine_NativeWeatherCore_nativeWarmUp(JNIEnv*, jclass) {
    // 预热：构造一次代表性快照，确保常量表首次访问不落在首帧。
    moyun::weather::WeatherSnapshot snapshot;
    snapshot.city.name = "warmup";
    snapshot.current.temperature = 20.0f;
    snapshot.current.humidity = 55;
    moyun::weather::sanitize(&snapshot);
    LOGI("weather core warmup done");
}
