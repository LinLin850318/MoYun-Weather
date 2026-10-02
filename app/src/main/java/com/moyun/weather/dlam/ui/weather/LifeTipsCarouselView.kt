package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.Palette

/**
 * 生活建议轮播卡（v1.9.15，参考 ColorOS 天气）。
 *
 * 单张卡片自动轮播多条建议（约 6 秒/条，淡入淡出），底部圆点指示器，
 * 右侧大号 emoji 插画区。数据来自实况/生活指数/AI 建议（见
 * [WeatherFragment.buildLifeTips]）：穿衣 / 降雨提醒 / 洗车 / 紫外线 / 运动。
 *
 * 视图自持有轮播节奏：attach 时启动、detach 时停止，页面刷新重建视图后
 * 从第 0 条重新开始，不引入跨渲染周期的状态。
 */
class LifeTipsCarouselView(context: Context) : FrameLayout(context) {

    data class Tip(val emoji: String, val title: String, val desc: String)

    private var tips: List<Tip> = emptyList()
    private var index = 0
    private var p: Palette? = null

    private val titleTv = TextView(context)
    private val descTv = TextView(context)
    private val emojiTv = TextView(context)
    private val dotsRow = LinearLayout(context)
    private val contentRow = LinearLayout(context)

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (tips.size > 1) {
                index = (index + 1) % tips.size
                applyTip(animated = true)
            }
            handler.postDelayed(this, PERIOD_MS)
        }
    }

    // 手动滑动切换（v1.9.16 修复卡片无法滑动切换）：水平滑动超过阈值即切换
    // 上/下一条并重置自动轮播计时；检测到水平手势后申请父级
    // （CitySwitchScrollView）不要把本手势拦截为「切换城市」。
    private var downX = 0f
    private var downY = 0f
    private var swiped = false

    private fun restartTimer() {
        handler.removeCallbacks(tick)
        if (tips.size > 1) handler.postDelayed(tick, PERIOD_MS)
    }

    init {
        // 可点击以确保能稳定接收触摸序列（滑动切换手势需要完整 MOVE 流）
        isClickable = true
        setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.x; downY = ev.y; swiped = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    if (!swiped && kotlin.math.abs(dx) > UiKit.dp(28f) &&
                        kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.2f
                    ) {
                        swiped = true
                        // 水平手势归本卡所有：父级滚动容器不要拦截为「切换城市」
                        (parent as? android.view.ViewGroup)?.requestDisallowInterceptTouchEvent(true)
                        if (tips.size > 1) {
                            index = if (dx < 0) (index + 1) % tips.size
                            else (index - 1 + tips.size) % tips.size
                            applyTip(animated = true)
                            rebuildDots()
                            restartTimer()
                        }
                    }
                    swiped
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val consumed = swiped
                    swiped = false
                    (parent as? android.view.ViewGroup)?.requestDisallowInterceptTouchEvent(false)
                    consumed
                }
                else -> false
            }
        }
        // 内容行：左侧标题+描述，右侧 emoji 插画
        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleTv.textSize = 15f
        titleTv.gravity = Gravity.CENTER_VERTICAL
        textCol.addView(titleTv)
        descTv.textSize = 12f
        descTv.setLineSpacing(UiKit.dp(2f).toFloat(), 1f)
        textCol.addView(descTv)

        emojiTv.textSize = 34f
        emojiTv.gravity = Gravity.CENTER

        contentRow.orientation = LinearLayout.HORIZONTAL
        contentRow.gravity = Gravity.CENTER_VERTICAL
        contentRow.addView(textCol, LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        contentRow.addView(emojiTv, LinearLayout.LayoutParams(
            UiKit.dp(64f), LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(contentRow)

        // 圆点指示器（居中）
        dotsRow.orientation = LinearLayout.HORIZONTAL
        dotsRow.gravity = Gravity.CENTER
        addView(dotsRow, LayoutParams(
            LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            .apply { bottomMargin = UiKit.dp(6f) })
    }

    /** 提供建议列表并启动轮播；单条建议时不显示圆点也不轮播 */
    fun setData(tips: List<Tip>, p: Palette) {
        this.tips = tips
        this.p = p
        this.index = 0
        removeAllViews()
        // 卡片底由外部 UiKit.card 提供，这里重建内部结构保持顺序
        addView(contentRow)
        addView(dotsRow, LayoutParams(
            LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            .apply { bottomMargin = UiKit.dp(6f) })
        contentRow.setPadding(UiKit.dp(4f), UiKit.dp(14f), UiKit.dp(8f), UiKit.dp(20f))
        applyTip(animated = false)
        rebuildDots()
        handler.removeCallbacks(tick)
        if (tips.size > 1) handler.postDelayed(tick, PERIOD_MS)
    }

    private fun applyTip(animated: Boolean) {
        val tip = tips.getOrNull(index) ?: return
        val palette = p ?: return
        fun fill() {
            titleTv.text = tip.title
            titleTv.setTextColor(palette.textColor)
            titleTv.paint.isFakeBoldText = true
            descTv.text = tip.desc
            descTv.setTextColor(palette.subTextColor)
            descTv.maxLines = 2
            emojiTv.text = tip.emoji
        }
        if (animated) {
            animate().alpha(0f).setDuration(260).withEndAction {
                fill()
                animate().alpha(1f).setDuration(260).start()
            }.start()
        } else {
            alpha = 1f
            fill()
        }
    }

    private fun rebuildDots() {
        val palette = p ?: return
        dotsRow.removeAllViews()
        if (tips.size < 2) return
        repeat(tips.size) { i ->
            val dot = View(context)
            val size = UiKit.dp(if (i == index) 7f else 5.5f)
            dot.background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(if (i == index) palette.accentColor else palette.dividerColor)
            }
            dotsRow.addView(dot, LinearLayout.LayoutParams(size, size).apply {
                marginStart = UiKit.dp(3f); marginEnd = UiKit.dp(3f)
            })
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (tips.size > 1) handler.postDelayed(tick, PERIOD_MS)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    companion object {
        private const val PERIOD_MS = 6000L
    }
}
