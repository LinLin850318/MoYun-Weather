#version 300 es

precision highp float;

#define PI 3.14159265

// in vec2 texCoord;
in vec2 vUv;
out vec4 o_FragColor;

uniform vec3 FrustumA;
uniform vec3 FrustumC;
uniform float percent;
uniform sampler2D Skylut;
uniform sampler2D SkyView_Interp;
uniform sampler2D Noise;

float getRandomLite(float value, float seed) {
    float r = texture(Noise, vec2(seed, value)).r;
    return r;
}

vec2 texCoord2uv(vec2 texCoord)
{
    texCoord.y = 1. - texCoord.y;
    vec3 dir = normalize(mix(FrustumA, FrustumC, texCoord.y));
    // 计算俯仰角
    float theta = asin(dir.y);
    // 将俯仰角转换为纹理坐标的v分量  这个转换会在地平线附近压缩更多的纹理像素
    float v = 0.5 + 0.5 * sign(theta) * sqrt(abs(theta) / (PI / 2.));
    return vec2(0.5, (v * 256.0 - 115.0) / 141.0 + getRandomLite(vUv.x,vUv.y) * 0.00175 * vUv.y);
}

const float NOISE_GRANULARITY = 0.3/255.0;

float random(highp vec2 coords) {
    return fract(sin(dot(coords.xy, vec2(12.9898,78.233))) * 43758.5453);
}

void main()
{
    vec2 texCoord = vUv;
    vec2 uv = texCoord2uv(texCoord);
    vec3 skyColor = texture(Skylut, uv).rgb;
    skyColor += mix(-NOISE_GRANULARITY, NOISE_GRANULARITY, random(vec2(vUv.x,1.0 - vUv.y)));
    vec2 texUv = vec2(0.5, vUv.y);
    o_FragColor = vec4(mix(texture(SkyView_Interp, texUv).rgb, skyColor, percent), 1.0);
}
