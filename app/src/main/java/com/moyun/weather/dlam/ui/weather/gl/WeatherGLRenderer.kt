package com.moyun.weather.dlam.ui.weather.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

/**
 * OpenGL ES 天气渲染器（墨云天气自研真实天空引擎）
 *
 * 采用 GL_POINTS 点精灵粒子体系渲染云、雨、雪、星、月。
 * 相比早期实现，本版为每个粒子引入 **随机旋转** 与 **深度** 两个属性：
 * - 随机旋转：破除规整的同心圆观感，还原真实云体/雨条的随机取向
 * - 深度：驱动视差运动（远景更慢更小）与空气透视雾化（远景更淡更蓝）
 *
 * 着色器侧的物理渲染近似（FBM 域扭曲云、消光抖动、六段光照分层、米氏光晕）
 * 见 [WeatherShaders]。
 *
 * 云层管线（[WeatherShaders.CLOUD_VERTEX] / [WeatherShaders.CLOUD_FRAGMENT]）
 * 单独走一套**真三维 + 贴图化**的实现，与其余 2D 正交粒子（雨/雪/星/月）并行存在：
 * - 顶点属性打包为 2 个 vec4（stride 32B），见 [initBuffers]
 * - 云形与噪声纹理在设备端程序化生成，见 [CloudTextureFactory]
 * - 深度测试开启、深度写入关闭，雾化基于真实 z
 */
class WeatherGLRenderer : GLSurfaceView.Renderer {

    companion object {
        private const val TAG = "WeatherGLRenderer"

        /** 云层 FOV（度）。与 [u_frustumTanX] 的推导共用，必须保持同步 */
        private const val CLOUD_FOV_Y_DEG = 62f

        /** 云层近/远裁剪面（视空间 z 绝对值） */
        private const val CLOUD_NEAR = 2.0f
        private const val CLOUD_FAR = 30.0f

        /** 点尺寸上限兜底值：驱动未上报时的保守值 */
        private const val DEFAULT_MAX_POINT_SIZE = 512f

        /**
         * 云层顶点 stride（float 个数 = 2 个 vec4）
         *
         * 与 [initBuffers] 中写入的布局一一对应，改动必须同步。
         */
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
         * 点尺寸基准：以 1080p 高度为参照，按实际视口高度线性缩放
         *
         * 取值 150 使典型粒子（attrib.x ≈ 0.9~2.4）在1080p 下约为
         * 130~350px —— 足以让相邻云粒相互叠成连续云幕，又不至于糊满全屏。
         */
        private const val CLOUD_SIZE_SCALE_BASE = 150f
        private const val CLOUD_SIZE_SCALE_REF = 1080f

        /** 噪声流动速度（UV 单位/秒）。太小云看起来是静止的贴图 */
        private const val CLOUD_NOISE_SPEED = 0.012f

        /**
         * 噪声位移幅度（UV 单位）
         *
         * 0.14 是参考实现的值，实测偏小：云缘几乎保持圆形。
         * 这里放大到 0.22 让絮状轮廓更明显，但仍低于 0.5（否则会自我裁切）。
         */
        private const val CLOUD_DISPLACE = 0.22f

        /**
         * 大气消光系数
         *
         * 雾化公式 `1 - exp(-k·d)`，k 决定远景褪色速度。
         * 0.055 配合 CLOUD_FAR=30 在最远处给出约 0.81 的雾浓度，
         * 空气透视明显但不会把远景云完全洗白。
         */
        private const val CLOUD_FOG_DENSITY = 0.055f

        /**
         * 距离淡出指数
         *
         * 淡出项 `1/(1 + (0.06·d)^p)`：p 越大，近处越实、远景消隐越陡。
         * 2.0 时 d=30（最远）残留约 0.14，与雾化叠加后远景仅留淡淡一层。
         */
        private const val CLOUD_EDGE_SOFTNESS = 2.0f
    }

    enum class WeatherType {
        SUNNY, CLOUDY, OVERCAST, RAIN, SNOW, THUNDER, FOG, HAZE, WIND, SAND
    }

    @Volatile
    var weatherType: WeatherType = WeatherType.SUNNY
    @Volatile
    var isNight: Boolean = false
    @Volatile
    var speedMultiplier: Float = 1f

    private var startTime = 0L
    private var width = 1f
    private var height = 1f

    // 着色器程序
    private var skyProgram = 0
    private var rainProgram = 0
    private var cloudProgram = 0
    private var snowProgram = 0
    private var starProgram = 0
    private var sunProgram = 0

    /** 云层是否为 ES 3.0 管线可用；false 时跳过云层，保留 2D 其余粒子 */
    private var cloudPipelineEnabled = false

    // 云层纹理（设备端程序化生成，无第三方二进制资源）
    private var cloudTextureId = 0
    private var noiseTextureId = 0

    // 云层矩阵：透视投影 + 视图，用于产生真实深度 z
    private val cloudProjMatrix = FloatArray(16)
    private val cloudViewMatrix = FloatArray(16)
    private val cloudProjViewMatrix = FloatArray(16)

    /** 驱动上报的点尺寸上限，超出的点精灵行为未定义 */
    private var maxPointSize = DEFAULT_MAX_POINT_SIZE

    /** 顶点缓冲
     *  云层使用 2 个 vec4 交错（见 [initBuffers]），其余为单vec2 位置 + 若干 float */
    private lateinit var skyVertices: FloatBuffer
    private lateinit var rainVertices: FloatBuffer
    private lateinit var cloudVertices: FloatBuffer
    private lateinit var snowVertices: FloatBuffer
    private lateinit var starVertices: FloatBuffer

    // 粒子数量：云采用多层叠加以营造纵深，其余为常规量级
    private val rainCount = 220
    private val cloudCount = 96
    private val snowCount = 160
    private val starCount = 110

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.1f, 0.15f, 0.25f, 1f)
        GLES20.glEnable(GLES20.GL_BLEND)
        // 使用预乘感更强的混合：先绘制的远景云作为底，远景因雾化本已偏淡
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // 深度测试：云层的雾化与距离淡出都依赖真实 z，因此必须开启深度测试。
        // 深度写入保持关闭 —— 云是半透明混合体，若写入深度会让近处云
        // 遮断远处云的混合贡献（alpha 混合要求从远到近叠加，写深度即破坏该序）。
        // 这是"开测试、关写入"的经典配置：既拿到正确深度，又保持混合可叠加。
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)

        // 查询驱动点尺寸上限（部分移动 GPU 上限低至 64px，不查询会静默丢点）
        val psRange = IntArray(2)
        GLES20.glGetIntegerv(GLES20.GL_ALIASED_POINT_SIZE_RANGE, psRange, 0)
        if (psRange[1] > 0) {
            maxPointSize = psRange[1].toFloat()
        }
        if (maxPointSize < 64f) {
            Log.w(TAG, "ALIASED_POINT_SIZE_RANGE max=$maxPointSize, 粒子可能被截断")
        }

        // 云层用#version 300 es + flat varying，需 ES 3.0 上下文
        cloudPipelineEnabled = ShaderHelper.isEs3Context()
        if (!cloudPipelineEnabled) {
            Log.w(TAG, "GLES 3.0 不可用，跳过云层管线（其余 2D 粒子不受影响）")
        }

        startTime = SystemClock.elapsedRealtime()

        // 编译着色器（注入公共函数库）
        skyProgram = ShaderHelper.buildProgram(WeatherShaders.SKY_VERTEX, WeatherShaders.SKY_FRAGMENT)
        rainProgram = ShaderHelper.buildProgram(WeatherShaders.RAIN_VERTEX, WeatherShaders.RAIN_FRAGMENT)
        snowProgram = ShaderHelper.buildProgram(WeatherShaders.SNOW_VERTEX, WeatherShaders.SNOW_FRAGMENT)
        starProgram = ShaderHelper.buildProgram(WeatherShaders.STAR_VERTEX, WeatherShaders.STAR_FRAGMENT)
        sunProgram = ShaderHelper.buildProgram(WeatherShaders.SUN_VERTEX, WeatherShaders.SUN_FRAGMENT)

        if (cloudPipelineEnabled) {
            cloudProgram = ShaderHelper.buildProgram(
                WeatherShaders.CLOUD_VERTEX, WeatherShaders.CLOUD_FRAGMENT)
            if (cloudProgram == 0) {
                // 编译失败：整体关闭云层，避免用 program 0 发起绘制
                cloudPipelineEnabled = false
                Log.e(TAG, "云层 program 编译失败，已禁用云层管线")
            } else {
                initCloudTextures()
            }
        }

        initBuffers()
    }

    /**
     * 程序化生成并上传云层纹理
     *
     * 两张纹理均为设备端实时生成（见 [CloudTextureFactory]），不依赖任何
     * 预置二进制资源：云形遮罩用 GL_CLAMP_TO_EDGE，噪声用 GL_REPEAT 以便
     * 噪声坐标随时间流动时无缝循环。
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

    private fun initBuffers() {
        // 天空四边形（TRIANGLE_STRIP）
        val skyData = floatArrayOf(
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f
        )
        skyVertices = allocateFloatBuffer(skyData)

        // 雨滴：x, y, size, alpha, speed, rotation, depth（stride 28）
        val rainData = FloatArray(rainCount * 7)
        for (i in 0 until rainCount) {
            val depth = depthFor(i, rainCount)
            rainData[i * 7] = Random.nextFloat()
            rainData[i * 7 + 1] = Random.nextFloat()
            rainData[i * 7 + 2] = 1.5f + Random.nextFloat() * 2f
            rainData[i * 7 + 3] = (0.32f + Random.nextFloat() * 0.5f) * (1f - depth * 0.45f)
            rainData[i * 7 + 4] = 0.15f + Random.nextFloat() * 0.2f
            // 雨滴倾角：小幅随机，主方向近乎竖直（真实降雨的倾角分布）
            rainData[i * 7 + 5] = (Random.nextFloat() - 0.5f) * 0.42f
            rainData[i * 7 + 6] = depth
        }
        rainVertices = allocateFloatBuffer(rainData)

        // 云：2 个 vec4 交错，stride = 32 字节
        //   [0] position.xyz = 视空间坐标（z 为负），[3] position.w = 噪声通道索引 (0~3)
        //   [4] attrib.x = 尺寸，[5] attrib.y = 旋转角，[6] attrib.z = 云形通道索引 (0~3)
        //   [7] attrib.w   = 透明度
        //
        // 采用交错（interleaved）而非两个独立 buffer：单次 glVertexAttribPointer
        // 绑定即可拿到全部数据，GPU 端顶点缓存只读一次连续内存，比拆两个 buffer
        // 少一半访存。属性绑定用 layout(location=) 显式指定，见 CLOUD_VERTEX。
        cloudVertices = allocateFloatBuffer(buildCloudData(cloudCount))

        // 雪花：x, y, size, alpha, speed, rotation, depth（stride 28）
        val snowData = FloatArray(snowCount * 7)
        for (i in 0 until snowCount) {
            val depth = depthFor(i, snowCount)
            snowData[i * 7] = Random.nextFloat()
            snowData[i * 7 + 1] = Random.nextFloat()
            snowData[i * 7 + 2] = 2f + Random.nextFloat() * 4f
            snowData[i * 7 + 3] = (0.5f + Random.nextFloat() * 0.5f) * (1f - depth * 0.4f)
            // 雪花下落显著慢于雨滴
            snowData[i * 7 + 4] = 0.03f + Random.nextFloat() * 0.05f
            snowData[i * 7 + 5] = Random.nextFloat() * 6.2832f
            snowData[i * 7 + 6] = depth
        }
        snowVertices = allocateFloatBuffer(snowData)

        // 星星：x, y, size, phase, magnitude（stride 20）
        val starData = FloatArray(starCount * 5)
        for (i in 0 until starCount) {
            // 星等分布偏暗（真实夜空暗星远多于亮星），pow 使多数暗、少数亮
            val mag = Random.nextFloat().let { it * it * it }
            starData[i * 5] = Random.nextFloat()
            // 低空星星更稀疏（贴近地平线消光强）
            starData[i * 5 + 1] = 0.30f + Random.nextFloat() * 0.55f
            starData[i * 5 + 2] = (0.8f + mag * 2.6f)
            starData[i * 5 + 3] = Random.nextFloat() * 6.28f
            starData[i * 5 + 4] = mag
        }
        starVertices = allocateFloatBuffer(starData)
    }

    /**
     * 构建云层交错顶点数据
     *
     * 每颗粒子 8 个 float（32 字节），布局见 [initBuffers] 的注释。
     *
     * 云分布在**视空间**而非 NDC：这样透视矩阵才能产生真实的深度梯度，
     * 深度雾化与距离淡出才有意义（NDC 是正交的，z 恒为常数）。
     *
     * xy 存的是**视锥归一化坐标**（该深度处视锥半宽/半高的比例），
     * 由顶点着色器乘回实际尺度。好处是粒子缓冲与分辨率、横竖屏无关 ——
     * `initBuffers` 在 `onSurfaceCreated` 执行，此时 `width/height` 仍是初值 1，
     * 若在此处按真实视口算 xy，旋转屏幕后就会错位。
     *
     * 关键点：**必须按深度从远到近排序**。
     * 云是半透明混合体且深度写入关闭，混合结果依赖绘制顺序 ——
     * 远景先绘、近景后绘才能得到正确的"近处云遮住远处云"的效果。
     * GL 不会自动排序粒子，这是点精灵透明渲染的固有约束。
     */
    private fun buildCloudData(count: Int): FloatArray {
        val data = FloatArray(count * CLOUD_STRIDE_FLOATS)

        for (i in 0 until count) {
            val base = i * CLOUD_STRIDE_FLOATS

            // 深度分层采样：线性分布会让粒子在某一深度堆积，
            // 用平方分布让近景更密、远景更疏，更接近真实云层的厚度分布
            val t = i.toFloat() / count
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
        val order = (0 until count).sortedByDescending { data[it * CLOUD_STRIDE_FLOATS + 2] }
        val sorted = FloatArray(data.size)
        for (dst in 0 until count) {
            System.arraycopy(
                data, order[dst] * CLOUD_STRIDE_FLOATS,
                sorted, dst * CLOUD_STRIDE_FLOATS,
                CLOUD_STRIDE_FLOATS
            )
        }
        return sorted
    }

    /** 均匀分层取深度，保证远近粒子比例稳定（0=近，1=远） */
    private fun depthFor(index: Int, total: Int): Float {
        val t = (index % 3) / 3f
        // 叠加轻微随机，避免规则分层产生条带
        return (t * 0.85f + Random.nextFloat() * 0.15f).coerceIn(0f, 1f)
    }

    private fun allocateFloatBuffer(data: FloatArray): FloatBuffer {
        val buffer = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buffer.put(data).position(0)
        return buffer
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        this.width = width.toFloat()
        this.height = height.toFloat()

        // 云层使用真三维透视，深度雾化依赖透视产生的深度梯度
        val aspect = this.width / this.height
        Matrix.perspectiveM(cloudProjMatrix, 0, CLOUD_FOV_Y_DEG, aspect, CLOUD_NEAR, CLOUD_FAR)
        // 相机置于原点，看向 -z：视图矩阵即单位矩阵的平移形式
        Matrix.setLookAtM(cloudViewMatrix, 0, 0f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
        Matrix.multiplyMM(cloudProjViewMatrix, 0, cloudProjMatrix, 0, cloudViewMatrix, 0)
    }

    override fun onDrawFrame(gl: GL10?) {
        val time = (SystemClock.elapsedRealtime() - startTime) / 1000f

        // 深度缓冲也需清：云层开启了深度测试。
        // 注意 glClear 遵守 glDepthMask —— 此处深度写入为 false（见 onSurfaceCreated），
        // 因此清深度前必须临时打开写掩码，否则深度缓冲会残留上一帧内容。
        GLES20.glDepthMask(true)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glDepthMask(false)

        // 1. 天空渐变（含地平线雾霭与消光抖动）
        drawSky(time)

        // 2. 星星（夜间，位于云层之后）
        if (isNight) drawStars(time)

        // 3. 太阳/月亮
        if (weatherType == WeatherType.SUNNY || weatherType == WeatherType.CLOUDY) {
            drawSun(time)
        }

        // 4. 云层
        if (weatherType != WeatherType.SUNNY || isNight) {
            drawClouds(time)
        }

        // 5. 雨/雪
        when (weatherType) {
            WeatherType.RAIN, WeatherType.THUNDER -> drawRain(time)
            WeatherType.SNOW -> drawSnow(time)
            else -> {}
        }
    }

    private fun drawSky(time: Float) {
        GLES20.glUseProgram(skyProgram)
        val posLoc = GLES20.glGetAttribLocation(skyProgram, "a_Position")
        val texLoc = GLES20.glGetAttribLocation(skyProgram, "a_TexCoord")
        val topLoc = GLES20.glGetUniformLocation(skyProgram, "u_TopColor")
        val bottomLoc = GLES20.glGetUniformLocation(skyProgram, "u_BottomColor")
        val hazeLoc = GLES20.glGetUniformLocation(skyProgram, "u_HazeColor")
        val hazeHLoc = GLES20.glGetUniformLocation(skyProgram, "u_HazeHeight")
        val timeLoc = GLES20.glGetUniformLocation(skyProgram, "u_Time")

        skyVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 16, skyVertices)
        skyVertices.position(2)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 16, skyVertices)

        // 天空配色：[topRGB, bottomRGB, hazeRGB, hazeHeight]
        val c = getSkyColors()
        GLES20.glUniform3f(topLoc, c[0], c[1], c[2])
        GLES20.glUniform3f(bottomLoc, c[3], c[4], c[5])
        GLES20.glUniform3f(hazeLoc, c[6], c[7], c[8])
        GLES20.glUniform1f(hazeHLoc, c[9])
        GLES20.glUniform1f(timeLoc, time)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun drawRain(time: Float) {
        GLES20.glUseProgram(rainProgram)
        val stride = 28
        val posLoc = GLES20.glGetAttribLocation(rainProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(rainProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(rainProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(rainProgram, "a_Speed")
        val rotLoc = GLES20.glGetAttribLocation(rainProgram, "a_Rotation")
        val depthLoc = GLES20.glGetAttribLocation(rainProgram, "a_Depth")
        val timeLoc = GLES20.glGetUniformLocation(rainProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(rainProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(rainProgram, "u_Resolution")

        rainVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(5)
        GLES20.glEnableVertexAttribArray(rotLoc)
        GLES20.glVertexAttribPointer(rotLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)
        rainVertices.position(6)
        GLES20.glEnableVertexAttribArray(depthLoc)
        GLES20.glVertexAttribPointer(depthLoc, 1, GLES20.GL_FLOAT, false, stride, rainVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, rainCount)
    }

    /**
     * 绘制云层
     *
     * 与其余 2D 正交粒子不同，云层走真三维透视 + 两张程序化纹理：
     * - 属性绑定用 `layout(location=)` 显式指定，因此 location 常量固定为 0/1，
     *   stride = 8 float = 32 字节，一次绑定覆盖 position(vec4) + attrib(vec4)
     * - 深度测试开启、深度写入关闭（见 [onSurfaceCreated]），
     *   正确性依赖 [buildCloudData] 中的从远到近排序
     */
    private fun drawClouds(time: Float) {
        if (!cloudPipelineEnabled || cloudProgram == 0) return

        GLES20.glUseProgram(cloudProgram)

        // 绑定纹理到固定单元：0=云形遮罩，1=噪声
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, cloudTextureId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, noiseTextureId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(cloudProgram, "u_cloudMap"), 0)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(cloudProgram, "u_noiseMap"), 1)

        // 顶点属性：交错缓冲，stride 32B
        // buffer.position() 在 glVertexAttribPointer 内部作为字节偏移基准，
        // 故用 position(N) 指向第 N 个 float，无需手动计算字节偏移
        val stride = CLOUD_STRIDE_FLOATS * 4
        val posLoc = CLOUD_LOC_POSITION
        val attribLoc = CLOUD_LOC_ATTRIB

        cloudVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 4, GLES20.GL_FLOAT, false, stride, cloudVertices)
        cloudVertices.position(4)
        GLES20.glEnableVertexAttribArray(attribLoc)
        GLES20.glVertexAttribPointer(attribLoc, 4, GLES20.GL_FLOAT, false, stride, cloudVertices)

        // 变换与几何
        GLES20.glUniformMatrix4fv(
            GLES20.glGetUniformLocation(cloudProgram, "u_projView"),
            1, false, cloudProjViewMatrix, 0
        )
        // 点尺寸随分辨率缩放：以 1080p 为基准，避免高分屏上云过小
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_pointSizeScale"),
            CLOUD_SIZE_SCALE_BASE * (height / CLOUD_SIZE_SCALE_REF)
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_maxPointSize"),
            maxPointSize
        )

        // tan(半FOV) 与深度范围：顶点着色器据此把归一化坐标还原为视空间尺度
        val tanY = tan(Math.toRadians(CLOUD_FOV_Y_DEG / 2.0)).toFloat()
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_frustumTanY"), tanY
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_frustumTanX"),
            tanY * (width / height)
        )
        GLES20.glUniform2f(
            GLES20.glGetUniformLocation(cloudProgram, "u_depthRange"),
            CLOUD_NEAR, CLOUD_FAR
        )

        // 时间与动画
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cloudProgram, "u_time"), time)
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_speedMultiplier"), speedMultiplier
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_timeFactor"), CLOUD_NOISE_SPEED
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_displaceScale"), CLOUD_DISPLACE
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_edgeSoftness"), CLOUD_EDGE_SOFTNESS
        )

        // 配色：[topRGB(云顶受光), bottomRGB(云底阴影), fogRGB(大气消光)]
        val cc = getCloudColors()
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(cloudProgram, "u_topColor"),
            cc[0], cc[1], cc[2]
        )
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(cloudProgram, "u_bottomColor"),
            cc[3], cc[4], cc[5]
        )
        // 雾色复用天空地平线雾霭色：云与大气共享同一消光介质，
        // 两者雾色若不一致会在云层与天空之间出现明显的色相分界
        val sky = getSkyColors()
        GLES20.glUniform3f(
            GLES20.glGetUniformLocation(cloudProgram, "u_fogColor"),
            sky[6], sky[7], sky[8]
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_fogDensity"), CLOUD_FOG_DENSITY
        )
        GLES20.glUniform1f(
            GLES20.glGetUniformLocation(cloudProgram, "u_alphaScale"), cloudAlphaScale()
        )

        // 缓冲已按从远到近排序，depthMask 关闭时该顺序即正确的混合顺序
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, cloudCount)

        // 解绑属性：避免下次绘制其它 program 时，
        // 同一个 location 残留着已失效的 VBO 绑定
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
    private fun cloudAlphaScale(): Float = when (weatherType) {
        WeatherType.SUNNY -> 0.62f
        WeatherType.CLOUDY -> 0.85f
        WeatherType.OVERCAST -> 1.0f
        WeatherType.RAIN, WeatherType.THUNDER -> 0.95f
        WeatherType.SNOW -> 0.9f
        WeatherType.FOG, WeatherType.HAZE -> 0.8f
        else -> 0.8f
    }

    private fun drawSnow(time: Float) {
        GLES20.glUseProgram(snowProgram)
        val stride = 28
        val posLoc = GLES20.glGetAttribLocation(snowProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(snowProgram, "a_Size")
        val alphaLoc = GLES20.glGetAttribLocation(snowProgram, "a_Alpha")
        val speedLoc = GLES20.glGetAttribLocation(snowProgram, "a_Speed")
        val rotLoc = GLES20.glGetAttribLocation(snowProgram, "a_Rotation")
        val depthLoc = GLES20.glGetAttribLocation(snowProgram, "a_Depth")
        val timeLoc = GLES20.glGetUniformLocation(snowProgram, "u_Time")
        val speedMulLoc = GLES20.glGetUniformLocation(snowProgram, "u_SpeedMultiplier")
        val resLoc = GLES20.glGetUniformLocation(snowProgram, "u_Resolution")

        snowVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(3)
        GLES20.glEnableVertexAttribArray(alphaLoc)
        GLES20.glVertexAttribPointer(alphaLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(4)
        GLES20.glEnableVertexAttribArray(speedLoc)
        GLES20.glVertexAttribPointer(speedLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(5)
        GLES20.glEnableVertexAttribArray(rotLoc)
        GLES20.glVertexAttribPointer(rotLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)
        snowVertices.position(6)
        GLES20.glEnableVertexAttribArray(depthLoc)
        GLES20.glVertexAttribPointer(depthLoc, 1, GLES20.GL_FLOAT, false, stride, snowVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(speedMulLoc, speedMultiplier)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, snowCount)
    }

    private fun drawStars(time: Float) {
        GLES20.glUseProgram(starProgram)
        val stride = 20
        val posLoc = GLES20.glGetAttribLocation(starProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(starProgram, "a_Size")
        val phaseLoc = GLES20.glGetAttribLocation(starProgram, "a_Phase")
        val magLoc = GLES20.glGetAttribLocation(starProgram, "a_Mag")
        val timeLoc = GLES20.glGetUniformLocation(starProgram, "u_Time")
        val resLoc = GLES20.glGetUniformLocation(starProgram, "u_Resolution")

        starVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, stride, starVertices)
        starVertices.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, starVertices)
        starVertices.position(3)
        GLES20.glEnableVertexAttribArray(phaseLoc)
        GLES20.glVertexAttribPointer(phaseLoc, 1, GLES20.GL_FLOAT, false, stride, starVertices)
        starVertices.position(4)
        GLES20.glEnableVertexAttribArray(magLoc)
        GLES20.glVertexAttribPointer(magLoc, 1, GLES20.GL_FLOAT, false, stride, starVertices)

        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)
    }

    private fun drawSun(time: Float) {
        GLES20.glUseProgram(sunProgram)
        val posLoc = GLES20.glGetAttribLocation(sunProgram, "a_Position")
        val sizeLoc = GLES20.glGetAttribLocation(sunProgram, "a_Size")
        val colorLoc = GLES20.glGetUniformLocation(sunProgram, "u_Color")
        val timeLoc = GLES20.glGetUniformLocation(sunProgram, "u_Time")
        val intensityLoc = GLES20.glGetUniformLocation(sunProgram, "u_Intensity")
        val resLoc = GLES20.glGetUniformLocation(sunProgram, "u_Resolution")

        // 天体位置：极缓慢横向漂移，模拟视差；夜间月亮偏高
        val sunX = if (isNight) 0.5f + sin(time * 0.03f) * 0.03f else 0.25f + sin(time * 0.02f) * 0.05f
        val sunY = if (isNight) 0.74f else 0.78f
        val sunSize = if (isNight) 1.15f else 2.2f
        // 日轮白金暖，月轮偏冷白；阴天时穿云而过需显著减弱
        val sunColor = if (isNight)
            floatArrayOf(0.90f, 0.93f, 1.0f)
        else
            floatArrayOf(1.0f, 0.95f, 0.82f)
        // 多云/阴天时日晕被云层削弱
        val intensity = when (weatherType) {
            WeatherType.SUNNY -> 1.0f
            WeatherType.CLOUDY -> 0.62f
            else -> 0.3f
        }

        val sunData = floatArrayOf(sunX, sunY, sunSize)
        val sunBuffer = allocateFloatBuffer(sunData)

        sunBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 12, sunBuffer)
        sunBuffer.position(2)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, 12, sunBuffer)

        GLES20.glUniform3f(colorLoc, sunColor[0], sunColor[1], sunColor[2])
        GLES20.glUniform1f(timeLoc, time)
        GLES20.glUniform1f(intensityLoc, intensity)
        GLES20.glUniform2f(resLoc, width, height)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, 1)
    }

    /**
     * 天空配色表
     *
     * 返回 [topRGB, bottomRGB, hazeRGB, hazeHeight]
     *
     * 配色依据（近似真实天空的物理成因）：
     * - **天顶色**：晴空受瑞利散射主导，蓝紫成分高；阴天则因多次散射而偏灰
     * - **地平色**：靠近地面受长光程消光影响，发白/偏暖
     * - **雾霭色**：低空大气消光最强烈，混合后向天顶的过渡色
     * - **雾霭高度**：晴天消光层薄（0.18），阴天消光层厚（0.42）
     */
    private fun getSkyColors(): FloatArray = when (weatherType) {
        // 晴：小米风格亮蓝天顶 → 地平浅蓝白；薄雾霭
        WeatherType.SUNNY -> if (isNight)
            floatArrayOf(0.015f, 0.025f, 0.065f, 0.045f, 0.065f, 0.115f, 0.09f, 0.11f, 0.17f, 0.20f)
        else
            floatArrayOf(0.22f, 0.52f, 0.88f, 0.68f, 0.82f, 0.96f, 0.85f, 0.91f, 0.97f, 0.12f)

        // 多云：蓝灰天顶 → 乳白地平；消光层加厚
        WeatherType.CLOUDY -> if (isNight)
            floatArrayOf(0.035f, 0.05f, 0.09f, 0.075f, 0.095f, 0.145f, 0.13f, 0.15f, 0.21f, 0.26f)
        else
            floatArrayOf(0.40f, 0.53f, 0.68f, 0.72f, 0.78f, 0.84f, 0.83f, 0.87f, 0.91f, 0.30f)

        // 阴：深灰蓝厚重层积云幕，整体压暗
        WeatherType.OVERCAST -> if (isNight)
            floatArrayOf(0.025f, 0.032f, 0.055f, 0.055f, 0.068f, 0.098f, 0.10f, 0.12f, 0.16f, 0.34f)
        else
            floatArrayOf(0.30f, 0.345f, 0.41f, 0.47f, 0.51f, 0.56f, 0.60f, 0.64f, 0.69f, 0.42f)

        // 雨/雷：更暗更冷，消光最强
        WeatherType.RAIN, WeatherType.THUNDER -> if (isNight)
            floatArrayOf(0.018f, 0.024f, 0.045f, 0.042f, 0.052f, 0.078f, 0.085f, 0.10f, 0.14f, 0.38f)
        else
            floatArrayOf(0.20f, 0.255f, 0.335f, 0.38f, 0.44f, 0.52f, 0.50f, 0.55f, 0.62f, 0.40f)

        // 雪：整体提亮但保持冷调，低云压制
        WeatherType.SNOW -> if (isNight)
            floatArrayOf(0.04f, 0.05f, 0.085f, 0.085f, 0.105f, 0.155f, 0.14f, 0.16f, 0.22f, 0.30f)
        else
            floatArrayOf(0.46f, 0.545f, 0.655f, 0.74f, 0.81f, 0.885f, 0.85f, 0.89f, 0.93f, 0.32f)

        // 雾：近乎无天空色，乳白主导
        WeatherType.FOG -> floatArrayOf(0.62f, 0.65f, 0.69f, 0.76f, 0.78f, 0.81f, 0.80f, 0.82f, 0.85f, 0.60f)

        // 霾：棕黄基调，能见度低
        WeatherType.HAZE -> floatArrayOf(0.46f, 0.38f, 0.30f, 0.66f, 0.57f, 0.46f, 0.74f, 0.66f, 0.55f, 0.55f)

        // 大风：灰蓝，云被吹散
        WeatherType.WIND -> floatArrayOf(0.24f, 0.32f, 0.40f, 0.44f, 0.52f, 0.60f, 0.60f, 0.67f, 0.74f, 0.34f)

        // 沙尘：土黄橙，能见度极低
        WeatherType.SAND -> floatArrayOf(0.52f, 0.40f, 0.25f, 0.72f, 0.60f, 0.42f, 0.80f, 0.70f, 0.55f, 0.58f)
    }

    /**
     * 云体配色表
     *
     * 返回 [topRGB（云顶受光）, bottomRGB（云底阴影）]
     *
     * 物理依据：云体是强多次散射介质——云顶受太阳直射最亮、略偏暖白；
     * 云体中部为基色；云底接收地面反射光与上方衰减光，偏冷暗。
     *
     * 字段顺序与 CLOUD_FRAGMENT 的 `u_topColor` / `u_bottomColor` 严格对应：
     * 片元里 `mix(top, bottom, h)`，h 随粒子内 y 增大（y=1 为粒子下缘=云底）。
     * 雾色不走这里，而是复用天空的地平线雾霭色（见 [drawClouds]）。
     */
    private fun getCloudColors(): FloatArray = when (weatherType) {
        // 晴/少云：白云（白天）或月照云（夜间）
        WeatherType.SUNNY -> if (isNight)
            floatArrayOf(0.46f, 0.51f, 0.60f, 0.17f, 0.21f, 0.31f)
        else
            floatArrayOf(1.0f, 1.0f, 1.0f, 0.72f, 0.77f, 0.85f)

        WeatherType.CLOUDY -> if (isNight)
            floatArrayOf(0.48f, 0.53f, 0.62f, 0.19f, 0.23f, 0.33f)
        else
            floatArrayOf(1.0f, 1.0f, 1.0f, 0.65f, 0.70f, 0.78f)

        // 阴天：整体压暗，阴影更重，呈现厚重感
        WeatherType.OVERCAST -> floatArrayOf(0.78f, 0.81f, 0.845f, 0.44f, 0.47f, 0.52f)

        // 雨/雷：云底最暗（雨幕遮光）
        WeatherType.RAIN, WeatherType.THUNDER ->
            floatArrayOf(0.62f, 0.68f, 0.745f, 0.31f, 0.36f, 0.44f)

        // 雪：云体明亮偏冷，阴影仍淡（雪地反射率高）
        WeatherType.SNOW -> floatArrayOf(1.0f, 1.0f, 1.0f, 0.70f, 0.76f, 0.86f)

        else -> floatArrayOf(0.84f, 0.88f, 0.92f, 0.50f, 0.55f, 0.62f)
    }
}
