package com.moyun.weather.dlam.notify

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.os.Handler
import android.os.Looper

/**
 * 地震预警悬浮窗通知
 * 在其他应用上方显示地震预警信息，无需打开APP
 */
object EarthquakeFloatingWindow {

    private var windowManager: WindowManager? = null
    private var floatingView: LinearLayout? = null
    private val handler = Handler(Looper.getMainLooper())

    fun show(context: Context, title: String, content: String, magnitude: String, location: String) {
        try {
            // 检查悬浮窗权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !android.provider.Settings.canDrawOverlays(context)) {
                return // 无权限时静默失败，普通通知仍会显示
            }

            handler.post {
                try {
                    val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    windowManager = wm

                    // 移除已存在的悬浮窗
                    dismiss()

                    // 创建悬浮窗布局
                    val layout = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        setBackgroundColor(Color.parseColor("#CCB71C1C"))
                        setPadding(40, 30, 40, 30)
                        gravity = Gravity.CENTER
                    }

                    val titleView = TextView(context).apply {
                        text = title
                        setTextColor(Color.WHITE)
                        textSize = 20f
                        paint.isFakeBoldText = true
                        gravity = Gravity.CENTER
                    }

                    val magnitudeView = TextView(context).apply {
                        text = "震级: $magnitude"
                        setTextColor(Color.parseColor("#FFFF5252"))
                        textSize = 24f
                        paint.isFakeBoldText = true
                        gravity = Gravity.CENTER
                    }

                    val locationView = TextView(context).apply {
                        text = location
                        setTextColor(Color.parseColor("#FFFFE082"))
                        textSize = 16f
                        gravity = Gravity.CENTER
                    }

                    val contentView = TextView(context).apply {
                        text = content
                        setTextColor(Color.parseColor("#FFE0E0E0"))
                        textSize = 14f
                        gravity = Gravity.CENTER
                        setPadding(0, 10, 0, 0)
                    }

                    layout.addView(titleView)
                    layout.addView(magnitudeView)
                    layout.addView(locationView)
                    layout.addView(contentView)

                    // 布局参数
                    val params = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.WRAP_CONTENT,
                            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
                            PixelFormat.TRANSLUCENT
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.WRAP_CONTENT,
                            WindowManager.LayoutParams.TYPE_PHONE,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
                            PixelFormat.TRANSLUCENT
                        )
                    }
                    params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    params.y = 100

                    wm.addView(layout, params)
                    floatingView = layout

                    // 30秒后自动关闭
                    handler.postDelayed({ dismiss() }, 30000)
                } catch (e: Exception) {
                    android.util.Log.e("EarthquakeFloat", "show failed: ${e.message}")
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("EarthquakeFloat", "show error: ${e.message}")
        }
    }

    fun dismiss() {
        try {
            floatingView?.let { view ->
                windowManager?.removeView(view)
                floatingView = null
            }
        } catch (e: Exception) {
            android.util.Log.w("EarthquakeFloat", "dismiss failed: ${e.message}")
        }
    }
}
