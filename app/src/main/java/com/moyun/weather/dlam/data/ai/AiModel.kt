package com.moyun.weather.dlam.data.ai

/**
 * 本地 AI 模型配置。模型文件（.onnx + 分词器）从魔搭 ModelScope 等开源库下载，
 * 不打包进 APK，首次使用时按需下载到应用私有目录。
 */
data class AiModel(
    val id: String,
    val name: String,
    val desc: String,
    /** 模型文件基础地址，引擎会拼接 /model.onnx、/vocab.json、/merges.txt */
    val baseUrl: String,
    /** 估算大小（MB），用于下载提示 */
    val sizeMb: Int,
    /** 上下文长度 */
    val contextLength: Int = 512,
    /** 输入张量名（多数导出模型为 input_ids） */
    val inputName: String = "input_ids",
    /** 输出张量名（多数导出模型为 logits 或 output） */
    val outputName: String = "logits"
) {
    val modelUrl: String get() = "$baseUrl/model.onnx"
    val vocabUrl: String get() = "$baseUrl/vocab.json"
    val mergesUrl: String get() = "$baseUrl/merges.txt"

    companion object {
        /** 预设模型列表（魔搭 ModelScope 开源库） */
        val PRESETS = listOf(
            AiModel(
                id = "qwen2.5-0.5b",
                name = "Qwen2.5-0.5B-Instruct",
                desc = "通义千问超小指令模型，中英文对话，约 350MB（ONNX）",
                baseUrl = "https://modelscope.cn/models/Qwen/Qwen2.5-0.5B-Instruct/resolve/master",
                sizeMb = 350,
                contextLength = 512
            ),
            AiModel(
                id = "gpt2",
                name = "GPT-2 (英文)",
                desc = "OpenAI GPT-2 小模型，英文文本生成，约 500MB（ONNX）",
                baseUrl = "https://modelscope.cn/models/AI-ModelScope/gpt2/resolve/master",
                sizeMb = 500,
                contextLength = 512
            ),
            AiModel(
                id = "custom",
                name = "自定义模型",
                desc = "自行填写魔搭 / HuggingFace 等 ONNX 模型地址",
                baseUrl = "",
                sizeMb = 0,
                contextLength = 512
            )
        )

        fun byId(id: String): AiModel? = PRESETS.firstOrNull { it.id == id }
    }
}
