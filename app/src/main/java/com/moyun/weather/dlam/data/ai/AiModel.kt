package com.moyun.weather.dlam.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 本地 AI 模型配置。
 *
 * 模型分两类：
 *  - LOCAL：ONNX 模型，存放于 Gitee 仓库 MoYun-AI-Models，按 5MB 分卷上传，应用端下载后自动合并
 *  - CLOUD：大模型（MoE/稠密/多模态），通过 OpenAI 兼容 API 调用，用户需配置 API 地址和 Key
 *
 * 模型清单从 Gitee models.json 动态加载，失败时回退到内置 PRESETS。
 * 分词器优先使用 tokenizer.json（HuggingFace 格式）。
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

        /** 预设模型列表 */
        val PRESETS = listOf(
            // ==================== 本地可运行模型（ONNX） ====================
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

            // ==================== 云端大模型（API） ====================
            // --- 华为盘古 ---
            AiModel(id = "pangu2", name = "openPangu 2.0", desc = "华为盘古大模型 2.0，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://ai.cn-north-4.myhuaweicloud.com/v1", apiModel = "pangu-2.0", contextLength = 32768, category = "华为盘古"),
            // --- 百度文心 ---
            AiModel(id = "ernie45", name = "ERNIE 4.5", desc = "百度文心大模型 4.5，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://qianfan.baidubce.com/v2", apiModel = "ernie-4.5", contextLength = 128000, category = "百度文心"),
            // --- 腾讯混元 ---
            AiModel(id = "hunyuan-a13b", name = "Hunyuan-A13B", desc = "腾讯混元 A13B 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://hunyuan.tencentcloudapi.com", apiModel = "hunyuan-a13b", contextLength = 32768, category = "腾讯混元"),
            // --- 字节 Ling ---
            AiModel(id = "ling-moe", name = "Ling 系列 MoE", desc = "字节跳动 Ling 系列 MoE 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://ark.cn-beijing.volces.com/api/v3", apiModel = "ling-moe", contextLength = 131072, category = "字节 Ling"),
            AiModel(id = "ling-3-flash-vl", name = "Ling-3.0-flash-VL", desc = "字节 Ling-3.0-flash 多模态模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://ark.cn-beijing.volces.com/api/v3", apiModel = "ling-3.0-flash-vl", contextLength = 131072, category = "字节 Ling"),
            // --- 月之暗面 Kimi ---
            AiModel(id = "kimi-k2", name = "Kimi K2", desc = "月之暗面 Kimi K2 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.moonshot.cn/v1", apiModel = "kimi-k2", contextLength = 262144, category = "Kimi"),
            AiModel(id = "kimi-k2-code", name = "Kimi K2.Code", desc = "月之暗面 Kimi K2 代码专用模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.moonshot.cn/v1", apiModel = "kimi-k2-code", contextLength = 262144, category = "Kimi"),
            // --- MiniMax ---
            AiModel(id = "minimax-m3", name = "MiniMax M3", desc = "MiniMax M3 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.minimax.chat/v1", apiModel = "MiniMax-M3", contextLength = 1048576, category = "MiniMax"),
            AiModel(id = "minimax-m27", name = "MiniMax M2.7", desc = "MiniMax M2.7 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.minimax.chat/v1", apiModel = "MiniMax-M2.7", contextLength = 1048576, category = "MiniMax"),
            // --- 百川 ---
            AiModel(id = "baichuan2-7b", name = "Baichuan2 7B", desc = "百川智能 Baichuan2 7B，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.baichuan-ai.com/v1", apiModel = "Baichuan2-7B-Chat", contextLength = 32768, category = "百川"),
            AiModel(id = "baichuan2-13b", name = "Baichuan2 13B", desc = "百川智能 Baichuan2 13B，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.baichuan-ai.com/v1", apiModel = "Baichuan2-13B-Chat", contextLength = 32768, category = "百川"),
            AiModel(id = "baichuan3", name = "Baichuan3", desc = "百川智能 Baichuan3 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.baichuan-ai.com/v1", apiModel = "Baichuan3", contextLength = 32768, category = "百川"),
            // --- 零一万物 Yi ---
            AiModel(id = "yi-6b", name = "Yi-6B", desc = "零一万物 Yi-6B，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.lingyiwanwu.com/v1", apiModel = "yi-6b", contextLength = 4096, category = "Yi"),
            AiModel(id = "yi-9b", name = "Yi-9B", desc = "零一万物 Yi-9B，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.lingyiwanwu.com/v1", apiModel = "yi-9b", contextLength = 16384, category = "Yi"),
            AiModel(id = "yi-34b", name = "Yi-34B", desc = "零一万物 Yi-34B，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.lingyiwanwu.com/v1", apiModel = "yi-34b", contextLength = 32768, category = "Yi"),
            AiModel(id = "yi-1.5-34b", name = "Yi-1.5-34B", desc = "零一万物 Yi-1.5-34B，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.lingyiwanwu.com/v1", apiModel = "yi-1.5-34b", contextLength = 32768, category = "Yi"),
            AiModel(id = "yi-vl", name = "Yi-VL 多模态", desc = "零一万物 Yi-VL 视觉语言多模态，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.lingyiwanwu.com/v1", apiModel = "yi-vl", contextLength = 16384, category = "Yi"),
            // --- 书生 InternLM ---
            AiModel(id = "internlm-1.8b", name = "InternLM 1.8B", desc = "上海AI实验室 InternLM 1.8B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://internlm-chat.intern-ai.org.cn/api/v1", apiModel = "internlm-1.8b", contextLength = 8192, category = "InternLM"),
            AiModel(id = "internlm-7b", name = "InternLM 7B", desc = "上海AI实验室 InternLM 7B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://internlm-chat.intern-ai.org.cn/api/v1", apiModel = "internlm-7b", contextLength = 8192, category = "InternLM"),
            AiModel(id = "internlm-20b", name = "InternLM 20B", desc = "上海AI实验室 InternLM 20B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://internlm-chat.intern-ai.org.cn/api/v1", apiModel = "internlm-20b", contextLength = 16384, category = "InternLM"),
            AiModel(id = "internlm3-8b", name = "InternLM3 8B", desc = "上海AI实验室 InternLM3 8B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://internlm-chat.intern-ai.org.cn/api/v1", apiModel = "internlm3-8b", contextLength = 32768, category = "InternLM"),
            AiModel(id = "internvl", name = "InternVL 多模态", desc = "上海AI实验室 InternVL 视觉语言多模态，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://internlm-chat.intern-ai.org.cn/api/v1", apiModel = "internvl", contextLength = 32768, category = "InternLM"),
            // --- 智谱 GLM ---
            AiModel(id = "chatglm2", name = "ChatGLM2", desc = "智谱 ChatGLM2，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "chatglm2", contextLength = 32768, category = "智谱 GLM"),
            AiModel(id = "chatglm3", name = "ChatGLM3", desc = "智谱 ChatGLM3，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "chatglm3", contextLength = 32768, category = "智谱 GLM"),
            AiModel(id = "glm4-9b", name = "GLM-4 9B", desc = "智谱 GLM-4 9B 小模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "glm-4-9b", contextLength = 128000, category = "智谱 GLM"),
            AiModel(id = "glm4-32b", name = "GLM-4 32B", desc = "智谱 GLM-4 32B 模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "glm-4-32b", contextLength = 128000, category = "智谱 GLM"),
            AiModel(id = "glm-4.6", name = "GLM-4.6", desc = "智谱 GLM-4.6 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "glm-4.6", contextLength = 200000, category = "智谱 GLM"),
            AiModel(id = "glm-4.7", name = "GLM-4.7", desc = "智谱 GLM-4.7 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "glm-4.7", contextLength = 200000, category = "智谱 GLM"),
            AiModel(id = "glm-5", name = "GLM-5", desc = "智谱 GLM-5 MoE 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "glm-5", contextLength = 200000, category = "智谱 GLM"),
            AiModel(id = "glm-5.1", name = "GLM-5.1", desc = "智谱 GLM-5.1 MoE 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "glm-5.1", contextLength = 200000, category = "智谱 GLM"),
            AiModel(id = "glm-5.2", name = "GLM-5.2 (744B/40B激活)", desc = "智谱 GLM-5.2 MoE 大模型（744B总参/40B激活，1M上下文，MIT），云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://open.bigmodel.cn/api/paas/v4", apiModel = "glm-5.2", contextLength = 1048576, category = "智谱 GLM"),
            // --- DeepSeek ---
            AiModel(id = "deepseek-7b", name = "DeepSeek-LLM 7B", desc = "深度求索 DeepSeek-LLM 7B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.deepseek.com/v1", apiModel = "deepseek-7b", contextLength = 32768, category = "DeepSeek"),
            AiModel(id = "deepseek-67b", name = "DeepSeek-LLM 67B", desc = "深度求索 DeepSeek-LLM 67B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.deepseek.com/v1", apiModel = "deepseek-67b", contextLength = 32768, category = "DeepSeek"),
            AiModel(id = "deepseek-v2", name = "DeepSeek-V2", desc = "深度求索 DeepSeek-V2 MoE 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.deepseek.com/v1", apiModel = "deepseek-v2", contextLength = 128000, category = "DeepSeek"),
            AiModel(id = "deepseek-v3", name = "DeepSeek-V3", desc = "深度求索 DeepSeek-V3 MoE 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.deepseek.com/v1", apiModel = "deepseek-v3", contextLength = 128000, category = "DeepSeek"),
            AiModel(id = "deepseek-r1", name = "DeepSeek-R1 推理", desc = "深度求索 DeepSeek-R1 推理系列模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.deepseek.com/v1", apiModel = "deepseek-r1", contextLength = 128000, category = "DeepSeek"),
            AiModel(id = "deepseek-coder", name = "DeepSeek-Coder", desc = "深度求索 DeepSeek-Coder 代码专用模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.deepseek.com/v1", apiModel = "deepseek-coder", contextLength = 128000, category = "DeepSeek"),
            AiModel(id = "deepseek-vl", name = "DeepSeek-VL 多模态", desc = "深度求索 DeepSeek-VL 视觉语言多模态，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://api.deepseek.com/v1", apiModel = "deepseek-vl", contextLength = 32768, category = "DeepSeek"),
            // --- 通义千问 Qwen 全系 ---
            AiModel(id = "qwen3-235b", name = "Qwen3-235B-A22B (MoE)", desc = "阿里通义 Qwen3-235B-A22B MoE 大模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-235b-a22b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3.6-35b", name = "Qwen3.6-35B-A3B", desc = "阿里通义 Qwen3.6-35B-A3B MoE 模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3.6-35b-a3b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3.6-27b", name = "Qwen3.6-27B", desc = "阿里通义 Qwen3.6-27B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3.6-27b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen-vl", name = "Qwen-VL 多模态", desc = "阿里通义 Qwen-VL 视觉语言多模态，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen-vl-max", contextLength = 32768, category = "通义千问"),
            AiModel(id = "qwen3-vl", name = "Qwen3 多模态版", desc = "阿里通义 Qwen3 多模态版本，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-vl", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen2.5-72b", name = "Qwen2.5-72B", desc = "阿里通义 Qwen2.5-72B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen2.5-72b-instruct", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen2.5-32b", name = "Qwen2.5-32B", desc = "阿里通义 Qwen2.5-32B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen2.5-32b-instruct", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen2.5-14b", name = "Qwen2.5-14B", desc = "阿里通义 Qwen2.5-14B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen2.5-14b-instruct", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen2.5-7b", name = "Qwen2.5-7B", desc = "阿里通义 Qwen2.5-7B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen2.5-7b-instruct", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3-32b", name = "Qwen3-32B", desc = "阿里通义 Qwen3-32B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-32b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3-14b", name = "Qwen3-14B", desc = "阿里通义 Qwen3-14B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-14b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3-8b", name = "Qwen3-8B", desc = "阿里通义 Qwen3-8B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-8b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3-4b", name = "Qwen3-4B", desc = "阿里通义 Qwen3-4B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-4b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3-1.7b", name = "Qwen3-1.7B", desc = "阿里通义 Qwen3-1.7B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-1.7b", contextLength = 131072, category = "通义千问"),
            AiModel(id = "qwen3-0.6b", name = "Qwen3-0.6B", desc = "阿里通义 Qwen3-0.6B 稠密模型，云端 API", type = ModelType.CLOUD, apiBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1", apiModel = "qwen3-0.6b", contextLength = 131072, category = "通义千问"),

            // ==================== 自定义 ====================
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
            "https://gitee.com/Xie-2010/MoYun-AI-Models/raw/master/models.json"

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
