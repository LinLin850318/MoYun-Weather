package com.moyun.weather.dlam.data

import android.content.Context
import android.speech.tts.TextToSpeech
import com.moyun.weather.dlam.data.model.WeatherData
import java.util.Locale

/**
 * 天气语音播报（系统 TTS，无需外部数据源/权限）。
 * 参考大字版天气类应用的“语音播报”能力，朗读城市、实时天气、风、空气质量与今日温度区间。
 */
object WeatherSpeech {

    private var tts: TextToSpeech? = null
    private var ready = false

    private fun ensure(context: Context, onReady: () -> Unit) {
        if (tts != null && ready) {
            onReady()
            return
        }
        val appCtx = context.applicationContext
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val t = tts ?: return@TextToSpeech
                val res = t.setLanguage(Locale.CHINESE)
                ready = res != TextToSpeech.LANG_MISSING_DATA &&
                    res != TextToSpeech.LANG_NOT_SUPPORTED
                t.setSpeechRate(1.0f)
                if (ready) onReady()
            }
        }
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
        ensure(context) {
            runCatching {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "weather-${System.currentTimeMillis()}")
            }
        }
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
    }
}
