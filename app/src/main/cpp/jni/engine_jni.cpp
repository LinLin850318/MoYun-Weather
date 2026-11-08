// =============================================================================
//  JNI 桥：libhyper_opengl.so（自研实现）
//  与 Java 侧 NativeHyperEngine 一一对应；所有指针均带空值保护，
//  异常路径只返回失败，不抛 C++ 异常到 JVM。
// =============================================================================
#include <jni.h>
#include <android/log.h>

#include "moyun/renderer.h"
#include "moyun/tables.h"

#define LOG_TAG "MoyunHyper"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
moyun::Renderer* toRenderer(jlong handle) {
    return reinterpret_cast<moyun::Renderer*>(handle);
}
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeCreate(JNIEnv*, jclass) {
    auto* renderer = moyun::Renderer::create();
    if (!renderer) {
        LOGE("renderer create failed");
        return 0;
    }
    LOGI("renderer created");
    return reinterpret_cast<jlong>(renderer);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeSurfaceCreated(
        JNIEnv*, jclass, jlong handle) {
    auto* renderer = toRenderer(handle);
    if (!renderer) return JNI_FALSE;
    return renderer->onSurfaceCreated() ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeSurfaceChanged(
        JNIEnv*, jclass, jlong handle, jint width, jint height, jfloat density) {
    if (auto* renderer = toRenderer(handle)) {
        renderer->onSurfaceChanged(width, height, density);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeSetWeather(
        JNIEnv*, jclass, jlong handle, jint condition, jint dayPart,
        jfloat intensity, jfloat wind, jfloat windDirection) {
    auto* renderer = toRenderer(handle);
    if (!renderer) return;
    auto cond = static_cast<moyun::Condition>(condition);
    auto part = static_cast<moyun::DayPart>(dayPart);
    const moyun::WeatherPreset* preset = moyun::findPreset(cond, part, intensity);
    if (!preset) return;
    moyun::WeatherPreset copy = *preset;
    copy.windStrength = wind;
    copy.windDirection = windDirection;
    copy.intensity = intensity;
    renderer->setWeather(copy);
}

extern "C" JNIEXPORT void JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeDrawFrame(
        JNIEnv*, jclass, jlong handle, jlong timeMillis) {
    if (auto* renderer = toRenderer(handle)) {
        static jlong last = 0;
        float time = static_cast<float>(timeMillis) / 1000.0f;
        float delta = last == 0 ? 0.016f : static_cast<float>(timeMillis - last) / 1000.0f;
        last = timeMillis;
        renderer->drawFrame(time, delta);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeSetSpeed(
        JNIEnv*, jclass, jlong handle, jfloat multiplier) {
    if (auto* renderer = toRenderer(handle)) renderer->setSpeedMultiplier(multiplier);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeStats(
        JNIEnv* env, jclass, jlong handle) {
    auto* renderer = toRenderer(handle);
    if (!renderer) return env->NewStringUTF("{}");
    auto stats = renderer->stats();
    char buffer[256];
    snprintf(buffer, sizeof(buffer),
             "{\"drawCalls\":%u,\"clouds\":%u,\"rain\":%u,\"snow\":%u,\"programs\":%u}",
             stats.drawCalls, stats.cloudInstances, stats.rainParticles,
             stats.snowParticles, stats.programCount);
    return env->NewStringUTF(buffer);
}

extern "C" JNIEXPORT void JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeDestroy(
        JNIEnv*, jclass, jlong handle) {
    if (auto* renderer = toRenderer(handle)) {
        renderer->releaseSurface();
        moyun::Renderer::destroy(renderer);
    }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_moyun_weather_dlam_engine_NativeHyperEngine_nativeTableStats(
        JNIEnv* env, jclass) {
    // 三张巨型参数表参与编译并被实际引用：返回条数与首条记录，
    // 保证链接阶段不会被段回收丢弃。
    char buffer[256];
    snprintf(buffer, sizeof(buffer),
             "{\"climate\":%d,\"scenario\":%d,\"manifest\":%d,\"city\":\"%s\"}",
             moyun::kClimateRecordCount, moyun::kScenarioFrameCount,
             moyun::kPresetManifestCount,
             moyun::kClimateRecords[0].city);
    return env->NewStringUTF(buffer);
}
