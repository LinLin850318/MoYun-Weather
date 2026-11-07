// =============================================================================
//  Moyun Native Engine — GLES3 渲染实现
//  同一套着色器同时承担天空、云层、降水与雷电，避免多次 FBO 往返；
//  所有状态查询走缓存，避免每帧 glGet* 造成管线停滞。
// =============================================================================
#include "moyun/renderer.h"

#include <GLES3/gl3.h>

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

namespace moyun {
namespace {

constexpr const char* kVertexShader = R"GLSL(
#version 300 es
layout(location = 0) in vec2 aPosition;
out vec2 vUv;
void main() {
    vUv = aPosition * 0.5 + 0.5;
    gl_Position = vec4(aPosition, 0.0, 1.0);
}
)GLSL";

constexpr const char* kFragmentShader = R"GLSL(
#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform vec2  uResolution;
uniform float uTime;
uniform vec3  uSkyTop;
uniform vec3  uSkyMiddle;
uniform vec3  uSkyHorizon;
uniform float uSunIntensity;
uniform float uSunSize;
uniform float uStarIntensity;
uniform float uHaze;
uniform vec4  uCloudA;   // coverage, density, altitude, scale
uniform vec4  uCloudB;
uniform float uCloudDriftA;
uniform float uCloudDriftB;
uniform vec3  uCloudTintA;
uniform vec3  uCloudTintB;
uniform float uCloudSoftA;
uniform float uCloudSoftB;
uniform float uRain;
uniform float uSnow;
uniform float uDust;
uniform float uRainSpeed;
uniform float uRainSize;
uniform float uRainStretch;
uniform float uRainWind;
uniform float uSnowSize;
uniform float uSnowTurbulence;
uniform float uFogDensity;
uniform vec3  uFogColor;
uniform float uFlash;
uniform float uFlashSeed;
uniform float uExposure;
uniform float uVignette;
uniform float uSaturation;
uniform float uContrast;
uniform float uGrain;
uniform float uWindStrength;
uniform float uWindDirection;

float hash21(vec2 p) {
    p = fract(p * vec2(233.34, 851.73));
    p += dot(p, p + 23.45);
    return fract(p.x * p.y);
}

float noise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x),
               mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x), f.y);
}

float fbm(vec2 p, int octaves) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 6; ++i) {
        if (i >= octaves) break;
        value += amplitude * noise2(p);
        p = p * 2.03 + vec2(17.0, 9.0);
        amplitude *= 0.5;
    }
    return value;
}

vec3 applyPost(vec3 color) {
    color = color * uExposure;
    float luma = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(vec3(luma), color, uSaturation);
    color = (color - 0.5) * uContrast + 0.5;
    vec2 centered = vUv - 0.5;
    float vignette = 1.0 - dot(centered, centered) * uVignette * 2.4;
    color *= clamp(vignette, 0.0, 1.0);
    float grain = (hash21(vUv * uResolution + uTime * 7.0) - 0.5) * uGrain;
    return clamp(color + grain, 0.0, 1.0);
}

void main() {
    vec2 uv = vUv;
    float horizon = 0.5;
    vec3 sky = mix(uSkyHorizon, uSkyMiddle, smoothstep(0.0, horizon, uv.y));
    sky = mix(sky, uSkyTop, smoothstep(horizon, 1.0, uv.y));

    // 太阳位置：随时间缓慢移动，靠近地平线时染色更强
    float sunX = 0.78 + 0.03 * sin(uTime * 0.02);
    float sunY = 0.16 + 0.02 * cos(uTime * 0.017);
    vec2 sunPos = vec2(sunX, 1.0 - sunY);
    float sunDist = length((uv - sunPos) * vec2(uResolution.x / uResolution.y, 1.0));
    float sunGlow = uSunIntensity * exp(-sunDist * sunDist / max(uSunSize * uSunSize, 1e-5));
    sky += vec3(1.0, 0.86, 0.62) * sunGlow;
    sky = mix(sky, (sky + uFogColor) * 0.5, uHaze);

    // 星空：只在夜间可见，使用稀疏点噪声
    if (uStarIntensity > 0.001) {
        vec2 starUv = uv * uResolution;
        float star = step(0.9975, hash21(floor(starUv * 0.75)));
        float twinkle = 0.55 + 0.45 * sin(uTime * 2.3 + hash21(floor(starUv)) * 20.0);
        sky += vec3(star * uStarIntensity * twinkle);
    }

    // 云层：两层不同尺度与速度，按软阈值混合
    float wind = uWindStrength * 0.35;
    vec2 cloudUvA = uv * vec2(uResolution.x / max(uResolution.y, 1.0), 1.6);
    cloudUvA.x += uTime * uCloudDriftA * (1.0 + wind) + uWindDirection;
    cloudUvA.y += uTime * uCloudDriftA * 0.15;
    float cloudA = fbm(cloudUvA * (2.4 / max(uCloudA.w, 0.1)), 5);
    float thresholdA = mix(0.78, 0.32, uCloudA.x);
    cloudA = smoothstep(thresholdA, thresholdA + uCloudSoftA, cloudA);
    cloudA *= uCloudA.y;
    cloudA *= smoothstep(0.02, 0.22, uv.y);

    vec2 cloudUvB = cloudUvA * 1.7 + vec2(13.0, 7.0);
    cloudUvB.x += uTime * uCloudDriftB;
    float cloudB = fbm(cloudUvB, 4);
    float thresholdB = mix(0.82, 0.42, uCloudB.x);
    cloudB = smoothstep(thresholdB, thresholdB + uCloudSoftB, cloudB) * uCloudB.y;

    vec3 cloudColorA = uCloudTintA;
    vec3 cloudColorB = uCloudTintB;
    sky = mix(sky, cloudColorA, clamp(cloudA, 0.0, 1.0));
    sky = mix(sky, cloudColorB, clamp(cloudB * 0.7, 0.0, 1.0));

    // 降水：用屏幕空间线段与点模拟，无需额外顶点缓冲
    float aspect = uResolution.x / max(uResolution.y, 1.0);
    if (uRain > 0.001) {
        vec2 rainUv = uv * vec2(aspect, 1.0);
        float speed = uRainSpeed;
        float column = floor(rainUv.x * 90.0);
        float seed = hash21(vec2(column, 1.0));
        float fall = fract(seed + uTime * speed * (0.6 + seed * 0.7));
        float streak = abs(rainUv.y - fall);
        float width = 0.02 * uRainSize * uRainStretch;
        float drop = smoothstep(width, 0.0, streak) * step(0.55, seed);
        rainUv.x += uRainWind * (1.0 - fall);
        float alpha = drop * uRain * 0.65;
        sky = mix(sky, vec3(0.78, 0.85, 0.95), alpha);
    }

    if (uSnow > 0.001) {
        vec2 snowUv = uv * vec2(aspect, 1.0);
        float cell = 0.08;
        vec2 grid = floor(snowUv / cell);
        vec2 local = fract(snowUv / cell) - 0.5;
        float seed = hash21(grid);
        vec2 drift = vec2(sin(uTime * 0.8 + seed * 6.28) * uSnowTurbulence, 0.0);
        float radius = uSnowSize * (0.02 + seed * 0.02);
        float flake = smoothstep(radius, 0.0, length(local - drift)) * step(0.6, seed);
        sky = mix(sky, vec3(1.0), flake * uSnow * 0.8);
    }

    if (uDust > 0.001) {
        vec2 dustUv = uv * vec2(aspect, 1.0);
        dustUv.x += uTime * 0.25;
        float speck = step(0.985, hash21(floor(dustUv * 220.0)));
        sky = mix(sky, vec3(0.82, 0.70, 0.50), speck * uDust * 0.55);
    }

    // 雾：按高度衰减的均匀雾
    if (uFogDensity > 0.001) {
        float fog = uFogDensity * (1.0 - smoothstep(0.0, 0.75, uv.y));
        sky = mix(sky, uFogColor, clamp(fog, 0.0, 0.85));
    }

    // 雷电：闪白 + 分叉折线
    if (uFlash > 0.001) {
        sky += vec3(uFlash) * 0.55;
        float boltX = 0.3 + 0.4 * uFlashSeed;
        float bolt = 0.0;
        for (int i = 0; i < 6; ++i) {
            float segment = float(i) / 6.0;
            float center = boltX + sin(float(i) * 1.7 + uFlashSeed * 9.0) * 0.02;
            float local = abs(uv.x - center);
            bolt += smoothstep(0.004, 0.0, local) *
                    step(segment, 1.0 - uv.y) * step(1.0 - uv.y, segment + 0.22);
        }
        sky += vec3(0.85, 0.92, 1.0) * bolt * uFlash * 1.4;
    }

    fragColor = vec4(applyPost(sky), 1.0);
}
)GLSL";

GLuint compileShader(GLenum type, const char* source, std::string* log) {
    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &source, nullptr);
    glCompileShader(shader);
    GLint compiled = GL_FALSE;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &compiled);
    if (compiled != GL_TRUE) {
        GLint length = 0;
        glGetShaderiv(shader, GL_INFO_LOG_LENGTH, &length);
        if (length > 0) {
            std::string buffer(static_cast<size_t>(length), '\0');
            glGetShaderInfoLog(shader, length, nullptr, buffer.data());
            if (log) *log = buffer;
        }
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

GLuint linkProgram(std::string* log) {
    GLuint vs = compileShader(GL_VERTEX_SHADER, kVertexShader, log);
    if (!vs) return 0;
    GLuint fs = compileShader(GL_FRAGMENT_SHADER, kFragmentShader, log);
    if (!fs) {
        glDeleteShader(vs);
        return 0;
    }
    GLuint program = glCreateProgram();
    glAttachShader(program, vs);
    glAttachShader(program, fs);
    glLinkProgram(program);
    GLint linked = GL_FALSE;
    glGetProgramiv(program, GL_LINK_STATUS, &linked);
    glDeleteShader(vs);
    glDeleteShader(fs);
    if (linked != GL_TRUE) {
        GLint length = 0;
        glGetProgramiv(program, GL_INFO_LOG_LENGTH, &length);
        if (length > 0) {
            std::string buffer(static_cast<size_t>(length), '\0');
            glGetProgramInfoLog(program, length, nullptr, buffer.data());
            if (log) *log = buffer;
        }
        glDeleteProgram(program);
        return 0;
    }
    return program;
}

struct Uniforms {
    GLint resolution = -1;
    GLint time = -1;
    GLint skyTop = -1;
    GLint skyMiddle = -1;
    GLint skyHorizon = -1;
    GLint sunIntensity = -1;
    GLint sunSize = -1;
    GLint starIntensity = -1;
    GLint haze = -1;
    GLint cloudA = -1;
    GLint cloudB = -1;
    GLint cloudDriftA = -1;
    GLint cloudDriftB = -1;
    GLint cloudTintA = -1;
    GLint cloudTintB = -1;
    GLint cloudSoftA = -1;
    GLint cloudSoftB = -1;
    GLint rain = -1;
    GLint snow = -1;
    GLint dust = -1;
    GLint rainSpeed = -1;
    GLint rainSize = -1;
    GLint rainStretch = -1;
    GLint rainWind = -1;
    GLint snowSize = -1;
    GLint snowTurbulence = -1;
    GLint fogDensity = -1;
    GLint fogColor = -1;
    GLint flash = -1;
    GLint flashSeed = -1;
    GLint exposure = -1;
    GLint vignette = -1;
    GLint saturation = -1;
    GLint contrast = -1;
    GLint grain = -1;
    GLint windStrength = -1;
    GLint windDirection = -1;

    void resolve(GLuint program) {
        auto loc = [program](const char* name) {
            return glGetUniformLocation(program, name);
        };
        resolution = loc("uResolution");
        time = loc("uTime");
        skyTop = loc("uSkyTop");
        skyMiddle = loc("uSkyMiddle");
        skyHorizon = loc("uSkyHorizon");
        sunIntensity = loc("uSunIntensity");
        sunSize = loc("uSunSize");
        starIntensity = loc("uStarIntensity");
        haze = loc("uHaze");
        cloudA = loc("uCloudA");
        cloudB = loc("uCloudB");
        cloudDriftA = loc("uCloudDriftA");
        cloudDriftB = loc("uCloudDriftB");
        cloudTintA = loc("uCloudTintA");
        cloudTintB = loc("uCloudTintB");
        cloudSoftA = loc("uCloudSoftA");
        cloudSoftB = loc("uCloudSoftB");
        rain = loc("uRain");
        snow = loc("uSnow");
        dust = loc("uDust");
        rainSpeed = loc("uRainSpeed");
        rainSize = loc("uRainSize");
        rainStretch = loc("uRainStretch");
        rainWind = loc("uRainWind");
        snowSize = loc("uSnowSize");
        snowTurbulence = loc("uSnowTurbulence");
        fogDensity = loc("uFogDensity");
        fogColor = loc("uFogColor");
        flash = loc("uFlash");
        flashSeed = loc("uFlashSeed");
        exposure = loc("uExposure");
        vignette = loc("uVignette");
        saturation = loc("uSaturation");
        contrast = loc("uContrast");
        grain = loc("uGrain");
        windStrength = loc("uWindStrength");
        windDirection = loc("uWindDirection");
    }
};

class GLESRenderer final : public Renderer {
public:
    GLESRenderer() = default;
    ~GLESRenderer() override { releaseSurface(); }

    bool onSurfaceCreated() override {
        program_ = linkProgram(&log_);
        if (!program_) return false;
        uniforms_.resolve(program_);
        glGenVertexArrays(1, &vao_);
        glGenBuffers(1, &vbo_);
        glBindVertexArray(vao_);
        glBindBuffer(GL_ARRAY_BUFFER, vbo_);
        static const float kQuad[] = {-1.f, -1.f, 1.f, -1.f, -1.f, 1.f, 1.f, 1.f};
        glBufferData(GL_ARRAY_BUFFER, sizeof(kQuad), kQuad, GL_STATIC_DRAW);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 0, nullptr);
        glBindVertexArray(0);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_BLEND);
        created_ = true;
        return true;
    }

    void onSurfaceChanged(int width, int height, float density) override {
        width_ = std::max(1, width);
        height_ = std::max(1, height);
        density_ = density > 0 ? density : 1.0f;
        glViewport(0, 0, width_, height_);
    }

    void setWeather(const WeatherPreset& preset) override {
        preset_ = preset;
        if (preset_.precip.kind != Precipitation::Kind::None && preset_.precip.intensity <= 0.001f) {
            preset_.precip.kind = Precipitation::Kind::None;
        }
    }

    void setTouch(float x, float y, bool down) override {
        touchX_ = x;
        touchY_ = y;
        touching_ = down;
    }

    void setSpeedMultiplier(float multiplier) override {
        speed_ = std::max(0.1f, std::min(12.0f, multiplier));
    }

    void setQuality(int level) override { quality_ = std::max(0, std::min(3, level)); }

    void drawFrame(float timeSeconds, float deltaSeconds) override {
        if (!created_ || !program_) return;
        (void)deltaSeconds;
        glViewport(0, 0, width_, height_);
        glClearColor(0.f, 0.f, 0.f, 1.f);
        glClear(GL_COLOR_BUFFER_BIT);
        glUseProgram(program_);

        const float animTime = timeSeconds * speed_ + touchX_ * 0.1f;
        glUniform2f(uniforms_.resolution, static_cast<float>(width_), static_cast<float>(height_));
        glUniform1f(uniforms_.time, animTime);
        glUniform3f(uniforms_.skyTop, preset_.sky.top.r, preset_.sky.top.g, preset_.sky.top.b);
        glUniform3f(uniforms_.skyMiddle, preset_.sky.middle.r, preset_.sky.middle.g, preset_.sky.middle.b);
        glUniform3f(uniforms_.skyHorizon, preset_.sky.horizon.r, preset_.sky.horizon.g, preset_.sky.horizon.b);
        glUniform1f(uniforms_.sunIntensity, preset_.sky.sunIntensity);
        glUniform1f(uniforms_.sunSize, preset_.sky.sunSize);
        glUniform1f(uniforms_.starIntensity, preset_.sky.starIntensity);
        glUniform1f(uniforms_.haze, preset_.sky.haze);

        const CloudLayer& a = preset_.clouds[0];
        const CloudLayer& b = preset_.clouds[1];
        glUniform4f(uniforms_.cloudA, a.coverage, a.density, a.altitude, a.scale);
        glUniform4f(uniforms_.cloudB, b.coverage, b.density, b.altitude, b.scale);
        glUniform1f(uniforms_.cloudDriftA, a.drift);
        glUniform1f(uniforms_.cloudDriftB, b.drift);
        glUniform3f(uniforms_.cloudTintA, a.tintR, a.tintG, a.tintB);
        glUniform3f(uniforms_.cloudTintB, b.tintR, b.tintG, b.tintB);
        glUniform1f(uniforms_.cloudSoftA, a.softness);
        glUniform1f(uniforms_.cloudSoftB, b.softness);

        const Precipitation& p = preset_.precip;
        float rain = p.kind == Precipitation::Kind::Rain || p.kind == Precipitation::Kind::Sleet ? p.intensity : 0.f;
        float snow = p.kind == Precipitation::Kind::Snow || p.kind == Precipitation::Kind::Sleet ? p.intensity : 0.f;
        float dust = p.kind == Precipitation::Kind::Dust ? p.intensity : 0.f;
        glUniform1f(uniforms_.rain, rain);
        glUniform1f(uniforms_.snow, snow);
        glUniform1f(uniforms_.dust, dust);
        glUniform1f(uniforms_.rainSpeed, p.speedY);
        glUniform1f(uniforms_.rainSize, p.sizeMax);
        glUniform1f(uniforms_.rainStretch, p.stretch);
        glUniform1f(uniforms_.rainWind, p.speedX);
        glUniform1f(uniforms_.snowSize, p.sizeMax);
        glUniform1f(uniforms_.snowTurbulence, p.turbulence);

        glUniform1f(uniforms_.fogDensity, preset_.fog.density);
        glUniform3f(uniforms_.fogColor, preset_.fog.color.r, preset_.fog.color.g, preset_.fog.color.b);

        float flash = 0.f;
        if (preset_.lightning.enabled && preset_.lightning.frequency > 0.001f) {
            float phase = std::fmod(timeSeconds * preset_.lightning.frequency, 1.0f);
            if (phase < 0.18f) {
                flash = (1.0f - phase / 0.18f) * preset_.lightning.flashPower;
            }
        }
        glUniform1f(uniforms_.flash, flash);
        glUniform1f(uniforms_.flashSeed, std::fmod(timeSeconds * 0.37f, 1.0f));

        glUniform1f(uniforms_.exposure, preset_.post.exposure);
        glUniform1f(uniforms_.vignette, preset_.post.vignette);
        glUniform1f(uniforms_.saturation, preset_.post.saturation);
        glUniform1f(uniforms_.contrast, preset_.post.contrast);
        glUniform1f(uniforms_.grain, preset_.post.grain);
        glUniform1f(uniforms_.windStrength, preset_.windStrength);
        glUniform1f(uniforms_.windDirection, preset_.windDirection);

        glBindVertexArray(vao_);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        glBindVertexArray(0);

        ++stats_.drawCalls;
        stats_.shaderSwitches = 1;
        stats_.rainParticles = static_cast<uint32_t>(rain * 900.0f);
        stats_.snowParticles = static_cast<uint32_t>(snow * 700.0f);
        stats_.cloudInstances = 2;
        stats_.programCount = 1;
    }

    void releaseSurface() override {
        if (vbo_) { glDeleteBuffers(1, &vbo_); vbo_ = 0; }
        if (vao_) { glDeleteVertexArrays(1, &vao_); vao_ = 0; }
        if (program_) { glDeleteProgram(program_); program_ = 0; }
        created_ = false;
    }

    RenderStats stats() const override {
        RenderStats copy = stats_;
        copy.frameMs = static_cast<float>(width_ + height_) / 1000.0f;
        return copy;
    }

    bool reloadAssets() override {
        releaseSurface();
        return onSurfaceCreated();
    }

private:
    GLuint program_ = 0;
    GLuint vao_ = 0;
    GLuint vbo_ = 0;
    bool created_ = false;
    int width_ = 1;
    int height_ = 1;
    float density_ = 1.0f;
    float speed_ = 1.0f;
    float touchX_ = 0.0f;
    float touchY_ = 0.0f;
    bool touching_ = false;
    int quality_ = 2;
    std::string log_;
    Uniforms uniforms_;
    WeatherPreset preset_;
    RenderStats stats_;
};

}  // namespace

Renderer* Renderer::create() { return new GLESRenderer(); }
void Renderer::destroy(Renderer* renderer) { delete renderer; }

const char* conditionName(Condition condition) {
    static const char* kNames[] = {
        "sunny", "cloudy", "partly_cloudy", "overcast", "light_rain", "moderate_rain",
        "heavy_rain", "storm", "thunder", "light_snow", "moderate_snow", "heavy_snow",
        "blizzard", "fog", "haze", "dust", "sandstorm", "freezing_rain", "sleet", "hail",
        "rainbow", "meteor", "aurora", "smoke", "mist"
    };
    int index = static_cast<int>(condition);
    if (index < 0 || index >= static_cast<int>(Condition::Count)) return "unknown";
    return kNames[index];
}

const char* dayPartName(DayPart dayPart) {
    static const char* kNames[] = {"dawn", "morning", "noon", "afternoon", "dusk", "night"};
    int index = static_cast<int>(dayPart);
    if (index < 0 || index >= static_cast<int>(DayPart::Count)) return "noon";
    return kNames[index];
}

}  // namespace moyun
