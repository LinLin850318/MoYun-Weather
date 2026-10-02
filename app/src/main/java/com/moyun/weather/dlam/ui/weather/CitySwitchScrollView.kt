package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.core.widget.NestedScrollView
import com.moyun.weather.dlam.ui.UiKit

/**
 * 城市切换滚动容器（v1.9.16 修复「左右滑动切换城市无效」）。
 *
 * 旧实现把 GestureDetector 挂在 NestedScrollView 的 OnTouchListener 上，
 * 但天气页内容几乎全部是可点击卡片 —— DOWN 被子 View 消费后，
 * NestedScrollView 只在「垂直」移动时 onInterceptTouchEvent 才生效，
 * 水平 fling 序列根本到不了 OnTouchListener，导致滑动切城整体失效。
 *
 * 本容器在 [onInterceptTouchEvent]（子 View 持有触摸目标时）与
 * [onTouchEvent]（无子 View 消费时）两条路径上都识别水平位移，
 * 判定为水平切城手势后立即拦截并回调 [onHorizontalSwipe]；
 * 垂直滚动行为不受影响。
 */
class CitySwitchScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.core.content.res.ResourcesCompat.ID_NULL
) : NestedScrollView(context, attrs, defStyleAttr) {

    /** 水平滑动手势回调：+1 = 下一个城市（左滑），-1 = 上一个城市（右滑）。 */
    var onHorizontalSwipe: ((Int) -> Unit)? = null

    private var downX = 0f
    private var downY = 0f
    private var swiped = false

    private fun reset(ev: MotionEvent) {
        downX = ev.x
        downY = ev.y
        swiped = false
    }

    private fun handleMove(ev: MotionEvent): Boolean {
        val dx = ev.x - downX
        val dy = ev.y - downY
        if (!swiped &&
            kotlin.math.abs(dx) > UiKit.dp(48f) &&
            kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.2f
        ) {
            swiped = true
            onHorizontalSwipe?.invoke(if (dx < 0) 1 else -1)
        }
        return swiped
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> reset(ev)
            MotionEvent.ACTION_MOVE -> if (handleMove(ev)) return true
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> swiped = false
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> reset(ev)
            MotionEvent.ACTION_MOVE -> if (handleMove(ev)) return true
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val consumed = swiped
                swiped = false
                if (consumed) return true
            }
        }
        return super.onTouchEvent(ev)
    }
}
