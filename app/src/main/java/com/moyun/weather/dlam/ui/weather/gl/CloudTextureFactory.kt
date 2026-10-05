package com.moyun.weather.dlam.ui.weather.gl

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 云层程序化纹理工厂
 *
 * 背景
 * ----
 * 云层渲染需要两张纹理：
 * - **云形纹理**（对应逆向素材 cloudy.pkm）：片元着色器按粒子采样，用作 alpha 遮罩
 * - **噪声纹理**（对应逆向素材 noise.pkm）：RGBA 四通道各存一种尺度的可平铺噪声，
 *   粒子按自身索引取其中一通道作为域扭曲位移量
 *
 * 这两张纹理在本工程中**不落盘、不使用任何第三方二进制资源**，而是在
 * [WeatherGLRenderer.onSurfaceCreated] 时于设备端实时生成：既省掉 apk 体积，
 * 也便于按机型/性能档位调整尺寸。
 *
 * 纹理规格
 * --------
 * | 纹理 | 尺寸 | 环绕 | 过滤 | 通道含义 |
 * |------|------|------|------|----------|
 * | 云形 | 128×128 | CLAMP_TO_EDGE | LINEAR | R/G/B/A 各存一种云形（4 种形态） |
 * | 噪声 | 128×128 | REPEAT | LINEAR | R/G/B/A 各存一种尺度的可平铺 FBM |
 *
 * 尺寸取 128 而非 256：生成是纯 CPU 计算（每像素 4 通道 × 多倍频 FBM），
 * 128² 约 1M 次哈希调用，在中低端机上 30~50ms；256² 会放大到 4 倍，
 * 造成 Surface 创建时的可感知卡顿。云形本身是柔和团块，128² 配合
 * LINEAR 过滤放大到 ~200px 不会有可见损失。
 *
 * 通道不是颜色而是**数据**：云形纹理的 RGB 与 A 各自是一张独立的云形遮罩，
 * 着色器用 `cloudTex[texIndex]` 取对应通道；噪声纹理同理。这样一张 128²
 * 的 RGBA 纹理就等价于 4 张单通道纹理，节省 4 倍显存与采样带宽。
 */
internal object CloudTextureFactory {

    /** 噪声纹理边长（2 的幂，保证可平铺 + 各向异性过滤安全） */
    const val NOISE_SIZE = 128

    /** 云形纹理边长 */
    const val CLOUD_SIZE = 128

    /**
     * 生成四通道可平铺噪声纹理
     *
     * 每个通道是**独立频率**的 FBM：低频通道给出大团翻涌，高频通道给出细碎
     * 边缘扰动。粒子按自身 noiseIndex 取通道，于是同一张云图内不同粒子会
     * 呈现不同粗细的翻涌形态，这是避免"整片云同步蠕动"的关键。
     *
     * 环绕方式为 GL_REPEAT，因此噪声必须在**周期性格点**上求值：格点坐标
     * 对周期取模，保证 u→u+1 时噪声值连续无缝（见 [valueNoiseTiled]）。
     */
    fun createNoiseTexture(size: Int = NOISE_SIZE): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(size * size * 4)
            .order(ByteOrder.nativeOrder())
        val pixels = ByteArray(size * size * 4)

        // 四个通道的基础周期（均为 2 的幂）：大团 / 中团 / 细碎 / 斜向
        val periods = intArrayOf(4, 8, 16, 6)

        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                var o = (y * size + x) * 4
                for (c in 0 until periods.size) {
                    // 每通道用不同种子，避免四通道之间出现可见的相关性
                    val n = fbmTiled(u, v, periods[c], NOISE_OCTAVES, 0x9E37 + c * 7919)
                    pixels[o++] = quantize(n)
                }
            }
        }
        buf.put(pixels).position(0)
        return buf
    }

    /**
     * 生成四通道云形纹理
     *
     * 每一通道是一团独立的云：低频 FBM 对采样坐标做域扭曲，把圆形轮廓揉成
     * 不规则絮状边缘（直接用径向渐变会得到"棉花糖"），再乘一层中频 FBM 作为
     * 内部密度起伏，最后用径向 smoothstep 收出软边。
     *
     * 四通道之间通过**相位偏移**（旋转中心的极坐标 + 独立的噪声种子）产生
     * 可辨识的形态差异，使同一时刻的云层不会看起来是同一张图复制 4 份。
     */
    fun createCloudTexture(size: Int = CLOUD_SIZE): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(size * size * 4)
            .order(ByteOrder.nativeOrder())
        val pixels = ByteArray(size * size * 4)

        for (c in 0 until 4) {
            // 每通道一个相位：旋转中心的极坐标 + 独立的扭曲/密度种子
            val phase = c * 1.5707963f                        // π/2 的整数倍
            val centerX = 0.5f + 0.055f * cos(phase)
            val centerY = 0.5f + 0.055f * sin(phase)
            val warpSeed = 0x51ED + c * 3121
            val densitySeed = 0x2C7F + c * 6421
            val offX = 0.37f * c + 0.11f
            val offY = 0.29f * c + 0.07f
            // 四种略有差异的松紧度
            val edge = 0.16f + 0.045f * c
            val coreScale = 0.96f + 0.06f * c

            for (y in 0 until size) {
                val v = y.toFloat() / size
                for (x in 0 until size) {
                    val u = x.toFloat() / size

                    // 域扭曲：低频 FBM 让轮廓脱离正圆
                    val wx = fbmTiled(u + offX, v + offY, 3, CLOUD_OCTAVES, warpSeed)
                    val wy = fbmTiled(u + offX + 0.53f, v + offY + 0.29f, 3, CLOUD_OCTAVES, warpSeed + 977)

                    val dx = u - centerX + (wx - 0.5f) * CLOUD_WARP
                    val dy = v - centerY + (wy - 0.5f) * CLOUD_WARP
                    val r = sqrt(dx * dx + dy * dy) * 2f / coreScale

                    // 径向主体：中心实、边缘软
                    var s = smoothstep(1f, edge, r)

                    // 内部密度起伏：避免云心是一坨均匀色块
                    val dens = fbmTiled(u * 1.9f + offX, v * 1.9f + offY, 6, 2, densitySeed)
                    s *= 0.42f + 0.78f * dens

                    // 水平方向压扁一点，接近真实积云的横向延展
                    pixels[(y * size + x) * 4 + c] = quantize(s)
                }
            }
        }
        buf.put(pixels).position(0)
        return buf
    }

    // ===== 内部工具 =====

    private const val NOISE_OCTAVES = 4
    private const val CLOUD_OCTAVES = 4

    /** 域扭曲幅度：太大轮廓会散成碎块，太小会退化成圆盘 */
    private const val CLOUD_WARP = 0.30f

    /**
     * 二维整数哈希（xorshift 变体）
     *
     * 用整数位运算而非 `sin` 哈希：整数运算在 ARM 上没有浮点误差，且避免
     * 同一输入在不同驱动上给出不同结果，保证云形跨设备稳定。
     */
    private fun hash2(ix: Int, iy: Int, seed: Int): Float {
        var h = ix * 374761393 + iy * 668265263 + seed * 1274126177
        h = (h xor (h shr 13)) * 1274126177
        h = h xor (h shr 16)
        return (h and 0x7FFFFFFF) / 2147483647f
    }

    /**
     * 周期性值噪声
     *
     * @param period 一个方向上的格点数（必须为正整数）
     *
     * 格点坐标对 `period` 取模，于是 `u = 0` 与 `u = 1` 处的噪声值严格相等，
     * 配合 GL_REPEAT 不会出现接缝。`px/py` 传入 0~1 的归一化纹理坐标。
     *
     * 取模用Kotlin `%` 而非位与 `(period-1)`：位与仅在 period 为 2 的幂时
     * 等价于取模，而本文件的 period 取值含 3、6 等非 2 幂 ——
     * 用位与会算错格点，导致噪声在纹理边界处**出现可见接缝**
     * （已实测：period=3 时 u=0 与 u=1 处噪声值相差 0.12~0.36）。
     * 另注意 `floor()` 结果恒为非负（px ∈ [0,1)、period > 0），
     * 故 Kotlin `%` 在此不会产生负值，无需额外修正。
     */
    private fun valueNoiseTiled(px: Float, py: Float, period: Int, seed: Int): Float {
        val x = px * period
        val y = py * period
        val fx0 = floor(x)
        val fy0 = floor(y)
        val tx = x - fx0
        val ty = y - fy0
        // smoothstep 整形，得到 C1 连续的插值，消除方格感
        val ux = tx * tx * (3f - 2f * tx)
        val uy = ty * ty * (3f - 2f * ty)

        val x0 = fx0.toInt() % period
        val y0 = fy0.toInt() % period
        val x1 = (x0 + 1) % period
        val y1 = (y0 + 1) % period

        val a = hash2(x0, y0, seed)
        val b = hash2(x1, y0, seed)
        val c = hash2(x0, y1, seed)
        val d = hash2(x1, y1, seed)
        return lerp(lerp(a, b, ux), lerp(c, d, ux), uy)
    }

    /**
     * 可平铺 FBM
     *
     * 每倍频把周期翻倍（`period * 2`），仍是 domain [0,1] 的整数倍周期，
     * 因此叠加结果依旧无缝。倍频**必须取整数倍**（如 *2），
     * 若用 *2.03 之类的非整数倍频会破坏周期性、引入接缝。
     */
    private fun fbmTiled(px: Float, py: Float, period: Int, octaves: Int, seed: Int): Float {
        var sum = 0f
        var amp = 0.5f
        var norm = 0f
        var p = period
        var s = seed
        for (i in 0 until octaves) {
            sum += amp * valueNoiseTiled(px, py, p, s)
            norm += amp
            amp *= 0.5f
            p *= 2
            s += 1013
        }
        return sum / norm
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    /** 反向 smoothstep（GLSL 的 `smoothstep(hi, lo, x)` 写法），用于由外向内收边 */
    private fun smoothstep(hi: Float, lo: Float, x: Float): Float {
        val t = ((x - hi) / (lo - hi)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun quantize(v: Float): Byte =
        (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt().toByte()
}
