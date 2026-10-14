package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import com.moyun.weather.dlam.ui.weather.gl.CloudTextureFactory
import com.moyun.weather.dlam.ui.weather.gl.ShaderHelper
import com.moyun.weather.dlam.ui.weather.gl.WeatherShaders
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

/** 本文件统一日志 TAG（GL 渲染器与 GLSurfaceView 宿主共用） */
private const val TAG = "GLWeatherView"

/**
 * OpenGL ES 天气动画渲染器
 * 使用点精灵(Point Sprite)粒子系统 + 3D投影矩阵，参考OPPO天气GLSL渲染
 * 支持：雨、雪、沙尘、大风、雾、霾、雷暴等天气的GPU加速粒子动画
 */
class GLWeatherView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    companion object {
        /** 检测设备是否支持OpenGL ES 3.0 */
        fun isSupported(context: Context): Boolean {
            return try {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                val configInfo = am.deviceConfigurationInfo
                // reqGLEsVersion: 高16位为主版本，低16位为次版本
                val major = configInfo.reqGlEsVersion shr 16
                major >= 3
            } catch (e: Exception) {
                // 保守返回 false：检测失败说明拿不到可靠信息，此时让调用方走Canvas 降级，
                // 好过乐观返回 true 后在真机上拿不到 ES3 上下文、黑屏。
                Log.w(TAG, "ES3能力检测失败，保守判定为不支持并回落Canvas", e)
                false
            }
        }
    }

    /** GL 渲染致命错误的回调（由 MainActivity 注入）：用于降级到 Canvas 并标记 broken */
    var onFatalRenderError: ((Throwable) -> Unit)? = null

    private val renderer = GLWeatherRenderer(context) { t ->
        Log.e(TAG, "GL 渲染致命错误，请求降级 Canvas", t)
        // 渲染器已在自身 catch 中置 running=false 并暂停渲染，这里只负责把致命错误
        // 转交主线程回调（onFatalRenderError），具体的视图降级动作由 MainActivity 完成。
        try { onFatalRenderError?.invoke(t) } catch (_: Exception) {}
    }
    var pressSpeedMultiplier = 1f
        set(value) {
            field = value
            renderer.speedMultiplier = value
        }

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    fun setWeatherType(type: DynamicWeatherBackground.WeatherType) {
        renderer.targetWeatherType = type
    }

    fun setTimeOfDay(time: DynamicWeatherBackground.TimeOfDay) {
        renderer.timeOfDay = time
    }

    /** 夜间长按星空：仅在夜间（含黄昏）触发流星雨，白天不响应 */
    fun triggerMeteorShowerIfNight() = renderer.triggerMeteorShowerIfNight()

    override fun onPause() {
        super.onPause()
        renderer.running = false
    }

    override fun onResume() {
        super.onResume()
        renderer.running = true
    }

    /** 按压加速：触摸时6倍速+震动 */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                renderer.speedMultiplier = 6f
                vibrate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                renderer.speedMultiplier = 1f
            }
        }
        return true
    }

    private fun vibrate() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(15)
                }
            }
        } catch (_: Exception) {}
    }
}

/**
 * GL渲染器：3D投影矩阵 + 点精灵粒子系统
 */
class GLWeatherRenderer(
    private val context: Context,
    private val onFatal: (Throwable) -> Unit
) : GLSurfaceView.Renderer {

    var targetWeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var currentWeatherType = DynamicWeatherBackground.WeatherType.SUNNY
    var timeOfDay = DynamicWeatherBackground.TimeOfDay.NOON
    var speedMultiplier = 1f
    var running = true

    private var startTime = 0L
    private var programSky = 0
    private var programParticle = 0
    private var programCloud = 0
    // 天空天体层（太阳/月亮/星星/闪电），自包含
    private var celestialLayer: CelestialLayer? = null

    // 矩阵
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val projViewMatrix = FloatArray(16)

    // 云层矩阵：独立于粒子/天体的三维透视（相机在原点看向 -z），
    // 使云顶点数据里的 z 即为视空间深度，深度雾化与排序才有意义。
    private val cloudProjMatrix = FloatArray(16)
    private val cloudViewMatrix = FloatArray(16)
    private val cloudProjViewMatrix = FloatArray(16)

    /** 视口尺寸：云层点尺寸按高度线性缩放需要（onSurfaceCreated 时 width/height 仍是初值） */
    private var viewportWidth = 1f
    private var viewportHeight = 1f

    /** 驱动上报的点尺寸上限（GL_ALIASED_POINT_SIZE_RANGE[1]），超出的点精灵行为未定义 */
    private var maxPointSize = DEFAULT_MAX_POINT_SIZE

    /** 云层管线是否可用：需 ES3 上下文 + program/纹理创建成功，失败则跳过云层 */
    private var cloudPipelineEnabled = false
    private var cloudTextureId = 0
    private var noiseTextureId = 0

    // 粒子数据
    private val maxParticles = 500
    private var particleBuffer: FloatBuffer? = null
    private var particleCount = 0
    private val particleData = FloatArray(maxParticles * 8) // x,y,z, vx,vy, size, alpha, type

    // 云粒子：A 套 attrib打包格式，每粒子 2 个 vec4（8 float / 32 字节）
    // [0..3] position(x,y,z 视空间 z<0, w=噪声通道索引)
    // [4..7] attrib(x=尺寸, y=旋转角, z=云形通道索引, w=alpha)
    private val maxClouds = 60
    private var cloudBuffer: FloatBuffer? = null
    private var cloudCount = 0
    private val cloudData = FloatArray(maxClouds * CLOUD_STRIDE_FLOATS)

    // 时间
    private var animTime = 0f
    private var lastFrameTime = 0L
    private var frameCount = 0

    // 天气过渡
    private var weatherBlend = 1f // 0=旧天气, 1=新天气

    companion object {
        // ===== 云层管线常量（移植自 A 套 WeatherGLRenderer）=====

        /** 点尺寸上限兜底值：驱动未上报时的保守值 */
        private const val DEFAULT_MAX_POINT_SIZE = 512f

        /** 云层 FOV（度）。与 u_frustumTanX 的推导共用，必须保持同步 */
        private const val CLOUD_FOV_Y_DEG = 62f

        /** 云层近/远裁剪面（视空间 z 绝对值） */
        private const val CLOUD_NEAR = 2.0f
        private const val CLOUD_FAR = 30.0f

        /** 云层顶点 stride（float 个数 = 2 个 vec4），与 initClouds 写入布局一一对应 */
        private const val CLOUD_STRIDE_FLOATS = 8

        /**
         * 云层顶点属性 location
         *
         * 与 CLOUD_VERTEX 中的 `layout(location = N)` 显式绑定，
         * 因此无需 glGetAttribLocation 查询（编译期即确定，跨驱动更稳）。
         */
        private const val CLOUD_LOC_POSITION = 0
        private const val CLOUD_LOC_ATTRIB = 1

        /**
         * 点尺寸基准：以 1080p 高度为参照，按实际视口高度线性缩放，
         * 避免高分屏上云过小。
         */
        private const val CLOUD_SIZE_SCALE_BASE = 150f
        private const val CLOUD_SIZE_SCALE_REF = 1080f

        /** 噪声流动速度（UV 单位/秒）。太小云看起来是静止的贴图 */
        private const val CLOUD_NOISE_SPEED = 0.012f

        /** 噪声位移幅度（UV 单位），低于 0.5 以免自我裁切 */
        private const val CLOUD_DISPLACE = 0.22f

        /** 大气消光系数：雾化公式 1-exp(-k·d)，k 决定远景褪色速度 */
        private const val CLOUD_FOG_DENSITY = 0.055f

        /** 距离淡出指数：越大近处越实、远景消隐越陡 */
        private const val CLOUD_EDGE_SOFTNESS = 2.0f

        // 天空渐变着色器
        private const val SKY_VERTEX = """
            #version 300 es
            in vec4 a_position;
            out vec2 v_uv;
            void main() {
                v_uv = a_position.xy * 0.5 + 0.5;
                gl_Position = a_position;
            }
        """

        private const val SKY_FRAGMENT = """
            #version 300 es
            precision mediump float;
            in vec2 v_uv;
            out vec4 fragColor;
            uniform vec3 u_topColor;
            uniform vec3 u_bottomColor;
            uniform vec3 u_topColor2;
            uniform vec3 u_bottomColor2;
            uniform float u_blend;
            uniform float u_time;
            uniform float u_isNight;

            // 小米风格 ring 光晕
            vec3 ring(vec2 uv, vec2 pos, float dist) {
                vec2 uvd = uv * length(uv);
                float r = max(2.0 / (1.0 + 32.0 * pow(length(uvd + (dist - 0.05) * pos), 2.0)), 0.0) * 0.25;
                float g = max(2.0 / (1.0 + 32.0 * pow(length(uvd + dist * pos), 2.0)), 0.0) * 0.23;
                float b = max(2.0 / (1.0 + 32.0 * pow(length(uvd + (dist + 0.05) * pos), 2.0)), 0.0) * 0.21;
                return vec3(r, g, b);
            }

            // 小米风格 lensflare
            vec3 lensflare(vec2 uv, vec2 pos, float brightness, float size) {
                vec3 c = ring(uv, pos, -1.0) * 0.5 * size;
                c += ring(uv, pos, 1.0) * 0.5 * size;
                return c * brightness;
            }

            void main() {
                vec3 c1 = mix(u_bottomColor, u_topColor, smoothstep(0.0, 1.0, v_uv.y));
                vec3 c2 = mix(u_bottomColor2, u_topColor2, smoothstep(0.0, 1.0, v_uv.y));
                vec3 color = mix(c1, c2, u_blend);

                // subtle noise
                float n = sin(v_uv.x * 30.0 + u_time * 0.1) * sin(v_uv.y * 20.0) * 0.01;
                color += n;

                // 小米风格太阳光晕（白天）
                if (u_isNight < 0.5) {
                    vec2 sunPos = vec2(-0.5, 0.5);  // 左上角（归一化坐标，原点在中心）
                    vec2 uv = v_uv * 2.0 - 1.0;     // 转换到中心坐标
                    uv.x *= 16.0 / 9.0;              // 宽高比校正

                    vec2 diff = uv - sunPos;
                    float dist = length(diff);

                    // 太阳核心
                    float core = smoothstep(0.08, 0.0, dist);
                    color += vec3(1.0, 0.98, 0.92) * core * 1.5;

                    // 小米风格 ring 光晕
                    color += ring(uv, sunPos, -1.0) * 0.5;
                    color += ring(uv, sunPos, 1.0) * 0.5;

                    // 小米风格 lensflare
                    color += lensflare(uv * 4.0, sunPos * 1.5, 0.6, 4.0) * vec3(1.4, 1.2, 1.0);

                    // 太阳周围暖黄辉光（小米 glow 效果）
                    float glow = exp(-dist * dist * 2.0);
                    color += vec3(0.85, 0.60, 0.35) * glow * 0.5;

                    // 亮度衰减（小米风格）
                    color *= exp(1.0 - dist) / 6.0 + 0.5;
                }

                fragColor = vec4(color, 1.0);
            }
        """

        // 点精灵粒子着色器（雨/雪/沙尘）
        private const val PARTICLE_VERTEX = """
            #version 300 es
            in vec3 a_position;
            in float a_size;
            in float a_alpha;
            in float a_type;
            uniform mat4 u_projView;
            uniform float u_time;
            uniform float u_speed;
            uniform float u_maxPointSize;
            out float v_alpha;
            out float v_type;
            out float v_depth;
            void main() {
                vec3 pos = a_position;
                // 基于类型的运动在CPU端更新，这里只做变换
                gl_Position = u_projView * vec4(pos, 1.0);
                // 钳制到驱动上报的点尺寸上限：低端 GPU（Adreno 2xx/3xx、Mali-400）
                // 的 ALIASED_POINT_SIZE_RANGE 上限常为 64px，而本式在近处
                // （雾粒子 size 最大 210、系数 3.0/z）可达数百 px。
                // 超限点精灵的行为未定义：部分驱动直接丢弃，表现为粒子消失、雨幕断裂。
                gl_PointSize = clamp(a_size * (3.0 / max(0.1, -pos.z)), 1.0, u_maxPointSize);
                v_alpha = a_alpha;
                v_type = a_type;
                v_depth = -pos.z / 20.0;
            }
        """

        private const val PARTICLE_FRAGMENT = """
            #version 300 es
            precision mediump float;
            in float v_alpha;
            in float v_type;
            in float v_depth;
            out vec4 fragColor;
            uniform vec3 u_particleColor;
            void main() {
                vec2 uv = gl_PointCoord - 0.5;
                float dist = length(uv);
                float type = v_type;
                float alpha = v_alpha;
                vec3 color = u_particleColor;

                if (type < 0.5) {
                    // 雨滴：细长形
                    if (abs(uv.x) > 0.15) discard;
                    float y = uv.y * 2.0;
                    alpha *= smoothstep(1.0, 0.0, abs(y));
                    alpha *= 0.8;
                } else if (type < 1.5) {
                    // 雪花：圆形柔和
                    if (dist > 0.5) discard;
                    alpha *= smoothstep(0.5, 0.1, dist);
                } else if (type < 2.5) {
                    // 沙尘：不规则点
                    if (dist > 0.5) discard;
                    alpha *= smoothstep(0.5, 0.2, dist);
                    color = vec3(0.75, 0.59, 0.31);
                } else if (type < 3.5) {
                    // 风条纹
                    if (abs(uv.y) > 0.1) discard;
                    alpha *= smoothstep(0.5, 0.0, abs(uv.x));
                } else if (type < 4.5) {
                    // 冰雹：透明冰核 + 亮边圆
                    if (dist > 0.5) discard;
                    float core = smoothstep(0.35, 0.05, dist);
                    float rim = smoothstep(0.5, 0.35, dist);
                    color = vec3(0.92, 0.96, 1.0);
                    alpha *= (core * 0.8 + rim * 0.5);
                } else if (type < 5.5) {
                    // 雨夹雪：细亮滴
                    if (abs(uv.x) > 0.25) discard;
                    float y = uv.y * 2.0;
                    alpha *= smoothstep(1.0, 0.0, abs(y));
                    color = vec3(0.95, 0.97, 1.0);
                } else {
                    // 雾 / 烟：大面积柔和漂浮
                    if (dist > 0.5) discard;
                    float inner = smoothstep(0.5, 0.05, dist);
                    alpha *= inner;
                    color = mix(color, vec3(0.9, 0.92, 0.96), 0.6);
                }

                // 景深雾化
                float fog = smoothstep(0.0, 1.0, v_depth);
                alpha *= (1.0 - fog * 0.5);

                fragColor = vec4(color, alpha);
            }
        """

        // ===== 云点精灵着色器 =====
        // 直接复用 A 套 WeatherShaders 中的 OPPO 移植版（片元级旋转 / 四通道噪声位移 /
        // 深度雾化 / 立方距离衰减 / 云顶云底渐变），不复制 GLSL 字符串，避免两份实现漂移。
        // 两者同为 `#version 300 es`，与本渲染器的 ES3 硬依赖一致。
        private const val CLOUD_VERTEX = WeatherShaders.CLOUD_VERTEX
        private const val CLOUD_FRAGMENT = WeatherShaders.CLOUD_FRAGMENT
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try {
        GLES20.glClearColor(0.1f, 0.15f, 0.25f, 1f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // 深度测试：云层的深度雾化与距离淡出都依赖真实 z（见 CLOUD_FRAGMENT），
        // 因此必须开启深度测试。setEGLConfigChooser 已申请 16 位深度缓冲。
        //
        // 深度写入保持关闭 —— 云是半透明混合体，alpha 混合要求从远到近叠加；
        // 一旦写入深度，近处云会遮断远处云的混合贡献，破坏该叠加序。
        // 正确性由 buildCloudData 中的「从远到近排序」保证（GL 不会自动排序点精灵）。
        // 即经典「开测试、关写入」配置。
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDepthMask(false)

        // 查询驱动点尺寸上限：低端 GPU（Adreno 2xx/3xx、Mali-400）常低至 64px，
        // 不查询不钳制会让超限点精灵被驱动丢弃（粒子消失、雨幕断裂）。
        val psRange = IntArray(2)
        GLES20.glGetIntegerv(GLES20.GL_ALIASED_POINT_SIZE_RANGE, psRange, 0)
        if (psRange[1] > 0) {
            maxPointSize = psRange[1].toFloat()
        }
        if (maxPointSize < 64f) {
            Log.w(TAG, "ALIASED_POINT_SIZE_RANGE 上限=$maxPointSize，粒子将被钳制（低端GPU常见）")
        }

        // 云层用 #version 300 es + flat varying + vec4[int] 动态索引，需 ES3 上下文
        cloudPipelineEnabled = ShaderHelper.isEs3Context()

        programSky = createProgram(SKY_VERTEX, SKY_FRAGMENT)
        programParticle = createProgram(PARTICLE_VERTEX, PARTICLE_FRAGMENT)

        if (cloudPipelineEnabled) {
            // 走 ShaderHelper 而非本地 createProgram：A 套 CLOUD_FRAGMENT 里的
            // $COMMON 占位符需注入 GLSL_COMMON（hash/valueNoise/fbm/triangularDither），
            // 且 ShaderHelper 自带编译失败早退与 infoLog。
            programCloud = ShaderHelper.buildProgram(CLOUD_VERTEX, CLOUD_FRAGMENT)
            if (programCloud == 0) {
                // 编译失败：整体关闭云层，避免用 program 0 发起绘制拖垮整帧
                cloudPipelineEnabled = false
                Log.e(TAG, "云层 program 编译失败，已禁用云层管线")
            } else {
                initCloudTextures()
            }
        } else {
            Log.w(TAG, "GLES 3.0 不可用，跳过云层管线（天空/粒子不受影响）")
        }

        // 天空天体层（太阳/月亮/星星/闪电）
        celestialLayer = CelestialLayer().also { it.init() }

        // 初始化粒子缓冲
        particleBuffer = ByteBuffer.allocateDirect(particleData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        cloudBuffer = ByteBuffer.allocateDirect(cloudData.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()

        startTime = SystemClock.elapsedRealtime()
        initParticles()
        initClouds()

        // 标记：GL 上下文已成功建立、即将开始绘制。
        // 若之后在首帧前崩溃（含原生 GPU fault，ACRA 抓不到），
        // 该标记保持 true，下次启动由 MoyunApp 看门狗降级 Canvas。
        com.moyun.weather.dlam.MoyunApp.prefs.glCrashedLastTime = true
        } catch (t: Throwable) {
            Log.e(TAG, "onSurfaceCreated 致命错误，关闭 GL 渲染", t)
            running = false
            onFatal(t)
        }
    }

    /**
     * 程序化生成并上传云层纹理
     *
     * 复用 A 套 [CloudTextureFactory]（设备端实时生成，不依赖任何预置二进制资源）：
     * 云形遮罩用 GL_CLAMP_TO_EDGE，噪声用 GL_REPEAT 以便噪声坐标随时间流动时无缝循环。
     */
    private fun initCloudTextures() {
        val t0 = SystemClock.elapsedRealtime()
        cloudTextureId = uploadRgbaTexture(
            CloudTextureFactory.createCloudTexture(),
            CloudTextureFactory.CLOUD_SIZE,
            GLES20.GL_CLAMP_TO_EDGE
        )
        noiseTextureId = uploadRgbaTexture(
            CloudTextureFactory.createNoiseTexture(),
            CloudTextureFactory.NOISE_SIZE,
            GLES20.GL_REPEAT
        )
        val cost = SystemClock.elapsedRealtime() - t0
        if (cost > 120) {
            Log.w(TAG, "云层纹理生成耗时 ${cost}ms（低端机可能掉帧）")
        }
        if (cloudTextureId == 0 || noiseTextureId == 0) {
            Log.e(TAG, "云层纹理创建失败，禁用云层管线")
            cloudPipelineEnabled = false
        }
    }

    /** 上传一张 RGBA8 纹理，双线性过滤 + 指定环绕方式 */
    private fun uploadRgbaTexture(data: ByteBuffer, size: Int, wrap: Int): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        if (id == 0) return 0
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, size, size, 0,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, data
        )
        // 恢复默认纹理单元绑定，避免污染后续 pass 的采样状态
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return id
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportWidth = width.coerceAtLeast(1).toFloat()
        viewportHeight = height.coerceAtLeast(1).toFloat()
        // 3D透视投影矩阵
        val aspect = viewportWidth / viewportHeight
        MatrixHelper.perspectiveM(projectionMatrix, 0, 60f, aspect, 0.1f, 100f)
        // 视图矩阵：相机在(0,0,8)，看向原点
        MatrixHelper.setLookAtM(viewMatrix, 0, 0f, 0f, 8f, 0f, 0f, 0f, 0f, 1f, 0f)
        MatrixHelper.multiplyMM(projViewMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        // 云层独立矩阵：真三维透视 + 相机在原点看向 -z，
        // 使云顶点数据里的 z 就是视空间深度（深度雾化/排序/视差都依赖它）。
        // 注意不能复用上面的 projViewMatrix —— 那个矩阵的相机在 z=8，
        // 会把视空间深度整体偏移 8 个单位，雾化与远近排序全部失真。
        MatrixHelper.perspectiveM(cloudProjMatrix, 0, CLOUD_FOV_Y_DEG, aspect, CLOUD_NEAR, CLOUD_FAR)
        MatrixHelper.setLookAtM(cloudViewMatrix, 0, 0f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
        MatrixHelper.multiplyMM(cloudProjViewMatrix, 0, cloudProjMatrix, 0, cloudViewMatrix, 0)

        celestialLayer?.onSizeChanged(width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!running) return
        try {
        val now = SystemClock.elapsedRealtime()
        val dt = if (lastFrameTime > 0) (now - lastFrameTime) / 1000f else 0.016f
        lastFrameTime = now
        animTime += dt * speedMultiplier
        // PolarLight：上报帧间隔（毫秒），持续掉帧时自动降低粒子密度
        com.moyun.weather.dlam.engine.PolarLight.reportFrame(dt * 1000f)

        // 天气类型过渡
        if (currentWeatherType != targetWeatherType) {
            weatherBlend -= dt * 2f
            if (weatherBlend <= 0f) {
                currentWeatherType = targetWeatherType
                weatherBlend = 1f
                initParticles()
                initClouds()
            }
        }

        updateParticles(dt * speedMultiplier)
        updateClouds(dt * speedMultiplier)

        // 清屏：深度缓冲也需清（云层开启了深度测试）。
        // 易错点：glClear 遵守 glDepthMask —— onSurfaceCreated 里深度写入为 false，
        // 因此清深度前必须临时打开写掩码，否则深度缓冲会残留上一帧内容，
        // 表现为云层被上一帧的深度挡住 / 逐渐"吃掉"整个画面。
        GLES20.glDepthMask(true)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glDepthMask(false)

        drawSky()
        drawClouds()
        drawParticles()

        // 天空天体层：太阳/月亮/星星/闪电
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT ||
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
        celestialLayer?.draw(currentWeatherType, night, animTime)

        // 首帧成功渲染即视为 GL 稳定：清除自愈/崩溃标记，允许未来自动恢复 GL
        frameCount++
        if (frameCount == 1) {
            com.moyun.weather.dlam.MoyunApp.prefs.glCrashedLastTime = false
            com.moyun.weather.dlam.MoyunApp.prefs.weatherGlBroken = false
        }
        } catch (t: Throwable) {
            Log.e(TAG, "onDrawFrame 致命错误，停止 GL 渲染", t)
            running = false
            onFatal(t)
        }
    }

    /** 仅夜间触发流星雨（长按星空） */
    fun triggerMeteorShowerIfNight() {
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT ||
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK
        if (night) celestialLayer?.triggerMeteorShower()
    }

    private fun drawSky() {
        // program 为 0 表示编译失败：跳过该 pass。
        // 用 program 0 发起绘制会产生 GL 错误，并可能拖垮整帧的 GL 状态。
        if (programSky == 0) return
        GLES20.glUseProgram(programSky)
        val colors = getSkyColors(currentWeatherType, timeOfDay)
        val colors2 = getSkyColors(targetWeatherType, timeOfDay)

        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_topColor"),
            colors[0], colors[1], colors[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_bottomColor"),
            colors[3], colors[4], colors[5])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_topColor2"),
            colors2[0], colors2[1], colors2[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programSky, "u_bottomColor2"),
            colors2[3], colors2[4], colors2[5])
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programSky, "u_blend"), 1f - weatherBlend)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programSky, "u_time"), animTime)
        val isNight = if (timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT ||
            timeOfDay == DynamicWeatherBackground.TimeOfDay.DUSK) 1f else 0f
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programSky, "u_isNight"), isNight)

        // 全屏四边形
        val vertices = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val vb = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vb.put(vertices).position(0)
        val posLoc = GLES20.glGetAttribLocation(programSky, "a_position")
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, vb)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posLoc)
    }

    private fun drawParticles() {
        if (particleCount == 0 || programParticle == 0) return
        GLES20.glUseProgram(programParticle)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(programParticle, "u_projView"), 1, false, projViewMatrix, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programParticle, "u_time"), animTime)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programParticle, "u_speed"), speedMultiplier)
        // 驱动上报的点尺寸上限，着色器内 clamp 用
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programParticle, "u_maxPointSize"), maxPointSize)

        val pColor = getParticleColor(currentWeatherType)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(programParticle, "u_particleColor"),
            pColor[0], pColor[1], pColor[2])

        particleBuffer?.clear()
        particleBuffer?.put(particleData, 0, particleCount * 8)
        particleBuffer?.position(0)

        val stride = 8 * 4
        val posLoc = GLES20.glGetAttribLocation(programParticle, "a_position")
        val sizeLoc = GLES20.glGetAttribLocation(programParticle, "a_size")
        val alphaLoc = GLES20.glGetAttribLocation(programParticle, "a_alpha")
        val typeLoc = GLES20.glGetAttribLocation(programParticle, "a_type")

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer?.position(3)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer?.position(4)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, particleBuffer)
        particleBuffer?.position(5)
        GLES20.glEnableVertexAttribArray(typeLoc)
        GLES20.glVertexAttribPointer(typeLoc, 1, GLES20.GL_FLOAT, false, stride, particleBuffer)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, particleCount)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(sizeLoc)
        GLES20.glDisableVertexAttribArray(alphaLoc)
        GLES20.glDisableVertexAttribArray(typeLoc)
    }

    /**
     * 绘制云层（OPPO 移植版）
     *
     * 与其余 pass 的差异：
     * - 顶点属性打包为 2 个 vec4（stride 32B），`layout(location=)` 显式绑定，
     *   location 常量固定为 0/1，无需 glGetAttribLocation 查询
     * - 云形/噪声两张纹理设备端程序化生成（见 [CloudTextureFactory]）
     * - 深度测试开启、深度写入关闭（见 [onSurfaceCreated]），
     *   正确性依赖 [initClouds] 中的「从远到近排序」
     * - 粒子 xy 存视锥归一化坐标，由顶点着色器乘回实际尺度，
     *   因此缓冲与分辨率/横竖屏无关
     */
    private fun drawClouds() {
        if (!cloudPipelineEnabled || programCloud == 0 || cloudCount == 0) return
        GLES20.glUseProgram(programCloud)

        // 绑定纹理到固定单元：0=云形遮罩，1=噪声
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, cloudTextureId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, noiseTextureId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(programCloud, "u_cloudMap"), 0)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(programCloud, "u_noiseMap"), 1)

        // 顶点属性：交错缓冲，stride 32B。
        // buffer.position() 在 glVertexAttribPointer 内部作为字节偏移基准，
        // 故用 position(N) 指向第 N 个 float，无需手动计算字节偏移。
        val stride = CLOUD_STRIDE_FLOATS * 4
        val posLoc = CLOUD_LOC_POSITION
        val attribLoc = CLOUD_LOC_ATTRIB

        cloudBuffer?.clear()
        cloudBuffer?.put(cloudData, 0, cloudCount * CLOUD_STRIDE_FLOATS)
        cloudBuffer?.position(0)

        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 4, GLES20.GL_FLOAT, false, stride, cloudBuffer)
        cloudBuffer?.position(4)
        GLES20.glEnableVertexAttribArray(attribLoc)
        GLES20.glVertexAttribPointer(attribLoc, 4, GLES20.GL_FLOAT, false, stride, cloudBuffer)

        // 变换与几何：云层用独立矩阵（相机在原点看向 -z）
        GLES20.glUniformMatrix4fv(
            GLES20.glGetUniformLocation(programCloud, "u_projView"),
            1, false, cloudProjViewMatrix, 0
        )
        // 点尺寸随分辨率缩放：以 1080p 为基准，避免高分屏上云过小
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_pointSizeScale"),
            CLOUD_SIZE_SCALE_BASE * (viewportHeight / CLOUD_SIZE_SCALE_REF)
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_maxPointSize"),
            maxPointSize
        )

        // tan(半FOV) 与深度范围：顶点着色器据此把归一化坐标还原为视空间尺度。
        // 必须与 cloudProjViewMatrix 的构造参数一致，否则云会整体偏移/缩放错误。
        val tanY = tan(Math.toRadians(CLOUD_FOV_Y_DEG / 2.0)).toFloat()
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programCloud, "u_frustumTanY"), tanY)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_frustumTanX"),
            tanY * (viewportWidth / viewportHeight)
        )
        GLES20.glUniform2f(
            GLES20.glGetUniformLocation(programCloud, "u_depthRange"),
            CLOUD_NEAR, CLOUD_FAR
        )

        // 时间与动画
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programCloud, "u_time"), animTime)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_speedMultiplier"), speedMultiplier
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_timeFactor"), CLOUD_NOISE_SPEED
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_displaceScale"), CLOUD_DISPLACE
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_edgeSoftness"), CLOUD_EDGE_SOFTNESS
        )

        // 配色：getCloudColors 返回 [baseRGB, highlightRGB, shadowRGB]
        // 新管线的 u_topColor = base（云顶受光），u_bottomColor = shadow（云底背光）。
        // 注意不能取 highlight（比 base 更亮）当云底，否则云会呈现"上暗下亮"的反直觉受光。
        val cc = getCloudColors(currentWeatherType)
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(programCloud, "u_topColor"),
            cc[0], cc[1], cc[2]
        )
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(programCloud, "u_bottomColor"),
            cc[6], cc[7], cc[8]
        )
        // 雾色复用天空底色（地平线方向消光最强）：云与大气共享同一消光介质，
        // 雾色不一致会在云层与天空之间出现明显色相分界
        val sky = getSkyColors(currentWeatherType, timeOfDay)
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(programCloud, "u_fogColor"),
            sky[3], sky[4], sky[5]
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_fogDensity"), CLOUD_FOG_DENSITY
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(programCloud, "u_alphaScale"), cloudAlphaScale()
        )

        // 缓冲已按从远到近排序，depthMask 关闭时该顺序即正确的混合顺序
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, cloudCount)

        // 解绑属性与纹理单元，避免污染后续 pass
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(attribLoc)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    }

    /**
     * 云层整体不透明度
     *
     * 阴天/雨雪天云幕更厚重（接近不透光），晴天则更通透。
     * 逐粒子 alpha 已在缓冲中给出，这里只做天气级的整体调制。
     */
    private fun cloudAlphaScale(): Float = when (currentWeatherType) {
        DynamicWeatherBackground.WeatherType.SUNNY -> 0.62f
        DynamicWeatherBackground.WeatherType.CLOUDY -> 0.85f
        DynamicWeatherBackground.WeatherType.OVERCAST -> 1.0f
        DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 0.95f
        DynamicWeatherBackground.WeatherType.SNOW -> 0.9f
        DynamicWeatherBackground.WeatherType.FOG, DynamicWeatherBackground.WeatherType.HAZE -> 0.8f
        else -> 0.8f
    }

    private fun initParticles() {
        particleCount = 0
        val type = currentWeatherType
        val count = when (type) {
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 300
            DynamicWeatherBackground.WeatherType.SNOW -> 200
            DynamicWeatherBackground.WeatherType.SAND -> 250
            DynamicWeatherBackground.WeatherType.WIND -> 100
            DynamicWeatherBackground.WeatherType.HAZE -> 80
            DynamicWeatherBackground.WeatherType.HAIL -> 140
            DynamicWeatherBackground.WeatherType.SLEET -> 220
            DynamicWeatherBackground.WeatherType.SMOKE -> 120
            DynamicWeatherBackground.WeatherType.FOG -> 90
            else -> 0
        }
        particleCount = count.coerceAtMost(maxParticles)
        for (i in 0 until particleCount) {
            val base = i * 8
            particleData[base] = Random.nextFloat() * 16f - 8f      // x
            particleData[base + 1] = Random.nextFloat() * 12f - 2f   // y
            particleData[base + 2] = -(Random.nextFloat() * 12f + 2f) // z (depth)
            particleData[base + 3] = when (type) {                   // vx
                DynamicWeatherBackground.WeatherType.SAND -> 3f + Random.nextFloat() * 5f
                DynamicWeatherBackground.WeatherType.WIND -> 5f + Random.nextFloat() * 8f
                DynamicWeatherBackground.WeatherType.SMOKE -> 0.8f + Random.nextFloat() * 2f
                DynamicWeatherBackground.WeatherType.FOG -> 0.4f + Random.nextFloat() * 1.2f
                else -> -0.5f + Random.nextFloat()
            }
            particleData[base + 4] = when (type) {                   // vy (negative = falling)
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> -(8f + Random.nextFloat() * 6f)
                DynamicWeatherBackground.WeatherType.SNOW -> -(1f + Random.nextFloat() * 2f)
                DynamicWeatherBackground.WeatherType.SAND -> -(0.5f + Random.nextFloat())
                DynamicWeatherBackground.WeatherType.HAIL -> -(9f + Random.nextFloat() * 4f)
                DynamicWeatherBackground.WeatherType.SLEET -> -(4f + Random.nextFloat() * 3f)
                DynamicWeatherBackground.WeatherType.SMOKE -> -(0.15f + Random.nextFloat() * 0.3f)
                DynamicWeatherBackground.WeatherType.FOG -> -(0.05f + Random.nextFloat() * 0.1f)
                else -> 0f
            }
            particleData[base + 5] = when (type) {                   // size
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 8f + Random.nextFloat() * 12f
                DynamicWeatherBackground.WeatherType.SNOW -> 15f + Random.nextFloat() * 25f
                DynamicWeatherBackground.WeatherType.SAND -> 10f + Random.nextFloat() * 20f
                DynamicWeatherBackground.WeatherType.WIND -> 20f + Random.nextFloat() * 30f
                DynamicWeatherBackground.WeatherType.HAIL -> 22f + Random.nextFloat() * 30f
                DynamicWeatherBackground.WeatherType.SLEET -> 10f + Random.nextFloat() * 14f
                DynamicWeatherBackground.WeatherType.SMOKE -> 60f + Random.nextFloat() * 80f
                DynamicWeatherBackground.WeatherType.FOG -> 90f + Random.nextFloat() * 120f
                else -> 8f
            }
            particleData[base + 6] = when (type) {
                DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG ->
                    0.06f + Random.nextFloat() * 0.12f   // 烟雾/雾低透明度
                else -> 0.3f + Random.nextFloat() * 0.5f // alpha
            }
            particleData[base + 7] = when (type) {                    // type: 0=rain,1=snow,2=sand,3=wind,4=hail,5=sleet,6=smoke/fog
                DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 0f
                DynamicWeatherBackground.WeatherType.SNOW -> 1f
                DynamicWeatherBackground.WeatherType.SAND, DynamicWeatherBackground.WeatherType.HAZE -> 2f
                DynamicWeatherBackground.WeatherType.WIND -> 3f
                DynamicWeatherBackground.WeatherType.HAIL -> 4f
                DynamicWeatherBackground.WeatherType.SLEET -> 5f
                DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG -> 6f
                else -> 0f
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (i in 0 until particleCount) {
            val base = i * 8
            particleData[base] += particleData[base + 3] * dt
            particleData[base + 1] += particleData[base + 4] * dt

            // 边界循环
            if (particleData[base + 1] < -6f) {
                particleData[base + 1] = 10f
                particleData[base] = Random.nextFloat() * 16f - 8f
            }
            if (particleData[base] > 10f) particleData[base] = -10f
            if (particleData[base] < -10f) particleData[base] = 10f
        }
    }

    /**
     * 构建云层交错顶点数据（A 套 attrib打包格式）
     *
     * 每颗粒子 8 个 float（32 字节）：
     * - `position.xyz` = 视空间坐标（z 为负，相机在原点看向 -z）
     * - `position.w`   = 噪声通道索引（0~3）
     * - `attrib.x`     = 尺寸（像素量级，顶点再乘分辨率缩放与深度补偿）
     * - `attrib.y`     = 旋转角（弧度，逐粒子完全随机）
     * - `attrib.z`     = 云形贴图通道索引（0~3）
     * - `attrib.w`     = 透明度
     *
     * xy 存**视锥归一化坐标**（该深度处视锥半宽/半高的比例），由顶点着色器乘回
     * 实际尺度。好处是缓冲与分辨率、横竖屏无关 —— `initClouds` 在
     * `onSurfaceCreated` 执行，此时视口尺寸尚未确定，若在此按真实视口算 xy，
     * 旋转屏幕后就会错位。
     *
     * 关键：**必须按深度从远到近排序**。云是半透明混合体且深度写入关闭，
     * 混合结果依赖绘制顺序 —— 远景先绘、近景后绘才能得到正确的
     * 「近处云遮住远处云」效果。GL 不会自动排序点精灵，这是其固有约束。
     */
    private fun initClouds() {
        cloudCount = 0
        val type = currentWeatherType
        val count = when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY -> 15
            DynamicWeatherBackground.WeatherType.CLOUDY -> 40
            DynamicWeatherBackground.WeatherType.OVERCAST -> 55
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER -> 45
            DynamicWeatherBackground.WeatherType.SNOW -> 35
            else -> 20
        }
        cloudCount = count.coerceAtMost(maxClouds)
        val data = cloudData

        for (i in 0 until cloudCount) {
            val base = i * CLOUD_STRIDE_FLOATS

            // 深度分层采样：线性分布会让粒子在某一深度堆积，
            // 平方分布让近景更密、远景更疏，接近真实云层的厚度分布
            val t = i.toFloat() / cloudCount
            val dn = t * t

            // 视空间 z：负值，越小越远
            val z = -(CLOUD_NEAR + (CLOUD_FAR - CLOUD_NEAR) * dn)

            // 视锥归一化坐标：外扩 1.15 让云缘能伸出画面外，
            // 否则会看到明显的粒子分布边界
            val x = (Random.nextFloat() * 2f - 1f) * 1.15f
            // 云带偏上：y 分布向天顶偏置，低空只留少量积云
            val y = if (Random.nextFloat() < 0.75f)
                0.15f + Random.nextFloat() * 0.95f
            else
                Random.nextFloat() * 0.45f - 0.25f

            data[base] = x
            data[base + 1] = y
            data[base + 2] = z
            // 噪声通道索引：随机取 0~3，float 精确表示小整数无误差
            data[base + 3] = Random.nextInt(0, 4).toFloat()

            // 屏幕投影尺寸（像素量级），顶点着色器再乘 depth 抵消透视缩小；
            // 远景云更大，配合雾化强化体积感
            data[base + 4] = (0.9f + Random.nextFloat() * 1.5f) * (1f + dn * 0.6f)
            // 逐粒子完全随机旋转（0~2π）：消除点精灵的规整轴对齐感
            data[base + 5] = Random.nextFloat() * 6.2831855f
            // 云形通道索引
            data[base + 6] = Random.nextInt(0, 4).toFloat()
            // 透明度：远景更淡（配合雾化强化空气透视）
            data[base + 7] = (0.42f + Random.nextFloat() * 0.38f) * (1f - dn * 0.45f)
        }

        // 按深度从远到近排序：depthMask 关闭时混合依赖绘制顺序
        val order = (0 until cloudCount).sortedByDescending { data[it * CLOUD_STRIDE_FLOATS + 2] }
        val sorted = FloatArray(data.size)
        for (dst in 0 until cloudCount) {
            System.arraycopy(
                data, order[dst] * CLOUD_STRIDE_FLOATS,
                sorted, dst * CLOUD_STRIDE_FLOATS,
                CLOUD_STRIDE_FLOATS
            )
        }
        System.arraycopy(sorted, 0, data, 0, data.size)
    }

    private fun updateClouds(dt: Float) {
        // 云层的水平漂移、垂直起伏、噪声流动全部在顶点/片元着色器内完成
        // （见 CLOUD_VERTEX / CLOUD_FRAGMENT 的 u_time 驱动），
        // CPU 侧不再逐帧改写缓冲 —— 这也是排序结果得以保持有效的前提：
        // 一旦 CPU 改写 z，远近顺序就会失效，而 GL 不会自动重排。
    }

    private fun getSkyColors(type: DynamicWeatherBackground.WeatherType, time: DynamicWeatherBackground.TimeOfDay): FloatArray {
        val night = time == DynamicWeatherBackground.TimeOfDay.NIGHT || time == DynamicWeatherBackground.TimeOfDay.DUSK
        return when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY -> if (night)
                floatArrayOf(0.02f, 0.03f, 0.08f, 0.05f, 0.08f, 0.15f)
            else
                floatArrayOf(0.18f, 0.48f, 0.88f, 0.62f, 0.82f, 0.96f)
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                floatArrayOf(0.15f, 0.2f, 0.3f, 0.25f, 0.3f, 0.4f)
            DynamicWeatherBackground.WeatherType.SNOW ->
                floatArrayOf(0.3f, 0.4f, 0.55f, 0.6f, 0.7f, 0.8f)
            DynamicWeatherBackground.WeatherType.OVERCAST ->
                floatArrayOf(0.3f, 0.35f, 0.4f, 0.5f, 0.55f, 0.6f)
            DynamicWeatherBackground.WeatherType.CLOUDY ->
                floatArrayOf(0.25f, 0.35f, 0.5f, 0.45f, 0.55f, 0.65f)
            DynamicWeatherBackground.WeatherType.SAND ->
                floatArrayOf(0.45f, 0.35f, 0.2f, 0.6f, 0.5f, 0.35f)
            DynamicWeatherBackground.WeatherType.HAIL ->
                floatArrayOf(0.12f, 0.18f, 0.28f, 0.3f, 0.38f, 0.5f)
            DynamicWeatherBackground.WeatherType.SLEET ->
                floatArrayOf(0.18f, 0.24f, 0.34f, 0.4f, 0.48f, 0.6f)
            DynamicWeatherBackground.WeatherType.SMOKE ->
                floatArrayOf(0.3f, 0.32f, 0.34f, 0.5f, 0.52f, 0.55f)
            DynamicWeatherBackground.WeatherType.WIND ->
                floatArrayOf(0.2f, 0.25f, 0.3f, 0.35f, 0.4f, 0.45f)
            else -> floatArrayOf(0.2f, 0.3f, 0.5f, 0.4f, 0.6f, 0.8f)
        }
    }

    private fun getParticleColor(type: DynamicWeatherBackground.WeatherType): FloatArray {
        return when (type) {
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                floatArrayOf(0.78f, 0.84f, 0.92f)
            DynamicWeatherBackground.WeatherType.SNOW ->
                floatArrayOf(1f, 1f, 1f)
            DynamicWeatherBackground.WeatherType.SAND ->
                floatArrayOf(0.75f, 0.59f, 0.31f)
            DynamicWeatherBackground.WeatherType.HAIL ->
                floatArrayOf(0.85f, 0.92f, 1f)
            DynamicWeatherBackground.WeatherType.SLEET ->
                floatArrayOf(0.9f, 0.94f, 1f)
            DynamicWeatherBackground.WeatherType.SMOKE, DynamicWeatherBackground.WeatherType.FOG ->
                floatArrayOf(0.88f, 0.9f, 0.94f)
            DynamicWeatherBackground.WeatherType.WIND ->
                floatArrayOf(0.85f, 0.9f, 0.95f)
            else -> floatArrayOf(0.8f, 0.85f, 0.9f)
        }
    }

    private fun getCloudColors(type: DynamicWeatherBackground.WeatherType): FloatArray {
        val night = timeOfDay == DynamicWeatherBackground.TimeOfDay.NIGHT
        return if (night) {
            floatArrayOf(0.25f, 0.3f, 0.4f, 0.35f, 0.4f, 0.5f, 0.15f, 0.18f, 0.25f)
        } else when (type) {
            DynamicWeatherBackground.WeatherType.SUNNY ->
                floatArrayOf(1f, 1f, 1f, 1f, 1f, 1f, 0.75f, 0.8f, 0.85f)
            DynamicWeatherBackground.WeatherType.RAIN, DynamicWeatherBackground.WeatherType.THUNDER ->
                floatArrayOf(0.6f, 0.65f, 0.72f, 0.7f, 0.75f, 0.8f, 0.4f, 0.45f, 0.5f)
            DynamicWeatherBackground.WeatherType.SNOW ->
                floatArrayOf(0.92f, 0.96f, 1f, 1f, 1f, 1f, 0.65f, 0.75f, 0.85f)
            DynamicWeatherBackground.WeatherType.OVERCAST ->
                floatArrayOf(0.7f, 0.73f, 0.78f, 0.8f, 0.82f, 0.85f, 0.5f, 0.53f, 0.58f)
            else ->
                floatArrayOf(0.9f, 0.93f, 0.97f, 1f, 1f, 1f, 0.65f, 0.7f, 0.78f)
        }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        // 任一阶段编译失败（返回 0）都必须中止：
        // glAttachShader(program, 0) 是 GL 错误，且会静默产出一个不可用的
        // program，后续所有 uniform 设置与绘制调用都被静默丢弃。
        if (vertexShader == 0 || fragmentShader == 0) {
            Log.e(TAG, "createProgram 中止：着色器编译失败（vertex=$vertexShader, fragment=$fragmentShader）")
            if (vertexShader != 0) GLES20.glDeleteShader(vertexShader)
            if (fragmentShader != 0) GLES20.glDeleteShader(fragmentShader)
            return 0
        }
        val program = GLES20.glCreateProgram()
        if (program == 0) {
            Log.e(TAG, "glCreateProgram 返回 0，无法创建 program")
            GLES20.glDeleteShader(vertexShader)
            GLES20.glDeleteShader(fragmentShader)
            return 0
        }
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            // 链接失败必须打 infoLog：否则真机上表现为「背景空白」且无任何线索
            Log.e(TAG, "program 链接失败: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            GLES20.glDeleteShader(vertexShader)
            GLES20.glDeleteShader(fragmentShader)
            return 0
        }
        // 链接完成后即可释放 shader 对象（program 已持有其引用）
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)
        return program
    }

    private fun loadShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) {
            Log.e(TAG, "glCreateShader 返回 0（type=$type）")
            return 0
        }
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            // 编译失败时打出 infoLog + 源码前若干行：
            // GLSL 报错给的是行号，没有源码几乎无法定位。
            val stage = if (type == GLES20.GL_VERTEX_SHADER) "vertex" else "fragment"
            Log.e(TAG, "$stage 着色器编译失败: ${GLES20.glGetShaderInfoLog(shader)}")
            Log.e(TAG, "$stage 源码前20行:\n${source.lineSequence().take(20).joinToString("\n")}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}

/** 矩阵工具类（避免依赖android.opengl.Matrix在GL线程外的问题） */
object MatrixHelper {
    fun perspectiveM(m: FloatArray, offset: Int, fovy: Float, aspect: Float, near: Float, far: Float) {
        val f = (1.0 / Math.tan(fovy * Math.PI / 360.0)).toFloat()
        m[offset] = f / aspect
        m[offset + 1] = 0f
        m[offset + 2] = 0f
        m[offset + 3] = 0f
        m[offset + 4] = 0f
        m[offset + 5] = f
        m[offset + 6] = 0f
        m[offset + 7] = 0f
        m[offset + 8] = 0f
        m[offset + 9] = 0f
        m[offset + 10] = (far + near) / (near - far)
        m[offset + 11] = -1f
        m[offset + 12] = 0f
        m[offset + 13] = 0f
        m[offset + 14] = 2f * far * near / (near - far)
        m[offset + 15] = 0f
    }

    fun setLookAtM(m: FloatArray, offset: Int, eyeX: Float, eyeY: Float, eyeZ: Float,
                   centerX: Float, centerY: Float, centerZ: Float, upX: Float, upY: Float, upZ: Float) {
        // 简化的lookAt实现
        var fx = centerX - eyeX
        var fy = centerY - eyeY
        var fz = centerZ - eyeZ
        var fl = Math.sqrt((fx * fx + fy * fy + fz * fz).toDouble()).toFloat()
        fx /= fl; fy /= fl; fz /= fl
        var sx = fy * upZ - fz * upY
        var sy = fz * upX - fx * upZ
        var sz = fx * upY - fy * upX
        val sl = Math.sqrt((sx * sx + sy * sy + sz * sz).toDouble()).toFloat()
        sx /= sl; sy /= sl; sz /= sl
        val ux = sy * fz - sz * fy
        val uy = sz * fx - sx * fz
        val uz = sx * fy - sy * fx
        m[offset] = sx; m[offset + 1] = ux; m[offset + 2] = -fx; m[offset + 3] = 0f
        m[offset + 4] = sy; m[offset + 5] = uy; m[offset + 6] = -fy; m[offset + 7] = 0f
        m[offset + 8] = sz; m[offset + 9] = uz; m[offset + 10] = -fz; m[offset + 11] = 0f
        m[offset + 12] = -(sx * eyeX + sy * eyeY + sz * eyeZ)
        m[offset + 13] = -(ux * eyeX + uy * eyeY + uz * eyeZ)
        m[offset + 14] = fx * eyeX + fy * eyeY + fz * eyeZ
        m[offset + 15] = 1f
    }

    fun multiplyMM(result: FloatArray, resultOffset: Int, lhs: FloatArray, lhsOffset: Int, rhs: FloatArray, rhsOffset: Int) {
        for (i in 0..3) {
            for (j in 0..3) {
                var sum = 0f
                for (k in 0..3) {
                    sum += lhs[lhsOffset + i * 4 + k] * rhs[rhsOffset + k * 4 + j]
                }
                result[resultOffset + i * 4 + j] = sum
            }
        }
    }
}
