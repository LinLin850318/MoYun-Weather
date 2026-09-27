package com.moyun.weather.dlam.ui.weather

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/**
 * 天空天体层（自包含 GL，不污染现有粒子系统）。
 *
 * 参考 OPPO 天气（com.coloros.weather2）的晴天太阳/夜间星空/雷暴闪电效果，
 * 用项目自有着色器实现：
 *  - 白天 SUNNY：发光太阳（核心 + 光晕）
 *  - 夜间：闪烁星星 + 月亮（SUNNY/CLOUDY）
 *  - THUNDER：周期性双闪全屏白光
 *
 * 全部在 2D 裁剪空间（NDC）用点精灵绘制，无需投影矩阵。
 */
class CelestialLayer {

    private var programBody = 0
    private var programFlash = 0
    private var starBuffer: FloatBuffer? = null
    private var sunBuffer: FloatBuffer? = null
    private var moonBuffer: FloatBuffer? = null
    private var quadBuffer: FloatBuffer? = null
    private var starCount = 0
    private var width = 1f
    private var height = 1f

    fun init() {
        programBody = buildProgram(BODY_VERTEX, BODY_FRAGMENT)
        programFlash = buildProgram(FLASH_VERTEX, FLASH_FRAGMENT)
        buildBodies()
        // 全屏四边形（两个三角形）
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        quadBuffer = alloc(quad)
    }

    fun onSizeChanged(w: Int, h: Int) {
        width = w.coerceAtLeast(1).toFloat()
        height = h.coerceAtLeast(1).toFloat()
    }

    private fun buildBodies() {
        // 星星：主要分布在屏幕上半部 NDC
        starCount = 70
        val stars = FloatArray(starCount * STRIDE)
        for (i in 0 until starCount) {
            val b = i * STRIDE
            stars[b] = Random.nextFloat() * 1.9f - 0.95f       // x
            stars[b + 1] = 0.15f + Random.nextFloat() * 0.8f  // y（上半部）
            stars[b + 2] = 5f + Random.nextFloat() * 11f      // size px
            stars[b + 3] = Random.nextFloat()                 // phase
            stars[b + 4] = KIND_STAR
        }
        starBuffer = alloc(stars)

        // 太阳（右上）
        sunBuffer = alloc(floatArrayOf(0.58f, 0.62f, 150f, 0f, KIND_SUN))
        // 月亮（右上）
        moonBuffer = alloc(floatArrayOf(0.58f, 0.62f, 90f, 0f, KIND_MOON))
    }

    /**
     * @param type 当前天气
     * @param isNight 是否夜间
     * @param time 动画时间（秒）
     */
    fun draw(type: DynamicWeatherBackground.WeatherType, isNight: Boolean, time: Float) {
        // 1. 雷暴闪电（全屏白光）
        val flash = lightningAlpha(type, time)
        if (flash > 0.01f) drawFlash(flash)

        // 2. 天体
        GLES20.glUseProgram(programBody)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        val uTime = GLES20.glGetUniformLocation(programBody, "u_time")
        GLES20.glUniform1f(uTime, time)
        val uRes = GLES20.glGetUniformLocation(programBody, "u_resolution")
        GLES20.glUniform2f(uRes, width, height)

        if (isNight) {
            // 星星
            drawBodies(starBuffer, starCount)
            // 晴/多云夜间显示月亮
            if (type == DynamicWeatherBackground.WeatherType.SUNNY ||
                type == DynamicWeatherBackground.WeatherType.CLOUDY
            ) {
                drawBodies(moonBuffer, 1)
            }
        } else if (type == DynamicWeatherBackground.WeatherType.SUNNY) {
            // 白天晴天太阳
            drawBodies(sunBuffer, 1)
        }
    }

    private fun drawBodies(buffer: FloatBuffer?, count: Int) {
        buffer ?: return
        GLES20.glUseProgram(programBody)
        buffer.position(0)
        val pos = GLES20.glGetAttribLocation(programBody, "a_pos")
        val size = GLES20.glGetAttribLocation(programBody, "a_size")
        val phase = GLES20.glGetAttribLocation(programBody, "a_phase")
        val kind = GLES20.glGetAttribLocation(programBody, "a_kind")

        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, STRIDE * 4, buffer)
        buffer.position(2)
        GLES20.glEnableVertexAttribArray(size)
        GLES20.glVertexAttribPointer(size, 1, GLES20.GL_FLOAT, false, STRIDE * 4, buffer)
        buffer.position(3)
        GLES20.glEnableVertexAttribArray(phase)
        GLES20.glVertexAttribPointer(phase, 1, GLES20.GL_FLOAT, false, STRIDE * 4, buffer)
        buffer.position(4)
        GLES20.glEnableVertexAttribArray(kind)
        GLES20.glVertexAttribPointer(kind, 1, GLES20.GL_FLOAT, false, STRIDE * 4, buffer)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, count)
        GLES20.glDisableVertexAttribArray(pos)
        GLES20.glDisableVertexAttribArray(size)
        GLES20.glDisableVertexAttribArray(phase)
        GLES20.glDisableVertexAttribArray(kind)
    }

    private fun drawFlash(alpha: Float) {
        GLES20.glUseProgram(programFlash)
        quadBuffer?.position(0)
        val pos = GLES20.glGetAttribLocation(programFlash, "a_pos")
        val uAlpha = GLES20.glGetUniformLocation(programFlash, "u_alpha")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 0, quadBuffer)
        GLES20.glUniform1f(uAlpha, alpha.coerceIn(0f, 0.85f))
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(pos)
    }

    /** 雷暴周期性双闪 alpha 包络 */
    private fun lightningAlpha(type: DynamicWeatherBackground.WeatherType, time: Float): Float {
        if (type != DynamicWeatherBackground.WeatherType.THUNDER) return 0f
        val cycle = 4.5f
        val cycleIndex = floor(time / cycle)
        val t = time % cycle
        // 每个周期用伪随机决定闪电起始时刻（0..2.6s）
        val rnd = fract(sin(cycleIndex * 12.9898f + 78.233f) * 43758.5453f)
        val onset = rnd * 2.6f
        val lt = t - onset
        if (lt < 0f || lt > 0.7f) return 0f
        val mainFlash = exp(-lt * 9f)
        val second = 0.5f * exp(-(lt - 0.18f).coerceAtLeast(0f) * 12f)
        return (mainFlash + second) * 0.75f
    }

    private fun fract(v: Float): Float = v - floor(v)

    private fun alloc(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            .put(data).position(0) as FloatBuffer

    private fun buildProgram(vs: String, fs: String): Int {
        val vertex = loadShader(GLES20.GL_VERTEX_SHADER, vs)
        val fragment = loadShader(GLES20.GL_FRAGMENT_SHADER, fs)
        return GLES20.glCreateProgram().apply {
            GLES20.glAttachShader(this, vertex)
            GLES20.glAttachShader(this, fragment)
            GLES20.glLinkProgram(this)
        }
    }

    private fun loadShader(type: Int, source: String): Int =
        GLES20.glCreateShader(type).apply {
            GLES20.glShaderSource(this, source)
            GLES20.glCompileShader(this)
        }

    companion object {
        private const val STRIDE = 5 // pos(2),size,phase,kind
        private const val KIND_STAR = 0f
        private const val KIND_SUN = 1f
        private const val KIND_MOON = 2f

        private val BODY_VERTEX = """
            attribute vec2 a_pos;
            attribute float a_size;
            attribute float a_phase;
            attribute float a_kind;
            uniform vec2 u_resolution;
            varying float v_phase;
            varying float v_kind;
            void main(){
                gl_Position = vec4(a_pos, 0.0, 1.0);
                float aspect = u_resolution.x / max(u_resolution.y, 1.0);
                gl_PointSize = a_size * (2.0 / max(aspect, 0.1));
                v_phase = a_phase;
                v_kind = a_kind;
            }
        """.trimIndent()

        private val BODY_FRAGMENT = """
            precision mediump float;
            uniform float u_time;
            varying float v_phase;
            varying float v_kind;
            void main(){
                vec2 uv = gl_PointCoord - 0.5;
                float d = length(uv);
                if(d > 0.5) discard;
                float twinkle = 0.5 + 0.5*sin(u_time*2.6 + v_phase*6.2831);
                if(v_kind < 0.5){
                    float a = smoothstep(0.5,0.0,d) * (0.45+0.55*twinkle);
                    gl_FragColor = vec4(0.95,0.97,1.0,a);
                } else if(v_kind < 1.5){
                    float core = smoothstep(0.42,0.08,d);
                    float glow = smoothstep(0.5,0.15,d)*0.55;
                    float rays = 0.0;
                    gl_FragColor = vec4(1.0,0.93,0.72, max(core,glow));
                } else {
                    float core = smoothstep(0.5,0.12,d);
                    gl_FragColor = vec4(0.94,0.96,1.0, core*0.95);
                }
            }
        """.trimIndent()

        private val FLASH_VERTEX = """
            attribute vec2 a_pos;
            void main(){ gl_Position = vec4(a_pos,0.0,1.0); }
        """.trimIndent()

        private val FLASH_FRAGMENT = """
            precision mediump float;
            uniform float u_alpha;
            void main(){ gl_FragColor = vec4(0.82,0.88,1.0,u_alpha); }
        """.trimIndent()
    }
}
