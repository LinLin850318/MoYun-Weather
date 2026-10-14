#version 300 es

precision highp float;

#define PI 3.14159265

// in vec2 texCoord;
in vec2 vUv;
out vec4 o_FragColor;

uniform vec3 SunDirection;

uniform vec3 FrustumA;
uniform vec3 FrustumB;
uniform vec3 FrustumC;
uniform vec3 FrustumD;
uniform sampler2D SkyView;

vec2 texCoord2uv(vec2 texCoord)
{
    texCoord.y = 1. - texCoord.y;

    // 计算当前像素点的视线方向
    vec3 dir = normalize(mix(
    mix(FrustumA, FrustumB, texCoord.x),
    mix(FrustumC, FrustumD, texCoord.x),
    texCoord.y));

    // 计算方位角
    // float phi = atan(dir.z, dir.x);
    // // 将方位角转换为纹理坐标的u分量。
    // float u = phi / (2. * PI);

    // 计算俯仰角
    float theta = asin(dir.y);

    // 将俯仰角转换为纹理坐标的v分量  这个转换会在地平线附近压缩更多的纹理像素
    float v = 0.5 + 0.5 * sign(theta) * sqrt(abs(theta) / (PI / 2.));
    // 将v分量翻转，使天空盒的底部对应纹理的顶部。
    // v = 1. -v;

    float u = SunDirection.y;

    return vec2(u, v);
}

void main()
{
    vec2 texCoord = vUv;

    vec2 uv = texCoord2uv(texCoord);

    // 从天空盒纹理中获取当前像素点的颜色。
    vec3 skyColor = texture(SkyView, uv, 0.).rgb;
    o_FragColor = vec4(skyColor, 1.);
}
