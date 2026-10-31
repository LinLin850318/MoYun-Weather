#version 300 es

precision highp float;

#define PI 3.14159265

// in vec2 texCoord;
in vec2 vUv;
out vec4 o_FragColor;

uniform sampler2D bgColor;
uniform sampler2D Noise;

float getRandomLite(float value, float seed) {
    float r = texture(Noise, vec2(seed * 8.0, value * 8.0)).r;
    return r;
}


#define NOISE_GRANULARITY 0.00196078431 //0.5/255.0

float random(highp vec2 coords) {
    return fract(sin(dot(coords.xy, vec2(12.9898,78.233))) * 43758.5453);
}

void main()
{
    vec2 texUv = vec2(0.5, vUv.y);
    texUv += vec2(0.0, getRandomLite(vUv.x,vUv.y) * 0.056 * vUv.y);//纹理采样抖动偏移
    vec4 skyColor2 = texture(bgColor, texUv );
    skyColor2 += mix(-NOISE_GRANULARITY, NOISE_GRANULARITY, random(vUv));//颜色抖动
    o_FragColor = vec4(skyColor2.xyz, 1.0);
}
