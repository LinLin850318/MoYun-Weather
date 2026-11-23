package com.moyun.weather.dlam.render

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * WeatherGLRenderer —— GLES2/3 实时天气天空+云+雨雪粒子渲染器（v2.1.0）。
 *
 * 设计要点：
 *  - 全屏四边形，单 pass fragment shader 直接输出天空渐变 + FBM 云 + 程序化雨丝/雪粒。
 *  - 优先尝试加载 assets/glsl/ 下已抽取的 GLSL ES 3.0 源码（bg_sky.glsl /
 *    cloud_fragment_shader.glsl），做 in/out→varying/gl_FragColor 的 GLES2 适配；
 *    任何一步编译/链接失败都自动回退到内置 self-contained shader，绝不黑屏闪退。
 *  - 所有 GL 调用包 runCatching，致命错误通过 [onFatal] 回调主线程降级。
 *  - 对外 uniform：uTime / uResolution / uSunElevation / uDayNight /
 *    uCloudCover / uRainIntensity / uSnowIntensity / uThemeTint。
 */
class WeatherGLRenderer(
    private val context: Context,
    private val onFatal: (Throwable) -> Unit
) : GLSurfaceView.Renderer {

    /** 已完成的绘制帧数（GL 线程写入，主线程读取）。用于判断上下文是否真的在出帧。 */
    @Volatile
    private var drawnFrames = 0L

    fun frames(): Long = drawnFrames

    companion object {
        private const val TAG = "WeatherGLRenderer"
        private const val ASSET_SKY = "glsl/bg_sky.glsl"
        private const val ASSET_CLOUD = "glsl/cloud_fragment_shader.glsl"

        // 内置兜底顶点 shader（GLES 1.00）
        private const val BUILTIN_VERT = """
            attribute vec2 aPos;
            varying vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        // 内置兜底 fragment shader：天空渐变 + FBM 云 + 雨丝/雪粒
        private const val BUILTIN_FRAG = """
            precision mediump float;
            varying vec2 vUv;
            uniform float uTime;
            uniform vec2  uResolution;
            uniform float uSunElevation; // -1..1，0=日出日落，>0 白天，<0 夜晚
            uniform float uDayNight;     // 0=夜 1=昼
            uniform float uCloudCover;   // 0..1
            uniform float uRainIntensity;
            uniform float uSnowIntensity;
            uniform vec3  uThemeTint;    // 流光=青蓝，晨曦=暖金

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }
            float noise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
                           mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
            }
            float fbm(vec2 p) {
                float v = 0.0;
                float a = 0.5;
                for (int i = 0; i < 5; i++) {
                    v += a * noise(p);
                    p *= 2.03;
                    a *= 0.5;
                }
                return v;
            }

            void main() {
                vec2 uv = vUv;
                float h = uv.y; // 0=地平线 1=天顶

                // ---- 天空颜色：按太阳高度插值 ----
                // 白天冷蓝 / 夜间深蓝黑 / 晨昏橙粉
                float day = uDayNight;
                float elev = uSunElevation;
                float duskFactor = 1.0 - smoothstep(-0.15, 0.35, abs(elev)); // 靠近地平线时升高

                vec3 dayZenith   = mix(vec3(0.10, 0.25, 0.55), uThemeTint, 0.25);
                vec3 dayHorizon  = mix(vec3(0.55, 0.72, 0.92), uThemeTint, 0.15);
                vec3 nightZenith  = vec3(0.02, 0.03, 0.08);
                vec3 nightHorizon = vec3(0.08, 0.10, 0.18);
                vec3 duskZenith   = mix(dayZenith,  vec3(0.45, 0.20, 0.30), duskFactor);
                vec3 duskHorizon  = mix(dayHorizon, vec3(1.00, 0.55, 0.30), duskFactor);

                vec3 zenith  = mix(nightZenith,  mix(duskZenith,  dayZenith,  day),  day);
                vec3 horizon = mix(nightHorizon, mix(duskHorizon, dayHorizon, day), day);
                // 夜间无晨昏染色
                zenith  = mix(zenith,  nightZenith,  1.0 - day);
                horizon = mix(horizon, nightHorizon, 1.0 - day);

                vec3 sky = mix(horizon, zenith, pow(h, 0.55));

                // ---- 云：FBM 平移 ----
                vec2 cuv = uv * vec2(uResolution.x / max(uResolution.y, 1.0), 1.6);
                cuv += vec2(uTime * 0.015, uTime * 0.004);
                float cl = fbm(cuv * 2.2);
                cl = smoothstep(0.55 - uCloudCover * 0.45, 0.85, cl);
                // 云在天顶更厚、地平线下淡
                cl *= smoothstep(0.0, 0.25, h) * (0.6 + 0.4 * day);
                vec3 cloudColor = mix(
                    vec3(0.10, 0.10, 0.15),
                    mix(vec3(1.0), uThemeTint * 1.2 + 0.4, 0.3),
                    day
                );
                sky = mix(sky, cloudColor, cl * uCloudCover * 0.9);

                // ---- 雨丝： procedural streaks ----
                if (uRainIntensity > 0.01) {
                    float cols = 80.0;
                    vec2 rp = vec2(uv.x * cols, uv.y * 2.0 - uTime * 4.0);
                    float rnd = hash(floor(vec2(rp.x, rp.y * 0.5)));
                    float drop = smoothstep(0.985, 1.0, rnd);
                    float streak = smoothstep(0.0, 0.05, abs(fract(rp.y) - 0.5)) * 0.15;
                    sky += vec3(0.6, 0.7, 0.85) * drop * uRainIntensity * (0.4 + streak);
                }

                // ---- 雪粒：sparse dots ----
                if (uSnowIntensity > 0.01) {
                    vec2 sp = uv * 60.0;
                    sp += vec2(sin(uTime * 0.8 + uv.y * 6.0) * 0.5, -uTime * 1.5);
                    float s = hash(floor(sp));
                    float flake = smoothstep(0.92, 1.0, s);
                    sky += vec3(1.0) * flake * uSnowIntensity * 0.6;
                }

                // 底部轻微雾化
                sky = mix(sky, horizon, smoothstep(0.15, 0.0, h) * 0.3);

                gl_FragColor = vec4(sky, 1.0);
            }
        """
    }

    // ---- 渲染状态 ----
    @Volatile var weatherCondition: String = "sunny"
    @Volatile var dayNight: Boolean = true
    @Volatile var intensity: Float = 0.5f
    @Volatile var sunElevation: Float = 0.5f // -1..1
    @Volatile var themeTint: FloatArray = floatArrayOf(0.35f, 0.65f, 0.95f) // 默认青蓝

    private var program = 0
    private var fallbackActive = false
    private var quadBuffer: FloatBuffer? = null
    private var aPosLoc = 0
    private val uLoc = HashMap<String, Int>()
    private var startTime = System.nanoTime()

    fun setWeather(condition: String, isDay: Boolean, intensity01: Float) {
        weatherCondition = condition
        dayNight = isDay
        intensity = intensity01.coerceIn(0f, 1f)
        // 根据天气条件推导云量/雨/雪
        sunElevation = when (condition) {
            "sunny" -> if (isDay) 0.6f else -0.6f
            "cloudy" -> if (isDay) 0.35f else -0.4f
            "overcast" -> if (isDay) 0.15f else -0.3f
            "rain", "thunder" -> if (isDay) 0.1f else -0.3f
            "snow" -> if (isDay) 0.2f else -0.4f
            "fog" -> if (isDay) 0.25f else -0.2f
            else -> if (isDay) 0.5f else -0.5f
        }
    }

    /** 晨曦主题：压低太阳高度到日出角度（暖橙粉金） */
    fun setDawnMode() {
        sunElevation = 0.08f
        dayNight = true
        themeTint = floatArrayOf(1.0f, 0.65f, 0.35f)
    }

    /** 流光主题：青蓝冷调 */
    fun setFlowMode() {
        themeTint = floatArrayOf(0.25f, 0.65f, 0.95f)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        runCatching {
            GLES20.glClearColor(0.05f, 0.08f, 0.15f, 1f)
            program = buildProgram()
            if (program == 0) {
                fallbackActive = true
                program = buildBuiltinProgram()
            }
            if (program == 0) {
                onFatal(IllegalStateException("WeatherGLRenderer: both asset & builtin program failed"))
                return@runCatching
            }
            GLES20.glUseProgram(program)
            aPosLoc = GLES20.glGetAttribLocation(program, "aPos")
            listOf("uTime", "uResolution", "uSunElevation", "uDayNight",
                "uCloudCover", "uRainIntensity", "uSnowIntensity", "uThemeTint").forEach { name ->
                uLoc[name] = GLES20.glGetUniformLocation(program, name)
            }
            val verts = floatArrayOf(
                -1f, -1f,  1f, -1f, -1f,  1f,
                -1f,  1f,  1f, -1f,  1f,  1f
            )
            quadBuffer = ByteBuffer.allocateDirect(verts.size * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(verts); position(0) }
            startTime = System.nanoTime()
            Log.i(TAG, "WeatherGLRenderer onSurfaceCreated ok, fallback=$fallbackActive")
        }.onFailure { onFatal(it) }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        runCatching {
            GLES20.glViewport(0, 0, width, height)
            uLoc["uResolution"]?.let { GLES20.glUniform2f(it, width.toFloat(), height.toFloat()) }
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        runCatching {
            if (program == 0) return@runCatching
            drawnFrames++
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            GLES20.glUseProgram(program)
            val t = ((System.nanoTime() - startTime) / 1e9).toFloat()
            uLoc["uTime"]?.let { GLES20.glUniform1f(it, t) }
            uLoc["uSunElevation"]?.let { GLES20.glUniform1f(it, sunElevation) }
            uLoc["uDayNight"]?.let { GLES20.glUniform1f(it, if (dayNight) 1f else 0f) }
            val (cloud, rain, snow) = when (weatherCondition) {
                "cloudy" -> Triple(0.6f, 0f, 0f)
                "overcast" -> Triple(0.9f, 0f, 0f)
                "rain", "thunder" -> Triple(0.8f, intensity, 0f)
                "snow" -> Triple(0.7f, 0f, intensity)
                "fog" -> Triple(0.5f, 0f, 0f)
                else -> Triple(0.15f, 0f, 0f)
            }
            uLoc["uCloudCover"]?.let { GLES20.glUniform1f(it, cloud) }
            uLoc["uRainIntensity"]?.let { GLES20.glUniform1f(it, rain) }
            uLoc["uSnowIntensity"]?.let { GLES20.glUniform1f(it, snow) }
            uLoc["uThemeTint"]?.let { GLES20.glUniform3f(it, themeTint[0], themeTint[1], themeTint[2]) }

            quadBuffer?.let { buf ->
                buf.position(0)
                GLES20.glEnableVertexAttribArray(aPosLoc)
                GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, 0, buf)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
                GLES20.glDisableVertexAttribArray(aPosLoc)
            }
        }.onFailure {
            Log.e(TAG, "onDrawFrame failure", it)
            onFatal(it)
        }
    }

    // ---- shader 编译 ----
    private fun buildProgram(): Int {
        // 尝试加载 assets/glsl/bg_sky.glsl 与 cloud_fragment_shader.glsl，做 GLES2 适配。
        // 这些 shader 原本依赖 LUT 纹理/UBO，直接编译多半失败；失败时返回 0，外层回退内置。
        return runCatching {
            val skySrc = adaptAssetGles2(loadAsset(ASSET_SKY))
            val cloudSrc = adaptAssetGles2(loadAsset(ASSET_CLOUD))
            if (skySrc.isBlank() || cloudSrc.isBlank()) return@runCatching 0
            // 合并：sky 顶点 + 一段简化云逻辑（这里直接用 sky 作为 fragment，因为原 cloud 依赖 UBO）
            val vs = compile(GLES20.GL_VERTEX_SHADER, BUILTIN_VERT)
            val fs = compile(GLES20.GL_FRAGMENT_SHADER, skySrc)
            if (vs == 0 || fs == 0) return@runCatching 0
            link(vs, fs)
        }.getOrElse { 0 }
    }

    private fun buildBuiltinProgram(): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, BUILTIN_VERT)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, BUILTIN_FRAG)
        if (vs == 0 || fs == 0) return 0
        return link(vs, fs)
    }

    private fun link(vs: Int, fs: Int): Int {
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, vs)
        GLES20.glAttachShader(p, fs)
        GLES20.glLinkProgram(p)
        val status = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.w(TAG, "link failed: ${GLES20.glGetProgramInfoLog(p)}")
            GLES20.glDeleteProgram(p)
            return 0
        }
        return p
    }

    private fun compile(type: Int, src: String): Int {
        val sh = GLES20.glCreateShader(type)
        GLES20.glShaderSource(sh, src)
        GLES20.glCompileShader(sh)
        val status = IntArray(1)
        GLES20.glGetShaderiv(sh, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.w(TAG, "compile failed: ${GLES20.glGetShaderInfoLog(sh)}")
            GLES20.glDeleteShader(sh)
            return 0
        }
        return sh
    }

    /** Flutter GLSL ES 3.0 → GLES 1.00 文本适配：去 #version、in/out 转 varying/attribute、补 precision */
    private fun adaptAssetGles2(src: String): String {
        if (src.isBlank()) return ""
        val sb = StringBuilder()
        sb.append("precision mediump float;\n")
        src.lineSequence().forEach { line ->
            var l = line
            // 去掉 ES3 版本声明
            if (l.trimStart().startsWith("#version")) return@forEach
            // 去掉 layout / UBO / sampler-only 行（无法在 GLES2 无纹理环境编译）
            if (l.trimStart().startsWith("layout(")) return@forEach
            if (l.trimStart().startsWith("uniform sampler2D")) return@forEach
            if (l.trimStart().startsWith("uniform sampler")) return@forEach
            if (l.contains("texture(")) return@forEach
            if (l.contains("texture2D(")) return@forEach
            // ES3 in/out → ES2 varying
            l = l.replace(Regex("\\bin\\s+vec2\\s+(\\w+)"), "varying vec2 $1")
                .replace(Regex("\\bout\\s+vec4\\s+(\\w+)"), "") // 输出统一走 gl_FragColor
                .replace(Regex("\\bout\\s+(\\w+)\\s+(\\w+)"), "")
            // 末尾 o_FragColor/fragColor = xxx → gl_FragColor = xxx
            l = l.replace(Regex("\\bo_FragColor\\b"), "gl_FragColor")
                .replace(Regex("\\bfragColor\\b"), "gl_FragColor")
            sb.append(l).append('\n')
        }
        return sb.toString()
    }

    private fun loadAsset(path: String): String = runCatching {
        BufferedReader(InputStreamReader(context.assets.open(path))).useLines { it.joinToString("\n") }
    }.getOrDefault("")
}
