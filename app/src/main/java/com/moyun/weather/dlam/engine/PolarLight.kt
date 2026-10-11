package com.moyun.weather.dlam.engine

import android.app.ActivityManager
import android.content.Context
import com.moyun.weather.dlam.MoyunApp
import kotlin.math.max

/**
 * PolarLight 极光内存与渲染优化（应用内实现，对标 ColorOS 17 Polar Light Engine）。
 *
 * 职责：
 *  - 按设备内存 / CPU 核心做渲染质量分级
 *  - 提供通用对象池，复用粒子、临时数组等频繁分配对象，降低 GC
 *  - 帧率自适应：统计实时帧间隔，持续掉帧时逐级降低粒子密度与特效
 *  - 给出渲染内存预算
 */
object PolarLight {

    enum class Quality(val particleScale: Float, val maxParticles: Int) {
        HIGH(1.0f, 220),
        MEDIUM(0.65f, 140),
        LOW(0.4f, 80)
    }

    /** 设备渲染质量分级（首次计算后缓存） */
    val quality: Quality by lazy { evaluate() }

    private fun evaluate(): Quality {
        val ctx = MoyunApp.get()
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        // 应用可用堆（MB）
        val heap = (am?.memoryClass ?: 128).coerceAtLeast(0)
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        return when {
            heap >= 256 && cores >= 6 -> Quality.HIGH
            heap >= 128 && cores >= 4 -> Quality.MEDIUM
            else -> Quality.LOW
        }
    }

    /** 渲染内存预算（MB）：按质量给背景纹理/粒子预留 */
    fun memoryBudgetMb(): Int = when (quality) {
        Quality.HIGH -> 48
        Quality.MEDIUM -> 28
        Quality.LOW -> 16
    }

    // ---- 帧率自适应 ----

    private const val TARGET_FRAME_MS = 18f   // 约 55fps 以上视为流畅
    private const val MIN_FRAME_MS = 30f      // 低于约 33fps 视为掉帧
    private var smoothStreak = 0
    private var dropStreak = 0

    /** 当前动态质量等级 0（满）~2（最低），掉帧升高、恢复后缓慢回落 */
    @Volatile
    private var degradeLevel = 0

    /**
     * 由渲染器每帧上报帧间隔（毫秒）。
     * 连续掉帧则升一级，连续流畅一段时间则降一级，带迟滞避免抖动。
     */
    fun reportFrame(frameMs: Float) {
        if (frameMs >= MIN_FRAME_MS) {
            dropStreak++
            smoothStreak = 0
            if (dropStreak >= 45 && degradeLevel < 2) {
                degradeLevel++
                dropStreak = 0
            }
        } else if (frameMs <= TARGET_FRAME_MS) {
            smoothStreak++
            dropStreak = 0
            // 需要更长的流畅时间才恢复，防止反复横跳
            if (smoothStreak >= 300 && degradeLevel > 0) {
                degradeLevel--
                smoothStreak = 0
            }
        }
    }

    /** 当前实际粒子数量系数（质量分级 × 掉帧降级） */
    fun particleScale(): Float {
        val dropFactor = when (degradeLevel) {
            1 -> 0.7f
            2 -> 0.45f
            else -> 1f
        }
        return quality.particleScale * dropFactor
    }

    /** 当前建议最大粒子数 */
    fun maxParticles(): Int = max(20, (quality.maxParticles * particleScale()).toInt())

    // ---- 通用对象池 ----

    /**
     * 轻量对象池，复用粒子等对象，避免逐帧 new 触发 GC。
     */
    class Pool<T>(
        private val factory: () -> T,
        private val reset: (T) -> Unit = {},
        private val maxSize: Int = 64
    ) {
        private val cache = ArrayDeque<T>()

        fun obtain(): T {
            val v = cache.removeLastOrNull() ?: factory()
            reset(v)
            return v
        }

        fun recycle(v: T) {
            if (cache.size < maxSize) {
                reset(v)
                cache.addLast(v)
            }
        }

        fun clear() = cache.clear()
    }
}
