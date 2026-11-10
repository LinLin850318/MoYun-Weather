package com.moyun.weather.dlam.ui.common

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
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
            val w = (dm.widthPixels * 0.55f).toInt().coerceIn(320, 1080)
            val h = (dm.heightPixels * 0.55f).toInt().coerceIn(480, 2400)
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val night = hour < 6 || hour >= 19
            val bmp: Bitmap = SkyAtmosphereRenderer.renderToBitmap(
                w, h,
                MoyunApp.prefs.theme,
                WeatherBackgroundHolder.currentWeatherText.orEmpty(),
                hour, night, 0f
            )
            root.setBackgroundDrawable(BitmapDrawable(activity.resources, bmp))
            // 半透明遮罩：保证卡片文字在亮色天空下依然可读
            if (root is android.widget.FrameLayout) {
                root.foreground = android.graphics.drawable.ColorDrawable(0x30000000)
            }
        }
    }
}
