package com.moyun.weather.dlam.ui.common

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.view.Gravity
import android.view.View
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.render.SkyAtmosphereRenderer
import com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder
import java.util.Calendar

/**
 * 二三级页面统一背景。
 *
 * 之前这些页面各自用旧 Canvas 渐变或纯色底，和一级页面的六主题自研天空完全对不上，
 * 形成「进设置就换了个天」的割裂感。这里直接调用与主界面同一个
 * [SkyAtmosphereRenderer]，按当前主题、真实天气、当前小时、昼夜渲染一张
 * 全屏底色，保证 1/2/3 级页面天色连续一致。
 *
 * 用静态位图而不是逐帧动画：二级页停留时间短，静态图足够，也避免多个页面
 * 同时跑动画带来的掉帧与内存压力。
 */
object WeatherBackdrop {

    fun apply(activity: Activity, root: View?) {
        if (root == null) return
        runCatching {
            val dm = activity.resources.displayMetrics
            val screenW = dm.widthPixels
            val screenH = dm.heightPixels

            // 第一优先级：直接取主页面当前正在渲染的那一层背景。
            // 之前这里固定调用 SkyAtmosphereRenderer，遇到经典实景、暮霭实景、星云/COE
            // 等厂商后端时，二级页会被画成另一套天色，形成“进设置就换天”。
            val active = WeatherBackgroundHolder.activeBackgroundView()
            val fromActive = runCatching {
                if (active == null || active.width <= 0 || active.height <= 0) return@runCatching null
                if (active is android.view.SurfaceView ||
                    active is android.opengl.GLSurfaceView ||
                    active is android.view.TextureView
                ) return@runCatching null
                val bmp = Bitmap.createBitmap(active.width, active.height, Bitmap.Config.ARGB_8888)
                active.draw(Canvas(bmp))
                bmp
            }.getOrNull()

            val bmp = fromActive ?: run {
                // 第二优先级：与主页面共用主题 key、真实昼夜和真实天气；不再用 6/19 点
                // 的固定阈值，避免冬季/夏季天色与主页错位。
                val w = (screenW * 0.55f).toInt().coerceIn(320, 1080)
                val h = (screenH * 0.55f).toInt().coerceIn(480, 2400)
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                SkyAtmosphereRenderer.renderToBitmap(
                    w, h,
                    WeatherBackgroundHolder.currentThemeKey,
                    WeatherBackgroundHolder.currentWeatherText.orEmpty(),
                    hour, !WeatherBackgroundHolder.currentIsDay, 0f
                )
            }
            val drawable = BitmapDrawable(activity.resources, bmp).apply {
                gravity = Gravity.FILL
                setTileModeXY(android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)
            }
            root.background = drawable
            // 半透明遮罩：保证卡片文字在亮色天空下依然可读
            if (root is android.widget.FrameLayout) {
                root.foreground = android.graphics.drawable.ColorDrawable(0x30000000)
            }
        }.onFailure {
            android.util.Log.w("WeatherBackdrop", "apply failed", it)
            root.setBackgroundColor(com.moyun.weather.dlam.ui.theme.ThemeController.current().bgTop)
        }
    }
}
