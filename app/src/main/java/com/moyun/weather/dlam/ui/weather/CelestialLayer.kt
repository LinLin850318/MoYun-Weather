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
 *  - 白天 SUNNY：发光太阳（核心 + 光晕）+ 彩虹日晕环（v1.9.15，参考机实拍日晕）
 *  - 夜间：闪烁星星 + 星轨弧线（v1.9.15：绕天极缓慢旋转 + 呼吸式淡入淡出，
 *    仅晴/少云夜间显示，阴雨雪雾自动隐藏）+ 月亮（光晕增强）
 *  - THUNDER：周期性双闪全屏白光
 *
 * 全部在 2D 裁剪空间（NDC）用点精灵绘制，无需投影矩阵。
 */
class CelestialLayer {

    private var programBody = 0
    private var programFlash = 0
    private var programHalo = 0
    private var programCloud = 0   // v1.9.15 流动云程序
    private var starBuffer: FloatBuffer? = null
    private var sunBuffer: FloatBuffer? = null
    private var moonBuffer: FloatBuffer? = null
    private var quadBuffer: FloatBuffer? = null
    private var meteorBuffer: FloatBuffer? = null
    private var trailBuffer: FloatBuffer? = null
    private var starCount = 0
    private var trailCount = 0
    private var width = 1f
    private var height = 1f
    private var lastTime = 0f

    /** 星轨旋转中心（天极，NDC）：置于月亮右上方，弧线扫过整片夜空 */
    private val trailPole = floatArrayOf(0.92f, 1.16f)

    /** 单颗流星（彗星）：起点、NDC 速度、出生时刻、生命、拖尾时长 */
    private class Meteor(
        val sx: Float, val sy: Float,
        val vx: Float, val vy: Float,
        val born: Float, val life: Float, val trail: Float
    )

    private val meteors = ArrayList<Meteor>()

    fun init() {
        programBody = buildProgram(BODY_VERTEX, BODY_FRAGMENT)
        programFlash = buildProgram(FLASH_VERTEX, FLASH_FRAGMENT)
        programHalo = buildProgram(HALO_VERTEX, HALO_FRAGMENT)
        programCloud = buildProgram(CLOUD_VERTEX, CLOUD_FRAGMENT)
        buildBodies()
        buildTrailArcs()
        // 全屏四边形（两个三角形）
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        quadBuffer = alloc(quad)
        // 流星动态点缓冲（最大流星数 × 拖尾点数 × STRIDE）
        meteorBuffer = ByteBuffer
            .allocateDirect(MAX_METEORS * TRAIL_POINTS * STRIDE * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
    }

    /**
     * 触发一场流星雨（夜间长按星空调用，仿 OPPO 天气）。
     * 一批流星错峰出生，从屏幕上/右侧划向左下，带渐隐拖尾。
     */
    fun triggerMeteorShower() {
        val now = lastTime
        val n = 7 + Random.nextInt(5)
        for (i in 0 until n) {
            if (meteors.size >= MAX_METEORS) break
            val sx = -0.2f + Random.nextFloat() * 1.5f
            val sy = 0.55f + Random.nextFloat() * 0.65f
            val speed = 0.9f + Random.nextFloat() * 0.7f
            // 方向：左下（vx、vy 均为负），角度略有随机
            val vx = -speed * (0.75f + Random.nextFloat() * 0.5f)
            val vy = -speed * (0.55f + Random.nextFloat() * 0.45f)
            meteors.add(
                Meteor(sx, sy, vx, vy,
                    now + i * 0.16f,
                    1.0f + Random.nextFloat() * 0.4f,
                    0.20f + Random.nextFloat() * 0.08f)
            )
        }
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
     * v1.9.15：星轨弧线（参考机实拍：同心弧线绕天极缓慢旋转，呼吸式淡入淡出）。
     *
     * 生成 [ARC_COUNT] 条同心圆弧，每条由密集软点连成细弧线；
     * - 点沿弧线两端收细（size 锥化），视觉上自然成「两端渐隐的弧」；
     * - 每条弧的呼吸相位错开（编码进 a_phase），片元着色器按 u_time 计算包络；
     * - 整体绕 [trailPole] 缓慢旋转（u_rot，顶点着色器旋转 kind=4 的点）。
     */
    private fun buildTrailArcs() {
        val pts = ArrayList<Float>(ARC_COUNT * 220 * STRIDE)
        var count = 0
        for (a in 0 until ARC_COUNT) {
            val radius = ARC_RADIUS_MIN + a * ARC_RADIUS_STEP +
                Random.nextFloat() * ARC_RADIUS_STEP * 0.25f
            val span = (1.9f + Random.nextFloat() * 1.1f)          // 弧角跨度(rad) ≈109°..172°
            val start = Random.nextFloat() * 6.2831f               // 起始角
            val stagger = a.toFloat() / ARC_COUNT * 0.82f          // 呼吸错峰相位
            val n = (span * radius / 0.0065f).toInt()
                .coerceIn(60, 240)
            for (k in 0 until n) {
                if (count >= MAX_TRAIL_POINTS) break
                val t = k.toFloat() / (n - 1).coerceAtLeast(1)     // 0..1 沿弧
                val ang = start + span * t
                val px = trailPole[0] + radius * kotlin.math.cos(ang)
                val py = trailPole[1] + radius * kotlin.math.sin(ang)
                if (px < -1.25f || px > 1.25f || py < -0.35f || py > 1.35f) continue
                // 两端收细 + 轻微随机 → 弧线自然锥化
                val taper = 0.45f + 0.55f * sin((t * Math.PI).toFloat())
                val size = (0.55f + Random.nextFloat() * 0.5f) * taper
                pts.add(px); pts.add(py)
                pts.add(size)
                pts.add(stagger + Random.nextFloat() * 0.03f)
                pts.add(KIND_TRAIL)
                count++
            }
        }
        trailCount = count
        trailBuffer = if (count > 0) alloc(pts.toFloatArray()) else null
    }

    /**
     * @param type 当前天气
     * @param isNight 是否夜间
     * @param time 动画时间（秒）
     */
    fun draw(type: DynamicWeatherBackground.WeatherType, isNight: Boolean, time: Float) {
        lastTime = time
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
        // 星轨：旋转角 + 天极 + 天气增益（晴 1.0 / 少云 0.55 / 其余不显示）
        val uRot = GLES20.glGetUniformLocation(programBody, "u_rot")
        GLES20.glUniform1f(uRot, time * TRAIL_ROT_SPEED)
        val uPole = GLES20.glGetUniformLocation(programBody, "u_pole")
        GLES20.glUniform2f(uPole, trailPole[0], trailPole[1])
        val uGain = GLES20.glGetUniformLocation(programBody, "u_trail_gain")
        val trailGain = when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY -> 1.0f
            DynamicWeatherBackground.WeatherType.CLOUDY -> 0.55f
            else -> 0f
        }
        GLES20.glUniform1f(uGain, trailGain)

        if (isNight) {
            // v1.9.15：月亮柔光晕（彩虹日晕同款程序，冷白径向渐变；内核 + 外圈两层更显 ColorOS 月晕）
            if (type == DynamicWeatherBackground.WeatherType.SUNNY ||
                type == DynamicWeatherBackground.WeatherType.CLOUDY
            ) {
                // 月亮光晕：先内核柔光，再外圈宽晕（两层叠加成径向渐变月晕）
                drawHalo(0.58f, 0.62f, 0.16f, 0.16f, 1f, time, moonMode = true)
                drawHalo(0.58f, 0.62f, 0.32f, 0.09f, 1f, time, moonMode = true)
                drawBodies(starBuffer, starCount)
                drawTrailArcs(trailGain)
                drawBodies(moonBuffer, 1)
                // 流动云：缓慢横向漂移的半透明云带，叠加在夜空层最上方
                drawClouds(time, 1f)
            } else {
                drawBodies(starBuffer, starCount)
            }
            // 流星雨（长按触发，任意夜间天气都可显示）
            if (meteors.isNotEmpty()) drawMeteors(time)
        } else if (type == DynamicWeatherBackground.WeatherType.SUNNY) {
            // 白天晴天：彩虹日晕 + 太阳
            drawHalo(0.58f, 0.62f, 0.46f, 0.13f, 1f, time, moonMode = false)
            drawBodies(sunBuffer, 1)
        }
    }

    /** 星轨弧线：静态缓冲一次上传，呼吸/旋转全部在着色器内完成 */
    private fun drawTrailArcs(gain: Float) {
        if (gain <= 0.01f) return
        drawBodies(trailBuffer, trailCount)
    }

    /**
     * v1.9.15：天体光环（全屏四边形程序）。
     * - 彩虹日晕（moonMode=false）：围绕太阳的彩虹色圆环，低透明度叠加；
     * - 月亮柔光（moonMode=true）：冷白色宽柔光，替代生硬的圆形光斑。
     */
    private fun drawHalo(
        cx: Float, cy: Float, radiusNdc: Float, alpha: Float,
        gain: Float, time: Float, moonMode: Boolean
    ) {
        if (gain <= 0.01f) return
        GLES20.glUseProgram(programHalo)
        quadBuffer?.position(0)
        val pos = GLES20.glGetAttribLocation(programHalo, "a_pos")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 0, quadBuffer)
        GLES20.glUniform2f(
            GLES20.glGetUniformLocation(programHalo, "u_resolution"), width, height
        )
        GLES20.glUniform2f(GLES20.glGetUniformLocation(programHalo, "u_center"), cx, cy)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programHalo, "u_radius"), radiusNdc
        )
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programHalo, "u_alpha"), alpha * gain)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programHalo, "u_time"), time)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programHalo, "u_mode"), if (moonMode) 1f else 0f
        )
        // 叠加发光用加色混合，画完恢复普通混合
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisableVertexAttribArray(pos)
    }

    /**
     * v1.9.15：流动云（夜间叠加层）。
     * 用全屏四边形 + 程序化 fbm 噪声生成两条不同速度横向漂移的半透明云带，
     * 时间驱动（u_time，配合调用方逐帧刷新），无额外线程；常规 alpha 混合叠加于夜空之上。
     */
    private fun drawClouds(time: Float, gain: Float) {
        if (gain <= 0.01f) return
        GLES20.glUseProgram(programCloud)
        quadBuffer?.position(0)
        val pos = GLES20.glGetAttribLocation(programCloud, "a_pos")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 0, quadBuffer)
        GLES20.glUniform2f(
            GLES20.glGetUniformLocation(programCloud, "u_resolution"), width, height
        )
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programCloud, "u_time"), time)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_alpha"), 0.30f * gain
        )
        // 半透明云带：常规 alpha 混合，避免加色过曝
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(pos)
    }

    /** 更新并绘制流星拖尾（每帧重建点数据，上传动态缓冲） */
    private fun drawMeteors(time: Float) {
        val data = FloatArray(MAX_METEORS * TRAIL_POINTS * STRIDE)
        var pts = 0
        val it = meteors.iterator()
        while (it.hasNext()) {
            val m = it.next()
            val t = time - m.born
            if (t < 0f) continue                       // 尚未出生
            if (t > m.life) { it.remove(); continue } // 生命结束
            val hx = m.sx + m.vx * t
            val hy = m.sy + m.vy * t
            val lifeFade = 1f - 0.35f * (t / m.life)
            for (k in 0 until TRAIL_POINTS) {
                val f = k.toFloat() / TRAIL_POINTS          // 0=头, 1=尾
                val px = hx - m.vx * f * m.trail
                val py = hy - m.vy * f * m.trail
                if (px < -1.2f || px > 1.2f || py < -1.2f || py > 1.2f) continue
                val b = pts * STRIDE
                data[b] = px
                data[b + 1] = py
                data[b + 2] = 15f - 11f * f               // 头大尾小
                data[b + 3] = (1f - f) * lifeFade         // 亮度（经 phase 传入做 alpha）
                data[b + 4] = KIND_METEOR
                pts++
            }
        }
        if (pts <= 0) return
        val buf = meteorBuffer ?: return
        buf.position(0)
        // 只上传实际点数
        val floats = pts * STRIDE
        val tmp = FloatArray(floats)
        System.arraycopy(data, 0, tmp, 0, floats)
        buf.put(tmp)
        buf.position(0)

        GLES20.glUseProgram(programBody)
        val pos = GLES20.glGetAttribLocation(programBody, "a_pos")
        val size = GLES20.glGetAttribLocation(programBody, "a_size")
        val phase = GLES20.glGetAttribLocation(programBody, "a_phase")
        val kind = GLES20.glGetAttribLocation(programBody, "a_kind")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, STRIDE * 4, buf)
        buf.position(2)
        GLES20.glEnableVertexAttribArray(size)
        GLES20.glVertexAttribPointer(size, 1, GLES20.GL_FLOAT, false, STRIDE * 4, buf)
        buf.position(3)
        GLES20.glEnableVertexAttribArray(phase)
        GLES20.glVertexAttribPointer(phase, 1, GLES20.GL_FLOAT, false, STRIDE * 4, buf)
        buf.position(4)
        GLES20.glEnableVertexAttribArray(kind)
        GLES20.glVertexAttribPointer(kind, 1, GLES20.GL_FLOAT, false, STRIDE * 4, buf)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, pts)
        GLES20.glDisableVertexAttribArray(pos)
        GLES20.glDisableVertexAttribArray(size)
        GLES20.glDisableVertexAttribArray(phase)
        GLES20.glDisableVertexAttribArray(kind)
    }

    private fun drawBodies(buffer: FloatBuffer?, count: Int) {
        buffer ?: return
        if (count <= 0) return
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
        private const val KIND_METEOR = 3f
        private const val KIND_TRAIL = 4f
        private const val MAX_METEORS = 14
        private const val TRAIL_POINTS = 12

        // 星轨参数（v1.9.15）
        private const val ARC_COUNT = 6
        private const val ARC_RADIUS_MIN = 0.52f
        private const val ARC_RADIUS_STEP = 0.19f
        private const val MAX_TRAIL_POINTS = 2200
        /** 星轨旋转速度（rad/s）：约 1.4°/s，16s 呼吸周期内扫过 ~23° */
        private const val TRAIL_ROT_SPEED = 0.025f

        private val BODY_VERTEX = """
            attribute vec2 a_pos;
            attribute float a_size;
            attribute float a_phase;
            attribute float a_kind;
            uniform vec2 u_resolution;
            uniform float u_rot;
            uniform vec2 u_pole;
            varying float v_phase;
            varying float v_kind;
            void main(){
                vec2 p = a_pos;
                // v1.9.15：星轨点绕天极缓慢旋转
                if (a_kind > 3.5 && a_kind < 4.5) {
                    vec2 rel = p - u_pole;
                    float c = cos(u_rot);
                    float s = sin(u_rot);
                    p = u_pole + vec2(rel.x*c - rel.y*s, rel.x*s + rel.y*c);
                }
                gl_Position = vec4(p, 0.0, 1.0);
                float aspect = u_resolution.x / max(u_resolution.y, 1.0);
                gl_PointSize = a_size * (2.0 / max(aspect, 0.1));
                v_phase = a_phase;
                v_kind = a_kind;
            }
        """.trimIndent()

        private val BODY_FRAGMENT = """
            precision mediump float;
            uniform float u_time;
            uniform float u_trail_gain;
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
                    gl_FragColor = vec4(1.0,0.93,0.72, max(core,glow));
                } else if(v_kind < 2.5){
                    // v1.9.15：月亮光晕增强（核心 + 大范围柔光）
                    float core = smoothstep(0.5,0.12,d);
                    float glow = smoothstep(0.5,0.0,d)*0.30;
                    gl_FragColor = vec4(0.94,0.96,1.0, max(core*0.95, glow));
                } else if(v_kind < 3.5){
                    // 流星：v_phase 传入逐点亮度（头亮尾暗），冷白偏蓝
                    float a = smoothstep(0.5,0.0,d) * v_phase;
                    gl_FragColor = vec4(0.85,0.92,1.0,a);
                } else {
                    // v1.9.15 星轨：v_phase=错峰相位；呼吸包络 淡入→饱满→淡出
                    float local = fract(u_time/16.0 + v_phase);
                    float env = smoothstep(0.0,0.22,local) * (1.0 - smoothstep(0.68,0.95,local));
                    float a = smoothstep(0.5,0.0,d) * env * 0.5 * u_trail_gain;
                    gl_FragColor = vec4(0.88,0.93,1.0,a);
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

        private val HALO_VERTEX = """
            attribute vec2 a_pos;
            void main(){ gl_Position = vec4(a_pos,0.0,1.0); }
        """.trimIndent()

        /**
         * v1.9.15 流动云：全屏四边形，程序化 fbm 噪声生成两条不同速度横向漂移的云带。
         * u_time 驱动漂移，u_alpha 控制整体不透明度，常规 alpha 混合叠加于夜空之上。
         */
        private val CLOUD_VERTEX = """
            attribute vec2 a_pos;
            void main(){ gl_Position = vec4(a_pos,0.0,1.0); }
        """.trimIndent()

        private val CLOUD_FRAGMENT = """
            precision mediump float;
            uniform vec2 u_resolution;
            uniform float u_time;
            uniform float u_alpha;
            float hash(vec2 p){
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
            }
            float vnoise(vec2 p){
                vec2 i = floor(p);
                vec2 f = fract(p);
                float a = hash(i);
                float b = hash(i + vec2(1.0, 0.0));
                float c = hash(i + vec2(0.0, 1.0));
                float d = hash(i + vec2(1.0, 1.0));
                vec2 u = f * f * (3.0 - 2.0 * f);
                return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
            }
            float fbm(vec2 p){
                float v = 0.0;
                float a = 0.5;
                for (int i = 0; i < 5; i++){
                    v += a * vnoise(p);
                    p *= 2.02;
                    a *= 0.5;
                }
                return v;
            }
            void main(){
                vec2 uv = gl_FragCoord.xy / u_resolution.xy;
                // 两条漂移速度不同的云带，营造层次与缓慢流动
                vec2 q1 = vec2(uv.x * 2.4 - u_time * 0.018, uv.y * 1.4 + 0.15);
                vec2 q2 = vec2(uv.x * 1.6 - u_time * 0.010, uv.y * 1.1 + 0.55);
                float n1 = fbm(q1);
                float n2 = fbm(q2);
                float clouds = max(smoothstep(0.50, 0.92, n1),
                                   smoothstep(0.55, 0.95, n2) * 0.7);
                // 限制在中上部，避免压住地平线区域
                float band = smoothstep(0.04, 0.30, uv.y) * (1.0 - smoothstep(0.78, 1.0, uv.y));
                float a = clouds * band * u_alpha;
                if (a < 0.003) discard;
                gl_FragColor = vec4(0.90, 0.93, 1.0, a);
            }
        """.trimIndent()

        /**
         * v1.9.15 天体光环：
         * - u_mode=0 彩虹日晕：像素空间真实圆形环带，色相沿角度分布并缓慢流转；
         * - u_mode=1 月亮柔光：冷白色宽高斯柔光（中心最亮向外衰减）。
         */
        private val HALO_FRAGMENT = """
            precision mediump float;
            uniform vec2 u_resolution;
            uniform vec2 u_center;
            uniform float u_radius;
            uniform float u_alpha;
            uniform float u_time;
            uniform float u_mode;
            void main(){
                vec2 cp = vec2((u_center.x*0.5+0.5)*u_resolution.x,
                               (u_center.y*0.5+0.5)*u_resolution.y);
                float dpx = distance(gl_FragCoord.xy, cp);
                float rpx = u_radius * u_resolution.y * 0.5;
                if (u_mode < 0.5) {
                    // 彩虹日晕：细环带 + 沿角度的彩虹色相 + 缓慢流转
                    float band = exp(-pow((dpx - rpx)/(u_resolution.y*0.018), 2.0));
                    float ang = atan(gl_FragCoord.y-cp.y, gl_FragCoord.x-cp.x);
                    vec3 rainbow = 0.5 + 0.5*cos(ang + u_time*0.12 + vec3(0.0, 2.094, 4.188));
                    vec3 col = mix(vec3(1.0), rainbow, 0.62);
                    gl_FragColor = vec4(col, band * u_alpha);
                } else {
                    // 月亮柔光：宽高斯
                    float glow = exp(-pow(dpx/(rpx*1.9), 2.0));
                    gl_FragColor = vec4(vec3(0.84,0.89,1.0), glow * u_alpha);
                }
            }
        """.trimIndent()
    }
}
