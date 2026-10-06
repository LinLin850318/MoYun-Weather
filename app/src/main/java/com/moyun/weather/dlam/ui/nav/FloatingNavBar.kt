package com.moyun.weather.dlam.ui.nav

import android.content.Context
import android.os.Build
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.animation.ValueAnimator
import android.view.animation.PathInterpolator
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

    /**
     * 胶囊指示器规格 —— 1:1 对齐 FusionUpdater（com.bloom.fusionupdater v2.2.8）资源表。
     *
     * 逆向依据（该包 drawable 文件名被 R8 混淆为 `_xxx__0_res_0x7f...xml`，
     * 但 `resources.arsc` 保留了真实资源名，据此取到其内嵌的 M3 NavigationBar 尺寸）：
     *   m3_bottom_nav_item_active_indicator_width             = 64dp
     *   m3_bottom_nav_item_active_indicator_height            = 32dp
     *   m3_bottom_nav_item_active_indicator_margin_horizontal = 4dp
     *   m3_bottom_nav_min_height                              = 80dp
     *   m3_bottom_nav_item_padding_top / bottom               = 12dp / 16dp
     *   m3_navigation_item_shape_inset_start / end            = 12dp
     */
    private companion object {
        const val FU_INDICATOR_WIDTH_DP = 64f
        const val FU_INDICATOR_HEIGHT_DP = 32f
        const val FU_INDICATOR_MARGIN_H_DP = 4f
    }

    /**
     * 胶囊指示器 / item 的动效曲线与时长 —— 取自 FusionUpdater 实测。
     *
     * 逆向依据（apk res/values/dimens.xml → m3_sys_motion_easing_*_control_x1/y1/x2/y2）：
     *  - emphasized_accelerate = (0.3, 0.0) → (0.8, 0.2)   420ms
     *  - standard_decelerate   = (0.0, 0.0) → (0.0, 1.0)   420ms
     *  - 指示器位移 duration = 420ms（与 splash_arrow_enter 的 scaleX/Y 420ms 同值）
     *
     * 原实现用 OvershootInterpolator(2.2f)（过冲回弹），现改为 M3 标准缓动：
     * 落位更干脆、无过冲，与 FU 的观感一致；「Q 弹」改由 item 的 scaleY 呼吸承担。
     */
    private val fuEaseAccelerate = PathInterpolator(0.3f, 0.0f, 0.8f, 0.2f)
    private val fuEaseDecelerate = PathInterpolator(0.0f, 0.0f, 0.0f, 1.0f)
    private val fuIndicatorDurationMs = 420L

    private val tabs = ArrayList<Tab>()
    private var selectedIndex = 0
    var onTabSelected: ((Int) -> Unit)? = null
    private lateinit var palette: Palette

    // —— 果冻液态动效（滑动光效 + 液态Q弹）——
    // 胶囊指示器在 Tab 之间以 M3 emphasized_accelerate 曲线位移（420ms，实测值）；
    // 落位无过冲，Q 弹改由高度呼吸承担；同时一道高光沿指示器表面循环扫过，
    // 形成"滑动时光效"。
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

    /**
     * 果冻液态主题：用于「液态玻璃」与「灵动胶囊」两款样式。
     * 「灵动胶囊」已由旧的固定深色不透明胶囊改为果冻液态主题（半透明液态底 + Q弹指示器 + 滑动光效），
     * 仅保留「仅图标」布局以区别于「液态玻璃」。
     */
    private fun jellyEnabled(): Boolean {
        val s = MoyunApp.prefs.navStyle
        return s == PrefsManager.NAV_STYLE_GLASS || s == PrefsManager.NAV_STYLE_CAPSULE
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        // 【对齐 FusionUpdater 规格】底栏最小高度 80dp、item 上内边距 12dp / 下 16dp、
        // 水平外边距 8dp（item 形状左右内缩各 12dp 由 indicatorInset 承担）。
        setPadding(8.dp(), 12.dp(), 8.dp(), 16.dp())
        minimumHeight = 80.dp()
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

        // 灵动胶囊已改为「果冻液态」主题：与液态玻璃共用半透明液态底 + Q弹指示器 +
        // 滑动光效，仅保留「仅图标」布局。不再使用旧的固定深色不透明胶囊底。
        val jellyActive = jellyEnabled()
        // 【修复滑块失真】此前玻璃模式做 alpha*0.82+18 的映射：滑块 0→18、50→59，
        // 前段拖动几乎无变化，用户感知"调节无效"。现在所有样式都 1:1 应用滑块值。
        val resolvedAlpha = alphaPercent.coerceIn(0, 100)

        background = ThemeController.navBackground(effective, resolvedAlpha)

        // 低透明度 / 果冻液态模式下关闭 elevation 投影，避免透明底上出现黑斑
        elevation = if (resolvedAlpha < 35 || jellyActive) 0f else 18f

        // 果冻液态：指示器不透明度随底栏透明度联动，低透明度时几乎隐去
        indicatorAlpha = if (jellyActive) (resolvedAlpha / 100f).coerceIn(0.25f, 1f) else 0f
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
        // 果冻液态主题（液态玻璃 / 灵动胶囊）：选中项用主题强调色，指示器由自绘胶囊提供，
        // 因此不再需要旧的白色高亮底（灵动胶囊旧样式）。
        tabs.forEachIndexed { i, tab ->
            val selected = i == selectedIndex
            val color = if (selected) palette.accentColor else palette.subTextColor
            tab.icon.setColorFilter(color)
            tab.label.setTextColor(color)
            tab.label.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tab.item.background = null
            tab.item.alpha = if (selected) 1f else 0.75f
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

        // 目标几何：完全对齐 FusionUpdater（com.bloom.fusionupdater v2.2.8）资源表中的
        // M3 NavigationBar 胶囊指示器规格：
        //   m3_bottom_nav_item_active_indicator_width  = 64dp
        //   m3_bottom_nav_item_active_indicator_height = 32dp
        //   m3_bottom_nav_item_active_indicator_margin_horizontal = 4dp
        //   m3_navigation_item_shape_inset_start/end = 12dp
        // 指示器不再随 tab 宽度拉伸，而是**固定 64×32dp 胶囊**并以 tab 中心为锚点，
        // 水平方向再夹在 [4dp + 32dp, width - 4dp - 32dp] 内，防止贴边。
        val targetCx = tab.left + tab.width / 2f
        val halfW = (FU_INDICATOR_WIDTH_DP / 2f).dp2px().toFloat()
        val indH = FU_INDICATOR_HEIGHT_DP.dp2px().toFloat()
        // 垂直居中于 tab 内容区
        val centerY = (tab.top + tab.bottom) / 2f
        indicatorTop = centerY - indH / 2f
        indicatorBottom = centerY + indH / 2f
        val margin = FU_INDICATOR_MARGIN_H_DP.dp2px().toFloat()
        val minCx = margin + halfW
        val maxCx = (width - margin - halfW).coerceAtLeast(minCx)
        // 固定宽度胶囊 + 水平夹紧：贴边的 tab 也不会把指示器推出可视区
        val clampedCx = targetCx.coerceIn(minCx, maxCx)
        indicatorRadius = indH / 2f          // 32/2 = 16dp → 真正的胶囊圆角
        indicatorHalfWidth = halfW            // 固定 32dp 半宽（= 64dp 全宽）

        // 首次布局：直接落位，不播放动画
        if (indicatorAnimator == null && indicatorToX == 0f) {
            indicatorFromX = clampedCx
            indicatorToX = clampedCx
        }
        val cx = indicatorFromX + (indicatorToX - indicatorFromX) * indicatorProgress

        // 胶囊底色（液态玻璃：白色低透 + 细描边高光）
        jellyPaint.style = Paint.Style.FILL
        jellyPaint.color = (indicatorAlpha * 255).toInt().coerceIn(0, 255).let {
            (it shl 24) or 0x2BFFFFFF
        }
        // 【对齐 FU 规格】胶囊宽度**固定 64dp**，不随弹跳缩放（FU 的
        // m3_bottom_nav_item_active_indicator_width 是常量）。果冻感改由
        // 高度方向的轻微呼吸 + 描边高光强度体现，避免破坏 1:1 的几何规格。
        val half = indicatorHalfWidth
        val breathe = 1f + 0.06f * (bounceScale - 1f)
        val topB = indicatorTop + (indicatorBottom - indicatorTop) * (1f - breathe) / 2f
        val botB = indicatorBottom - (indicatorBottom - indicatorTop) * (1f - breathe) / 2f
        canvas.drawRoundRect(
            cx - half, topB, cx + half, botB,
            indicatorRadius, indicatorRadius, jellyPaint
        )
        // 描边
        jellyPaint.style = Paint.Style.STROKE
        jellyPaint.strokeWidth = 1.dp2px().toFloat().coerceAtLeast(1f)
        jellyPaint.color = 0x40FFFFFF
        canvas.drawRoundRect(
            cx - half, topB, cx + half, botB,
            indicatorRadius, indicatorRadius, jellyPaint
        )

        // 滑动时光效：一道斜向高光沿指示器表面循环扫过
        if (sweepPhase in 0f..1f) {
            val sweepW = half * 1.2f
            val travel = half * 2f + sweepW
            val sx = cx - half - sweepW + travel * sweepPhase
            sweepPaint.shader = LinearGradient(
                sx, topB, sx + sweepW, botB,
                intArrayOf(0x00FFFFFF, 0x59FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(
                cx - half, topB, cx + half, botB,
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
            duration = fuIndicatorDurationMs
            // M3 emphasized_accelerate：起步快、收尾稳（逆向实测值）
            interpolator = fuEaseAccelerate
            addUpdateListener {
                indicatorProgress = it.animatedValue as Float
                // 「Q 弹」由高度呼吸承担（不再拉伸宽度，保持 64dp 1:1 规格）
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
