package com.moyun.weather.dlam.ui.weather.gl

/**
 * GLSL着色器源码
 * 移植自OPPO天气(com.coloros.weather2)的GLSL着色器
 * 简化为2D正交投影，保留核心视觉效果
 */
object WeatherShaders {

    // ===== 天空渐变背景着色器 =====
    const val SKY_VERTEX = """
        attribute vec4 a_Position;
        attribute vec2 a_TexCoord;
        varying vec2 v_TexCoord;
        void main() {
            v_TexCoord = a_TexCoord;
            gl_Position = a_Position;
        }
    """

    const val SKY_FRAGMENT = """
        precision mediump float;
        varying vec2 v_TexCoord;
        uniform vec3 u_TopColor;
        uniform vec3 u_BottomColor;
        uniform float u_Time;
        void main() {
            float t = v_TexCoord.y;
            vec3 color = mix(u_BottomColor, u_TopColor, t);
            // 微妙的噪点纹理，增加天空质感
            float noise = fract(sin(dot(v_TexCoord * 100.0, vec2(12.9898, 78.233))) * 43758.5453);
            color += (noise - 0.5) * 0.015;
            gl_FragColor = vec4(color, 1.0);
        }
    """

    // ===== 雨滴粒子着色器（移植自OPPO rain.vert/rain.frag）=====
    const val RAIN_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Alpha;
        attribute float a_Speed;
        uniform float u_Time;
        uniform float u_SpeedMultiplier;
        uniform vec2 u_Resolution;
        varying float v_Alpha;
        varying float v_Length;
        void main() {
            float speed = a_Speed * u_SpeedMultiplier;
            float y = mod(a_Position.y - u_Time * speed, 1.2) - 0.1;
            float x = a_Position.x + sin(u_Time * 2.0 + a_Position.y * 10.0) * 0.003;
            gl_Position = vec4(x * 2.0 - 1.0, y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.003;
            v_Alpha = a_Alpha;
            v_Length = a_Size;
        }
    """

    const val RAIN_FRAGMENT = """
        precision mediump float;
        varying float v_Alpha;
        varying float v_Length;
        void main() {
            vec2 coord = gl_PointCoord - 0.5;
            // 细长雨滴形状
            float dist = abs(coord.x);
            if (dist > 0.15) discard;
            float alpha = (1.0 - dist / 0.15) * v_Alpha;
            // 雨滴上下渐隐
            alpha *= 1.0 - abs(coord.y) * 1.5;
            gl_FragColor = vec4(0.78, 0.85, 0.92, alpha * 0.7);
        }
    """

    // ===== 云朵粒子着色器（移植自OPPO cloudy.frag）=====
    const val CLOUD_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Alpha;
        attribute float a_Speed;
        uniform float u_Time;
        uniform float u_SpeedMultiplier;
        uniform vec2 u_Resolution;
        varying float v_Alpha;
        void main() {
            float x = mod(a_Position.x + u_Time * a_Speed * u_SpeedMultiplier * 0.02, 1.4) - 0.2;
            gl_Position = vec4(x * 2.0 - 1.0, a_Position.y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.x * 0.15;
            v_Alpha = a_Alpha;
        }
    """

    const val CLOUD_FRAGMENT = """
        precision mediump float;
        varying float v_Alpha;
        uniform vec3 u_CloudColor;
        uniform vec3 u_HighlightColor;
        uniform vec3 u_ShadowColor;
        void main() {
            vec2 coord = gl_PointCoord - 0.5;
            float dist = length(coord);
            if (dist > 0.5) discard;
            // 径向渐变：中心高光→主体→边缘阴影
            float alpha = smoothstep(0.5, 0.1, dist);
            vec3 color = mix(u_ShadowColor, u_CloudColor, smoothstep(0.5, 0.25, dist));
            color = mix(color, u_HighlightColor, smoothstep(0.25, 0.0, dist));
            gl_FragColor = vec4(color, alpha * v_Alpha);
        }
    """

    // ===== 雪花粒子着色器 =====
    const val SNOW_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Alpha;
        attribute float a_Speed;
        uniform float u_Time;
        uniform float u_SpeedMultiplier;
        uniform vec2 u_Resolution;
        varying float v_Alpha;
        void main() {
            float speed = a_Speed * u_SpeedMultiplier;
            float y = mod(a_Position.y - u_Time * speed, 1.2) - 0.1;
            float x = a_Position.x + sin(u_Time * 1.5 + a_Position.y * 8.0) * 0.01;
            gl_Position = vec4(x * 2.0 - 1.0, y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.004;
            v_Alpha = a_Alpha;
        }
    """

    const val SNOW_FRAGMENT = """
        precision mediump float;
        varying float v_Alpha;
        void main() {
            vec2 coord = gl_PointCoord - 0.5;
            float dist = length(coord);
            if (dist > 0.5) discard;
            float alpha = smoothstep(0.5, 0.0, dist) * v_Alpha;
            gl_FragColor = vec4(1.0, 1.0, 1.0, alpha);
        }
    """

    // ===== 星星粒子着色器（夜间）=====
    const val STAR_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Phase;
        uniform float u_Time;
        uniform vec2 u_Resolution;
        varying float v_Brightness;
        void main() {
            gl_Position = vec4(a_Position.x * 2.0 - 1.0, a_Position.y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.002;
            v_Brightness = 0.5 + 0.5 * sin(u_Time * 2.0 + a_Phase);
        }
    """

    const val STAR_FRAGMENT = """
        precision mediump float;
        varying float v_Brightness;
        void main() {
            vec2 coord = gl_PointCoord - 0.5;
            float dist = length(coord);
            if (dist > 0.5) discard;
            float alpha = smoothstep(0.5, 0.0, dist) * v_Brightness * 0.9;
            gl_FragColor = vec4(0.95, 0.97, 1.0, alpha);
        }
    """

    // ===== 太阳/月亮着色器 =====
    const val SUN_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        uniform vec2 u_Resolution;
        void main() {
            gl_Position = vec4(a_Position.x * 2.0 - 1.0, a_Position.y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.08;
        }
    """

    const val SUN_FRAGMENT = """
        precision mediump float;
        uniform vec3 u_Color;
        uniform float u_Time;
        void main() {
            vec2 coord = gl_PointCoord - 0.5;
            float dist = length(coord);
            if (dist > 0.5) discard;
            // 核心+光晕
            float core = smoothstep(0.3, 0.0, dist);
            float glow = smoothstep(0.5, 0.1, dist) * 0.5;
            float alpha = core + glow;
            // 光芒脉动
            float rays = 1.0 + 0.05 * sin(u_Time * 2.0);
            gl_FragColor = vec4(u_Color * rays, alpha);
        }
    """

    // ===== 闪电着色器 =====
    const val LIGHTNING_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Alpha;
        uniform float u_Time;
        varying float v_Alpha;
        void main() {
            gl_Position = vec4(a_Position.x * 2.0 - 1.0, a_Position.y * 2.0 - 1.0, 0.0, 1.0);
            v_Alpha = a_Alpha;
        }
    """

    const val LIGHTNING_FRAGMENT = """
        precision mediump float;
        varying float v_Alpha;
        void main() {
            gl_FragColor = vec4(0.8, 0.9, 1.0, v_Alpha);
        }
    """
}
