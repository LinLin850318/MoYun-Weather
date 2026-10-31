#version 300 es
precision highp float;
in vec2 vUv;
uniform float uOpacity;
uniform vec4 uTopCol;
uniform vec4 uBottomCol;
uniform float uTime;
uniform float uFlashIntensity;

uniform float uLightStart;
uniform float uLightPeek;
uniform float uLightFade;

out vec4 oFragColor;

//#define DT 0.01666667
//#define EXPAND_PATH float(10.0 * DT)// 10帧用于显示全部路径
//#define MAIN_BRANCH_SHOW float(10.0 * DT)// 10帧用于显示主分支
//#define MAIN_BRANCH_FADE float(30.0 * DT)// 30帧用于淡出主分支
//#define SUB_BRANCH_FADE float(25.0 * DT)// 25帧用于淡出次分支
//
//#define LIGHT_START MAIN_BRANCH_SHOW - float(3.0 * DT) // 闪光开始时间（提前几帧闪光开始）
//#define LIGHT_PEEK MAIN_BRANCH_SHOW // 闪光到达峰值时间（显示主分支时间）
//#define LIGHT_FADE MAIN_BRANCH_SHOW + MAIN_BRANCH_FADE // 闪光淡出时间（主分支显示和淡出时间）

vec3 tonemapACES(in vec3 color) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 1.5;
    return clamp((color * (a * color + b)) / (color * (c * color + d) + e), 0.0, 1.0);
}

vec4 thunderLight() {
    // 动态强度曲线（带缓动的脉冲效果）
    float pulse = smoothstep(uLightStart, uLightPeek, uTime)
    * (1.0 - smoothstep(uLightPeek, uLightPeek + uLightFade, uTime));

    float intensity = uFlashIntensity * pulse * 2.0;

    // 亮度提升（非线性增强）
    vec4 flash = vec4(intensity * 0.8); // 基础白光
    flash *= mix(uBottomCol, uTopCol, vUv.y); // 闪光颜色
    return flash;
}

float flashFade(float x) {
    return x < 0.5 ? 4.0 * x * x * x : 1.0 - pow(-2.0 * x + 2.0, 3.0) / 2.0;
}

void main() {
    vec2 uv = vUv;


    vec4 flash = thunderLight();
    oFragColor = vec4(flash.rgb, flash.a * uOpacity);
//    oFragColor = vec4(0.0);
//    oFragColor = flash * flashFade(uv.y);

//    oFragColor.xyz  = tonemapACES(oFragColor.xyz);
//    oFragColor.xyz  = pow(oFragColor.xyz, vec3(1.0 / 2.2));

//    oFragColor.w    = (oFragColor.x + oFragColor.y + oFragColor.z) / 2.7;

//    oFragColor = vec4(1.0, 0.0, 0.0, 1.0);
}