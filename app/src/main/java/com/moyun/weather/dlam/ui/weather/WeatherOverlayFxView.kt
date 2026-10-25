package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.Choreographer
import android.view.View
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground.WeatherType
import kotlin.random.Random

/**
 * 天气粒子覆盖层（v1.9.68）：叠加在 UI 内容之上的半透明粒子层。
 *
 * 实现"雨滴等击打在控件卡片上的效果"——OPPO 天气中粒子层在 UI 之上，
 * 雨滴/冰雹落到卡片区域产生水花/涟漪。本视图：
 * - 背景全透明，只画粒子（雨/雪/雹/沙/雾/风）
 * - 叠在 MainActivity 内容之上（z 最高），不消费触摸事件（事件穿透到 UI）
 * - 雨/雹粒子到达卡片带（下半屏）时生成水花涟漪，模拟击打控件效果
 */
class WeatherOverlayFxView @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null
) : View(context, attrs), Choreographer.FrameCallback {

    private var type = WeatherType.SUNNY
    private var active = false
    private var lastFrameNanos = 0L

    /**
     * 仅水花模式：当原生 COE 全彩动态背景已在底层完整绘制雨/雪/雾/沙粒子时，
     * 覆盖层不再重复绘制一套粒子（避免双重粒子叠加导致"眼花缭乱"），
     * 只保留"雨滴击中卡片上沿"的克制水花涟漪（与参考系统一致）。
     */
    private var splashOnly = false
    fun setSplashOnly(only: Boolean) {
        if (splashOnly == only) return
        splashOnly = only
        if (active) { drops.clear(); flakes.clear(); dusts.clear(); fogBands.clear(); splashes.clear() }
    }

    private data class Drop(var x: Float, var y: Float, var vy: Float, var len: Float, var alpha: Int, var angle: Float)
    private data class Flake(var x: Float, var y: Float, var vx: Float, var vy: Float, var size: Float, var phase: Float)
    private data class Dust(var x: Float, var y: Float, var vx: Float, var vy: Float, var size: Float, var alpha: Int)
    private data class FogBand(var y: Float, var speed: Float, var alpha: Int)
    private data class Splash(var x: Float, var y: Float, var t: Float, var max: Float)

    private val drops = mutableListOf<Drop>()
    private val flakes = mutableListOf<Flake>()
    private val dusts = mutableListOf<Dust>()
    private val fogBands = mutableListOf<FogBand>()
    private val splashes = mutableListOf<Splash>()

    private val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x66FFFFFF
        strokeWidth = dp(1.1f)
        strokeCap = Paint.Cap.ROUND
    }
    private val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val splashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null) // 透明覆盖层不遮挡 UI
        // 不消费触摸：让事件穿透到下层 UI（雨滴打在控件上但点击控件正常）
        setWillNotDraw(false)
    }

    fun setType(t: WeatherType) {
        if (type == t) return
        type = t
        if (active) initParticles()
    }

    fun start() {
        if (active) return
        active = true
        lastFrameNanos = 0L
        initParticles()
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        active = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    private fun initParticles() {
        val w = width.toFloat().takeIf { it > 0 } ?: 1080f
        val h = height.toFloat().takeIf { it > 0 } ?: 1920f
        drops.clear(); flakes.clear(); dusts.clear(); fogBands.clear(); splashes.clear()
        // 仅水花模式：底层 COE 已绘制完整天气粒子，这里不重复生成任何下落粒子
        if (splashOnly) return
        val rnd = Random(System.nanoTime())
        when (type) {
            WeatherType.RAIN -> repeat(42) {
                drops.add(Drop(rnd.nextFloat() * w, rnd.nextFloat() * h,
                    vy = 900f + rnd.nextFloat() * 500f, len = dp(9 + rnd.nextFloat() * 7),
                    alpha = 90 + rnd.nextInt(70), angle = 0.28f + rnd.nextFloat() * 0.06f))
            }
            WeatherType.SNOW -> repeat(36) {
                flakes.add(Flake(rnd.nextFloat() * w, rnd.nextFloat() * h,
                    vx = -20f + rnd.nextFloat() * 40f, vy = 40f + rnd.nextFloat() * 60f,
                    size = dp(1.5f + rnd.nextFloat() * 3f), phase = rnd.nextFloat() * 6.28f))
            }
            WeatherType.HAIL -> repeat(26) {
                drops.add(Drop(rnd.nextFloat() * w, rnd.nextFloat() * h,
                    vy = 1200f + rnd.nextFloat() * 700f, len = dp(4 + rnd.nextFloat() * 3),
                    alpha = 150 + rnd.nextInt(90), angle = 0.22f + rnd.nextFloat() * 0.1f))
            }
            WeatherType.SAND, WeatherType.WIND -> repeat(30) {
                dusts.add(Dust(rnd.nextFloat() * w, rnd.nextFloat() * h,
                    vx = 420f + rnd.nextFloat() * 420f, vy = 10f + rnd.nextFloat() * 50f,
                    size = dp(1 + rnd.nextFloat() * 2.5f), alpha = 70 + rnd.nextInt(90)))
            }
            WeatherType.FOG, WeatherType.HAZE, WeatherType.SMOKE -> repeat(4) {
                fogBands.add(FogBand(rnd.nextFloat() * h * 0.8f, 6f + rnd.nextFloat() * 8f, 26 + rnd.nextInt(24)))
            }
            else -> {}
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        // 卡片带：模拟控件卡片区域（下半屏 55%-92%），粒子落到此处击打水花
        val cardTop = h * 0.55f
        val cardBottom = h * 0.92f

        // 仅水花模式：底层 COE 已画好雨/雹粒子，这里只按克制节奏在卡片上沿生成击打水花
        if (splashOnly) {
            val rainy = type == WeatherType.RAIN || type == WeatherType.HAIL
            if (rainy && splashes.size < 12 &&
                Random.nextFloat() < (if (type == WeatherType.HAIL) 0.10f else 0.15f)) {
                splashAt(Random.nextFloat() * w,
                    cardTop + Random.nextFloat() * (cardBottom - cardTop) * 0.7f)
            }
        }

        // 雨/雹（倾斜丝 + 击打水花）
        dropPaint.style = Paint.Style.FILL
        dropPaint.strokeWidth = dp(if (type == WeatherType.HAIL) 2.2f else 1.1f)
        for (d in drops) {
            val dx = d.vy * 0.011f * d.angle
            dropPaint.alpha = d.alpha
            canvas.drawLine(d.x, d.y, d.x - dx, d.y + d.len, dropPaint)
            d.y += d.vy / 60f
            d.x -= d.vy * 0.011f * d.angle / 60f
            if (d.y > h) {
                // 落到底部/控件带 → 击打水花
                splashAt(d.x, h * (0.86f + Random.nextFloat() * 0.08f))
                d.y = -d.len * 2f
                d.x = Random.nextFloat() * w
            } else if (d.y > cardTop && Random.nextFloat() < 0.004f) {
                // 命中卡片带随机击打
                splashAt(d.x, cardTop + Random.nextFloat() * (cardBottom - cardTop))
            }
        }

        // 雪
        flakePaint.color = 0x99FFFFFF.toInt()
        for (f in flakes) {
            f.phase += 0.12f
            f.x += (f.vx + kotlin.math.sin(f.phase) * 25f) / 60f
            f.y += f.vy / 60f
            flakePaint.alpha = (80 + (kotlin.math.sin(f.phase) * 30).toInt()).coerceIn(50, 160)
            canvas.drawCircle(f.x, f.y, f.size, flakePaint)
            if (f.y > h + 10) { f.y = -10f; f.x = Random.nextFloat() * w }
        }

        // 沙/风
        dustPaint.color = 0xFFFFE9C9.toInt()
        for (d in dusts) {
            d.x += d.vx / 60f
            d.y += d.vy / 60f
            dustPaint.alpha = d.alpha
            canvas.drawCircle(d.x, d.y, d.size, dustPaint)
            if (d.x > w + 20) { d.x = -20f; d.y = Random.nextFloat() * h }
        }

        // 雾带
        for (fb in fogBands) {
            fb.y += fb.speed / 60f
            if (fb.y > h) fb.y = -h * 0.3f
            fogPaint(canvas, fb.y, fb.alpha, w, h)
        }

        // 水花涟漪
        splashPaint.style = Paint.Style.STROKE
        splashPaint.color = 0xFFFFFFFF.toInt()
        val it = splashes.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.t += 1.8f
            val p = (s.t / s.max).coerceIn(0f, 1f)
            splashPaint.alpha = ((1 - p) * 160).toInt()
            splashPaint.strokeWidth = dp(1.2f * (1 - p) + 0.4f)
            val r = dp(2f + p * 11f)
            canvas.drawCircle(s.x, s.y, r, splashPaint)
            // 第二圈轻微溅射
            if (p < 0.5f) {
                splashPaint.alpha = ((1 - p) * 90).toInt()
                canvas.drawCircle(s.x, s.y, r * 0.6f, splashPaint)
            }
            if (s.t >= s.max) it.remove()
        }
    }

    private fun fogPaint(canvas: Canvas, y: Float, alpha: Int, w: Float, h: Float) {
        fogPaint2.alpha = alpha
        fogPaint2.shader = RadialGradient(w / 2, y, w * 0.7f,
            intArrayOf(0xFFFFFFFF.toInt(), 0x66FFFFFF.toInt(), 0x00FFFFFF.toInt()),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, y - h * 0.35f, w, y + h * 0.15f, fogPaint2)
        fogPaint2.shader = null
    }

    private val fogPaint2 = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun splashAt(x: Float, y: Float) {
        if (splashes.size > 26) splashes.removeAt(0)
        splashes.add(Splash(x.coerceIn(8f, (width - 8).toFloat()), y.coerceIn(8f, (height - 8).toFloat()), 0f, 16f))
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!active) return
        if (lastFrameNanos == 0L) lastFrameNanos = frameTimeNanos
        val dt = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
        lastFrameNanos = frameTimeNanos
        if (dt in 0.008f..0.05f) {
            // 物理步进（限制帧率波动影响）
            repeat(((dt / 0.016f).toInt().coerceIn(1, 3))) { }
        }
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stop()
    }
}
