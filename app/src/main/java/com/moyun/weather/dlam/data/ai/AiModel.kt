package com.moyun.weather.dlam.data.ai

/**
 * 本地 AI 模型配置。模型文件（.onnx + 分词器）存放于 Gitee 仓库 MoYun-AI-Models，
 * 大文件按 50MB 分卷上传，应用端下载后自动合并。
 *
 * 分词器优先使用 tokenizer.json（HuggingFace 格式，含 vocab + merges）。
 */
data class AiModel(
    val id: String,
    val name: String,
    val desc: String,
    /** ONNX 模型文件基础 URL（不含 .partNN 后缀）；chunkCount>0 时分卷下载 */
    val modelUrl: String,
    /** 分卷数量（0 表示单文件直接下载） */
    val chunkCount: Int = 0,
    /** tokenizer.json 直链 */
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
    /** 获取分卷 URL 列表 */
    fun chunkUrls(): List<String> {
        if (chunkCount <= 0) return listOf(modelUrl)
        return (0 until chunkCount).map { i ->
            "$modelUrl.part${String.format("%02d", i)}"
        }
    }

    companion object {
        private const val GITEE_RAW = "https://gitee.com/Xie-2010/MoYun-AI-Models/raw/master"

        /** 预设模型列表（Gitee MoYun-AI-Models 仓库，分卷下载） */
        val PRESETS = listOf(
            AiModel(
                id = "qwen1.5-0.5b",
                name = "Qwen1.5-0.5B-Chat",
                desc = "通义千问超小指令模型，中英文对话，INT8 量化 ONNX",
                modelUrl = "$GITEE_RAW/qwen1.5-0.5b/model_int8.onnx",
                chunkCount = 10,
                tokenizerUrl = "$GITEE_RAW/qwen1.5-0.5b/tokenizer.json",
                sizeMb = 460,
                contextLength = 512
            ),
            AiModel(
                id = "gpt2",
                name = "GPT-2 (英文)",
                desc = "OpenAI GPT-2 小模型，英文文本生成，INT8 量化 ONNX",
                modelUrl = "$GITEE_RAW/gpt2/model_int8.onnx",
                chunkCount = 6,
                tokenizerUrl = "$GITEE_RAW/gpt2/tokenizer.json",
                sizeMb = 268,
                contextLength = 512
            ),
            AiModel(
                id = "custom",
                name = "自定义模型",
                desc = "自行填写 ONNX 模型地址（需含 model.onnx + tokenizer.json）",
                modelUrl = "",
                sizeMb = 0,
                contextLength = 512
            )
        )

        fun byId(id: String): AiModel? = PRESETS.firstOrNull { it.id == id }
    }
}
