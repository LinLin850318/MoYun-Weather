package com.moyun.weather.dlam.data.provider

import org.json.JSONArray
import org.json.JSONObject

internal fun JSONObject?.obj(vararg keys: String): JSONObject? {
    var cur = this
    for (k in keys) {
        cur = cur?.optJSONObject(k)
        if (cur == null) return null
    }
    return cur
}

internal fun JSONObject?.d(key: String): Double? =
    this?.opt(key)?.let {
        when (it) {
            is Number -> it.toDouble()
            // 兼容 "12"、"12.5"，也兼容带单位的 "12℃"/"12°C"/"45%"：提取首个数字
            is String -> it.toDoubleOrNull()
                ?: Regex("-?\\d+(?:\\.\\d+)?").find(it)?.value?.toDoubleOrNull()
            else -> null
        }
    }

internal fun JSONObject?.i(key: String): Int? = d(key)?.let { Math.round(it).toInt() }

internal fun JSONObject?.s(key: String): String? = this?.optString(key)?.ifBlank { null }

internal fun JSONArray?.forEachObj(block: (JSONObject) -> Unit) {
    if (this == null) return
    for (idx in 0 until length()) {
        val o = optJSONObject(idx) ?: continue
        block(o)
    }
}

internal fun JSONArray?.doubleList(): List<Double> {
    if (this == null) return emptyList()
    val out = ArrayList<Double>(length())
    for (idx in 0 until length()) {
        when (val v = opt(idx)) {
            is Number -> out.add(v.toDouble())
            is String -> v.toDoubleOrNull()?.let(out::add)
        }
    }
    return out
}

/** 风向角度 → 中文方位 */
internal fun windDirFromDeg(deg: Double?): String? {
    deg ?: return null
    val dirs = arrayOf("北风", "东北风", "东风", "东南风", "南风", "西南风", "西风", "西北风")
    val idx = ((deg + 22.5) / 45.0).toInt() and 7
    return dirs[idx]
}

/** 彩云 skycon → 中文天气 */
internal fun caiyunSkyconText(skycon: String?): Pair<String, Boolean> {
    val isDay = skycon?.contains("DAY") == true
    val text = when (skycon) {
        "CLEAR_DAY", "CLEAR_NIGHT" -> "晴"
        "PARTLY_CLOUDY_DAY", "PARTLY_CLOUDY_NIGHT" -> "多云"
        "CLOUDY" -> "阴"
        "LIGHT_HAZE" -> "轻度霾"
        "MODERATE_HAZE" -> "中度霾"
        "HEAVY_HAZE" -> "重度霾"
        "FOG" -> "雾"
        "LIGHT_RAIN" -> "小雨"
        "MODERATE_RAIN" -> "中雨"
        "HEAVY_RAIN" -> "大雨"
        "STORM_RAIN" -> "暴雨"
        "THUNDER_SHOWER" -> "雷阵雨"
        "SLEET" -> "雨夹雪"
        "HAIL" -> "冰雹"
        "LIGHT_SNOW" -> "小雪"
        "MODERATE_SNOW" -> "中雪"
        "HEAVY_SNOW" -> "大雪"
        "STORM_SNOW" -> "暴雪"
        "DUST" -> "浮尘"
        "SAND" -> "沙尘"
        "WIND" -> "大风"
        else -> "多云"
    }
    return text to isDay
}
