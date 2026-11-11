package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable

/**
 * 厂商天气图标动画（随包 Lottie，120×120 / 128×128）。
 * 只使用厂商原始 json 与 png，不重绘。用于暮霭主题的分享卡动效。
 */
object VivoIconAnim {
    private val cache = LruCache<String, Bitmap>(6)

    fun assetFor(weatherText: String?, isNight: Boolean): String {
        val t = weatherText.orEmpty()
        if (!isNight) return "vendor_ui/vivo/day_general/source.json"
        return when {
            t.contains("雾") -> "vendor_ui/vivo/night_fog/night_fog.json"
            t.contains("霾") -> "vendor_ui/vivo/night_haze/source.json"
            t.contains("沙") || t.contains("尘") -> "vendor_ui/vivo/night_sand/source.json"
            else -> "vendor_ui/vivo/night_general/source.json"
        }
    }

    fun imageFolder(assetPath: String): String =
        assetPath.substringBeforeLast('/') + "/images"

    /** 离屏渲染某一帧；静态分享图与预览共用同一套厂商素材。 */
    fun renderFrame(context: Context, assetPath: String, sizePx: Int, progress: Float = 0.42f): Bitmap? {
        val key = "$assetPath@$sizePx@${(progress * 100).toInt()}"
        cache.get(key)?.let { return it }
        return runCatching {
            val result = LottieCompositionFactory.fromAssetSync(context, assetPath)
            val comp = result.value ?: return null
            val drawable = LottieDrawable()
            drawable.composition = comp
            drawable.setImagesAssetsFolder(imageFolder(assetPath))
            drawable.setImageAssetDelegate { asset ->
                BitmapFactory.decodeStream(
                    context.assets.open("${imageFolder(assetPath)}/${asset.fileName}")
                )
            }
            drawable.progress = progress.coerceIn(0f, 1f)
            drawable.setBounds(0, 0, sizePx, sizePx)
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            drawable.draw(Canvas(out))
            cache.put(key, out)
            out
        }.getOrNull()
    }

    fun isNightNow(sunrise: String?, sunset: String?): Boolean {
        val now = java.util.Calendar.getInstance()
        val min = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
        fun parse(t: String?): Int? {
            val p = t?.trim()?.split(":") ?: return null
            if (p.size < 2) return null
            val h = p[0].toIntOrNull() ?: return null
            val m = p[1].take(2).toIntOrNull() ?: return null
            return h * 60 + m
        }
        val sr = parse(sunrise); val ss = parse(sunset)
        if (sr != null && ss != null) {
            return if (sr <= ss) min !in sr..ss else (min in ss..sr)
        }
        return min !in 360..1080
    }

    fun createView(context: Context, assetPath: String): LottieAnimationView =
        LottieAnimationView(context).apply {
            setAnimation(assetPath)
            imageAssetsFolder = imageFolder(assetPath)
            repeatCount = LottieDrawable.INFINITE
            isClickable = false
            playAnimation()
        }
}
