// =============================================================================
//  Moyun Native Engine — 基础数学库
//  自研实现，替代厂商 libhyper_opengl 中的数学与几何基础设施。
//  设计约束：
//    * 不依赖 STL 之外的重型库，编译期常量优先；
//    * 所有函数在 -ffast-math 下仍保持确定性（不使用未定义行为）；
//    * 角度统一使用弧度，颜色统一使用 0..1 线性空间。
// =============================================================================
#ifndef MOYUN_MATH_H
#define MOYUN_MATH_H

#include <cmath>
#include <cstdint>
#include <cstring>
#include <algorithm>

namespace moyun {
namespace math {

constexpr float kPi = 3.14159265358979323846f;
constexpr float kTwoPi = 6.28318530717958647692f;
constexpr float kHalfPi = 1.57079632679489661923f;
constexpr float kEpsilon = 1e-6f;
constexpr float kDegToRad = kPi / 180.0f;
constexpr float kRadToDeg = 180.0f / kPi;

inline float clampf(float v, float lo, float hi) {
    return v < lo ? lo : (v > hi ? hi : v);
}

inline float saturate(float v) { return clampf(v, 0.0f, 1.0f); }

inline float lerpf(float a, float b, float t) { return a + (b - a) * t; }

inline float inverseLerp(float a, float b, float v) {
    return std::fabs(b - a) < kEpsilon ? 0.0f : saturate((v - a) / (b - a));
}

inline float smoothstep(float edge0, float edge1, float x) {
    float t = inverseLerp(edge0, edge1, x);
    return t * t * (3.0f - 2.0f * t);
}

inline float smootherstep(float edge0, float edge1, float x) {
    float t = inverseLerp(edge0, edge1, x);
    return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
}

inline float easeInQuad(float t) { return t * t; }
inline float easeOutQuad(float t) { return 1.0f - (1.0f - t) * (1.0f - t); }
inline float easeInOutQuad(float t) {
    return t < 0.5f ? 2.0f * t * t : 1.0f - std::pow(-2.0f * t + 2.0f, 2.0f) * 0.5f;
}
inline float easeInOutCubic(float t) {
    return t < 0.5f ? 4.0f * t * t * t : 1.0f - std::pow(-2.0f * t + 2.0f, 3.0f) * 0.5f;
}

struct Vec2 {
    float x = 0.0f;
    float y = 0.0f;
    Vec2() = default;
    Vec2(float xv, float yv) : x(xv), y(yv) {}
    Vec2 operator+(const Vec2& o) const { return {x + o.x, y + o.y}; }
    Vec2 operator-(const Vec2& o) const { return {x - o.x, y - o.y}; }
    Vec2 operator*(float s) const { return {x * s, y * s}; }
    Vec2 operator/(float s) const { return s == 0.0f ? Vec2() : Vec2(x / s, y / s); }
    Vec2& operator+=(const Vec2& o) { x += o.x; y += o.y; return *this; }
    Vec2& operator-=(const Vec2& o) { x -= o.x; y -= o.y; return *this; }
    Vec2& operator*=(float s) { x *= s; y *= s; return *this; }
    float length() const { return std::sqrt(x * x + y * y); }
    float lengthSq() const { return x * x + y * y; }
    Vec2 normalized() const {
        float len = length();
        return len > kEpsilon ? Vec2(x / len, y / len) : Vec2();
    }
};

inline float dot(const Vec2& a, const Vec2& b) { return a.x * b.x + a.y * b.y; }
inline float cross(const Vec2& a, const Vec2& b) { return a.x * b.y - a.y * b.x; }

struct Vec3 {
    float x = 0.0f;
    float y = 0.0f;
    float z = 0.0f;
    Vec3() = default;
    Vec3(float xv, float yv, float zv) : x(xv), y(yv), z(zv) {}
    explicit Vec3(float s) : x(s), y(s), z(s) {}
    Vec3 operator+(const Vec3& o) const { return {x + o.x, y + o.y, z + o.z}; }
    Vec3 operator-(const Vec3& o) const { return {x - o.x, y - o.y, z - o.z}; }
    Vec3 operator*(float s) const { return {x * s, y * s, z * s}; }
    Vec3 operator*(const Vec3& o) const { return {x * o.x, y * o.y, z * o.z}; }
    Vec3 operator/(float s) const { return s == 0.0f ? Vec3() : Vec3(x / s, y / s, z / s); }
    Vec3& operator+=(const Vec3& o) { x += o.x; y += o.y; z += o.z; return *this; }
    Vec3& operator-=(const Vec3& o) { x -= o.x; y -= o.y; z -= o.z; return *this; }
    Vec3& operator*=(float s) { x *= s; y *= s; z *= s; return *this; }
    float length() const { return std::sqrt(x * x + y * y + z * z); }
    float lengthSq() const { return x * x + y * y + z * z; }
    Vec3 normalized() const {
        float len = length();
        return len > kEpsilon ? Vec3(x / len, y / len, z / len) : Vec3();
    }
};

inline float dot(const Vec3& a, const Vec3& b) { return a.x * b.x + a.y * b.y + a.z * b.z; }
inline Vec3 cross(const Vec3& a, const Vec3& b) {
    return {a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x};
}
inline Vec3 lerp(const Vec3& a, const Vec3& b, float t) {
    return {lerpf(a.x, b.x, t), lerpf(a.y, b.y, t), lerpf(a.z, b.z, t)};
}
inline float length(const Vec3& v) { return v.length(); }

struct Vec4 {
    float x = 0.0f;
    float y = 0.0f;
    float z = 0.0f;
    float w = 0.0f;
    Vec4() = default;
    Vec4(float xv, float yv, float zv, float wv) : x(xv), y(yv), z(zv), w(wv) {}
    explicit Vec4(float s) : x(s), y(s), z(s), w(s) {}
    Vec4 operator+(const Vec4& o) const { return {x + o.x, y + o.y, z + o.z, w + o.w}; }
    Vec4 operator-(const Vec4& o) const { return {x - o.x, y - o.y, z - o.z, w - o.w}; }
    Vec4 operator*(float s) const { return {x * s, y * s, z * s, w * s}; }
    Vec4& operator+=(const Vec4& o) { x += o.x; y += o.y; z += o.z; w += o.w; return *this; }
    float& operator[](int i) { return (&x)[i]; }
    const float& operator[](int i) const { return (&x)[i]; }
};

inline float dot(const Vec4& a, const Vec4& b) {
    return a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w;
}

struct Color {
    float r = 1.0f;
    float g = 1.0f;
    float b = 1.0f;
    float a = 1.0f;
    Color() = default;
    Color(float rv, float gv, float bv, float av = 1.0f) : r(rv), g(gv), b(bv), a(av) {}
    explicit Color(const Vec3& v, float av = 1.0f) : r(v.x), g(v.y), b(v.z), a(av) {}
    Vec3 rgb() const { return {r, g, b}; }
    static Color fromHex(uint32_t rgba) {
        return Color(((rgba >> 24) & 0xFF) / 255.0f,
                     ((rgba >> 16) & 0xFF) / 255.0f,
                     ((rgba >> 8) & 0xFF) / 255.0f,
                     (rgba & 0xFF) / 255.0f);
    }
};

inline Color lerp(const Color& a, const Color& b, float t) {
    return Color(lerpf(a.r, b.r, t), lerpf(a.g, b.g, t),
                 lerpf(a.b, b.b, t), lerpf(a.a, b.a, t));
}

struct Mat4 {
    float m[16];
    Mat4() { std::memset(m, 0, sizeof(m)); }
    static Mat4 identity() {
        Mat4 out;
        out.m[0] = out.m[5] = out.m[10] = out.m[15] = 1.0f;
        return out;
    }
    static Mat4 translation(float x, float y, float z) {
        Mat4 out = identity();
        out.m[12] = x; out.m[13] = y; out.m[14] = z;
        return out;
    }
    static Mat4 scale(float x, float y, float z) {
        Mat4 out;
        out.m[0] = x; out.m[5] = y; out.m[10] = z; out.m[15] = 1.0f;
        return out;
    }
    static Mat4 rotationZ(float radians) {
        Mat4 out = identity();
        float c = std::cos(radians);
        float s = std::sin(radians);
        out.m[0] = c; out.m[1] = s;
        out.m[4] = -s; out.m[5] = c;
        return out;
    }
    Mat4 operator*(const Mat4& o) const {
        Mat4 out;
        for (int row = 0; row < 4; ++row) {
            for (int col = 0; col < 4; ++col) {
                float sum = 0.0f;
                for (int k = 0; k < 4; ++k) {
                    sum += m[k * 4 + row] * o.m[col * 4 + k];
                }
                out.m[col * 4 + row] = sum;
            }
        }
        return out;
    }
    Vec4 operator*(const Vec4& v) const {
        return Vec4(m[0] * v.x + m[4] * v.y + m[8] * v.z + m[12] * v.w,
                    m[1] * v.x + m[5] * v.y + m[9] * v.z + m[13] * v.w,
                    m[2] * v.x + m[6] * v.y + m[10] * v.z + m[14] * v.w,
                    m[3] * v.x + m[7] * v.y + m[11] * v.z + m[15] * v.w);
    }
};

// ---------------------------------------------------------------------------
// 确定性伪随机：同一 seed 在任意设备产生相同序列，用于粒子初始化与闪电分支。
// ---------------------------------------------------------------------------
class Rng {
public:
    explicit Rng(uint32_t seed = 0x9E3779B9u) : state_(seed ? seed : 0x9E3779B9u) {}
    void reseed(uint32_t seed) { state_ = seed ? seed : 0x9E3779B9u; }
    uint32_t nextU32() {
        state_ ^= state_ << 13;
        state_ ^= state_ >> 17;
        state_ ^= state_ << 5;
        return state_;
    }
    float nextFloat() { return static_cast<float>(nextU32() & 0xFFFFFF) / 16777216.0f; }
    float range(float lo, float hi) { return lo + (hi - lo) * nextFloat(); }
    int rangeInt(int lo, int hi) {
        if (hi <= lo) return lo;
        return lo + static_cast<int>(nextU32() % static_cast<uint32_t>(hi - lo));
    }
    bool chance(float probability) { return nextFloat() < probability; }
private:
    uint32_t state_;
};

// ---------------------------------------------------------------------------
// 颜色空间转换：引擎内部统一线性颜色，输出前再转 sRGB。
// ---------------------------------------------------------------------------
inline float linearToSrgb(float v) {
    v = saturate(v);
    return v <= 0.0031308f ? v * 12.92f : 1.055f * std::pow(v, 1.0f / 2.4f) - 0.055f;
}
inline float srgbToLinear(float v) {
    v = saturate(v);
    return v <= 0.04045f ? v / 12.92f : std::pow((v + 0.055f) / 1.055f, 2.4f);
}
inline Color linearToSrgb(const Color& c) {
    return Color(linearToSrgb(c.r), linearToSrgb(c.g), linearToSrgb(c.b), c.a);
}

// ---------------------------------------------------------------------------
// 方位角与高度角：天气场景需要按太阳位置着色，输入为 0..24 小时。
// ---------------------------------------------------------------------------
inline float solarElevation(float hour, float latitudeDegrees) {
    float dayFraction = (hour - 6.0f) / 12.0f;
    float seasonal = std::sin(latitudeDegrees * kDegToRad) * 0.35f;
    float elevation = std::sin(dayFraction * kPi) * (0.95f + seasonal);
    return elevation;
}

inline float solarAzimuth(float hour) {
    return (hour / 24.0f) * kTwoPi - kPi * 0.5f;
}

}  // namespace math
}  // namespace moyun

#endif  // MOYUN_MATH_H
