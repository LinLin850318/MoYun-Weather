package com.moyun.weather.dlam.render

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.util.AttributeSet
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import java.io.File

/**
 * 厂商原始天气视频背景。
 *
 * 视频来自厂商安装包 res/raw 的原始天气动画（8 秒无缝循环，覆盖昼夜晴雨雾雪），
 * 只做了 720p 转码以控制包体，保留厂商原始镜头运动与云层形态。
 * 使用 TextureView 而非 SurfaceView：可被液态玻璃录制层采样，也能做淡入。
 */
class VendorVideoBackgroundView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val texture = TextureView(context)
    private var player: MediaPlayer? = null
    private var surface: Surface? = null
    private var pendingAsset: String? = null
    private var currentAsset: String? = null
    private var attached = false
    private var paused = false
    private var prepared = false
    private var speed = 1f
    /** 解码/资源失败回调：交给上层切到真实实景底图，避免黑屏。 */
    var onFailed: ((String) -> Unit)? = null

    init {
        setBackgroundColor(0xFF0B1220.toInt())
        addView(texture, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        texture.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                surface?.release()
                surface = Surface(st)
                pendingAsset?.let { path -> play(path) }
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                applyCenterCrop()
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                releasePlayer()
                surface?.release(); surface = null
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
        }
    }

    fun start() {
        paused = false
        player?.let {
            if (prepared && !it.isPlaying) runCatching { it.start() }
        }
        if (currentAsset == null && !prepared) pendingAsset?.let { if (texture.isAvailable) play(it) }
    }

    fun stop() {
        paused = true
        runCatching { player?.pause() }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        attached = true
        if (!texture.isAvailable) {
            // 等 SurfaceTexture 回调
        } else if (pendingAsset != null && currentAsset == null) {
            pendingAsset?.let { play(it) }
        } else {
            start()
        }
    }

    override fun onDetachedFromWindow() {
        attached = false
        releasePlayer()
        super.onDetachedFromWindow()
    }

    fun setSpeedMultiplier(m: Float) {
        speed = m.coerceIn(0.5f, 12f)
        player?.let {
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    it.playbackParams = it.playbackParams.setSpeed(speed)
                }
            }
        }
    }

    /** 载入一段视频；assets 路径不存在时静默保留上一帧。 */
    fun load(assetPath: String?) {
        if (assetPath.isNullOrBlank()) return
        pendingAsset = assetPath
        if (texture.isAvailable) play(assetPath)
    }

    private fun play(assetPath: String) {
        if (currentAsset == assetPath && player != null) {
            start()
            return
        }
        val surfaceNow = surface ?: return
        releasePlayer()
        currentAsset = null
        runCatching {
            val file = cacheVideo(assetPath)
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setSurface(surfaceNow)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, _, _ -> applyCenterCrop() }
            mp.setOnPreparedListener {
                prepared = true
                currentAsset = assetPath
                applyCenterCrop()
                if (paused) return@setOnPreparedListener
                runCatching { it.start() }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    runCatching { it.playbackParams = it.playbackParams.setSpeed(speed) }
                }
                texture.animate().alpha(1f).setDuration(500L).start()
            }
            mp.setOnErrorListener { _, _, _ ->
                currentAsset = null
                prepared = false
                onFailed?.invoke(assetPath)
                false
            }
            player = mp
            texture.alpha = 0f
            mp.prepareAsync()
        }.onFailure {
            currentAsset = null
            texture.alpha = 1f
            onFailed?.invoke(assetPath)
        }
    }

    /** assets 里的 mp4 可能被 AAPT 压缩，先落到 cache 再用文件路径给 MediaPlayer。 */
    private fun cacheVideo(assetPath: String): File {
        val name = assetPath.substringAfterLast('/')
        val out = File(context.cacheDir, "vendor_sky_$name")
        if (out.exists() && out.length() > 10 * 1024) return out
        val tmp = File(context.cacheDir, "vendor_sky_$name.part")
        context.assets.open(assetPath).use { input ->
            tmp.outputStream().use { output -> input.copyTo(output) }
        }
        if (out.exists()) out.delete()
        if (tmp.renameTo(out) && out.length() > 10 * 1024) return out
        return tmp
    }

    private fun applyCenterCrop() {
        val mp = player ?: return
        val vw = mp.videoWidth
        val vh = mp.videoHeight
        if (vw <= 0 || vh <= 0 || width <= 0 || height <= 0) return
        val scale = maxOf(width.toFloat() / vw, height.toFloat() / vh)
        val dx = (width - vw * scale) / 2f
        val dy = (height - vh * scale) / 2f
        val m = Matrix()
        m.setScale(scale, scale)
        m.postTranslate(dx, dy)
        texture.setTransform(m)
    }

    private fun releasePlayer() {
        prepared = false
        runCatching { player?.stop() }
        runCatching { player?.reset() }
        runCatching { player?.release() }
        player = null
    }
}

/** 厂商原始视频候选：优先日出/日落变体，再昼夜，最后通用兜底。 */
fun meizuVideoCandidates(
    condition: String,
    dayNight: String,
    isSunrise: Boolean,
    isSunset: Boolean
): List<String> {
    val night = dayNight.lowercase() == "night"
    val key = when (condition.lowercase()) {
        "sunny", "clear" -> "sunny"
        "cloudy", "partly" -> "cloud"
        "overcast" -> "overcast"
        "light_rain", "rain", "drizzle" -> "rain_light"
        "heavy_rain", "storm", "shower" -> "rain_heavy"
        "light_snow", "snow" -> "snow_light"
        "heavy_snow", "blizzard" -> "snow_heavy"
        "fog", "mist" -> "foggy"
        "haze" -> "haze"
        "thunder", "thunder_rain", "thunderstorm" -> "rain_thunder"
        "sand" -> "sand"
        "dust", "duststorm" -> "duststorm"
        "sleet", "rain_snow" -> "snow_light"
        "hail" -> "rain_heavy"
        "smoke" -> "haze"
        "wind" -> "cloud"
        else -> "sunny"
    }
    val out = mutableListOf<String>()
    if ((key == "sunny" || key == "cloud") && isSunrise) out += "vendor_sky/video_sunrise_$key.mp4"
    if ((key == "sunny" || key == "cloud") && isSunset) out += "vendor_sky/video_sunset_$key.mp4"
    if (key == "haze") out += "vendor_sky/video_haze.mp4"
    if (key == "sand") out += "vendor_sky/video_sand.mp4"
    if (key == "duststorm") out += "vendor_sky/video_duststorm.mp4"
    if (out.isEmpty()) {
        out += "vendor_sky/video_${if (night) "night" else "day"}_$key.mp4"
        out += "vendor_sky/video_${if (night) "night" else "day"}_cloud.mp4"
        out += "vendor_sky/video_day_cloud.mp4"
    }
    return out
}
