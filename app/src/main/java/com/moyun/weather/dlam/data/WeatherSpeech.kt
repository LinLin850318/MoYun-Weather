package com.moyun.weather.dlam.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.util.AppLogger
import java.util.Locale

/**
 * 天气语音播报（系统 TTS，无需外部数据源/权限）。
 *
 * 修复点：
 *  - 旧实现首次点击时 TTS 仍在初始化、且 setLanguage 一旦返回 MISSING_DATA 就永不发声，
 *    导致“语音播报无效”。现改为：预热初始化、语言多级回退、初始化期间缓存待播文案、
 *    失败自动重建一次。
 */
object WeatherSpeech {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var initInProgress = false
    private var pending: String? = null
    private var retryCount = 0
    private const val MAX_RETRY = 2
    private val mainHandler = Handler(Looper.getMainLooper())

    /** 提前初始化（可在主页 onCreate 调用），避免首次点击无反应。 */
    fun warmUp(context: Context) {
        ensure(context.applicationContext) {}
    }

    private fun ensure(context: Context, onReady: () -> Unit) {
        if (tts != null && ready) { onReady(); return }
        val appCtx = context.applicationContext
        if (initInProgress) { onReady(); return }
        initInProgress = true
        tts?.let { runCatching { it.stop(); it.shutdown() } }
        tts = TextToSpeech(appCtx) { status ->
            initInProgress = false
            if (status == TextToSpeech.SUCCESS) {
                retryCount = 0
                val t = tts ?: return@TextToSpeech
                configureLanguage(t)
                t.setSpeechRate(1.0f)
                ready = true
                val text = pending
                if (text != null) {
                    pending = null
                    speakInternal(text)
                }
                onReady()
            } else {
                ready = false
                // status=-1(ERROR) 常见于系统 TTS 服务未就绪或引擎包未安装；延迟重试最多 2 次
                if (retryCount < MAX_RETRY) {
                    retryCount++
                    AppLogger.warn("WeatherSpeech", "TTS 初始化 status=$status，${retryCount}s 后第 $retryCount 次重试")
                    mainHandler.postDelayed({
                        tts = null
                        ensure(appCtx) { }
                    }, retryCount * 1000L)
                } else {
                    AppLogger.warn("WeatherSpeech", "TTS 引擎初始化失败 status=$status（已重试 $MAX_RETRY 次，设备可能未安装 TTS 引擎）")
                    retryCount = 0
                }
            }
        }
    }

    /** 中文语言多级回退：中国中文 → 简体中文 → 中文 → 系统默认；尽量不因缺数据而静音。 */
    private fun configureLanguage(t: TextToSpeech) {
        val candidates = listOf(
            Locale.SIMPLIFIED_CHINESE, Locale.CHINA, Locale.CHINESE,
            Locale("zh", "CN"), Locale.getDefault()
        )
        for (loc in candidates) {
            val r = runCatching { t.setLanguage(loc) }.getOrDefault(TextToSpeech.LANG_MISSING_DATA)
            if (r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED) {
                AppLogger.logUserAction("WeatherSpeech", "TTS 语言: $loc -> $r")
                return
            }
        }
        // 即便返回缺数据也尝试用默认引擎朗读（部分引擎仍可正常说中文）
        runCatching { t.language = Locale.getDefault() }
    }

    /** 组装播报文案。 */
    fun buildScript(data: WeatherData): String {
        val n = data.now
        return buildString {
            append(data.city.ifBlank { "当前位置" }).append("，")
            if (n != null) {
                n.temp?.let { append("当前气温 $it 度，") }
                append(n.text).append("。")
                n.feelsLike?.let { append("体感温度 $it 度。") }
                n.windDir?.let { dir ->
                    append(dir).append("风")
                    n.windScale?.takeIf { it.isNotBlank() }?.let { append(" $it 级") }
                    append("。")
                }
                n.humidity?.let { append("相对湿度 $it%。") }
            }
            data.daily.firstOrNull()?.let { d ->
                append("今天最高温 ${d.tempMax} 度，最低温 ${d.tempMin} 度。")
                if (d.dayText.isNotBlank()) append("白天${d.dayText}，")
                if (d.nightText.isNotBlank()) append("夜间${d.nightText}。")
            }
            data.air?.let { a ->
                if (a.aqi != null) append("空气质量指数 ${a.aqi}，${a.category}。")
            }
            data.minutely?.summary?.takeIf { it.isNotBlank() }?.let { append(it).append("。") }
            data.alerts.firstOrNull()?.let { al ->
                append("请注意，${al.title.ifBlank { "气象预警" }}。")
            }
        }
    }

    fun speak(context: Context, data: WeatherData) {
        val text = buildScript(data)
        val appCtx = context.applicationContext
        if (tts != null && ready) {
            speakInternal(text)
        } else {
            // 初始化未完成：缓存文案，就绪后自动播报
            pending = text
            ensure(appCtx) {
                if (ready) speakInternal(text)
            }
        }
    }

    private fun speakInternal(text: String) {
        val t = tts ?: return
        runCatching {
            t.stop()
            val utterId = "weather-${System.currentTimeMillis()}"
            val ok = t.speak(text, TextToSpeech.QUEUE_FLUSH, null, utterId)
            if (ok != TextToSpeech.SUCCESS) {
                AppLogger.logErrorWithStack("WeatherSpeech", "speak 返回 $ok", null)
            }
        }.onFailure { AppLogger.logErrorWithStack("WeatherSpeech", "播报失败", it) }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
        initInProgress = false
        pending = null
    }
}
