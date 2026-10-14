precision mediump float;
varying vec2 vTexCoord;
varying float vHeight;
uniform float uTime;
uniform int uWeatherType;
uniform int uTimeOfDay;
uniform vec3 uTopColor;
uniform vec3 uBottomColor;
uniform float uSpeed;

// Simplex noise for clouds
float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p *= 2.0;
        a *= 0.5;
    }
    return v;
}

// 多层太阳光晕（参考小米天气 bloom 效果）
vec3 sunGlow(vec2 uv, vec2 sunPos, float time) {
    float dist = length(uv - sunPos);

    // 核心亮斑
    float core = smoothstep(0.06, 0.0, dist);
    // 内层暖黄光晕
    float inner = smoothstep(0.25, 0.0, dist) * 0.55;
    // 中层淡金光晕
    float mid = smoothstep(0.55, 0.0, dist) * 0.25;
    // 外层大气散射光晕
    float outer = smoothstep(0.9, 0.0, dist) * 0.12;

    // 轻微脉动
    float pulse = 1.0 + 0.04 * sin(time * 0.5);

    vec3 coreColor = vec3(1.0, 0.98, 0.92);
    vec3 innerColor = vec3(1.0, 0.9, 0.55);
    vec3 midColor = vec3(1.0, 0.82, 0.35);
    vec3 outerColor = vec3(0.65, 0.78, 1.0);

    return coreColor * core * pulse
         + innerColor * inner * pulse
         + midColor * mid
         + outerColor * outer;
}

void main() {
    // 基础天空渐变（顶部深蓝 → 地平线浅蓝，模拟大气散射）
    vec3 skyTop = mix(vec3(0.15, 0.4, 0.8), uTopColor, 0.4);
    vec3 skyBottom = mix(vec3(0.65, 0.78, 0.95), uBottomColor, 0.4);

    float horizon = smoothstep(0.0, 0.35, vHeight);
    vec3 color = mix(skyBottom, skyTop, horizon);

    // 晴天：多层太阳光晕
    if (uWeatherType == 0) {
        vec2 sunPos = vec2(0.28 + sin(uTime * 0.03) * 0.12, 0.72);
        color += sunGlow(vTexCoord, sunPos, uTime);
    }

    // 多云/阴天/雨天：程序化云层
    if (uWeatherType == 1 || uWeatherType == 2 || uWeatherType == 3 || uWeatherType == 5) {
        vec2 uv = vTexCoord * 4.0;
        uv.x += uTime * 0.015 * uSpeed;
        uv.y += uTime * 0.004 * uSpeed;

        float n = fbm(uv);
        float cloudMask = smoothstep(0.3, 0.7, n);

        vec3 cloudColor;
        if (uWeatherType == 3 || uWeatherType == 5) {
            cloudColor = vec3(0.45, 0.5, 0.58);  // 雨/雪天灰云
        } else if (uWeatherType == 2) {
            cloudColor = vec3(0.6, 0.65, 0.72);   // 阴天深灰
        } else {
            cloudColor = vec3(0.9, 0.92, 0.95);   // 多云白云
        }

        // 云层明暗变化
        float shade = fbm(uv * 2.0 + vec2(0.5, 0.3));
        cloudColor *= 0.85 + shade * 0.3;

        color = mix(color, cloudColor, cloudMask * 0.7);
    }

    // 夜晚：星空 + 暗化天空
    if (uTimeOfDay == 1) {
        vec2 starUv = vTexCoord * 50.0;
        float star = step(0.985, hash(floor(starUv)));
        float twinkle = 0.5 + 0.5 * sin(uTime * 3.0 + hash(floor(starUv)) * 100.0);
        color += vec3(1.0) * star * twinkle * 0.9;
        color *= vec3(0.12, 0.15, 0.3);
    }

    // 暗角
    float vignette = 1.0 - 0.18 * length(vTexCoord - 0.5);
    color *= vignette;

    gl_FragColor = vec4(color, 1.0);
}
