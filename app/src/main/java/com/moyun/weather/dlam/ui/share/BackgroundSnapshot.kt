package com.moyun.weather.dlam.ui.share

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 动态背景快照：分享天气卡时截取主界面正在渲染的真实背景，
 * 保证分享图与实际看到的主题背景一致（而不是另画一层渐变）。
 *
 * 普通 View（实景推镜 / Canvas）直接 draw 到 Bitmap；
 * SurfaceView（GL / 原生粒子引擎）通过 PixelCopy 抓取当前帧，失败则回退上层逻辑。
 */
object BackgroundSnapshot {

    @Volatile
    private var provider: (() -> Bitmap?)? = null

    fun install(fn: () -> Bitmap?) {
        provider = fn
    }

    fun capture(): Bitmap? = runCatching { provider?.invoke() }.getOrNull()

    /** 把一个已渲染的视图抓成位图；不可见或尚未布局时返回 null。 */
    fun captureView(v: View?): Bitmap? {
        if (v == null) return null
        if (v.visibility != View.VISIBLE) return null
        val w = v.width
        val h = v.height
        if (w <= 8 || h <= 8) return null
        return runCatching {
            if (v is SurfaceView) captureSurface(v, w, h) else captureViewTree(v, w, h)
        }.getOrNull()
    }

    private fun captureViewTree(v: View, w: Int, h: Int): Bitmap? = runCatching {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        bmp
    }.getOrNull()

    private fun captureSurface(v: SurfaceView, w: Int, h: Int): Bitmap? {
        val handler = Handler(Looper.getMainLooper())
        // SurfaceView 首帧/切换主题时偶发 PixelCopy 失败；重试 3 次并放宽等待，
        // 避免分享图拿不到真实背景而退回渐变，造成"分享卡与主页不一致"。
        repeat(3) { attempt ->
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val latch = CountDownLatch(1)
            var ok = false
            runCatching {
                PixelCopy.request(v, bmp, { result ->
                    ok = result == PixelCopy.SUCCESS
                    latch.countDown()
                }, handler)
                latch.await(1200, TimeUnit.MILLISECONDS)
            }
            if (ok) return bmp
            bmp.recycle()
            Thread.sleep(80L + attempt * 120L)
        }
        return null
    }
}
