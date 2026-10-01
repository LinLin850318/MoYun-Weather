package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 真实天空渲染引擎（移植自 ColorOS/OPPO 天气 GLSL 方案的等效实现，v1.9.12）。
 *
 * 三大真实感要素：
 *  1. **多档大气渐变天空**：4 段色停靠 + dither 纹理去色带（对照 gradient/bg.frag + gen_bg.frag）。
 *  2. **体积云**：点精灵云片采样程序化云纹，用 FBM 噪声位移 UV（对照 cloudy/cloudy.frag），
 *     多层叠加 + 景深雾化 → 蓬松有体积的积云 / 厚重层云。
 *  3. **纹理化粒子**：雨条/雪花/冰晶使用纹理 + 每粒子旋转 + 近大远小 + 景深模糊（对照 rain.vert/frag）。
 *
 * 所有贴图由 `tools/gen_sky_textures.py` 程序化生成（assets/sky），无第三方版权资源。
 */
class SkyRenderer(private val context: Context) {

    // ---- GPU 资源 ----
    private var progSky = 0
    private var progCloud = 0
    private var progParticle = 0
    private var progGlow = 0

    private var texCloudPuff = 0
    private var texCloudPuff2 = 0
    private var texCloudLayer = 0
    private var texNoise = 0
    private var texDither = 0
    private var texRain = 0
    private var texSnow = 0
    private var texHail = 0
    private var texGlow = 0
    private var texStar = 0

    private var quadBuf: FloatBuffer? = null

    val ready: Boolean get() = progSky != 0 && progCloud != 0

    // ------------------------------------------------------------------
    // 着色器源码
    // ------------------------------------------------------------------
    companion object {
        private const val QUAD_VERTEX = """
            #version 300 es
            in vec2 a_pos;
            out vec2 v_uv;
            void main() {
                v_uv = a_pos * 0.5 + 0.5;
                gl_Position = vec4(a_pos, 0.0, 1.0);
            }
        """

        /** 多档大气渐变 + dither 去色带（对照 gradient/bg.frag、bg/gen_bg.frag） */
        private const val SKY_FRAGMENT = """
            #version 300 es
            precision highp float;
            in vec2 v_uv;
            out vec4 fragColor;
            uniform vec3 u_c0;   // 顶部
            uniform vec3 u_c1;
            uniform vec3 u_c2;
            uniform vec3 u_c3;   // 底部
            uniform vec3 u_c0b;  // 目标天气（过渡用）
            uniform vec3 u_c1b;
            uniform vec3 u_c2b;
            uniform vec3 u_c3b;
            uniform float u_blend;    // 0=当前 1=目标
            uniform float u_time;
            uniform sampler2D u_dither;
            uniform vec2 u_res;

            vec3 ramp(vec3 a, vec3 b, vec3 c, vec3 d, float t) {
                // t: 0=底(a) 1=顶(d)，b/c 为中间两档
                float s = clamp(t, 0.0, 1.0) * 3.0; // 0..3
                if (s < 1.0) return mix(a, b, s);
                if (s < 2.0) return mix(b, c, s - 1.0);
                return mix(c, d, s - 2.0);
            }

            void main() {
                float t = 1.0 - v_uv.y; // 0 底 1 顶
                vec3 cur = ramp(u_c3, u_c2, u_c1, u_c0, t);
                vec3 dst = ramp(u_c3b, u_c2b, u_c1b, u_c0b, t);
                vec3 color = mix(cur, dst, clamp(u_blend, 0.0, 1.0));
                // dither 打散 8bit 色带
                float d = texture(u_dither, gl_FragCoord.xy / 128.0).r - 0.5;
                color += d / 255.0 * 1.6;
                fragColor = vec4(color, 1.0);
            }
        """

        /** 体积云：点精灵 + 噪声位移 UV（对照 cloudy/cloudy.frag） */
        private const val CLOUD_VERTEX = """
            #version 300 es
            in vec3 a_pos;       // NDC 位置 xyz
            in float a_size;     // 点大小(px)
            in float a_alpha;
            in float a_rot;      // 旋转
            in float a_texIdx;   // 0=puff 1=puff2 2=layer
            in float a_disp;     // 位移强度
            uniform float u_time;
            out float v_alpha;
            out float v_rot;
            out float v_texIdx;
            out float v_disp;
            out vec2 v_screen;
            out float v_depth;
            void main() {
                gl_Position = vec4(a_pos.xy, 0.0, 1.0);
                // 云缓慢横向飘移在 CPU 端更新；这里只做透视缩放
                gl_PointSize = a_size;
                v_alpha = a_alpha;
                v_rot = a_rot;
                v_texIdx = a_texIdx;
                v_disp = a_disp;
                v_screen = a_pos.xy;
                v_depth = a_size; // 大=近
            }
        """

        private const val CLOUD_FRAGMENT = """
            #version 300 es
            precision highp float;
            in float v_alpha;
            in float v_rot;
            in float v_texIdx;
            in float v_disp;
            in float v_depth;
            out vec4 fragColor;
            uniform sampler2D u_tex0;
            uniform sampler2D u_tex1;
            uniform sampler2D u_tex2;
            uniform sampler2D u_noise;
            uniform float u_time;
            uniform vec3 u_topColor;
            uniform vec3 u_bottomColor;

            void main() {
                // 旋转点坐标
                float x = gl_PointCoord.x - 0.5;
                float y = gl_PointCoord.y - 0.5;
                float c = cos(v_rot), s = sin(v_rot);
                vec2 nc = vec2(c * x - s * y, s * x + c * y) + 0.5;
                // 噪声位移 UV（体积感）
                vec2 noiseCoord = gl_PointCoord.st * 0.6 + vec2(u_time * 0.02, u_time * 0.013);
                float n = texture(u_noise, noiseCoord).r;
                nc += (n - 0.5) * v_disp;
                if (nc.x < 0.0 || nc.x > 1.0 || nc.y < 0.0 || nc.y > 1.0) discard;

                vec4 col;
                int idx = int(v_texIdx + 0.5);
                if (idx == 0) col = texture(u_tex0, nc);
                else if (idx == 1) col = texture(u_tex1, nc);
                else col = texture(u_tex2, nc);

                // 用噪声调制内部亮度，制造体积明暗
                col.rgb *= (0.86 + 0.28 * n);
                // 顶部光、底部影：随天气着色
                vec3 tint = mix(u_bottomColor, u_topColor, gl_PointCoord.y);
                col.rgb = mix(col.rgb * tint, col.rgb, 0.45);

                float a = col.a * v_alpha;
                if (a < 0.004) discard;
                fragColor = vec4(col.rgb, a);
            }
        """

        /** 纹理化粒子：雨条/雪花/冰晶，每粒子旋转 + 景深模糊（对照 rain.vert/frag） */
        private const val PARTICLE_VERTEX = """
            #version 300 es
            in vec2 a_pos;      // NDC 位置
            in float a_size;    // 点大小
            in float a_alpha;
            in float a_angle;   // 旋转角
            in float a_type;    // 0=雨 1=雪 2=冰晶 3=雾点
            in float a_blur;    // 景深模糊系数 0..1
            out float v_alpha;
            out float v_angle;
            out float v_type;
            out float v_blur;
            void main() {
                gl_Position = vec4(a_pos, 0.0, 1.0);
                gl_PointSize = a_size;
                v_alpha = a_alpha;
                v_angle = a_angle;
                v_type = a_type;
                v_blur = a_blur;
            }
        """

        private const val PARTICLE_FRAGMENT = """
            #version 300 es
            precision highp float;
            in float v_alpha;
            in float v_angle;
            in float v_type;
            in float v_blur;
            out vec4 fragColor;
            uniform sampler2D u_texRain;
            uniform sampler2D u_texSnow;
            uniform sampler2D u_texHail;
            uniform float u_time;

            void main() {
                float x = gl_PointCoord.x - 0.5;
                float y = gl_PointCoord.y - 0.5;
                float c = cos(v_angle), s = sin(v_angle);
                vec2 uv = vec2(c * x - s * y, s * x + c * y) + 0.5;
                int t = int(v_type + 0.5);
                vec4 col;
                if (t == 0) {
                    col = texture(u_texRain, uv);
                    col.rgb = vec3(0.82, 0.88, 0.98);
                } else if (t == 1) {
                    col = texture(u_texSnow, uv);
                    col.rgb = vec3(1.0);
                } else if (t == 2) {
                    col = texture(u_texHail, uv);
                } else {
                    // 雾点：柔圆
                    float d = length(vec2(x, y));
                    float a = smoothstep(0.5, 0.1, d);
                    col = vec4(0.9, 0.92, 0.96, a);
                }
                float a = col.a * v_alpha;
                // 景深：远处模糊 → 用 alpha 衰减近似 + 缩小对比
                a *= (1.0 - v_blur * 0.7);
                if (a < 0.004) discard;
                fragColor = vec4(col.rgb, a);
            }
        """

        /** 天体柔光（太阳/月亮/闪电/星） */
        private const val GLOW_VERTEX = """
            #version 300 es
            in vec2 a_pos;
            in float a_size;
            in float a_alpha;
            in vec3 a_color;
            out float v_alpha;
            out vec3 v_color;
            void main() {
                gl_Position = vec4(a_pos, 0.0, 1.0);
                gl_PointSize = a_size;
                v_alpha = a_alpha;
                v_color = a_color;
            }
        """

        private const val GLOW_FRAGMENT = """
            #version 300 es
            precision mediump float;
            in float v_alpha;
            in vec3 v_color;
            out vec4 fragColor;
            uniform sampler2D u_glow;
            void main() {
                float a = texture(u_glow, gl_PointCoord).a;
                fragColor = vec4(v_color, a * v_alpha);
            }
        """
    }

    // ------------------------------------------------------------------
    // 初始化
    // ------------------------------------------------------------------
    fun init() {
        progSky = createProgram(QUAD_VERTEX, SKY_FRAGMENT)
        progCloud = createProgram(CLOUD_VERTEX, CLOUD_FRAGMENT)
        progParticle = createProgram(PARTICLE_VERTEX, PARTICLE_FRAGMENT)
        progGlow = createProgram(GLOW_VERTEX, GLOW_FRAGMENT)

        texCloudPuff = loadTexture("sky/cloud_puff.png")
        texCloudPuff2 = loadTexture("sky/cloud_puff2.png")
        texCloudLayer = loadTexture("sky/cloud_layer.png")
        texNoise = loadTexture("sky/noise.png")
        texDither = loadTexture("sky/dither.png")
        texRain = loadTexture("sky/rain_streak.png")
        texSnow = loadTexture("sky/snowflake.png")
        texHail = loadTexture("sky/hail.png")
        texGlow = loadTexture("sky/glow.png")
        texStar = loadTexture("sky/star.png")

        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        quadBuf = ByteBuffer.allocateDirect(quad.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        quadBuf?.put(quad); quadBuf?.position(0)
    }

    private fun loadTexture(asset: String): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        if (id == 0) return 0
        val bmp: Bitmap = try {
            context.assets.open(asset).use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) { null } ?: return 0
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return id
    }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------
    private fun bindTex(unit: Int, texId: Int, samplerLoc: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glUniform1i(samplerLoc, unit)
    }

    /** 绘制天空渐变 */
    fun drawSky(
        cTop: FloatArray, c1: FloatArray, c2: FloatArray, cBot: FloatArray,
        tTop: FloatArray, t1: FloatArray, t2: FloatArray, tBot: FloatArray,
        blend: Float, time: Float
    ) {
        GLES30.glUseProgram(progSky)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c0"), cTop[0], cTop[1], cTop[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c1"), c1[0], c1[1], c1[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c2"), c2[0], c2[1], c2[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c3"), cBot[0], cBot[1], cBot[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c0b"), tTop[0], tTop[1], tTop[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c1b"), t1[0], t1[1], t1[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c2b"), t2[0], t2[1], t2[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progSky, "u_c3b"), tBot[0], tBot[1], tBot[2])
        GLES30.glUniform1f(GLES30.glGetUniformLocation(progSky, "u_blend"), blend)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(progSky, "u_time"), time)
        bindTex(0, texDither, GLES30.glGetUniformLocation(progSky, "u_dither"))

        val posLoc = GLES30.glGetAttribLocation(progSky, "a_pos")
        GLES30.glEnableVertexAttribArray(posLoc)
        GLES30.glVertexAttribPointer(posLoc, 2, GLES30.GL_FLOAT, false, 0, quadBuf)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(posLoc)
    }

    /**
     * 绘制云层。cloudData 布局每项 6 float：x,y(NBC), size, alpha, rot, texIdx, disp
     * 实际用 7 float/项：x,y,size,alpha,rot,texIdx,disp
     */
    fun drawClouds(data: FloatArray, count: Int, time: Float, topColor: FloatArray, bottomColor: FloatArray) {
        if (count == 0) return
        GLES30.glUseProgram(progCloud)
        bindTex(0, texCloudPuff, GLES30.glGetUniformLocation(progCloud, "u_tex0"))
        bindTex(1, texCloudPuff2, GLES30.glGetUniformLocation(progCloud, "u_tex1"))
        bindTex(2, texCloudLayer, GLES30.glGetUniformLocation(progCloud, "u_tex2"))
        bindTex(3, texNoise, GLES30.glGetUniformLocation(progCloud, "u_noise"))
        GLES30.glUniform1f(GLES30.glGetUniformLocation(progCloud, "u_time"), time)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progCloud, "u_topColor"), topColor[0], topColor[1], topColor[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(progCloud, "u_bottomColor"), bottomColor[0], bottomColor[1], bottomColor[2])

        val buf = ByteBuffer.allocateDirect(count * 7 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(data, 0, count * 7); buf.position(0)

        val stride = 7 * 4
        val posLoc = GLES30.glGetAttribLocation(progCloud, "a_pos")
        val sizeLoc = GLES30.glGetAttribLocation(progCloud, "a_size")
        val alphaLoc = GLES30.glGetAttribLocation(progCloud, "a_alpha")
        val rotLoc = GLES30.glGetAttribLocation(progCloud, "a_rot")
        val texLoc = GLES30.glGetAttribLocation(progCloud, "a_texIdx")
        val dispLoc = GLES30.glGetAttribLocation(progCloud, "a_disp")

        GLES30.glEnableVertexAttribArray(posLoc)
        GLES30.glVertexAttribPointer(posLoc, 2, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(2)
        GLES30.glEnableVertexAttribArray(sizeLoc)
        GLES30.glVertexAttribPointer(sizeLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(3)
        GLES30.glEnableVertexAttribArray(alphaLoc)
        GLES30.glVertexAttribPointer(alphaLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(4)
        GLES30.glEnableVertexAttribArray(rotLoc)
        GLES30.glVertexAttribPointer(rotLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(5)
        GLES30.glEnableVertexAttribArray(texLoc)
        GLES30.glVertexAttribPointer(texLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(6)
        GLES30.glEnableVertexAttribArray(dispLoc)
        GLES30.glVertexAttribPointer(dispLoc, 1, GLES30.GL_FLOAT, false, stride, buf)

        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, count)

        GLES30.glDisableVertexAttribArray(posLoc)
        GLES30.glDisableVertexAttribArray(sizeLoc)
        GLES30.glDisableVertexAttribArray(alphaLoc)
        GLES30.glDisableVertexAttribArray(rotLoc)
        GLES30.glDisableVertexAttribArray(texLoc)
        GLES30.glDisableVertexAttribArray(dispLoc)
    }

    /** 绘制粒子。每项 6 float：x,y,size,alpha,angle,type,blur → 7 float */
    fun drawParticles(data: FloatArray, count: Int, time: Float) {
        if (count == 0) return
        GLES30.glUseProgram(progParticle)
        bindTex(0, texRain, GLES30.glGetUniformLocation(progParticle, "u_texRain"))
        bindTex(1, texSnow, GLES30.glGetUniformLocation(progParticle, "u_texSnow"))
        bindTex(2, texHail, GLES30.glGetUniformLocation(progParticle, "u_texHail"))
        GLES30.glUniform1f(GLES30.glGetUniformLocation(progParticle, "u_time"), time)

        val buf = ByteBuffer.allocateDirect(count * 7 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(data, 0, count * 7); buf.position(0)

        val stride = 7 * 4
        val posLoc = GLES30.glGetAttribLocation(progParticle, "a_pos")
        val sizeLoc = GLES30.glGetAttribLocation(progParticle, "a_size")
        val alphaLoc = GLES30.glGetAttribLocation(progParticle, "a_alpha")
        val angLoc = GLES30.glGetAttribLocation(progParticle, "a_angle")
        val typeLoc = GLES30.glGetAttribLocation(progParticle, "a_type")
        val blurLoc = GLES30.glGetAttribLocation(progParticle, "a_blur")

        GLES30.glEnableVertexAttribArray(posLoc)
        GLES30.glVertexAttribPointer(posLoc, 2, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(2); GLES30.glEnableVertexAttribArray(sizeLoc)
        GLES30.glVertexAttribPointer(sizeLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(3); GLES30.glEnableVertexAttribArray(alphaLoc)
        GLES30.glVertexAttribPointer(alphaLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(4); GLES30.glEnableVertexAttribArray(angLoc)
        GLES30.glVertexAttribPointer(angLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(5); GLES30.glEnableVertexAttribArray(typeLoc)
        GLES30.glVertexAttribPointer(typeLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(6); GLES30.glEnableVertexAttribArray(blurLoc)
        GLES30.glVertexAttribPointer(blurLoc, 1, GLES30.GL_FLOAT, false, stride, buf)

        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, count)

        GLES30.glDisableVertexAttribArray(posLoc)
        GLES30.glDisableVertexAttribArray(sizeLoc)
        GLES30.glDisableVertexAttribArray(alphaLoc)
        GLES30.glDisableVertexAttribArray(angLoc)
        GLES30.glDisableVertexAttribArray(typeLoc)
        GLES30.glDisableVertexAttribArray(blurLoc)
    }

    /** 绘制天体柔光。每项 6 float：x,y,size,alpha,r,g,b → 7 float */
    fun drawGlow(data: FloatArray, count: Int) {
        if (count == 0) return
        GLES30.glUseProgram(progGlow)
        bindTex(0, texGlow, GLES30.glGetUniformLocation(progGlow, "u_glow"))

        val buf = ByteBuffer.allocateDirect(count * 7 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(data, 0, count * 7); buf.position(0)

        val stride = 7 * 4
        val posLoc = GLES30.glGetAttribLocation(progGlow, "a_pos")
        val sizeLoc = GLES30.glGetAttribLocation(progGlow, "a_size")
        val alphaLoc = GLES30.glGetAttribLocation(progGlow, "a_alpha")
        val colorLoc = GLES30.glGetAttribLocation(progGlow, "a_color")

        GLES30.glEnableVertexAttribArray(posLoc)
        GLES30.glVertexAttribPointer(posLoc, 2, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(2); GLES30.glEnableVertexAttribArray(sizeLoc)
        GLES30.glVertexAttribPointer(sizeLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(3); GLES30.glEnableVertexAttribArray(alphaLoc)
        GLES30.glVertexAttribPointer(alphaLoc, 1, GLES30.GL_FLOAT, false, stride, buf)
        buf.position(4); GLES30.glEnableVertexAttribArray(colorLoc)
        GLES30.glVertexAttribPointer(colorLoc, 3, GLES30.GL_FLOAT, false, stride, buf)

        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, count)

        GLES30.glDisableVertexAttribArray(posLoc)
        GLES30.glDisableVertexAttribArray(sizeLoc)
        GLES30.glDisableVertexAttribArray(alphaLoc)
        GLES30.glDisableVertexAttribArray(colorLoc)
    }

    fun release() {
        val progs = intArrayOf(progSky, progCloud, progParticle, progGlow)
        for (p in progs) if (p != 0) GLES30.glDeleteProgram(p)
        val texs = intArrayOf(texCloudPuff, texCloudPuff2, texCloudLayer, texNoise, texDither,
            texRain, texSnow, texHail, texGlow, texStar)
        GLES30.glDeleteTextures(texs.size, texs, 0)
        progSky = 0; progCloud = 0; progParticle = 0; progGlow = 0
    }

    // ------------------------------------------------------------------
    // shader helpers
    // ------------------------------------------------------------------
    private fun createProgram(vs: String, fs: String): Int {
        val v = loadShader(GLES30.GL_VERTEX_SHADER, vs)
        val f = loadShader(GLES30.GL_FRAGMENT_SHADER, fs)
        if (v == 0 || f == 0) return 0
        val p = GLES30.glCreateProgram()
        GLES30.glAttachShader(p, v)
        GLES30.glAttachShader(p, f)
        GLES30.glLinkProgram(p)
        val st = IntArray(1)
        GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, st, 0)
        if (st[0] == 0) { GLES30.glDeleteProgram(p); return 0 }
        return p
    }

    private fun loadShader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        val st = IntArray(1)
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, st, 0)
        if (st[0] == 0) { GLES30.glDeleteShader(s); return 0 }
        return s
    }
}
