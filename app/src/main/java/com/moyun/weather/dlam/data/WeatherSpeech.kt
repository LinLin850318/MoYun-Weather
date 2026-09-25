package com.moyun.weather.dlam.data

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.tts.OfflineTtsManager
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * 天气语音播报。
 *
 * 修复策略：
 *  - 枚举系统中所有已安装的 TTS 引擎，逐个尝试初始化（不依赖默认引擎设置）
 *  - 每个引擎最多重试 2 次（延迟递增），全部失败后优雅降级（不再反复报 ERROR）
 *  - 中文语言多级回退，初始化期间缓存待播文案
 */
object WeatherSpeech {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var initInProgress = false
    private var pending: String? = null
    private var engineIndex = 0
    private var retryCount = 0
    private var availableEngines: List<String> = emptyList()
    private var triedDefault = false
    private const val MAX_RETRY_PER_ENGINE = 2
    private val mainHandler = Handler(Looper.getMainLooper())

    /** 是否有可用的 TTS 引擎（静态检查） */
    fun hasEngine(context: Context): Boolean {
        return queryEngines(context.applicationContext).isNotEmpty()
    }

    /** 查询系统中所有已安装的 TTS 引擎包名 */
    private fun queryEngines(context: Context): List<String> {
        val pm = context.packageManager
        val intent = Intent("android.intent.action.TTS_SERVICE")
        val resolveInfos = runCatching {
            pm.queryIntentServices(intent, 0)
        }.getOrDefault(emptyList())
        return resolveInfos.mapNotNull { it.serviceInfo?.packageName }.distinct()
    }

    /** 提前初始化（可在主页 onCreate 调用），避免首次点击无反应。 */
    fun warmUp(context: Context) {
        ensure(context.applicationContext) {}
    }

    private fun ensure(context: Context, onReady: () -> Unit) {
        if (tts != null && ready) { onReady(); return }
        val appCtx = context.applicationContext
        if (initInProgress) { onReady(); return }

        // 首次调用时枚举所有引擎（Android 11+ 需 manifest <queries> 声明）
        if (availableEngines.isEmpty()) {
            availableEngines = queryEngines(appCtx)
            AppLogger.logUserAction("WeatherSpeech", "发现 ${availableEngines.size} 个 TTS 引擎: $availableEngines")
        }

        // 优先尝试系统默认引擎（不指定包名），更可靠
        if (engineIndex == 0 && availableEngines.isNotEmpty() && retryCount == 0 && !triedDefault) {
            triedDefault = true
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
                    AppLogger.logUserAction("WeatherSpeech", "TTS 就绪（默认引擎）")
                    val text = pending
                    if (text != null) { pending = null; speakInternal(text) }
                    onReady()
                } else {
                    ready = false
                    AppLogger.warn("WeatherSpeech", "默认引擎初始化 status=$status，切换枚举引擎")
                    tts = null
                    mainHandler.postDelayed({ ensure(appCtx) { } }, 500)
                }
            }
            return
        }

        if (engineIndex >= availableEngines.size) {
            val ttsSource = com.moyun.weather.dlam.MoyunApp.prefs.ttsModelSource
            if (ttsSource == "system") {
                AppLogger.warn("WeatherSpeech", "所有系统TTS引擎均初始化失败（仅系统模式，不使用离线兜底）")
                ready = false
                onReady()
                return
            }
            AppLogger.warn("WeatherSpeech", "所有系统TTS引擎均初始化失败，尝试离线TTS兜底")
            // 尝试初始化离线TTS引擎
            CoroutineScope(Dispatchers.IO).launch {
                val ok = OfflineTtsManager.init(appCtx)
                if (ok) {
                    AppLogger.logUserAction("WeatherSpeech", "离线TTS引擎初始化成功，作为兜底源")
                    ready = true
                    val text = pending
                    if (text != null) {
                        pending = null
                        OfflineTtsManager.speak(appCtx, text)
                    }
                } else {
                    AppLogger.warn("WeatherSpeech", "离线TTS也初始化失败，语音播报不可用")
                    ready = false
                }
                onReady()
            }
            return
        }

        initInProgress = true
        val enginePkg = availableEngines[engineIndex]
        tts?.let { runCatching { it.stop(); it.shutdown() } }
        tts = TextToSpeech(appCtx, { status ->
            initInProgress = false
            if (status == TextToSpeech.SUCCESS) {
                retryCount = 0
                val t = tts ?: return@TextToSpeech
                configureLanguage(t)
                t.setSpeechRate(1.0f)
                ready = true
                AppLogger.logUserAction("WeatherSpeech", "TTS 就绪，引擎: $enginePkg")
                val text = pending
                if (text != null) {
                    pending = null
                    speakInternal(text)
                }
                onReady()
            } else {
                ready = false
                if (retryCount < MAX_RETRY_PER_ENGINE) {
                    retryCount++
                    AppLogger.warn("WeatherSpeech", "引擎[$enginePkg] 初始化 status=$status，${retryCount}s 后第 $retryCount 次重试")
                    mainHandler.postDelayed({
                        tts = null
                        ensure(appCtx) { }
                    }, retryCount * 1000L)
                } else {
                    AppLogger.warn("WeatherSpeech", "引擎[$enginePkg] 初始化失败（已重试 $MAX_RETRY_PER_ENGINE 次），尝试下一个引擎")
                    retryCount = 0
                    engineIndex++
                    tts = null
                    mainHandler.postDelayed({ ensure(appCtx) { } }, 500)
                }
            }
        }, enginePkg)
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
        val ttsSource = com.moyun.weather.dlam.MoyunApp.prefs.ttsModelSource

        // 仅离线模式：直接使用离线TTS
        if (ttsSource == "offline") {
            CoroutineScope(Dispatchers.IO).launch {
                OfflineTtsManager.speak(appCtx, text)
            }
            return
        }

        // 仅系统模式：只使用系统TTS，不使用离线兜底
        if (ttsSource == "system") {
            if (tts != null && ready) {
                speakInternal(text)
            } else {
                pending = text
                ensure(appCtx) {
                    if (ready && tts != null) speakInternal(text)
                }
            }
            return
        }

        // auto模式：系统TTS优先，离线TTS兜底
        if (tts != null && ready) {
            speakInternal(text)
        } else if (OfflineTtsManager.isAvailable()) {
            CoroutineScope(Dispatchers.IO).launch {
                OfflineTtsManager.speak(appCtx, text)
            }
        } else {
            pending = text
            ensure(appCtx) {
                if (ready) {
                    if (tts != null) speakInternal(text)
                    else CoroutineScope(Dispatchers.IO).launch {
                        OfflineTtsManager.speak(appCtx, text)
                    }
                }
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
                AppLogger.warn("WeatherSpeech", "speak 返回 $ok")
            }
        }.onFailure { AppLogger.warn("WeatherSpeech", "播报失败: ${it.message}") }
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
        engineIndex = 0
        retryCount = 0
        triedDefault = false
        availableEngines = emptyList()
    }
}
