package com.moyun.weather.dlam.ui.typhoon

import com.moyun.weather.dlam.data.net.Http
import org.json.JSONObject

/** 一个台风路径点 */
data class TyphoonPoint(
    val lat: Double,
    val lng: Double,
    val grade: String,
    val wind: String,
    val pressure: String,
    val time: String,
    val forecast: Boolean
)

/** 一个台风（含实测路径与中央气象台 BABJ 预报路径） */
data class TyphoonTrack(
    val id: Long,
    val name: String,
    val points: List<TyphoonPoint>
)

/**
 * 中央气象台台风网（typhoon.nmc.cn，官方）数据。
 * JSONP：list_default 列表 + view_<id> 详情，均免鉴权。
 */
object TyphoonRepository {

    private const val BASE = "https://typhoon.nmc.cn/weatherservice/typhoon/jsons"

    fun fetchActive(): List<TyphoonTrack> {
        val listRaw = Http.get("$BASE/list_default")
        val listJson = unwrap(listRaw, "typhoon_jsons_list_default")
        val arr = listJson.optJSONArray("typhoonList") ?: return emptyList()

        val active = ArrayList<Long>()
        val names = HashMap<Long, String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONArray(i) ?: continue
            val status = o.optString(7)
            if (status == "start") {
                val id = o.optLong(0)
                active.add(id)
                val cn = o.optString(2)
                val en = o.optString(1)
                names[id] = if (cn.isNotBlank() && cn != "nameless") cn else en
            }
        }

        return active.mapNotNull { id ->
            runCatching {
                val raw = Http.get("$BASE/view_$id")
                val json = unwrap(raw, "typhoon_jsons_view_$id")
                val t = json.optJSONArray("typhoon") ?: return@runCatching null
                // 路径数组是 typhoon 中“元素为数组”的那个 JSONArray（实测位于下标 8）
                var trackArr: org.json.JSONArray? = null
                for (ti in 0 until t.length()) {
                    val cand = t.optJSONArray(ti) ?: continue
                    if (cand.length() > 0 && cand.opt(0) is org.json.JSONArray) { trackArr = cand; break }
                }
                trackArr ?: return@runCatching null
                val pts = ArrayList<TyphoonPoint>()

                // 实测路径
                for (i in 0 until trackArr.length()) {
                    val tp = trackArr.optJSONArray(i) ?: continue
                    val lon = tp.optDouble(4, Double.NaN)
                    val lat = tp.optDouble(5, Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue
                    pts.add(TyphoonPoint(
                        lat = lat, lng = lon,
                        grade = tp.optString(3),
                        wind = tp.optString(7),
                        pressure = tp.optString(6),
                        time = tp.optString(1),
                        forecast = false
                    ))
                }

                // 中央气象台(BABJ)预报路径：在最新实测点节点内扫描 JSONObject 取 BABJ
                var babj: org.json.JSONArray? = null
                for (i in (trackArr.length() - 1) downTo 0) {
                    val node = trackArr.optJSONArray(i) ?: continue
                    for (j in 0 until node.length()) {
                        val el = node.opt(j)
                        if (el is JSONObject && el.optJSONArray("BABJ") != null) {
                            babj = el.optJSONArray("BABJ"); break
                        }
                    }
                    if (babj != null) break
                }
                if (babj != null) {
                    for (i in 0 until babj.length()) {
                        val f = babj.optJSONArray(i) ?: continue
                        val lon = f.optDouble(2, Double.NaN)
                        val lat = f.optDouble(3, Double.NaN)
                        if (lat.isNaN() || lon.isNaN()) continue
                        pts.add(TyphoonPoint(
                            lat = lat, lng = lon,
                            grade = f.optString(7, f.optString(3)),
                            wind = f.optString(5),
                            pressure = f.optString(4),
                            time = f.optString(1),
                            forecast = true
                        ))
                    }
                }
                if (pts.isEmpty()) null else TyphoonTrack(id, names[id] ?: "台风", pts)
            }.getOrNull()
        }
    }

    /** 去掉 JSONP 包装，返回内部 JSON 对象 */
    private fun unwrap(body: String, callback: String): JSONObject {
        var json = body.trim()
        val start = json.indexOf('(')
        val end = json.lastIndexOf(')')
        if (start >= 0 && end > start) {
            json = json.substring(start + 1, end).trim()
        }
        // 列表接口是 callback(({...}))，详情接口是 callback({...})；
        // 逐层剥掉 JSONP 包装，直到剩下真正的 JSON 对象。
        while (json.length >= 2 && json.startsWith("(") && json.endsWith(")")) {
            json = json.substring(1, json.length - 1).trim()
        }
        return JSONObject(json)
    }
}
