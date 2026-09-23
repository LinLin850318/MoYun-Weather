package com.moyun.weather.dlam.data.ai

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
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
    // 注意：不同模型 EOS token 不同，硬编码 2 会导致部分模型首个 token 即为 2 时立即中断
    // 改为按模型配置 + 最少生成 token 数双重保护
    private const val MIN_TOKENS_BEFORE_EOS = 3
    /** 当前加载模型的 EOS token id，从模型配置或分词器读取 */
    private var currentEosId: Int = -1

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

    /** 检查模型文件是否已下载完整（model.onnx + 分词器），并校验 ONNX 文件头 */
    fun isModelReady(context: Context, modelId: String): Boolean {
        val dir = modelDir(context, modelId)
        val modelFile = File(dir, "model.onnx")
        val hasModel = modelFile.exists() && modelFile.length() > 1024 && isValidOnnx(modelFile)
        if (modelFile.exists() && !isValidOnnx(modelFile)) {
            // 文件存在但不是有效 ONNX（可能是之前下载的 HTML 错误页），删除以便重新下载
            AppLogger.warn(TAG, "模型文件无效，删除待重新下载: ${modelFile.absolutePath}")
            modelFile.delete()
            return false
        }
        val hasTokenizer = File(dir, "tokenizer.json").exists() ||
                (File(dir, "vocab.json").exists() && File(dir, "merges.txt").exists())
        return hasModel && hasTokenizer
    }

    /** 校验文件是否为有效 ONNX（protobuf 格式，首字节应为 0x08 即 field1 varint） */
    private fun isValidOnnx(file: File): Boolean {
        return try {
            file.inputStream().use { input ->
                val first = input.read()
                // ONNX 是 protobuf 序列化，第一个字节通常是 0x08（field_number=1, wire_type=0 varint）
                // 部分模型可能以 0x0a 开头（field_number=1, wire_type=2 length-delimited），都接受
                first == 0x08 || first == 0x0a
            }
        } catch (_: Exception) { false }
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
        // 重试 3 次，应对 DNS 解析失败 / 网络波动 / Gitee 重定向偶发失败
        var lastResult: DownloadResult? = null
        for (attempt in 1..3) {
            if (attempt > 1) {
                AppLogger.warn(TAG, "下载重试 $attempt/3: $url")
                Thread.sleep(1500L * attempt)
            }
            val result = try {
                val req = Request.Builder().url(url)
                    .header("User-Agent", "MoYunWeather-AILoader/1.0")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val body = runCatching { resp.body?.string()?.take(200) }.getOrNull() ?: ""
                        DownloadResult(false, resp.code,
                            "${resp.message ?: ""} ${if (body.isNotBlank()) "body=$body" else ""}")
                    } else {
                        val body = resp.body ?: return@use DownloadResult(false, resp.code, "空响应体")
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
                }
            } catch (e: Exception) {
                DownloadResult(false, -1, "${e.message ?: e.javaClass.simpleName} (尝试$attempt)")
            }
            if (result.success) return result
            lastResult = result
            // 403/404 不重试（权限/不存在问题重试无用）
            if (result.httpCode == 403 || result.httpCode == 404) break
        }
        return lastResult ?: DownloadResult(false, -1, "未知错误")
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
            currentEosId = detectEosToken(dir, modelId)
            AppLogger.logUserAction(TAG, "模型加载成功: $modelId, EOS=$currentEosId, 输入=${session?.inputNames}, 输出=${session?.outputNames}")
            true
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "模型加载失败: ${e.message}", e)
            // Protobuf 解析失败说明模型文件损坏（可能是下载的HTML错误页），删除以便重新下载
            if (e.message?.contains("ORT_INVALID_PROTOBUF", ignoreCase = true) == true ||
                e.message?.contains("Protobuf parsing failed", ignoreCase = true) == true) {
                val modelFile = File(modelDir(context, modelId), "model.onnx")
                if (modelFile.exists()) {
                    AppLogger.warn(TAG, "模型文件损坏，删除待重新下载: ${modelFile.name}")
                    modelFile.delete()
                }
            }
            session = null
            loadedModelId = null
            false
        }
    }

    /** 检测模型的 EOS token id：优先读 config.json，其次读 tokenizer.json 的 added_tokens，最后按模型名推断 */
    private fun detectEosToken(dir: File, modelId: String): Int {
        // 1. 读 config.json
        val configFile = File(dir, "config.json")
        if (configFile.exists()) {
            try {
                val json = org.json.JSONObject(configFile.readText())
                val eos = json.optString("eos_token_id", "")
                if (eos.isNotEmpty()) return eos.toIntOrNull() ?: -1
            } catch (_: Exception) {}
        }
        // 2. 读 tokenizer.json 的 added_tokens
        val tokFile = File(dir, "tokenizer.json")
        if (tokFile.exists()) {
            try {
                val json = org.json.JSONObject(tokFile.readText())
                val added = json.optJSONArray("added_tokens")
                if (added != null) {
                    for (i in 0 until added.length()) {
                        val t = added.getJSONObject(i)
                        val content = t.optString("content", "")
                        if (content.contains("endoftext") || content.contains("im_end") ||
                            content.contains("eos") || content.contains("</s>")) {
                            val id = t.optInt("id", -1)
                            if (id > 0) return id
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        // 3. 按模型名推断
        return when {
            modelId.contains("gpt2", ignoreCase = true) -> 50256
            modelId.contains("qwen", ignoreCase = true) -> 151643
            modelId.contains("llama", ignoreCase = true) -> 2
            modelId.contains("phi", ignoreCase = true) -> 2
            modelId.contains("gemma", ignoreCase = true) -> 1
            modelId.contains("mistral", ignoreCase = true) -> 2
            modelId.contains("tinyllama", ignoreCase = true) -> 2
            else -> -1 // -1 表示使用通用 EOS 列表检测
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
        // 预检测模型输入：除 input_ids 外，可能需要 attention_mask、position_ids、past_key_values.* 等
        val allInputNames = sess.inputNames.toList()
        val hasAttentionMask = allInputNames.any { it.contains("attention_mask", ignoreCase = true) }
        val hasPositionIds = allInputNames.any { it.contains("position_ids", ignoreCase = true) }
        val pastKVNames = allInputNames.filter { it.contains("past_key_values", ignoreCase = true) }
        // 找 logits 输出名（可能叫 logits / last_hidden_state / 第一个输出）
        val logitsOutputName = sess.outputNames.firstOrNull { it.contains("logits", ignoreCase = true) }
            ?: sess.outputNames.firstOrNull()
        try {
            for (step in 0 until maxTokens) {
                val e = env ?: break
                val seqLen = inputIds.size
                // 构建所有输入张量
                val feed = HashMap<String, OnnxTensor>(allInputNames.size + 2)
                // input_ids: [1, seqLen] long
                val idsLong = LongArray(seqLen) { inputIds[it].toLong() }
                feed[allInputNames.firstOrNull { it == "input_ids" } ?: allInputNames.first()] =
                    OnnxTensor.createTensor(e, arrayOf(idsLong))
                // attention_mask: [1, seqLen] long (全1)
                if (hasAttentionMask) {
                    val maskName = allInputNames.first { it.contains("attention_mask", ignoreCase = true) }
                    val maskLong = LongArray(seqLen) { 1L }
                    feed[maskName] = OnnxTensor.createTensor(e, arrayOf(maskLong))
                }
                // position_ids: [1, seqLen] long ([0,1,2,...,seqLen-1])
                if (hasPositionIds) {
                    val posName = allInputNames.first { it.contains("position_ids", ignoreCase = true) }
                    val posLong = LongArray(seqLen) { it.toLong() }
                    feed[posName] = OnnxTensor.createTensor(e, arrayOf(posLong))
                }
                // past_key_values.*: 空浮点张量 [1, 1, 0, 1]（无历史KV缓存）
                // 注意：不能用 Array(0) 创建（ONNX Runtime 不允许零维度数组），
                // 必须用 createTensor(env, FloatBuffer, shape) 指定空缓冲区+形状
                val emptyKvShape = longArrayOf(1L, 1L, 0L, 1L)
                val emptyKvBuffer = java.nio.FloatBuffer.allocate(0)
                for (kvName in pastKVNames) {
                    feed[kvName] = OnnxTensor.createTensor(e, emptyKvBuffer, emptyKvShape)
                }
                val result = sess.run(feed)
                val outputTensor = (if (logitsOutputName != null) result.get(logitsOutputName) else null)
                    ?: result.iterator().next().value
                val raw = (outputTensor as OnnxTensor).value
                // 关闭所有输入张量
                feed.values.forEach { it.close() }
                result.close()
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
                if (nextId < 0) break
                // EOS 检查：至少生成 MIN_TOKENS_BEFORE_EOS 个 token 后才响应 EOS
                val isEos = (currentEosId > 0 && nextId == currentEosId) ||
                        (currentEosId <= 0 && (nextId == 2 || nextId == 50256 || nextId == 151643 || nextId == 151645))
                if (isEos && generated.length >= MIN_TOKENS_BEFORE_EOS) break
                if (isEos && generated.length < MIN_TOKENS_BEFORE_EOS) {
                    continue
                }
                inputIds.add(nextId)
                val piece = tok.decode(intArrayOf(nextId))
                generated.append(piece)
                onToken?.invoke(piece)
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "推理异常: ${e.message}", e)
            // Protobuf 解析失败说明模型文件损坏，删除以便重新下载
            if (e.message?.contains("ORT_INVALID_PROTOBUF", ignoreCase = true) == true ||
                e.message?.contains("Protobuf parsing failed", ignoreCase = true) == true) {
                loadedModelId?.let { mid ->
                    val modelFile = File(modelDir(MoyunApp.instance, mid), "model.onnx")
                    if (modelFile.exists()) {
                        AppLogger.warn(TAG, "模型文件损坏，删除待重新下载: ${modelFile.name}")
                        modelFile.delete()
                    }
                }
                session?.close()
                session = null
                loadedModelId = null
            }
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

    /** 云端 API 对话（OpenAI 兼容格式）。在 IO 线程调用。 */
    suspend fun chatCloud(
        model: AiModel,
        apiBaseUrl: String,
        apiKey: String,
        userMessage: String,
        history: List<Pair<String, String>> = emptyList(),
        systemPrompt: String = "",
        maxTokens: Int = 512,
        temperature: Float = 0.7f
    ): String = withContext(Dispatchers.IO) {
        try {
            val base = apiBaseUrl.trimEnd('/')
            val url = "$base/chat/completions"
            val messages = JSONArray()
            if (systemPrompt.isNotBlank()) {
                messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            for ((u, a) in history) {
                messages.put(JSONObject().put("role", "user").put("content", u))
                messages.put(JSONObject().put("role", "assistant").put("content", a))
            }
            messages.put(JSONObject().put("role", "user").put("content", userMessage))

            val body = JSONObject()
                .put("model", model.apiModel.ifBlank { model.id })
                .put("messages", messages)
                .put("max_tokens", maxTokens)
                .put("temperature", temperature.toDouble())
                .toString()

            val request = Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer $apiKey")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val respBody = resp.body?.string() ?: ""
                if (!resp.isSuccessful) {
                    AppLogger.logErrorWithStack(TAG, "云端API失败 HTTP=${resp.code}: $respBody", null)
                    return@withContext "API 请求失败 (HTTP ${resp.code}): ${respBody.take(200)}"
                }
                val json = JSONObject(respBody)
                val choices = json.optJSONArray("choices")
                if (choices != null && choices.length() > 0) {
                    choices.getJSONObject(0).optJSONObject("message")?.optString("content", "") ?:
                    choices.getJSONObject(0).optString("text", "")
                } else {
                    "API 返回为空: ${respBody.take(200)}"
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "云端API异常: ${e.message}", e)
            "请求异常: ${e.message}"
        }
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
