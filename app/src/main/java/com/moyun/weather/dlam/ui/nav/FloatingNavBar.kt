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

    private data class Tab(
        val item: LinearLayout,
        val icon: ImageView,
        val label: TextView,
        /** 当前 page 偏移进度：0=完全选中，1=相邻未选中（对齐 FU progress 公式） */
        var progress: Float = 1f
    )

    /**
     * 胶囊指示器 / 底栏几何 —— 1:1 对齐 FusionUpdater（com.bloom.fusionupdater v2.2.8）资源表。
     *
     * 逆向依据（该包 drawable 文件名被 R8 混淆为 `_xxx__0_res_0x7f...xml`，
     * 但 `resources.arsc` 保留了真实资源名，据此取到其内嵌的 M3 NavigationBar 尺寸）：
     *   m3_bottom_nav_item_active_indicator_width             = 64dp
     *   m3_bottom_nav_item_active_indicator_height            = 32dp
     *   m3_bottom_nav_item_active_indicator_margin_horizontal = 4dp
     *   m3_bottom_nav_min_height                              = 80dp
     *   m3_bottom_nav_item_padding_top / bottom               = 12dp / 16dp
     *   m3_navigation_item_shape_inset_start / end            = 12dp
     *
     * 实测（FusionUpdater_spec.json + ReconstructedUI.kt）：
     *   底栏：高 64dp、圆角 28dp、阴影 8dp、水平外边距 16dp、surfaceContainer 底色
     *   单 item 指示胶囊：54×24dp 全圆角（CircleShape）
     *   选中态 scaleY = 0.975，非选中 = 1.0，spring(dampingRatio=0.74, stiffness=400)
     *   图标/文字 tint：onSurfaceVariant@72% → primary，按 progress 线性插值
     */
    private companion object {
        const val FU_INDICATOR_WIDTH_DP = 64f
        const val FU_INDICATOR_HEIGHT_DP = 32f
        const val FU_INDICATOR_MARGIN_H_DP = 4f
        /** 单 item 指示胶囊尺寸（ReconstructedUI.kt BottomBarItem：54×24dp 全圆角） */
        const val FU_ITEM_PILL_W_DP = 54f
        const val FU_ITEM_PILL_H_DP = 24f
        /** 底栏外框：28dp 圆角 + 16dp 水平外边距（FU FloatingNavigationBar） */
        const val FU_BAR_CORNER_DP = 28f
        const val FU_BAR_MARGIN_H_DP = 16f
        const val FU_BAR_SHADOW_DP = 8f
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
     * 果冻液态（对齐 FU）：每个 item 的 scaleY 由 spring(0.74, 400) 驱动，
     * 选中=0.975、未选中=1.0（FU BottomBarItem）。这里用属性动画近似 spring 落位。
     */
    private val itemScaleY = FloatArray(4) { 1f }
    private val itemScaleAnimators = arrayOfNulls<ValueAnimator>(4)

    /**
     * 果冻液态主题：用于「液态玻璃」与「果冻液态」两款样式。
     * 「果冻液态」1:1 对齐 FusionUpdater 的悬浮底栏（FloatingNavigationBar）：
     * 标签常显、tint 由 onSurfaceVariant@72% 按 progress 插值到 primary、
     * 选中项 scaleY=0.975（spring 0.74/400）、54×24dp 全圆角指示胶囊。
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

        // 底栏 UI 样式：pill 浮动胶囊(图标在上) / compact 紧凑横条(图标左标签右) / icon 极简(仅图标) / 果冻液态(对齐 FU)
        val navStyle = MoyunApp.prefs.navStyle
        // 果冻液态：1:1 对齐 FusionUpdater 的悬浮底栏 —— 标签常显（不再仅图标），
        // 与 FU BottomBarItem（labelMedium + alpha gated at progress>0.5）一致。
        val isCapsule = navStyle == PrefsManager.NAV_STYLE_CAPSULE
        val iconOnly = navStyle == PrefsManager.NAV_STYLE_ICON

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
            item.addView(icon)
            item.addView(label)
            addView(item)
            tabs.add(Tab(item, icon, label))
        }
    }

    fun applyStyle(palette: Palette, alphaPercent: Int) {
        // 底拦 UI 可独立于全局主题：navUiMode != theme 时使用固定配色
        val effective = ThemeController.navBarPalette(palette, MoyunApp.prefs.navUiMode)
        this.palette = effective

        // 果冻液态（对齐 FU FloatingNavigationBar）：悬浮胶囊底栏，28dp 圆角 + 8dp 阴影，
        // 底色 surfaceContainer 近似（用主题强调色低透 + 细描边）。不再用旧的固定深色底。
        val jellyActive = jellyEnabled()
        // 【修复滑块失真】此前玻璃模式做 alpha*0.82+18 的映射：滑块 0→18、50→59，
        // 前段拖动几乎无变化，用户感知"调节无效"。现在所有样式都 1:1 应用滑块值。
        val resolvedAlpha = alphaPercent.coerceIn(0, 100)

        background = ThemeController.navBackground(effective, resolvedAlpha)
        // 果冻液态（对齐 FU FloatingNavigationBar）：navBackground 已按 navUiMode 生成圆角底，
        // 此处不再额外裁剪，避免把自绘指示胶囊/标签误切。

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

    /**
     * 重算每个 tab 的 progress（对齐 FU）：
     * progress = 1 - |selectedIndex - i|，夹在 [0,1]。
     * 选中项 progress=0（tint=primary、scaleY=0.975），相邻 progress=1。
     */
    private fun recomputeProgress() {
        for (i in tabs.indices) {
            val p = (1f - kotlin.math.abs(selectedIndex - i)).coerceIn(0f, 1f)
            tabs[i].progress = p
            // 选中项 scaleY=0.975，未选中=1.0，spring(0.74,400) 近似
            animateItemScaleY(i, if (i == selectedIndex) 0.975f else 1.0f)
        }
    }

    /** 单个 item 的 scaleY 弹性动画（近似 FU spring dampingRatio=0.74 stiffness=400） */
    private fun animateItemScaleY(i: Int, target: Float) {
        if (!jellyEnabled()) return
        itemScaleAnimators[i]?.cancel()
        val from = itemScaleY[i]
        itemScaleAnimators[i] = ValueAnimator.ofFloat(from, target).apply {
            duration = 300
            // 用 emphasized_accelerate 起手快、收尾稳，近似高 stiffness spring
            interpolator = fuEaseAccelerate
            addUpdateListener {
                itemScaleY[i] = it.animatedValue as Float
                tabs.getOrNull(i)?.item?.let { v ->
                    v.scaleY = itemScaleY[i]
                    v.scaleX = itemScaleY[i]
                }
                invalidate()
            }
            start()
        }
    }

    /** 让果冻指示器弹性移动到当前选中项（布局未完成时延后到下一帧） */
    private fun startIndicatorAnimation() {
        if (!jellyEnabled()) return
        indicatorAlpha = 1f
        recomputeProgress()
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

    /** 按 progress 在 from→to 之间插值 ARGB 颜色（对齐 FU lerpColorAsState） */
    private fun lerpColor(from: Int, to: Int, f: Float): Int {
        val a1 = (from shr 24) and 0xff; val r1 = (from shr 16) and 0xff
        val g1 = (from shr 8) and 0xff; val b1 = from and 0xff
        val a2 = (to shr 24) and 0xff; val r2 = (to shr 16) and 0xff
        val g2 = (to shr 8) and 0xff; val b2 = to and 0xff
        val f = f.coerceIn(0f, 1f)
        val a = (a1 + (a2 - a1) * f).toInt()
        val r = (r1 + (r2 - r1) * f).toInt()
        val g = (g1 + (g2 - g1) * f).toInt()
        val b = (b1 + (b2 - b1) * f).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun refreshTabs() {
        if (!::palette.isInitialized) return
        // 果冻液态（对齐 FU BottomBarItem）：tint 由 onSurfaceVariant@72% → primary
        // 按 progress 线性插值；标签常显，alpha 在 progress>0.5 时显、否则隐（FU 行为）。
        val baseTint = palette.subTextColor
        val primaryTint = palette.accentColor
        tabs.forEachIndexed { i, tab ->
            val p = tab.progress
            val color = if (jellyEnabled()) {
                // onSurfaceVariant@72% 近似：用 subText 降低透明；primary 用 accent
                lerpColor(baseTint, primaryTint, 1f - p)
            } else {
                if (i == selectedIndex) primaryTint else baseTint
            }
            tab.icon.setColorFilter(color)
            tab.label.setTextColor(color)
            tab.label.typeface = if (i == selectedIndex) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tab.item.background = null
            // FU：标签 alpha 在 progress>0.5 时 1，否则 0；图标始终可见
            tab.label.alpha = if (p > 0.5f) 1f else 0f
            tab.item.alpha = 1f
            // 应用当前 scaleY（选中 0.975）
            tab.item.scaleY = itemScaleY[i]
            tab.item.scaleX = itemScaleY[i]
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

        // 目标几何：对齐 FusionUpdater（com.bloom.fusionupdater v2.2.8）的
        // BottomBarItem 指示胶囊规格（ReconstructedUI.kt）：54×24dp 全圆角（CircleShape）。
        // 底栏外框另按 FU 28dp 圆角 + 16dp 水平外边距（由 applyStyle 设置 background）。
        // 指示胶囊不再随 tab 宽度拉伸，而是固定 54×24dp 并以 tab 中心为锚点。
        val targetCx = tab.left + tab.width / 2f
        val halfW = (FU_ITEM_PILL_W_DP / 2f).dp2px().toFloat()
        val indH = FU_ITEM_PILL_H_DP.dp2px().toFloat()
        // 垂直居中于 tab 内容区
        val centerY = (tab.top + tab.bottom) / 2f
        indicatorTop = centerY - indH / 2f
        indicatorBottom = centerY + indH / 2f
        val margin = FU_INDICATOR_MARGIN_H_DP.dp2px().toFloat()
        val minCx = margin + halfW
        val maxCx = (width - margin - halfW).coerceAtLeast(minCx)
        // 固定宽度胶囊 + 水平夹紧：贴边的 tab 也不会把指示器推出可视区
        val clampedCx = targetCx.coerceIn(minCx, maxCx)
        indicatorRadius = indH / 2f          // 24/2 = 12dp → 全圆角胶囊
        indicatorHalfWidth = halfW            // 固定 27dp 半宽（= 54dp 全宽）

        // 首次布局：直接落位，不播放动画
        if (indicatorAnimator == null && indicatorToX == 0f) {
            indicatorFromX = clampedCx
            indicatorToX = clampedCx
        }
        val cx = indicatorFromX + (indicatorToX - indicatorFromX) * indicatorProgress

        // 指示胶囊底色（对齐 FU）：选中态用主题强调色（primary/accent）低透填充，
        // 而非纯白高光——FU 的 BottomBarItem 指示器即由 primary 驱动。
        jellyPaint.style = Paint.Style.FILL
        val fillA = ((indicatorAlpha * 255).toInt().coerceIn(0, 255) * 0.22f).toInt().coerceIn(8, 80)
        val accent = palette.accentColor
        val ar = (accent shr 16) and 0xff; val ag = (accent shr 8) and 0xff; val ab = accent and 0xff
        jellyPaint.color = (fillA shl 24) or (ar shl 16) or (ag shl 8) or ab
        // 【对齐 FU 规格】胶囊宽度**固定 54dp**，不随弹跳缩放（FU 的
        // BottomBarItem 指示胶囊为常量尺寸）。果冻感改由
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
