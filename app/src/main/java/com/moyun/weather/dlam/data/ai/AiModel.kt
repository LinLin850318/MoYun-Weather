package com.moyun.weather.dlam.data.ai

/**
 * 本地 AI 模型配置。模型文件（.onnx + 分词器）从 HuggingFace / 魔搭等开源库下载，
 * 不打包进 APK，首次使用时按需下载到应用私有目录。
 *
 * 分词器优先使用 tokenizer.json（HuggingFace 格式，含 vocab + merges），
 * 若不存在则回退到 vocab.json + merges.txt（GPT-2 格式）。
 */
data class AiModel(
    val id: String,
    val name: String,
    val desc: String,
    /** ONNX 模型文件直链（含文件名） */
    val modelUrl: String,
    /** tokenizer.json 直链（HuggingFace 格式，优先） */
    val tokenizerUrl: String? = null,
    /** vocab.json 直链（GPT-2 格式，与 mergesUrl 配合） */
    val vocabUrl: String? = null,
    /** merges.txt 直链（GPT-2 格式） */
    val mergesUrl: String? = null,
    /** 估算大小（MB），用于下载提示 */
    val sizeMb: Int,
    /** 上下文长度 */
    val contextLength: Int = 512
) {
    companion object {
        /** 预设模型列表（HuggingFace(hf-mirror 镜像) Xenova ONNX 导出，可直接下载推理） */
        val PRESETS = listOf(
            AiModel(
                id = "qwen2.5-0.5b",
                name = "Qwen2.5-0.5B-Instruct",
                desc = "通义千问超小指令模型，中英文对话，量化 ONNX 约 350MB",
                modelUrl = "https://hf-mirror.com/Xenova/Qwen2.5-0.5B-Instruct/resolve/main/onnx/model_quantized.onnx",
                tokenizerUrl = "https://hf-mirror.com/Xenova/Qwen2.5-0.5B-Instruct/resolve/main/tokenizer.json",
                sizeMb = 350,
                contextLength = 512
            ),
            AiModel(
                id = "gpt2",
                name = "GPT-2 (英文)",
                desc = "OpenAI GPT-2 小模型，英文文本生成，ONNX 约 500MB",
                modelUrl = "https://hf-mirror.com/Xenova/gpt2/resolve/main/onnx/model.onnx",
                tokenizerUrl = "https://hf-mirror.com/Xenova/gpt2/resolve/main/tokenizer.json",
                sizeMb = 500,
                contextLength = 512
            ),
            AiModel(
                id = "custom",
                name = "自定义模型",
                desc = "自行填写 HuggingFace / 魔搭等 ONNX 模型地址（需含 model.onnx + tokenizer.json）",
                modelUrl = "",
                sizeMb = 0,
                contextLength = 512
            )
        )

        fun byId(id: String): AiModel? = PRESETS.firstOrNull { it.id == id }
    }
}
