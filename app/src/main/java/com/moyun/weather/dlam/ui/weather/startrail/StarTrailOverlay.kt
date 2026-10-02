package com.moyun.weather.dlam.ui.weather.startrail

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 夜空长曝光星轨 + 流星 透明覆盖层（纯 Android SDK 绘制，无外部依赖）。
 *
 *  - 以 view 中心为圆心，绘制多圈同心圆弧（长曝光星轨风格，半透明白/浅蓝）；
 *  - 随时间缓慢旋转 + 呼吸式 alpha；
 *  - 周期性（每隔几秒）横跨弧线画一条带渐隐拖尾的流星亮线；
 *  - 线宽按 resources.displayMetrics.density 适配；
 *  - 默认 GONE，构造不自动播放；hide / onDetachedFromWindow 必须停动画防泄漏。
 */
class StarTrailOverlay @JvmOverloads constructor(
    ctx: Context,
    attrs: AttributeSet? = null
) : FrameLayout(ctx, attrs) {

    private var quadrantCount: Int = 1
    private var animator: ValueAnimator? = null

    // 由动画驱动的逐帧状态
    private var phase: Float = 0f            // 0..1 循环进度
    private var rotationDeg: Float = 0f      // 当前旋转角度
    private var breathAlpha: Float = 1f      // 呼吸 alpha（0.45..1.0）

    // 流星（滚动式：每隔几秒出现一条）
    private var meteorActive: Boolean = false
    private var meteorStart: Long = 0L
    private var meteorAngleDeg: Float = 0f
    private val meteorDuration = 1200L       // 单条流星飞行时长(ms)
    private val meteorInterval = 3500L       // 相邻流星最小间隔(ms)
    private var lastMeteorTime: Long = 0L

    private val density = resources.displayMetrics.density
    private val ringCount = 5                // 同心圆弧圈数

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(255, 210, 225, 255)   // 浅蓝白
        strokeWidth = 1.5f * density
        strokeCap = Paint.Cap.ROUND
    }

    private val meteorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        strokeCap = Paint.Cap.ROUND
    }

    init {
        visibility = View.GONE
        // FrameLayout 默认 WILL_NOT_DRAW，需关闭以便 onDraw 被调用
        setWillNotDraw(false)
    }

    /**
     * 显示星轨圆环并开始动画。
     * quadrantCount=1 -> 仅右上 1/4 弧（圆心在 view 中心，覆盖右上象限）；
     * quadrantCount=4 -> 完整圆环；2/3 取合理象限集合。支持 1..4。
     */
    fun show(quadrantCount: Int = 1) {
        this.quadrantCount = quadrantCount.coerceIn(1, 4)
        visibility = View.VISIBLE
        startAnimation()
    }

    /** 停止动画并隐藏（visibility = GONE）。 */
    fun hide() {
        stopAnimation()
        visibility = View.GONE
    }

    private fun startAnimation() {
        if (animator?.isRunning == true) return
        lastMeteorTime = System.currentTimeMillis()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 24000L                  // 24s 转一圈，缓慢旋转
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            addUpdateListener { anim ->
                phase = anim.animatedValue as Float
                rotationDeg = phase * 360f
                // 呼吸式 alpha：0.45..1.0
                breathAlpha = (
                    0.45f + 0.55f * (0.5 + 0.5 * sin(phase.toDouble() * 2.0 * Math.PI)).toFloat()
                )
                invalidate()
            }
        }
        animator?.start()
    }

    private fun stopAnimation() {
        animator?.cancel()
        animator = null
        meteorActive = false
    }

    override fun onDetachedFromWindow() {
        stopAnimation()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val cx = w / 2f
        val cy = h / 2f
        val maxR = min(w, h) / 2f * 0.95f

        // 仅绘制对应象限（裁剪），4 时为完整圆环不做裁剪
        val needClip = quadrantCount != 4
        if (needClip) {
            canvas.save()
            canvas.clipPath(buildClipPath(cx, cy, maxR))
        }

        // 星轨圆环（整体缓慢旋转）
        canvas.save()
        canvas.rotate(rotationDeg, cx, cy)
        drawRings(canvas, cx, cy, maxR)
        canvas.restore()

        // 流星（绝对角度，不受旋转影响）
        drawMeteor(canvas, cx, cy, maxR)

        if (needClip) canvas.restore()
    }

    /** 构造当前象限的扇形裁剪路径（圆心在 view 中心）。 */
    private fun buildClipPath(cx: Float, cy: Float, maxR: Float): Path {
        val rect = RectF(cx - maxR, cy - maxR, cx + maxR, cy + maxR)
        val (start, sweep) = when (quadrantCount) {
            1 -> -90f to 90f      // 右上象限
            2 -> -180f to 180f    // 上半（左上 + 右上）
            3 -> -90f to 270f     // 除左上外的三个象限
            else -> 0f to 360f    // 4：完整（实际不裁剪）
        }
        return Path().apply {
            moveTo(cx, cy)
            arcTo(rect, start, sweep, false)
            close()
        }
    }

    /** 多圈同心弧，断续分段营造长曝光感；随呼吸 alpha 变化。始终画整圆，由裁剪限制象限。 */
    private fun drawRings(canvas: Canvas, cx: Float, cy: Float, maxR: Float) {
        val base = breathAlpha
        val segs = 36
        val denom = (ringCount - 1).coerceAtLeast(1)
        for (i in 0 until ringCount) {
            val r = maxR * (0.35f + 0.65f * i / denom)
            val a = (base * (0.5f + 0.5f * i / ringCount)).coerceIn(0f, 1f)
            ringPaint.alpha = (a * 255f).toInt().coerceIn(0, 255)
            val rect = RectF(cx - r, cy - r, cx + r, cy + r)
            for (s in 0 until segs) {
                val segStart = 360f * s / segs
                val segSweep = 360f / segs * 0.7f   // 断续：留 30% 间隙
                canvas.drawArc(rect, segStart, segSweep, false, ringPaint)
            }
        }
    }

    /** 周期性流星：从外围径向飞入，带渐隐拖尾，角度限制在本象限内以贴合裁剪区域。 */
    private fun drawMeteor(canvas: Canvas, cx: Float, cy: Float, maxR: Float) {
        val now = System.currentTimeMillis()
        if (!meteorActive && now - lastMeteorTime > meteorInterval) {
            meteorActive = true
            meteorStart = now
            val (lo, hi) = meteorAngleRange()
            meteorAngleDeg = lo + (hi - lo) * Math.random().toFloat()
        }
        if (!meteorActive) return
        val t = (now - meteorStart).toFloat() / meteorDuration
        if (t >= 1f) {
            meteorActive = false
            lastMeteorTime = now
            return
        }
        val dir = Math.toRadians(meteorAngleDeg.toDouble())
        val c = cos(dir).toFloat()
        val s = sin(dir).toFloat()
        val startR = maxR * 1.15f
        val endR = -maxR * 0.25f
        val dist = startR + (endR - startR) * t
        val headX = cx + c * dist
        val headY = cy + s * dist
        val tailLen = maxR * 0.5f
        val tailX = headX - c * tailLen
        val tailY = headY - s * tailLen

        val headAlpha = (255f * (1f - t)).toInt().coerceIn(0, 255)  // 飞行末期渐隐
        meteorPaint.alpha = headAlpha
        meteorPaint.shader = LinearGradient(
            tailX, tailY, headX, headY,
            Color.argb(0, 255, 255, 255),       // 尾端透明
            Color.argb(255, 255, 255, 255),     // 头端亮白
            Shader.TileMode.CLAMP
        )
        canvas.drawLine(tailX, tailY, headX, headY, meteorPaint)
        meteorPaint.shader = null
    }

    /** 流星角度区间需落在当前象限角度范围内，确保出现在裁剪区域内。 */
    private fun meteorAngleRange(): Pair<Float, Float> = when (quadrantCount) {
        1 -> -90f to 0f
        2 -> -180f to 0f
        3 -> -90f to 180f
        else -> 0f to 360f
    }
}
