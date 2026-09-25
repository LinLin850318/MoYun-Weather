package com.moyun.weather.dlam.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.heytap.speech.offlinetts.TtsOfflineEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 离线TTS管理器
 * 使用OPPO/HeyTap离线TTS引擎作为本地兜底源
 * 当系统TTS不可用时使用
 */
object OfflineTtsManager {

    private const val TAG = "OfflineTtsManager"
    private const val MODEL_DIR = "BreenoOfflineTtsData"
    private const val SAMPLE_RATE = 22050
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT

    private var engine: TtsOfflineEngine? = null
    private var isInitialized = false
    private var audioTrack: AudioTrack? = null
    private var isSpeaking = false

    /**
     * 初始化离线TTS引擎
     * 首次运行时将模型文件从assets复制到应用私有目录
     */
    suspend fun init(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext true

        try {
            // 复制模型文件到应用私有目录
            val modelDir = File(context.filesDir, MODEL_DIR)
            if (!modelDir.exists()) {
                modelDir.mkdirs()
            }
            val modelFiles = listOf(
                "decoder.dat", "encoder.dat", "tn.bin",
                "vits_symbols_cn.txt", "vocoder.dat", "zhCN.bin"
            )
            for (fileName in modelFiles) {
                val destFile = File(modelDir, fileName)
                if (!destFile.exists() || destFile.length() == 0L) {
                    context.assets.open("$MODEL_DIR/$fileName").use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }

            // 初始化引擎
            engine = TtsOfflineEngine()
            val success = engine?.initEngine(modelDir.absolutePath) ?: false
            isInitialized = success
            Log.d(TAG, "离线TTS引擎初始化: ${if (success) "成功" else "失败"}")
            success
        } catch (e: Exception) {
            Log.e(TAG, "离线TTS初始化失败", e)
            isInitialized = false
            false
        }
    }

    /**
     * 合成并播放文本
     */
    suspend fun speak(context: Context, text: String): Boolean = withContext(Dispatchers.IO) {
        if (!isInitialized) {
            val ok = init(context)
            if (!ok) return@withContext false
        }

        if (text.isBlank()) return@withContext false

        try {
            isSpeaking = true
            val engine = engine ?: return@withContext false

            // 开始合成
            val startOk = engine.startTts(text)
            if (!startOk) {
                Log.e(TAG, "startTts失败")
                return@withContext false
            }

            // 创建AudioTrack播放PCM
            val bufferSize = AudioTrack.getMinBufferSize(
                SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT
            )
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(CHANNEL_CONFIG)
                        .setEncoding(AUDIO_FORMAT)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize * 4)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack?.play()

            // 循环获取并播放音频数据
            var totalBytes = 0
            while (isSpeaking) {
                val pcmData = engine.process()
                if (pcmData == null || pcmData.isEmpty()) break
                audioTrack?.write(pcmData, 0, pcmData.size)
                totalBytes += pcmData.size
            }

            // 等待播放完成
            audioTrack?.stop()
            audioTrack?.release()
            audioTrack = null

            engine.stop()
            isSpeaking = false
            Log.d(TAG, "TTS播放完成，共${totalBytes}字节")
            true
        } catch (e: Exception) {
            Log.e(TAG, "TTS播放失败", e)
            isSpeaking = false
            try { audioTrack?.stop(); audioTrack?.release() } catch (_: Exception) {}
            audioTrack = null
            false
        }
    }

    /**
     * 停止播放
     */
    fun stop() {
        isSpeaking = false
        try {
            engine?.stop()
            audioTrack?.stop()
            audioTrack?.release()
            audioTrack = null
        } catch (_: Exception) {}
    }

    /**
     * 释放资源
     */
    fun release() {
        stop()
        try {
            engine?.release()
        } catch (_: Exception) {}
        engine = null
        isInitialized = false
    }

    /** 是否可用 */
    fun isAvailable(): Boolean = isInitialized
}
