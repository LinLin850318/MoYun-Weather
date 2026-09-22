package com.moyun.weather.dlam.data.ai

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.exp
import kotlin.math.ln

/**
 * 本地轻量 AI 推理引擎。
 *
 *  - 模型从魔搭 ModelScope 等开源库按需下载（.onnx + vocab.json + merges.txt），不打包进 APK
 *  - 使用 ONNX Runtime 在设备端本地推理，无需联网、无隐私泄露
 *  - 支持自回归文本生成（贪心 / top-k 采样）、多轮对话
 */
object LocalAiEngine {

    private const val TAG = "LocalAi"
    private const val EOS_TOKEN_ID = 2 // 多数模型 <|endoftext|> / <|im_end|> 附近，兜底

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .build()

    private var env: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var tokenizer: BpeTokenizer? = null
    private var loadedModelId: String? = null

    /** 当前已加载模型 id，null 表示未加载 */
    fun currentModelId(): String? = loadedModelId

    /** 模型存储根目录 */
    private fun modelRoot(context: Context): File =
        File(context.filesDir, "ai_models").apply { mkdirs() }

    private fun modelDir(context: Context, modelId: String): File =
        File(modelRoot(context), modelId).apply { mkdirs() }

    /** 检查模型文件是否已下载完整（model.onnx + 分词器） */
    fun isModelReady(context: Context, modelId: String): Boolean {
        val dir = modelDir(context, modelId)
        val hasModel = File(dir, "model.onnx").exists() && File(dir, "model.onnx").length() > 1024
        val hasTokenizer = File(dir, "tokenizer.json").exists() ||
                (File(dir, "vocab.json").exists() && File(dir, "merges.txt").exists())
        return hasModel && hasTokenizer
    }

    /** 下载模型（model.onnx + tokenizer.json），支持 Gitee 分卷下载与自动合并，带进度回调 */
    suspend fun downloadModel(
        context: Context,
        model: AiModel,
        customBaseUrl: String? = null,
        onProgress: ((phase: String, percent: Int) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val dir = modelDir(context, model.id)
        val modelTarget = File(dir, "model.onnx")

        // 1. 下载模型文件（分卷或单文件）
        if (!modelTarget.exists() || modelTarget.length() == 0L) {
            val chunkUrls = if (model.chunkCount > 0 && model.id != "custom") {
                model.chunkUrls()
            } else {
                val url = resolveUrl(model, customBaseUrl, "model.onnx", model.modelUrl)
                if (url.isBlank()) return@withContext false
                listOf(url)
            }

            if (chunkUrls.size > 1) {
                // 分卷下载到临时文件，然后合并
                val chunkFiles = ArrayList<File>()
                var allOk = true
                for ((idx, url) in chunkUrls.withIndex()) {
                    val chunkFile = File(dir, "model.onnx.part${String.format("%02d", idx)}")
                    if (chunkFile.exists() && chunkFile.length() > 0) {
                        chunkFiles.add(chunkFile)
                        continue
                    }
                    val overallPct = (idx * 100) / chunkUrls.size
                    onProgress?.invoke("下载模型分卷 ${idx + 1}/${chunkUrls.size}", overallPct)
                    val result = downloadFile(url, chunkFile) { pct ->
                        val combined = overallPct + (pct / chunkUrls.size)
                        onProgress?.invoke("下载模型分卷 ${idx + 1}/${chunkUrls.size}", combined)
                    }
                    if (!result.success) {
                        if (chunkFile.exists()) chunkFile.delete()
                        AppLogger.logErrorWithStack(TAG,
                            "下载失败 [分卷${idx + 1}] HTTP=${result.httpCode} ${result.errorDetail}\n  URL: $url", null)
                        onProgress?.invoke("下载失败: ${result.errorDetail}", -1)
                        allOk = false
                        break
                    }
                    chunkFiles.add(chunkFile)
                }
                if (!allOk) {
                    chunkFiles.forEach { it.delete() }
                    return@withContext false
                }
                // 合并分卷
                onProgress?.invoke("合并模型文件", 95)
                try {
                    modelTarget.outputStream().use { out ->
                        chunkFiles.forEach { chunk ->
                            chunk.inputStream().use { it.copyTo(out) }
                        }
                    }
                    chunkFiles.forEach { it.delete() }
                    onProgress?.invoke("合并完成", 98)
                } catch (e: Exception) {
                    if (modelTarget.exists()) modelTarget.delete()
                    chunkFiles.forEach { it.delete() }
                    AppLogger.logErrorWithStack(TAG, "合并分卷失败", e)
                    onProgress?.invoke("合并失败: ${e.message}", -1)
                    return@withContext false
                }
            } else {
                // 单文件直接下载
                val url = chunkUrls.first()
                onProgress?.invoke("下载模型", 0)
                val result = downloadFile(url, modelTarget) { pct ->
                    onProgress?.invoke("下载模型", pct)
                }
                if (!result.success) {
                    if (modelTarget.exists()) modelTarget.delete()
                    AppLogger.logErrorWithStack(TAG,
                        "下载失败 [model.onnx] HTTP=${result.httpCode} ${result.errorDetail}\n  URL: $url", null)
                    onProgress?.invoke("下载失败: ${result.errorDetail}", -1)
                    return@withContext false
                }
            }
        }

        // 2. 下载分词器
        val tokUrl = resolveUrl(model, customBaseUrl, "tokenizer.json", model.tokenizerUrl)
        if (tokUrl.isNotBlank()) {
            val tokTarget = File(dir, "tokenizer.json")
            if (!tokTarget.exists() || tokTarget.length() == 0L) {
                onProgress?.invoke("下载分词器", 99)
                val result = downloadFile(tokUrl, tokTarget) { }
                if (!result.success) {
                    if (tokTarget.exists()) tokTarget.delete()
                    AppLogger.logErrorWithStack(TAG, "分词器下载失败 HTTP=${result.httpCode}", null)
                }
            }
        } else {
            model.vocabUrl?.let { downloadExtraFile(it, File(dir, "vocab.json")) }
            model.mergesUrl?.let { downloadExtraFile(it, File(dir, "merges.txt")) }
        }

        onProgress?.invoke("完成", 100)
        true
    }

    private fun downloadExtraFile(url: String, target: File) {
        if (target.exists() && target.length() > 0) return
        runCatching { downloadFile(url, target) { } }
    }

    /** 解析文件 URL：预设模型用直链，自定义模型用 baseUrl+文件名 */
    private fun resolveUrl(model: AiModel, customBaseUrl: String?, fileName: String, directUrl: String?): String {
        if (model.id == "custom" && !customBaseUrl.isNullOrBlank()) {
            val base = customBaseUrl.trimEnd('/')
            return "$base/$fileName"
        }
        return directUrl ?: ""
    }

    /** 下载结果 */
    private data class DownloadResult(val success: Boolean, val httpCode: Int = 0, val errorDetail: String = "")

    private fun downloadFile(url: String, target: File, onProgress: (Int) -> Unit): DownloadResult {
        return try {
            val req = Request.Builder().url(url)
                .header("User-Agent", "MoYunWeather-AILoader/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = runCatching { resp.body?.string()?.take(200) }.getOrNull() ?: ""
                    return DownloadResult(false, resp.code,
                        "${resp.message ?: ""} ${if (body.isNotBlank()) "body=$body" else ""}")
                }
                val body = resp.body ?: return DownloadResult(false, resp.code, "空响应体")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buf = ByteArray(8192)
                        var read: Int
                        var done = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            output.write(buf, 0, read)
                            done += read
                            if (total > 0) onProgress((done * 100 / total).toInt())
                        }
                    }
                }
                if (total > 0 && target.length() < total) {
                    DownloadResult(false, 200, "下载不完整: ${target.length()}/$total bytes")
                } else {
                    DownloadResult(true)
                }
            }
        } catch (e: Exception) {
            DownloadResult(false, -1, e.message ?: e.javaClass.simpleName)
        }
    }

    /** 加载模型到 ONNX Runtime（耗时，应在 IO 线程调用） */
    fun loadModel(context: Context, modelId: String): Boolean {
        if (loadedModelId == modelId && session != null) return true
        if (!isModelReady(context, modelId)) return false
        return try {
            val dir = modelDir(context, modelId)
            val e = env ?: OrtEnvironment.getEnvironment().also { env = it }
            session?.close()
            val opts = OrtSession.SessionOptions()
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            session = e.createSession(File(dir, "model.onnx").absolutePath, opts)
            tokenizer = BpeTokenizer.load(dir)
            loadedModelId = modelId
            AppLogger.logUserAction(TAG, "模型加载成功: $modelId, 输入=${session?.inputNames}, 输出=${session?.outputNames}")
            true
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "模型加载失败: ${e.message}", e)
            false
        }
    }

    /** 生成文本（自回归）。需先 loadModel。在 IO 线程调用。 */
    fun generate(
        prompt: String,
        maxTokens: Int = 128,
        temperature: Float = 0.7f,
        topK: Int = 40,
        onToken: ((String) -> Unit)? = null
    ): String {
        val sess = session ?: return ""
        val tok = tokenizer ?: return ""
        val inputIds = tok.encode(prompt).toMutableList()
        if (inputIds.isEmpty()) return ""
        val generated = StringBuilder()
        try {
            val inputName = sess.inputNames.firstOrNull() ?: "input_ids"
            val outputName = sess.outputNames.firstOrNull() ?: "logits"
            for (step in 0 until maxTokens) {
                val e = env ?: break
                // 用 long[][] 直接创建 [1, seqLen] 张量（ONNX Runtime 2D 数组重载）
                val idsLong = LongArray(inputIds.size) { inputIds[it].toLong() }
                val tensor = OnnxTensor.createTensor(e, arrayOf(idsLong))
                val result = sess.run(mapOf(inputName to tensor))
                val outputTensor = (result.get(outputName) ?: result.get(0)) as? OnnxTensor
                val raw = outputTensor?.value
                result.close()
                tensor.close()
                // 输出形状通常为 [1, seqLen, vocabSize]，取 batch[0] 后取最后一行
                val lastLogits = when (raw) {
                    is Array<*> -> {
                        val batch = raw[0]
                        if (batch is Array<*>) {
                            (batch.lastOrNull() as? FloatArray) ?: break
                        } else (batch as? FloatArray) ?: break
                    }
                    else -> break
                }
                val nextId = sampleToken(lastLogits, temperature, topK)
                if (nextId == EOS_TOKEN_ID || nextId < 0) break
                inputIds.add(nextId)
                val piece = tok.decode(intArrayOf(nextId))
                generated.append(piece)
                onToken?.invoke(piece)
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "推理异常: ${e.message}", e)
        }
        return generated.toString().trim()
    }

    /** top-k + temperature 采样 */
    private fun sampleToken(logits: FloatArray, temperature: Float, topK: Int): Int {
        val t = if (temperature <= 0f) 0.01f else temperature
        // top-k
        val indexed = logits.mapIndexed { i, v -> i to v }.sortedByDescending { it.second }.take(topK.coerceAtLeast(1))
        val values = indexed.map { it.second / t }
        val maxVal = values.maxOrNull() ?: 0f
        val exps = values.map { exp(it - maxVal) }
        val sum = exps.sum()
        if (sum <= 0f) return indexed.first().first
        var r = Math.random() * sum
        for (i in exps.indices) {
            r -= exps[i]
            if (r <= 0) return indexed[i].first
        }
        return indexed.last().first
    }

    /** 多轮对话：组装 prompt 后生成 */
    fun chat(
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String,
        maxTokens: Int = 128,
        temperature: Float = 0.7f,
        onToken: ((String) -> Unit)? = null
    ): String {
        val sb = StringBuilder()
        if (systemPrompt.isNotBlank()) sb.appendLine(systemPrompt).appendLine()
        for ((u, a) in history) {
            sb.appendLine("用户: $u")
            sb.appendLine("助手: $a")
        }
        sb.appendLine("用户: $userMessage")
        sb.append("助手: ")
        return generate(sb.toString(), maxTokens, temperature, onToken = onToken)
    }

    /** 释放模型资源 */
    fun release() {
        runCatching { session?.close() }
        session = null
        tokenizer = null
        loadedModelId = null
    }

    /** 删除已下载的模型文件 */
    fun deleteModel(context: Context, modelId: String) {
        if (loadedModelId == modelId) release()
        modelDir(context, modelId).deleteRecursively()
    }
}
