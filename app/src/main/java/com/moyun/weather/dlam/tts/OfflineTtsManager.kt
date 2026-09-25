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
    // 模型文件下载地址（公开TTS模型仓库）
    private const val MODEL_BASE_URL = "https://gitee.com/Xie-2010/MoYun-TTS-Models/releases/download/oppo-tts-v1/"

    private val modelFiles = listOf(
        "decoder.dat", "encoder.dat", "tn.bin",
        "vits_symbols_cn.txt", "vocoder.dat", "zhCN.bin"
    )

    private var engine: TtsOfflineEngine? = null
    private var isInitialized = false
    private var audioTrack: AudioTrack? = null
    private var isSpeaking = false

    /**
     * 初始化离线TTS引擎
     * 首次运行时将模型文件从assets复制或从Gitee下载到应用私有目录
     */
    suspend fun init(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext true

        try {
            val modelDir = File(context.filesDir, MODEL_DIR)
            if (!modelDir.exists()) {
                modelDir.mkdirs()
            }

            // 检查模型文件是否完整
            var allExist = true
            for (fileName in modelFiles) {
                val destFile = File(modelDir, fileName)
                if (!destFile.exists() || destFile.length() == 0L) {
                    allExist = false
                    break
                }
            }

            if (!allExist) {
                // 先尝试从assets复制小文件
                for (fileName in modelFiles) {
                    val destFile = File(modelDir, fileName)
                    if (!destFile.exists() || destFile.length() == 0L) {
                        try {
                            context.assets.open("$MODEL_DIR/$fileName").use { input ->
                                FileOutputStream(destFile).use { output ->
                                    input.copyTo(output)
                                }
                            }
                        } catch (_: Exception) {
                            // assets中没有该文件，需要下载
                        }
                    }
                }
                // 仍缺失的文件从Gitee下载
                for (fileName in modelFiles) {
                    val destFile = File(modelDir, fileName)
                    if (!destFile.exists() || destFile.length() == 0L) {
                        val ok = downloadModel(fileName, destFile)
                        if (!ok) {
                            Log.e(TAG, "模型文件下载失败: $fileName")
                            return@withContext false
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

    /** 从Gitee下载模型文件 */
    private fun downloadModel(fileName: String, destFile: File): Boolean {
        return try {
            val url = MODEL_BASE_URL + fileName
            val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            connection.connectTimeout = 30000
            connection.readTimeout = 60000
            connection.connect()
            if (connection.responseCode != 200) {
                Log.e(TAG, "下载模型HTTP错误: ${connection.responseCode}, url=$url")
                return false
            }
            connection.inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.exists() && destFile.length() > 0
        } catch (e: Exception) {
            Log.e(TAG, "下载模型异常: $fileName", e)
            false
        }
    }

    /**
     * 启动时预下载TTS模型（后台静默下载，不初始化引擎）
     * 仅在模型缺失时下载，已存在则跳过
     */
    suspend fun preloadModels(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val modelDir = File(context.filesDir, MODEL_DIR)
            if (!modelDir.exists()) modelDir.mkdirs()
            var allExist = true
            for (fileName in modelFiles) {
                val destFile = File(modelDir, fileName)
                if (!destFile.exists() || destFile.length() == 0L) {
                    allExist = false
                    break
                }
            }
            if (allExist) {
                Log.d(TAG, "TTS模型已存在，跳过预下载")
                return@withContext true
            }
            Log.d(TAG, "开始预下载TTS模型...")
            var success = true
            for (fileName in modelFiles) {
                val destFile = File(modelDir, fileName)
                if (!destFile.exists() || destFile.length() == 0L) {
                    // 先尝试从assets复制
                    try {
                        context.assets.open("$MODEL_DIR/$fileName").use { input ->
                            FileOutputStream(destFile).use { output -> input.copyTo(output) }
                        }
                    } catch (_: Exception) {
                        // assets中没有，从Gitee下载
                        val ok = downloadModel(fileName, destFile)
                        if (!ok) success = false
                    }
                }
            }
            Log.d(TAG, "TTS模型预下载${if (success) "完成" else "部分失败"}")
            success
        } catch (e: Exception) {
            Log.e(TAG, "预下载TTS模型失败", e)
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
