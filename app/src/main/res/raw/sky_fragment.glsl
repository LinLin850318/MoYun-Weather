precision mediump float;
varying vec2 vTexCoord;
varying float vHeight;
uniform float uTime;
uniform int uWeatherType;
uniform int uTimeOfDay;
uniform vec3 uTopColor;
uniform vec3 uBottomColor;
uniform float uSpeed;

// Simplex noise for cloud-like patterns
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
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.0;
        a *= 0.5;
    }
    return v;
}

void main() {
    // Base gradient
    vec3 color = mix(uBottomColor, uTopColor, vHeight);

    // Animated cloud noise for cloudy/overcast/rainy weather
    if (uWeatherType == 1 || uWeatherType == 2 || uWeatherType == 3 || uWeatherType == 5) {
        vec2 uv = vTexCoord * 3.0;
        uv.x += uTime * 0.02 * uSpeed;
        float n = fbm(uv);
        float cloudMask = smoothstep(0.35, 0.75, n);
        vec3 cloudColor = vec3(0.85, 0.88, 0.92);
        if (uWeatherType == 3 || uWeatherType == 5) {
            cloudColor = vec3(0.55, 0.6, 0.68);
        }
        color = mix(color, cloudColor, cloudMask * 0.6);
    }

    // Sun glow for sunny
    if (uWeatherType == 0) {
        vec2 sunPos = vec2(0.5 + sin(uTime * 0.05) * 0.1, 0.7);
        float dist = length(vTexCoord - sunPos);
        float glow = smoothstep(0.5, 0.0, dist);
        color += vec3(1.0, 0.9, 0.6) * glow * 0.3;
    }

    // Subtle vignette
    float vignette = 1.0 - 0.15 * length(vTexCoord - 0.5);
    color *= vignette;

    gl_FragColor = vec4(color, 1.0);
}
