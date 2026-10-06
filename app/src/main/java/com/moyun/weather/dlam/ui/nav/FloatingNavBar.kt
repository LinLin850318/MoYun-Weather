package com.moyun.weather.dlam.ui.nav

import android.content.Context
import android.os.Build
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.animation.ValueAnimator
import android.view.animation.OvershootInterpolator
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController

class FloatingNavBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private data class Tab(val item: LinearLayout, val icon: ImageView, val label: TextView)

    private val tabs = ArrayList<Tab>()
    private var selectedIndex = 0
    var onTabSelected: ((Int) -> Unit)? = null
    private lateinit var palette: Palette

    // —— 果冻液态动效（滑动光效 + 液态Q弹）——
    // 胶囊指示器在 Tab 之间以 OvershootInterpolator 弹性位移，落位带轻微过冲回弹；
    // 同时一道高光沿指示器表面循环扫过，形成"滑动时光效"。
    private val jellyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var indicatorFromX = 0f
    private var indicatorToX = 0f
    private var indicatorProgress = 1f
    private var indicatorRadius = 0f
    private var indicatorTop = 0f
    private var indicatorBottom = 0f
    private var indicatorHalfWidth = 0f
    private var indicatorAlpha = 0f
    private var indicatorAnimator: ValueAnimator? = null
    private var sweepAnimator: ValueAnimator? = null
    private var sweepPhase = 0f
    private var bounceScale = 1f

    /** 果冻液态胶囊仅用于「液态玻璃」样式，避免改变其它三款底栏的既定观感。 */
    private fun jellyEnabled(): Boolean =
        MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_GLASS

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(8.dp(), 10.dp(), 8.dp(), 10.dp())
        elevation = 18f
        // ViewGroup 默认不调用 onDraw；果冻液态胶囊指示器需要自绘，故显式开启。
        setWillNotDraw(false)

        // 底栏 UI 样式：pill 浮动胶囊(图标在上) / compact 紧凑横条(图标左标签右) / icon 极简(仅图标) / capsule 灵动胶囊
        val navStyle = MoyunApp.prefs.navStyle
        // 灵动胶囊：仿灵动岛/流体云的深色悬浮胶囊，默认仅显示图标，选中项展开胶囊高亮
        val isCapsule = navStyle == PrefsManager.NAV_STYLE_CAPSULE
        val iconOnly = navStyle == PrefsManager.NAV_STYLE_ICON || isCapsule

        val icons = intArrayOf(
            R.drawable.ic_tab_weather,
            R.drawable.ic_tab_details,
            R.drawable.ic_tab_features,
            R.drawable.ic_tab_about
        )
        val labels = arrayOf("天气", "详情", "功能", "关于")
        for (i in icons.indices) {
            val item = LinearLayout(context).apply {
                orientation = if (navStyle == PrefsManager.NAV_STYLE_COMPACT) HORIZONTAL else VERTICAL
                gravity = Gravity.CENTER
                val lp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                layoutParams = lp
                isClickable = true
                setOnClickListener { select(i, fromUser = true) }
                if (navStyle == PrefsManager.NAV_STYLE_COMPACT) {
                    setPadding(0, 0, 0, 0)
                }
            }
            val icon = ImageView(context).apply {
                setImageResource(icons[i])
                val lp = LayoutParams(24.dp(), 24.dp())
                if (navStyle == PrefsManager.NAV_STYLE_COMPACT) {
                    lp.marginEnd = 6.dp()
                }
                layoutParams = lp
            }
            val label = TextView(context).apply {
                text = labels[i]
                textSize = 11f
                gravity = Gravity.CENTER
                setPadding(0, 4.dp(), 0, 0)
                if (iconOnly) {
                    visibility = GONE
                }
            }
            if (navStyle == PrefsManager.NAV_STYLE_COMPACT || isCapsule) {
                item.addView(icon)
                item.addView(label)
            } else {
                item.addView(icon)
                item.addView(label)
            }
            addView(item)
            tabs.add(Tab(item, icon, label))
        }
    }

    fun applyStyle(palette: Palette, alphaPercent: Int) {
        // 底拦 UI 可独立于全局主题：navUiMode != theme 时使用固定配色
        val effective = ThemeController.navBarPalette(palette, MoyunApp.prefs.navUiMode)
        this.palette = effective

        val isCapsule = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_CAPSULE
        if (isCapsule) {
            // 灵动胶囊：固定深色胶囊底（透明度滑块只控底色 alpha），不随全局主题翻色，
            // 观感对齐 iOS 灵动岛 / OPPO 流体云的常驻深色胶囊。
            val a = (alphaPercent.coerceIn(0, 100) * 2.55f).toInt().coerceIn(24, 246)
            val bg = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 999f.dp2px().toFloat()
                setColor((a shl 24) or 0x0E1013)
                setStroke(
                    1.dp2px().coerceAtLeast(1),
                    android.graphics.Color.parseColor("#33FFFFFF")
                )
            }
            background = bg
            elevation = 0f
            refreshTabs()
            return
        }

        // 只有「液态玻璃」底栏样式才走玻璃模糊；传统三样式（浮动胶囊/紧凑横条/极简图标）
        // 直接应用底栏透明度滑块，避免 glassAlpha 默认值劫持导致透明度无法调节。
        val glassActive = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_GLASS
        // 【修复滑块失真】此前 glassActive 时做 alpha*0.82+18 的映射：
        // 滑块 0→18、50→59，前段拖动几乎无变化，用户感知"调节无效"。
        // 现在所有样式都直接 1:1 应用滑块值（玻璃模式的面板不透明度由
        // GlassTokens.glassSurfaceAlpha 单独控制，两套参数互不劫持）。
        val resolvedAlpha = alphaPercent.coerceIn(0, 100)

        background = ThemeController.navBackground(effective, resolvedAlpha)

        // 低透明度 / 玻璃模式下关闭 elevation 投影，避免透明底上出现黑斑
        elevation = if (resolvedAlpha < 35 || glassActive) 0f else 18f

        // 果冻液态：指示器不透明度随底栏透明度联动，低透明度时几乎隐去
        indicatorAlpha = if (glassActive) (resolvedAlpha / 100f).coerceIn(0.25f, 1f) else 0f
        refreshTabs()
        if (jellyEnabled()) startIndicatorAnimation()
    }

    fun select(index: Int, fromUser: Boolean = false) {
        if (index == selectedIndex && fromUser) return
        selectedIndex = index
        refreshTabs()
        startIndicatorAnimation()
        if (fromUser) onTabSelected?.invoke(index)
    }

    /** 让果冻指示器弹性移动到当前选中项（布局未完成时延后到下一帧） */
    private fun startIndicatorAnimation() {
        if (!jellyEnabled()) return
        indicatorAlpha = 1f
        val tab = tabs.getOrNull(selectedIndex)?.item
        if (tab != null && tab.width > 0) {
            animateIndicatorTo(tab.left + tab.width / 2f)
        } else {
            post {
                val t = tabs.getOrNull(selectedIndex)?.item
                if (t != null && t.width > 0) animateIndicatorTo(t.left + t.width / 2f)
            }
        }
    }

    private fun refreshTabs() {
        if (!::palette.isInitialized) return
        val isCapsule = MoyunApp.prefs.navStyle == PrefsManager.NAV_STYLE_CAPSULE
        tabs.forEachIndexed { i, tab ->
            val selected = i == selectedIndex
            if (isCapsule) {
                // 灵动胶囊：图标恒白，选中项加半透明白胶囊高亮 + 轻微放大观感
                val color = if (selected) 0xFFFFFFFF.toInt() else 0xB3FFFFFF.toInt()
                tab.icon.setColorFilter(color)
                tab.label.setTextColor(color)
                tab.item.background = if (selected) {
                    android.graphics.drawable.GradientDrawable().apply {
                        cornerRadius = 999f.dp2px().toFloat()
                        setColor(0x2EFFFFFF)
                    }
                } else null
                tab.item.setPadding(
                    if (selected) 18.dp2px() else 14.dp2px(),
                    8.dp2px(),
                    if (selected) 18.dp2px() else 14.dp2px(),
                    8.dp2px()
                )
                tab.item.alpha = 1f
            } else {
                val color = if (selected) palette.accentColor else palette.subTextColor
                tab.icon.setColorFilter(color)
                tab.label.setTextColor(color)
                tab.label.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                tab.item.alpha = if (selected) 1f else 0.75f
            }
        }
    }

    /**
     * 绘制果冻液态胶囊指示器 + 滑动时光效。
     * 画在 children 之前（作为底），因此位于图标/文字之下。
     */
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!jellyEnabled() || !::palette.isInitialized) return
        val tab = tabs.getOrNull(selectedIndex)?.item ?: return
        if (tab.width <= 0 || tab.height <= 0) return

        // 目标几何：跟随选中项，边缘留出呼吸空间
        val targetCx = tab.left + tab.width / 2f
        indicatorTop = tab.top.toFloat() + 2.dp2px()
        indicatorBottom = tab.bottom.toFloat() - 2.dp2px()
        indicatorRadius = (indicatorBottom - indicatorTop) / 2f
        indicatorHalfWidth = (tab.width / 2f) - 3.dp2px()

        // 首次布局：直接落位，不播放动画
        if (indicatorAnimator == null && indicatorToX == 0f) {
            indicatorFromX = targetCx
            indicatorToX = targetCx
        }
        val cx = indicatorFromX + (indicatorToX - indicatorFromX) * indicatorProgress

        // 胶囊底色（液态玻璃：白色低透 + 细描边高光）
        jellyPaint.style = Paint.Style.FILL
        jellyPaint.color = (indicatorAlpha * 255).toInt().coerceIn(0, 255).let {
            (it shl 24) or 0x2BFFFFFF
        }
        val half = indicatorHalfWidth * (0.94f + 0.06f * bounceScale)
        canvas.drawRoundRect(
            cx - half, indicatorTop, cx + half, indicatorBottom,
            indicatorRadius, indicatorRadius, jellyPaint
        )
        // 描边
        jellyPaint.style = Paint.Style.STROKE
        jellyPaint.strokeWidth = 1.dp2px().toFloat().coerceAtLeast(1f)
        jellyPaint.color = 0x40FFFFFF
        canvas.drawRoundRect(
            cx - half, indicatorTop, cx + half, indicatorBottom,
            indicatorRadius, indicatorRadius, jellyPaint
        )

        // 滑动时光效：一道斜向高光沿指示器表面循环扫过
        if (sweepPhase in 0f..1f) {
            val sweepW = half * 1.2f
            val travel = half * 2f + sweepW
            val sx = cx - half - sweepW + travel * sweepPhase
            sweepPaint.shader = LinearGradient(
                sx, indicatorTop, sx + sweepW, indicatorBottom,
                intArrayOf(0x00FFFFFF, 0x59FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(
                cx - half, indicatorTop, cx + half, indicatorBottom,
                indicatorRadius, indicatorRadius, sweepPaint
            )
            sweepPaint.shader = null
        }
    }

    /** 播放指示器弹性位移（液态Q弹）+ 高光扫过 + 轻微缩放回弹 */
    private fun animateIndicatorTo(cx: Float) {
        if (!jellyEnabled()) return
        indicatorFromX = indicatorToX
        indicatorToX = cx
        indicatorProgress = 0f
        indicatorAnimator?.cancel()
        indicatorAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 420
            interpolator = OvershootInterpolator(2.2f)
            addUpdateListener {
                indicatorProgress = it.animatedValue as Float
                // 轻微过冲缩放，强化"Q弹"手感
                bounceScale = 1f + 0.10f * kotlin.math.sin(indicatorProgress * Math.PI).toFloat()
                invalidate()
            }
            start()
        }
        // 落位后触发一次高光扫过
        sweepAnimator?.cancel()
        sweepAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = 120
            duration = 520
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener {
                sweepPhase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (jellyEnabled() && sweepAnimator == null) {
            sweepPhase = 0f
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        indicatorAnimator?.cancel()
        sweepAnimator?.cancel()
    }

    private fun Int.dp(): Int = dp2px()
    private fun Int.dp2px(): Int = (this * resources.displayMetrics.density).toInt()
    private fun Float.dp2px(): Int = (this * resources.displayMetrics.density).toInt()
}
