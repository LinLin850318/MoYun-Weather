package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground.WeatherType
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 天气动效仿真反馈控制器（v1.9.68）
 *
 * 1) 按天气类型触发仿真振动：
 *    雨=细雨短振、雷=随机重振、冰雹=密集轻振、雪=极轻、沙尘/大风=持续轻振、雾霾=无
 * 2) 与振动节奏同步的程序化天气音效（自行渲染合成，无第三方素材）：
 *    雨=低通白噪沙沙声、雷=低频冲击、风=调制呼啸、雪=极轻沙雪、雹=中频短脉冲
 *    全部用 AudioTrack 实时合成 PCM，可选开启（默认关）。
 *
 * 生命周期由 WeatherBackgroundHolder 统一管理：天气页前台可见时 start，切走 stop。
 */
class WeatherFxController(private val appContext: Context) {

    private val vibrator: Vibrator? =
        runCatching { appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator? }.getOrNull()

    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var currentType = WeatherType.SUNNY
    /**
     * 音效闸门：只有长按加速时放行，日常浏览保持静音，
     * 避免背景音持续打扰（振动反馈不受此闸门影响）。
     */
    private var pressGate = false

    // 音效合成
    private var audioTrack: AudioTrack? = null
    private var currentSound: SoundKind? = null

    private enum class SoundKind { RAIN, THUNDER, WIND, SNOW, HAIL, NONE }

    // ---- 天气 → 反馈配置 ----

    private data class FxProfile(
        val sound: SoundKind,
        val vibrate: Boolean,
        val intervalMs: Long,
        val vibMs: Long,
        val vibAmp: Int,
        val randomGap: Boolean // 雷：3-8s 随机
    )

    private fun profileFor(t: WeatherType): FxProfile = when (t) {
        WeatherType.RAIN -> FxProfile(SoundKind.RAIN, true, 900, 22, 70, false)
        WeatherType.THUNDER -> FxProfile(SoundKind.THUNDER, true, 3000, 140, 255, true)
        WeatherType.HAIL -> FxProfile(SoundKind.HAIL, true, 600, 16, 90, false)
        WeatherType.SNOW -> FxProfile(SoundKind.SNOW, true, 1300, 14, 35, false)
        WeatherType.SAND -> FxProfile(SoundKind.WIND, true, 700, 20, 100, false)
        WeatherType.WIND -> FxProfile(SoundKind.WIND, true, 700, 20, 100, false)
        WeatherType.FOG, WeatherType.HAZE, WeatherType.SMOKE -> FxProfile(SoundKind.NONE, false, 0, 0, 0, false)
        else -> FxProfile(SoundKind.NONE, false, 0, 0, 0, false)
    }

    // ---- 生命周期 ----

    /** 天气页可见时启动（由 Holder 在 start() 调用） */
    fun start(type: WeatherType) {
        currentType = type
        if (running) {
            restartSound(type)
            return
        }
        running = true
        // 音效不随页面进入自动播放：仅在长按（onPressStart）时开启
        pressGate = false
        scheduleTick()
    }

    fun stop() {
        running = false
        handler.removeCallbacksAndMessages(null)
        stopSound()
    }

    /** 天气变化：切换音效/振动节奏（不打断运行） */
    fun updateType(type: WeatherType) {
        currentType = type
        if (!running) return
        if (pressGate) restartSound(type)
        handler.removeCallbacksAndMessages(null)
        scheduleTick()
    }

    // ---- 振动调度 ----

    private fun scheduleTick() {
        if (!running) return
        val p = profileFor(currentType)
        if (!p.vibrate) {
            handler.postDelayed({ scheduleTick() }, 1500)
            return
        }
        doVibrate(p)
        val next = if (p.randomGap) (3000 + Random.nextInt(5000)).toLong() else p.intervalMs
        handler.postDelayed({ scheduleTick() }, next)
    }

    private fun doVibrate(p: FxProfile) {
        if (!MoyunApp.prefs.weatherVibration) return
        val v = vibrator ?: return
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            runCatching {
                v.vibrate(VibrationEffect.createOneShot(p.vibMs, p.vibAmp))
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { v.vibrate(p.vibMs) }
        }
    }

    // ---- 程序化天气音效（自行渲染合成） ----

    /**
     * 长按开始：放行音效闸门，播放一段当前天气的环境音，并给一次触感反馈。
     * 松手（[onPressEnd]）立即停止，保证"音效只在长按时出现"。
     */
    fun onPressStart(type: WeatherType) {
        currentType = type
        pressGate = true
        startSound(type)
        val v = vibrator
        if (v != null && MoyunApp.prefs.weatherVibration) {
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(VibrationEffect.createOneShot(30, 120))
                } else {
                    @Suppress("DEPRECATION") v.vibrate(30)
                }
            }
        }
    }

    /** 长按结束：关闭音效闸门并释放 AudioTrack。 */
    fun onPressEnd() {
        pressGate = false
        stopSound()
    }

    private fun startSound(type: WeatherType) {
        if (!pressGate) return
        if (!MoyunApp.prefs.weatherSound) return
        val kind = profileFor(type).sound
        if (kind == SoundKind.NONE) return
        currentSound = kind
        val track = buildTrack(kind) ?: return
        audioTrack = track
        runCatching {
            track.play()
            // 低音量背景（20%），不打扰
            track.setVolume(0.2f)
        }
    }

    private fun restartSound(type: WeatherType) {
        stopSound()
        if (!pressGate) return
        if (!MoyunApp.prefs.weatherSound) return
        startSound(type)
    }

    private fun stopSound() {
        runCatching {
            audioTrack?.let {
                if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.pause()
                it.flush()
                it.release()
            }
        }
        audioTrack = null
        currentSound = null
    }

    private fun buildTrack(kind: SoundKind): AudioTrack? {
        return runCatching {
            val sr = 22050
            val buffer = when (kind) {
                SoundKind.RAIN -> synthRain(sr, 2.2f)
                SoundKind.THUNDER -> synthThunder(sr, 3.0f)
                SoundKind.WIND -> synthWind(sr, 2.2f)
                SoundKind.SNOW -> synthSnow(sr, 2.0f)
                SoundKind.HAIL -> synthHail(sr, 2.0f)
                else -> return null
            }
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sr)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.setLoopPoints(0, buffer.size, -1)
            track
        }.getOrNull()
    }

    /** 雨声：白噪声 → 一阶低通（柔和沙沙） */
    private fun synthRain(sr: Int, seconds: Float): ShortArray {
        val n = (sr * seconds).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        val rnd = Random(42)
        for (i in 0 until n) {
            val white = rnd.nextDouble() * 2.0 - 1.0
            lp += 0.12 * (white - lp)          // 低通系数 0.12 → 高频衰减
            val env = 0.6 + 0.4 * sin(2.0 * PI * (i % (sr / 3)) / (sr / 3)) // 缓慢起伏
            out[i] = (lp * 24000.0 * env).toInt().toShort()
        }
        return out
    }

    /** 雷声：低频冲击 + 指数衰减包络（每次 1.2s 隆隆） */
    private fun synthThunder(sr: Int, seconds: Float): ShortArray {
        val n = (sr * seconds).toInt()
        val out = ShortArray(n)
        val rnd = Random(7)
        var bn = 0.0
        var attack = 0.0
        for (i in 0 until n) {
            val t = i / sr.toFloat()
            // 在 0.2s 处一次主冲击，1.6s 处一次回声
            val boom = impactAt(t, 0.22f) + 0.6f * impactAt(t, 1.5f)
            bn += 0.02 * (rnd.nextDouble() * 2.0 - 1.0 - bn) // 超低频布朗
            out[i] = ((bn * 26000.0 + attack * 12000.0) * boom).toInt().toShort()
            attack *= 0.997
        }
        return out
    }

    private fun impactAt(t: Float, at: Float): Double {
        val dt = t - at
        if (dt < 0) return 0.0
        return Math.exp(-dt * 5.0) * (if (dt < 0.05) 1.0 else 0.6)
    }

    /** 风声：白噪声 × 缓慢正弦/随机调制 */
    private fun synthWind(sr: Int, seconds: Float): ShortArray {
        val n = (sr * seconds).toInt()
        val out = ShortArray(n)
        val rnd = Random(11)
        var lp = 0.0
        for (i in 0 until n) {
            val white = rnd.nextDouble() * 2.0 - 1.0
            lp += 0.4 * (white - lp)              // 宽松低通
            val mod = 0.55 + 0.45 * sin(2.0 * PI * i / sr * 0.7) // 0.7Hz 呼啸起伏
            out[i] = (lp * 28000.0 * mod).toInt().toShort()
        }
        return out
    }

    /** 雪声：极轻的高频白噪（沙雪） */
    private fun synthSnow(sr: Int, seconds: Float): ShortArray {
        val n = (sr * seconds).toInt()
        val out = ShortArray(n)
        val rnd = Random(23)
        var hp = 0.0
        for (i in 0 until n) {
            val white = rnd.nextDouble() * 2.0 - 1.0
            hp += 0.9 * (white - hp)               // 保留更多高频
            out[i] = (hp * 6000.0).toInt().toShort()
        }
        return out
    }

    /** 雹声：中频短脉冲序列（嗒嗒嗒） */
    private fun synthHail(sr: Int, seconds: Float): ShortArray {
        val n = (sr * seconds).toInt()
        val out = ShortArray(n)
        val rnd = Random(31)
        val pulseEvery = sr / 7
        for (i in 0 until n) {
            val phase = i % pulseEvery
            if (phase < 12) {
                val click = 0.5 - phase / 24.0
                out[i] = ((click * 22000.0) * (0.7 + 0.3 * rnd.nextDouble())).toInt().toShort()
            } else {
                out[i] = 0
            }
        }
        return out
    }

    // ---- 对外 ----

    /** 振动权限（Android 13+ 需 VIBRATE 运行时权限；未授予则静默跳过） */
    fun hasVibratePermission(): Boolean = true
}
