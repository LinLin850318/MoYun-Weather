package com.moyun.weather.dlam.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * AI 模型配置。
 *
 * 模型分两类：
 *  - LOCAL：ONNX 模型，存放于 Gitee 仓库 MoYun-AI-Models，按 5MB 分卷上传，应用端下载后自动合并
 *  - CLOUD：大模型（MoE/稠密/多模态），通过 OpenAI 兼容 API 调用，用户需配置 API 地址和 Key
 *
 * 完整模型清单（含 50+ 云端大模型）统一存放在 Gitee MoYun-AI-Models/models.json，
 * 应用启动时从 Gitee 动态拉取，失败时回退到内置 PRESETS（仅本地模型兜底）。
 * 后续新增/修改模型只需更新 Gitee models.json，无需更新 APK。
 */
data class AiModel(
    val id: String,
    val name: String,
    val desc: String,
    /** 模型类型：local=本地ONNX推理, cloud=云端API */
    val type: ModelType = ModelType.LOCAL,
    /** ONNX 模型文件基础 URL（不含 .partNN 后缀）；chunkCount>0 时分卷下载 */
    val modelUrl: String = "",
    /** 分卷数量（0 表示单文件直接下载） */
    val chunkCount: Int = 0,
    /** tokenizer.json 直链 */
    val tokenizerUrl: String? = null,
    /** vocab.json 直链（GPT-2 格式，与 mergesUrl 配合） */
    val vocabUrl: String? = null,
    /** merges.txt 直链（GPT-2 格式） */
    val mergesUrl: String? = null,
    /** 估算大小（MB），用于下载提示 */
    val sizeMb: Int = 0,
    /** 上下文长度 */
    val contextLength: Int = 512,
    /** 云端模型默认 API 地址（OpenAI 兼容），用户可覆盖 */
    val apiBaseUrl: String = "",
    /** 云端模型在 API 中的 model 名称 */
    val apiModel: String = "",
    /** 模型分类标签 */
    val category: String = ""
) {
    enum class ModelType { LOCAL, CLOUD }

    /** 获取分卷 URL 列表 */
    fun chunkUrls(): List<String> {
        if (chunkCount <= 0) return listOf(modelUrl)
        return (0 until chunkCount).map { i ->
            "$modelUrl.part${String.format("%02d", i)}"
        }
    }

    companion object {
        private const val GITEE_RAW = "https://gitee.com/Xie-2010/MoYun-AI-Models/raw/master"

        /**
         * 内置离线兜底模型列表（仅本地可运行模型 + 自定义）。
         * 完整模型清单（含 50+ 云端大模型）从 Gitee models.json 动态加载。
         */
        val PRESETS = listOf(
            AiModel(
                id = "qwen1.5-0.5b",
                name = "Qwen1.5-0.5B-Chat",
                desc = "通义千问超小指令模型，中英文对话，INT8 量化 ONNX，本地运行",
                type = ModelType.LOCAL,
                modelUrl = "$GITEE_RAW/qwen1.5-0.5b/model_int8.onnx",
                chunkCount = 92,
                tokenizerUrl = "$GITEE_RAW/qwen1.5-0.5b/tokenizer.json",
                sizeMb = 460,
                contextLength = 512,
                category = "本地模型"
            ),
            AiModel(
                id = "gpt2",
                name = "GPT-2 (英文)",
                desc = "OpenAI GPT-2 小模型，英文文本生成，INT8 量化 ONNX，本地运行",
                type = ModelType.LOCAL,
                modelUrl = "$GITEE_RAW/gpt2/model_int8.onnx",
                chunkCount = 54,
                tokenizerUrl = "$GITEE_RAW/gpt2/tokenizer.json",
                sizeMb = 268,
                contextLength = 512,
                category = "本地模型"
            ),
            AiModel(
                id = "custom",
                name = "自定义模型",
                desc = "自行填写 ONNX 模型地址或 OpenAI 兼容 API 地址",
                type = ModelType.LOCAL,
                sizeMb = 0,
                contextLength = 512,
                category = "自定义"
            )
        )

        fun byId(id: String): AiModel? = PRESETS.firstOrNull { it.id == id }

        /** 按分类分组 */
        fun grouped(): Map<String, List<AiModel>> = PRESETS.groupBy { it.category }

        // ==================== 从 Gitee 动态加载模型清单 ====================

        private const val MODELS_JSON_URL =
            "https://gitee.com/Xie-2010/MoYun-AI-Models-v2/raw/master/models.json"

        private val jsonClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        /** 从 Gitee models.json 加载模型清单，失败时返回 null（调用方回退到 PRESETS） */
        suspend fun loadFromGitee(): List<AiModel>? = withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder().url(MODELS_JSON_URL)
                    .header("User-Agent", "MoYunWeather-AILoader/1.0")
                    .build()
                jsonClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val body = resp.body?.string() ?: return@withContext null
                    val json = JSONObject(body)
                    val arr = json.optJSONArray("models") ?: return@withContext null
                    val list = ArrayList<AiModel>(arr.length())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val type = if (o.optString("type") == "cloud") ModelType.CLOUD else ModelType.LOCAL
                        list.add(
                            AiModel(
                                id = o.getString("id"),
                                name = o.getString("name"),
                                desc = o.optString("desc", ""),
                                type = type,
                                modelUrl = o.optString("modelUrl", ""),
                                chunkCount = o.optInt("chunkCount", 0),
                                tokenizerUrl = o.optString("tokenizerUrl", null).ifBlank { null },
                                vocabUrl = o.optString("vocabUrl", null).ifBlank { null },
                                mergesUrl = o.optString("mergesUrl", null).ifBlank { null },
                                sizeMb = o.optInt("sizeMb", 0),
                                contextLength = o.optInt("contextLength", 512),
                                apiBaseUrl = o.optString("apiBaseUrl", ""),
                                apiModel = o.optString("apiModel", ""),
                                category = o.optString("category", "其他")
                            )
                        )
                    }
                    list
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
