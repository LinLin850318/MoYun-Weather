// =============================================================================
//  Moyun Native Engine — 渲染器公共接口
//  自研 OpenGL ES 3.0 渲染管线，替代 libhyper_opengl 的 createSurface /
//  changeRendererCityData / deleteMajesticWeatherEngine 等厂商导出。
//  生命周期：
//      Renderer::create(assetManager) → onSurfaceCreated → onSurfaceChanged
//      → setWeather(preset) → drawFrame(timeMs, dtMs) → destroy()
// =============================================================================
#ifndef MOYUN_RENDERER_H
#define MOYUN_RENDERER_H

#include <cstdint>
#include "moyun/math.h"

namespace moyun {

// 天气现象编号：与 Java 侧 WeatherCondition 顺序严格一致。
enum class Condition : int32_t {
    Sunny = 0,
    Cloudy = 1,
    PartlyCloudy = 2,
    Overcast = 3,
    LightRain = 4,
    ModerateRain = 5,
    HeavyRain = 6,
    Storm = 7,
    Thunder = 8,
    LightSnow = 9,
    ModerateSnow = 10,
    HeavySnow = 11,
    Blizzard = 12,
    Fog = 13,
    Haze = 14,
    Dust = 15,
    Sandstorm = 16,
    FreezingRain = 17,
    Sleet = 18,
    Hail = 19,
    Rainbow = 20,
    Meteor = 21,
    Aurora = 22,
    Smoke = 23,
    Mist = 24,
    Count = 25
};

enum class DayPart : int32_t {
    Dawn = 0,
    Morning = 1,
    Noon = 2,
    Afternoon = 3,
    Dusk = 4,
    Night = 5,
    Count = 6
};

struct SkyParams {
    math::Color top{0.16f, 0.34f, 0.62f, 1.0f};
    math::Color middle{0.38f, 0.60f, 0.82f, 1.0f};
    math::Color horizon{0.72f, 0.84f, 0.94f, 1.0f};
    float sunIntensity = 1.0f;
    float sunSize = 0.045f;
    float starIntensity = 0.0f;
    float haze = 0.18f;
};

struct CloudLayer {
    float coverage = 0.4f;      // 0..1，越大云越密
    float density = 0.5f;       // 云体不透明度
    float altitude = 0.35f;     // 屏幕纵向位置
    float scale = 1.2f;         // 贴图缩放
    float drift = 0.02f;        // 每秒相对位移
    float tintR = 1.0f;
    float tintG = 1.0f;
    float tintB = 1.0f;
    float softness = 0.35f;
    bool enabled = true;
};

struct Precipitation {
    enum class Kind : int32_t { None = 0, Rain = 1, Snow = 2, Sleet = 3, Hail = 4, Dust = 5 };
    Kind kind = Kind::None;
    float intensity = 0.0f;     // 0..1
    float speedY = 1.6f;
    float speedX = 0.12f;
    float sizeMin = 1.0f;
    float sizeMax = 3.0f;
    float opacity = 0.8f;
    float stretch = 1.0f;
    float splash = 0.0f;
    float turbulence = 0.15f;
};

struct LightningParams {
    float frequency = 0.0f;     // 每秒触发概率
    float boltWidth = 3.0f;
    float flashPower = 0.85f;
    float branchChance = 0.35f;
    float decay = 0.55f;
    bool enabled = false;
};

struct FogParams {
    float density = 0.0f;
    float height = 0.45f;
    float pulse = 0.08f;
    math::Color color{0.78f, 0.82f, 0.86f, 1.0f};
};

struct PostParams {
    float exposure = 1.0f;
    float bloom = 0.25f;
    float bloomThreshold = 0.75f;
    float vignette = 0.18f;
    float saturation = 1.0f;
    float contrast = 1.0f;
    float grain = 0.02f;
};

struct WeatherPreset {
    Condition condition = Condition::Sunny;
    DayPart dayPart = DayPart::Noon;
    float intensity = 0.5f;
    SkyParams sky;
    CloudLayer clouds[4];
    Precipitation precip;
    LightningParams lightning;
    FogParams fog;
    PostParams post;
    float windStrength = 0.3f;
    float windDirection = 0.0f;
    float visibility = 1.0f;
    uint32_t revision = 0;
};

// 渲染统计：Java 侧可读取，用于诊断与自适应降级。
struct RenderStats {
    uint32_t drawCalls = 0;
    uint32_t cloudInstances = 0;
    uint32_t rainParticles = 0;
    uint32_t snowParticles = 0;
    float frameMs = 0.0f;
    float gpuUploadMs = 0.0f;
    uint32_t shaderSwitches = 0;
    uint32_t droppedFrames = 0;
    uint32_t textureBytes = 0;
    uint32_t programCount = 0;
};

class Renderer {
public:
    static Renderer* create();
    static void destroy(Renderer* renderer);

    virtual ~Renderer() = default;

    // GL 线程调用
    virtual bool onSurfaceCreated() = 0;
    virtual void onSurfaceChanged(int width, int height, float density) = 0;
    virtual void setWeather(const WeatherPreset& preset) = 0;
    virtual void setTouch(float x, float y, bool down) = 0;
    virtual void setSpeedMultiplier(float multiplier) = 0;
    virtual void drawFrame(float timeSeconds, float deltaSeconds) = 0;
    virtual void releaseSurface() = 0;
    virtual RenderStats stats() const = 0;
    virtual void setQuality(int level) = 0;
    // 资源热更新：返回 true 表示下一帧重建程序与纹理
    virtual bool reloadAssets() = 0;
};

// 供 JNI 层按条件/时段/强度检索预设（由生成表提供，避免运行期组合计算）。
const WeatherPreset* findPreset(Condition condition, DayPart dayPart, float intensity);
const char* conditionName(Condition condition);
const char* dayPartName(DayPart dayPart);
int presetCount();
const WeatherPreset* presetAt(int index);

}  // namespace moyun

#endif  // MOYUN_RENDERER_H
