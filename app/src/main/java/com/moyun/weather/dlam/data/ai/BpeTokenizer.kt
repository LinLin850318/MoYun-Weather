package com.moyun.weather.dlam.data.ai

import com.moyun.weather.dlam.util.AppLogger
import org.json.JSONObject
import java.io.File

/**
 * GPT-2 风格字节级 BPE 分词器。
 *
 * 读取 vocab.json（token→id）与 merges.txt（分级合并对），支持中英文。
 * 对 Qwen / GPT-2 等常见 ONNX 导出模型通用；若模型使用 SentencePiece 等其它分词器，
 * 可在此扩展对应实现。
 */
class BpeTokenizer(
    private val encoder: Map<String, Int>,
    private val bpeRanks: Map<Pair<String, String>, Int>
) {
    private val decoder: Map<Int, String> = encoder.entries.associate { (k, v) -> v to k }
    private val byteEncoder: Map<Int, String> = bytesToUnicode()
    private val byteDecoder: Map<String, Int> = byteEncoder.entries.associate { (k, v) -> v to k }

    fun encode(text: String): IntArray {
        val tokens = ArrayList<Int>()
        // 预分词：中文/日韩单字独立，英文单词+标点，数字
        val pieces = preTokenize(text)
        for (piece in pieces) {
            val byteStr = piece.toByteArray(Charsets.UTF_8).joinToString("") { byteEncoder[it.toInt() and 0xFF]!! }
            val bpeTokens = bpe(byteStr)
            for (t in bpeTokens) {
                encoder[t]?.let { tokens.add(it) }
            }
        }
        return tokens.toIntArray()
    }

    fun decode(ids: IntArray): String {
        val text = ids.joinToString("") { decoder[it] ?: "" }
        val bytes = text.map { (byteDecoder[it.toString()] ?: 0).toByte() }.toByteArray()
        return String(bytes, Charsets.UTF_8)
    }

    /** 简化预分词：CJK 单字、连续英文/数字、标点各自成段 */
    private fun preTokenize(text: String): List<String> {
        val result = ArrayList<String>()
        val sb = StringBuilder()
        for (ch in text) {
            when {
                isCjk(ch) -> {
                    if (sb.isNotEmpty()) { result.add(sb.toString()); sb.clear() }
                    result.add(ch.toString())
                }
                ch.isLetterOrDigit() -> sb.append(ch)
                ch.isWhitespace() -> {
                    if (sb.isNotEmpty()) { result.add(sb.toString()); sb.clear() }
                    // 保留空格（GPT-2 风格把前导空格并入 token）
                    if (result.isEmpty() || result.last() != " ") result.add(" ")
                }
                else -> {
                    if (sb.isNotEmpty()) { result.add(sb.toString()); sb.clear() }
                    result.add(ch.toString())
                }
            }
        }
        if (sb.isNotEmpty()) result.add(sb.toString())
        return result
    }

    private fun isCjk(ch: Char): Boolean {
        val c = ch.code
        return c in 0x4E00..0x9FFF || c in 0x3400..0x4DBF ||
                c in 0x3040..0x30FF || c in 0xAC00..0xD7AF ||
                c in 0xF900..0xFAFF
    }

    private fun bpe(token: String): List<String> {
        var word = token.toList().map { it.toString() }.toMutableList()
        if (word.size <= 1) return word
        while (true) {
            var bestRank = Int.MAX_VALUE
            var bestPair: Pair<String, String>? = null
            for (i in 0 until word.size - 1) {
                val pair = word[i] to word[i + 1]
                val rank = bpeRanks[pair] ?: continue
                if (rank < bestRank) { bestRank = rank; bestPair = pair }
            }
            if (bestPair == null) break
            val merged = bestPair.first + bestPair.second
            val newWord = ArrayList<String>()
            var i = 0
            while (i < word.size) {
                if (i < word.size - 1 && word[i] == bestPair.first && word[i + 1] == bestPair.second) {
                    newWord.add(merged); i += 2
                } else {
                    newWord.add(word[i]); i++
                }
            }
            word = newWord
            if (word.size <= 1) break
        }
        return word
    }

    companion object {
        /** 从模型目录加载分词器：优先 tokenizer.json，回退 vocab.json+merges.txt */
        fun load(modelDir: File): BpeTokenizer? {
            val tokFile = File(modelDir, "tokenizer.json")
            if (tokFile.exists()) {
                runCatching { return loadFromTokenizerJson(tokFile) }
                    .onFailure { AppLogger.logErrorWithStack("BpeTokenizer", "tokenizer.json 解析失败: ${it.message}", it) }
            }
            val vocabFile = File(modelDir, "vocab.json")
            val mergesFile = File(modelDir, "merges.txt")
            if (!vocabFile.exists() || !mergesFile.exists()) return null
            val vocab = JSONObject(vocabFile.readText(Charsets.UTF_8))
            val encoder = HashMap<String, Int>()
            for (key in vocab.keys()) encoder[key] = vocab.getInt(key)
            val ranks = HashMap<Pair<String, String>, Int>()
            var rank = 0
            mergesFile.forEachLine { line ->
                if (line.isBlank() || line.startsWith("#")) return@forEachLine
                val parts = line.split(Regex("\\s+"))
                if (parts.size >= 2) ranks[parts[0] to parts[1]] = rank++
            }
            return BpeTokenizer(encoder, ranks)
        }

        /**
         * 从 HuggingFace tokenizer.json 加载（model.vocab + model.merges）。
         * merges 格式为 "token1 token2"，按文件顺序即 rank 顺序。
         */
        fun loadFromTokenizerJson(file: File): BpeTokenizer? {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val model = root.optJSONObject("model") ?: return null
            val vocabJson = model.optJSONObject("vocab") ?: return null
            val encoder = HashMap<String, Int>()
            for (key in vocabJson.keys()) encoder[key] = vocabJson.getInt(key)
            val ranks = HashMap<Pair<String, String>, Int>()
            val mergesArr = model.optJSONArray("merges")
            if (mergesArr != null) {
                for (i in 0 until mergesArr.length()) {
                    val line = mergesArr.getString(i)
                    val idx = line.indexOf(' ')
                    if (idx > 0) ranks[line.substring(0, idx) to line.substring(idx + 1)] = i
                }
            }
            return BpeTokenizer(encoder, ranks)
        }

        /** GPT-2 字节→可打印 Unicode 映射，避免控制字符 */
        private fun bytesToUnicode(): Map<Int, String> {
            val bs = ArrayList<Int>()
            val cs = ArrayList<Int>()
            for (b in 33..126) { bs.add(b); cs.add(b) }
            for (b in 161..172) { bs.add(b); cs.add(b) }
            for (b in 174..255) { bs.add(b); cs.add(b) }
            var n = 0
            for (b in 0..255) {
                if (b !in bs) {
                    bs.add(b); cs.add(256 + n); n++
                }
            }
            return bs.mapIndexed { i, b -> b to cs[i].toChar().toString() }.toMap()
        }
    }
}
