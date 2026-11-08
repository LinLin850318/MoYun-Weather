package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.Choreographer
import android.view.View
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground.WeatherType
import kotlin.random.Random

/**
 * 天气粒子覆盖层：叠加在 UI 内容之上的半透明粒子层。
 *
 * 能力：
 * - 雨/雹倾斜落丝 + 击中卡片的涟漪水花；
 * - 卡片表面「水膜」：滑落水珠（trickle）+ 透镜状水滴（lens，对文字产生折射式变形观感）；
 * - 雷暴：全屏频闪 + 折线闪电；
 * - 雪 / 沙尘 / 雾带；
 * - 长按加速：整体物理速度可被外层放大（[setSpeedMultiplier]）。
 *
 * 透明、不消费触摸，事件全部穿透到下层 UI。
 */
class WeatherOverlayFxView @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null
) : View(context, attrs), Choreographer.FrameCallback {

    private var type = WeatherType.SUNNY
    private var active = false
    private var lastFrameNanos = 0L
    /** 长按加速倍率（1 = 常速） */
    private var speed = 1f
    private var elapsed = 0f
    private var nextFlashAt = 2.5f
    private var flash = 0f
    private var boltPath: Path? = null
    private var boltAlpha = 0f

    fun setSpeedMultiplier(m: Float) {
        speed = m.coerceIn(1f, 12f)
        if (active) initParticles()
    }

    /**
     * 仅水花模式：当底层原生引擎已完整绘制雨/雪/雾/沙粒子时，
     * 覆盖层不再重复绘制下落粒子，只保留卡片表面的水膜/水花，
     * 避免双重粒子叠加。
     */
    private var splashOnly = false
    fun setSplashOnly(only: Boolean) {
        if (splashOnly == only) return
        splashOnly = only
        if (active) clearAll()
    }

    private data class Drop(var x: Float, var y: Float, var vy: Float, var len: Float, var alpha: Int, var angle: Float)
    private data class Flake(var x: Float, var y: Float, var vx: Float, var vy: Float, var size: Float, var phase: Float)
    private data class Dust(var x: Float, var y: Float, var vx: Float, var vy: Float, var size: Float, var alpha: Int)
    private data class FogBand(var y: Float, var speed: Float, var alpha: Int)
    private data class Splash(var x: Float, var y: Float, var t: Float, var max: Float)
    private data class Lens(var x: Float, var y: Float, var r: Float, var t: Float, var max: Float)
    private data class Trickle(var x: Float, var y: Float, var vy: Float, var len: Float, var alpha: Int)

    private var splashClock = 0f
    private val drops = mutableListOf<Drop>()
    private val flakes = mutableListOf<Flake>()
    private val dusts = mutableListOf<Dust>()
    private val fogBands = mutableListOf<FogBand>()
    private val splashes = mutableListOf<Splash>()
    private val lenses = mutableListOf<Lens>()
    private val trickles = mutableListOf<Trickle>()

    private val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x66FFFFFF
        strokeWidth = dp(1.1f)
        strokeCap = Paint.Cap.ROUND
    }
    private val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val splashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2.2f)
        color = 0xFFFFFFFF.toInt()
    }
    private val fogPaint2 = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        setWillNotDraw(false)
    }

    fun setType(t: WeatherType) {
        if (type == t) return
        type = t
        nextFlashAt = elapsed + 2.0f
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

    private fun clearAll() {
        drops.clear(); flakes.clear(); dusts.clear(); fogBands.clear()
        splashes.clear(); lenses.clear(); trickles.clear()
    }

    private fun initParticles() {
        val w = width.toFloat().takeIf { it > 0 } ?: 1080f
        val h = height.toFloat().takeIf { it > 0 } ?: 1920f
        clearAll()
        // 长按加速时粒子数量略增，观感更明显
        val boost = if (speed > 2f) 1.35f else 1f
        val rnd = Random(System.nanoTime())
        when (type) {
            WeatherType.RAIN, WeatherType.THUNDER -> {
                if (!splashOnly) repeat((44 * boost).toInt()) {
                    drops.add(Drop(rnd.nextFloat() * w, rnd.nextFloat() * h,
                        vy = 900f + rnd.nextFloat() * 520f, len = dp(9 + rnd.nextFloat() * 8),
                        alpha = 90 + rnd.nextInt(70), angle = 0.26f + rnd.nextFloat() * 0.08f))
                }
                // 卡片水膜：滑落水珠 + 透镜水滴（对文字产生折射变形观感）
                repeat((10 * boost).toInt()) {
                    trickles.add(Trickle(rnd.nextFloat() * w,
                        h * (0.5f + rnd.nextFloat() * 0.42f),
                        vy = 18f + rnd.nextFloat() * 30f,
                        len = dp(14 + rnd.nextFloat() * 26),
                        alpha = 40 + rnd.nextInt(50)))
                }
                repeat((14 * boost).toInt()) {
                    lenses.add(Lens(rnd.nextFloat() * w, h * (0.5f + rnd.nextFloat() * 0.45f),
                        r = dp(4f + rnd.nextFloat() * 9f), t = 0f, max = 90f + rnd.nextFloat() * 60f))
                }
            }
            WeatherType.SNOW -> if (!splashOnly) repeat((36 * boost).toInt()) {
                flakes.add(Flake(rnd.nextFloat() * w, rnd.nextFloat() * h,
                    vx = -20f + rnd.nextFloat() * 40f, vy = 40f + rnd.nextFloat() * 60f,
                    size = dp(1.5f + rnd.nextFloat() * 3f), phase = rnd.nextFloat() * 6.28f))
            }
            WeatherType.HAIL -> {
                if (!splashOnly) repeat((26 * boost).toInt()) {
                    drops.add(Drop(rnd.nextFloat() * w, rnd.nextFloat() * h,
                        vy = 1200f + rnd.nextFloat() * 700f, len = dp(4 + rnd.nextFloat() * 3),
                        alpha = 150 + rnd.nextInt(90), angle = 0.22f + rnd.nextFloat() * 0.1f))
                }
                repeat((10 * boost).toInt()) {
                    lenses.add(Lens(rnd.nextFloat() * w, h * (0.5f + rnd.nextFloat() * 0.45f),
                        r = dp(5f + rnd.nextFloat() * 8f), t = 0f, max = 70f + rnd.nextFloat() * 40f))
                }
            }
            WeatherType.SAND, WeatherType.WIND -> if (!splashOnly) repeat((30 * boost).toInt()) {
                dusts.add(Dust(rnd.nextFloat() * w, rnd.nextFloat() * h,
                    vx = 420f + rnd.nextFloat() * 420f, vy = 10f + rnd.nextFloat() * 50f,
                    size = dp(1 + rnd.nextFloat() * 2.5f), alpha = 70 + rnd.nextInt(90)))
            }
            WeatherType.FOG, WeatherType.HAZE, WeatherType.SMOKE -> if (!splashOnly) repeat(4) {
                fogBands.add(FogBand(rnd.nextFloat() * h * 0.8f, 6f + rnd.nextFloat() * 8f, 26 + rnd.nextInt(24)))
            }
            else -> {}
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cardTop = h * 0.42f
        val cardBottom = h * 0.95f
        elapsed += 0.016f * speed
        val step = speed

        // ---- 雷暴：频闪 + 折线闪电 ----
        if (type == WeatherType.THUNDER) {
            if (elapsed >= nextFlashAt) {
                flash = 1f
                boltAlpha = 1f
                boltPath = buildBolt(w, h)
                nextFlashAt = elapsed + 2.4f + Random.nextFloat() * 4.2f
            }
            if (flash > 0f) {
                // 双段频闪，模拟真实闪电的两次亮起
                val a = if (flash > 0.65f) 0.34f else 0.16f
                flashPaint.color = 0xFFFFFFFF.toInt()
                flashPaint.alpha = (a * flash * 255).toInt().coerceIn(0, 110)
                canvas.drawRect(0f, 0f, w, h, flashPaint)
                flash = (flash - 0.055f * step).coerceAtLeast(0f)
            }
            if (boltAlpha > 0f && boltPath != null) {
                boltPaint.alpha = (boltAlpha * 235).toInt().coerceIn(0, 235)
                canvas.drawPath(boltPath!!, boltPaint)
                boltPaint.strokeWidth = dp(6f)
                boltPaint.alpha = (boltAlpha * 70).toInt()
                canvas.drawPath(boltPath!!, boltPaint)
                boltPaint.strokeWidth = dp(2.2f)
                boltAlpha = (boltAlpha - 0.08f).coerceAtLeast(0f)
            }
        }

        // ---- 雨滴击打卡片：任何主题（含星云走原生引擎、覆盖层只做水花）都持续命中卡片顶边 ----
        if (type == WeatherType.RAIN || type == WeatherType.THUNDER || type == WeatherType.HAIL) {
            splashClock += 0.016f * speed
            val spawn = if (type == WeatherType.HAIL) 0.16f else 0.09f
            while (splashClock > spawn) {
                splashClock -= spawn
                val x = Random.nextFloat() * w
                val y = cardTop + Random.nextFloat() * dp(14f) + (if (Random.nextFloat() < 0.35f) dp(40f) else 0f)
                splashAt(x, y)
            }
        }
        drawSplashes(canvas)

        // ---- 卡片水膜（雨/雹；仅水花模式下也保留，形成"雨滴滑过文字"的观感） ----
        if (type == WeatherType.RAIN || type == WeatherType.THUNDER || type == WeatherType.HAIL) {
            if (lenses.size < 10) {
                repeat(3) {
                    lenses.add(Lens(Random.nextFloat() * w,
                        cardTop + Random.nextFloat() * (cardBottom - cardTop),
                        r = dp(4f + Random.nextFloat() * 9f), t = 0f, max = 90f + Random.nextFloat() * 60f))
                }
            }
            // 滑落水珠
            val ti = trickles.iterator()
            while (ti.hasNext()) {
                val t = ti.next()
                t.y += t.vy * step / 60f
                // 水珠下滑带轻微横向摆动
                val sway = (kotlin.math.sin(elapsed * 2.0 + t.x.toDouble()) * 1.5).toFloat()
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                p.color = 0xFFFFFFFF.toInt()
                p.alpha = t.alpha
                p.strokeWidth = dp(1.6f)
                p.style = Paint.Style.FILL
                canvas.drawLine(t.x + sway, t.y, t.x + sway * 0.6f, t.y + t.len, p)
                canvas.drawCircle(t.x + sway, t.y + t.len, dp(1.6f), p)
                if (t.y > cardBottom) {
                    splashAt(t.x, cardBottom - dp(2f))
                    t.y = cardTop - t.len
                    t.x = Random.nextFloat() * w
                }
            }
            // 透镜水滴：中心透明、边缘高光，叠在文字上产生折射/轻微变形观感
            val li = lenses.iterator()
            while (li.hasNext()) {
                val l = li.next()
                l.t += 1f * step
                val life = (1f - l.t / l.max).coerceIn(0f, 1f)
                if (life <= 0f) { li.remove(); continue }
                val r = l.r * (0.85f + 0.15f * life)
                lensPaint.shader = RadialGradient(
                    l.x, l.y, r,
                    intArrayOf(0x33FFFFFF, 0x14FFFFFF, 0x8CFFFFFF.toInt()),
                    floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP
                )
                lensPaint.alpha = (life * 190).toInt()
                canvas.drawCircle(l.x, l.y, r, lensPaint)
                lensPaint.shader = null
                // 顶部高光点
                lensPaint.color = 0xFFFFFFFF.toInt()
                lensPaint.alpha = (life * 150).toInt()
                canvas.drawCircle(l.x - r * 0.28f, l.y - r * 0.3f, r * 0.2f, lensPaint)
                // 缓慢下滑
                l.y += 0.35f * step
            }
        }

        // ---- 雨/雹落丝 ----
        if (!splashOnly) {
            dropPaint.style = Paint.Style.FILL
            dropPaint.strokeWidth = dp(if (type == WeatherType.HAIL) 2.2f else 1.1f)
            for (d in drops) {
                val dx = d.vy * 0.011f * d.angle
                dropPaint.alpha = d.alpha
                canvas.drawLine(d.x, d.y, d.x - dx, d.y + d.len, dropPaint)
                d.y += d.vy * step / 60f
                d.x -= d.vy * 0.011f * d.angle * step / 60f
                if (d.y > h) {
                    splashAt(d.x, h * (0.86f + Random.nextFloat() * 0.08f))
                    d.y = -d.len * 2f
                    d.x = Random.nextFloat() * w
                } else if (d.y > cardTop && d.y < cardTop + dp(18f)) {
                    // 雨滴掠过卡片顶边：命中处溅起主水花 + 两颗飞溅小水珠
                    if (Random.nextFloat() < 0.16f) {
                        splashAt(d.x, d.y)
                        splashAt(d.x - dp(3f), d.y + dp(1.5f))
                        splashAt(d.x + dp(3f), d.y + dp(1.5f))
                    }
                }
            }
            // 雪
            flakePaint.color = 0x99FFFFFF.toInt()
            for (f in flakes) {
                f.phase += 0.12f * step
                f.x += (f.vx + kotlin.math.sin(f.phase) * 25f) * step / 60f
                f.y += f.vy * step / 60f
                flakePaint.alpha = (80 + (kotlin.math.sin(f.phase) * 30).toInt()).coerceIn(50, 160)
                canvas.drawCircle(f.x, f.y, f.size, flakePaint)
                if (f.y > h + 10) { f.y = -10f; f.x = Random.nextFloat() * w }
            }
            // 沙/风
            dustPaint.color = 0xFFFFE9C9.toInt()
            for (d in dusts) {
                d.x += d.vx * step / 60f
                d.y += d.vy * step / 60f
                dustPaint.alpha = d.alpha
                canvas.drawCircle(d.x, d.y, d.size, dustPaint)
                if (d.x > w + 20) { d.x = -20f; d.y = Random.nextFloat() * h }
            }
            // 雾带
            for (fb in fogBands) {
                fb.y += fb.speed * step / 60f
                if (fb.y > h) fb.y = -h * 0.3f
                fogPaint(canvas, fb.y, fb.alpha, w, h)
            }
        }

        // ---- 水花涟漪 ----
        splashPaint.style = Paint.Style.STROKE
        splashPaint.color = 0xFFFFFFFF.toInt()
        val it = splashes.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.t += 1.8f * step
            val p = (s.t / s.max).coerceIn(0f, 1f)
            splashPaint.alpha = ((1 - p) * 160).toInt()
            splashPaint.strokeWidth = dp(1.2f * (1 - p) + 0.4f)
            val r = dp(2f + p * 11f)
            canvas.drawCircle(s.x, s.y, r, splashPaint)
            if (p < 0.5f) {
                splashPaint.alpha = ((1 - p) * 110).toInt()
                canvas.drawCircle(s.x, s.y, r * 0.55f, splashPaint)
                splashPaint.style = Paint.Style.FILL
                splashPaint.alpha = ((1 - p) * 120).toInt()
                canvas.drawCircle(s.x, s.y, dp(1.4f), splashPaint)
                splashPaint.style = Paint.Style.STROKE
            }
            if (s.t >= s.max) it.remove()
        }
    }

    /** 生成一条随机走向的闪电折线。 */
    private fun buildBolt(w: Float, h: Float): Path {
        val p = Path()
        var x = w * (0.2f + Random.nextFloat() * 0.6f)
        var y = h * 0.06f
        p.moveTo(x, y)
        val seg = 7
        repeat(seg) {
            x += (Random.nextFloat() - 0.5f) * w * 0.16f
            y += h * 0.09f
            p.lineTo(x, y)
        }
        return p
    }

    private fun fogPaint(canvas: Canvas, y: Float, alpha: Int, w: Float, h: Float) {
        fogPaint2.alpha = alpha
        fogPaint2.shader = RadialGradient(w / 2, y, w * 0.7f,
            intArrayOf(0xFFFFFFFF.toInt(), 0x66FFFFFF.toInt(), 0x00FFFFFF.toInt()),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, y - h * 0.35f, w, y + h * 0.15f, fogPaint2)
        fogPaint2.shader = null
    }

    private fun drawSplashes(canvas: Canvas) {
        if (splashes.isEmpty()) return
        val it = splashes.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.t += 0.9f * speed
            if (s.t >= s.max) { it.remove(); continue }
            val p = s.t / s.max
            val r = dp(2.5f) + dp(16f) * p
            splashPaint.alpha = ((1f - p) * 205f).toInt().coerceIn(0, 255)
            splashPaint.color = 0xFFD6ECFF.toInt()
            splashPaint.strokeWidth = dp(1.5f)
            canvas.drawCircle(s.x, s.y, r, splashPaint)
            // 溅起的细小水珠
            splashPaint.style = Paint.Style.FILL
            splashPaint.alpha = ((1f - p) * 160f).toInt().coerceIn(0, 255)
            canvas.drawCircle(s.x - r * 0.55f, s.y - r * 0.35f, dp(1.6f), splashPaint)
            canvas.drawCircle(s.x + r * 0.6f, s.y - r * 0.3f, dp(1.2f), splashPaint)
            splashPaint.style = Paint.Style.STROKE
        }
    }

    private fun splashAt(x: Float, y: Float) {
        if (splashes.size > 26) splashes.removeAt(0)
        splashes.add(Splash(x.coerceIn(8f, (width - 8).toFloat()),
            y.coerceIn(8f, (height - 8).toFloat()), 0f, 16f))
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!active) return
        if (lastFrameNanos == 0L) lastFrameNanos = frameTimeNanos
        lastFrameNanos = frameTimeNanos
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stop()
    }
}
