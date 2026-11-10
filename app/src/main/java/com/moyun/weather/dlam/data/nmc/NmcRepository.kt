package com.moyun.weather.dlam.data.nmc

import android.util.Log
import com.moyun.weather.dlam.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 中央气象台（NMC）深度数据仓库。
 *
 * 从 www.nmc.cn 官方 REST 接口拉取结构化数据，原生展示：
 *  - 天气公报（bulletin）：全国天气趋势总结
 *  - 每日天气提示（daily）：未来三天重点提示
 *  - 重要天气提示（important）：强对流/高温/寒潮等重点
 *  - 气象灾害预警（alarm）：复用 AlertRepository.fetchNmc()
 *  - 天气实况（observations）：全国主要城市实况
 *  - 中期天气（medium）：10天趋势
 *
 * 无公开 JSON 的栏目（降水量/气温/大风/强对流/全球/环境/交通/森林火险/数值预报等）
 * 保留官方 WebView 地图页，在原生仪表盘中标注「地图可视化」。
 */
object NmcRepository {

    private const val TAG = "NmcRepository"
    private const val BASE = "https://www.nmc.cn"

    data class NmcBulletin(
        val title: String,
        val publishTime: String,
        val content: String,
        val type: String
    )

    /** 天气公报：从 NMC 官网 publish 页解析正文 */
    suspend fun fetchBulletin(): NmcBulletin? = withContext(Dispatchers.IO) {
        try {
            val html = Http.get("$BASE/publish/weather-bulletin/index.htm")
            parsePublishPage(html, "天气公报")
        } catch (e: Exception) {
            Log.w(TAG, "天气公报拉取失败: ${e.message}")
            null
        }
    }

    /** 每日天气提示 */
    suspend fun fetchDaily(): NmcBulletin? = withContext(Dispatchers.IO) {
        try {
            val html = Http.get("$BASE/publish/weatherperday/index.htm")
            parsePublishPage(html, "每日天气提示")
        } catch (e: Exception) {
            Log.w(TAG, "每日天气提示拉取失败: ${e.message}")
            null
        }
    }

    /** 重要天气提示 */
    suspend fun fetchImportant(): NmcBulletin? = withContext(Dispatchers.IO) {
        try {
            val html = Http.get("$BASE/publish/news/weather_new.html")
            parsePublishPage(html, "重要天气提示")
        } catch (e: Exception) {
            Log.w(TAG, "重要天气提示拉取失败: ${e.message}")
            null
        }
    }

    /** 中期天气（10天） */
    suspend fun fetchMedium(): NmcBulletin? = withContext(Dispatchers.IO) {
        try {
            val html = Http.get("$BASE/publish/bulletin/mid-range.htm")
            parsePublishPage(html, "中期天气")
        } catch (e: Exception) {
            Log.w(TAG, "中期天气拉取失败: ${e.message}")
            null
        }
    }

    /**
     * 解析 NMC publish 页面 HTML，提取标题、发布时间和正文。
     * NMC 页面结构：<div class="article"> 内含 <h1>标题</h1>、<p>发布时间</p>、<div class="txt">正文</div>
     */
    private fun parsePublishPage(html: String, defaultType: String): NmcBulletin? {
        // v2.8.0：NMC 官网已改版，旧的正则锚点（<h1> / class="txt"）全部失效，
        // 抓到的是 404 页面模板，导致「中央气象台」整页空白。新版正文统一在
        // <div id=text> 内，含 class=title / class=author / class=writing 三段。
        val inner = extractDivById(html, "text") ?: extractDivByClass(html, "article")
        if (inner == null || inner.isBlank()) return null

        val title = Regex("<div[^>]*class=[\"']?title[\"']?[^>]*>(.*?)</div>",
            RegexOption.DOT_MATCHES_ALL).find(inner)?.groupValues?.get(1)
            ?.replace(Regex("<[^>]+>"), "")?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: defaultType

        val authorRaw = Regex("<div[^>]*class=[\"']?author[\"']?[^>]*>(.*?)</div>",
            RegexOption.DOT_MATCHES_ALL).find(inner)?.groupValues?.get(1)
            ?.replace(Regex("<[^>]+>"), "")?.replace("&nbsp;", " ")?.trim().orEmpty()

        val time = parseAuthorTime(authorRaw)
            ?: Regex("(\\d{4}-\\d{2}-\\d{2}\\s+\\d{2}:\\d{2})").find(html)?.groupValues?.get(1)
            ?: SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

        val bodyHtml = Regex("<div[^>]*class=[\"']?writing[\"']?[^>]*>(.*?)</div>\\s*</div>",
            RegexOption.DOT_MATCHES_ALL).find(inner)?.groupValues?.get(1)
            ?: inner

        val cleanContent = bodyHtml
            .replace(Regex("<script.*?</script>", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("<br\\s*/?>"), "\n")
            .replace(Regex("</p>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
            .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

        if (cleanContent.isBlank()) return null
        return NmcBulletin(title, time, cleanContent, defaultType)
    }

    private fun parseAuthorTime(raw: String): String? {
        val y = Regex("(\\d{4})\\s*年").find(raw)?.groupValues?.get(1) ?: return null
        val m = Regex("(\\d{1,2})\\s*月").find(raw)?.groupValues?.get(1) ?: return null
        val d = Regex("(\\d{1,2})\\s*日").find(raw)?.groupValues?.get(1) ?: return null
        val h = Regex("(\\d{1,2})\\s*时").find(raw)?.groupValues?.get(1) ?: "00"
        return String.format(Locale.CHINA, "%s-%02d-%02d %02d:00", y, m.toInt(), d.toInt(), h.toInt())
    }

    /** 按 id 提取 div 内层（div 可能嵌套，按标签深度配对而不是正则偷懒）。 */
    private fun extractDivById(html: String, id: String): String? {
        val head = Regex("<div[^>]*id=[\"']?$id[\"']?[^>]*>", RegexOption.IGNORE_CASE)
            .find(html) ?: return null
        return sliceBalancedDiv(html, head.range.last + 1)
    }

    private fun extractDivByClass(html: String, cls: String): String? {
        val head = Regex("<div[^>]*class=[\"'][^\"']*$cls[^\"']*[\"'][^>]*>", RegexOption.IGNORE_CASE)
            .find(html) ?: return null
        return sliceBalancedDiv(html, head.range.last + 1)
    }

    private fun sliceBalancedDiv(html: String, start: Int): String {
        var depth = 1
        var i = start
        val open = Regex("<div\\b", RegexOption.IGNORE_CASE)
        val close = Regex("</div\\s*>", RegexOption.IGNORE_CASE)
        while (i < html.length) {
            val nextOpen = open.find(html, i)?.range?.first ?: Int.MAX_VALUE
            val nextClose = close.find(html, i)?.range?.first ?: Int.MAX_VALUE
            when {
                nextOpen == Int.MAX_VALUE && nextClose == Int.MAX_VALUE -> return html.substring(start)
                nextOpen < nextClose -> { depth++; i = nextOpen + 4 }
                else -> {
                    depth--
                    if (depth == 0) return html.substring(start, nextClose)
                    i = nextClose + 5
                }
            }
        }
        return html.substring(start)
    }

    /** 全国主要城市天气实况（从 NMC REST 接口） */
    suspend fun fetchObservations(): List<Observation> = withContext(Dispatchers.IO) {
        try {
            // NMC 省份列表
            val provHtml = Http.get("$BASE/rest/province")
            val provObj = JSONObject(provHtml)
            val provList = provObj.optJSONArray("data") ?: return@withContext emptyList()
            val out = ArrayList<Observation>()
            // 取前 12 个主要省份的省会城市实况
            for (i in 0 until minOf(12, provList.length())) {
                val prov = provList.optJSONObject(i) ?: continue
                val provId = prov.optString("code")
                val provName = prov.optString("name")
                runCatching {
                    val cityHtml = Http.get("$BASE/rest/weather/$provId")
                    val cityObj = JSONObject(cityHtml)
                    val cityData = cityObj.optJSONObject("data") ?: return@runCatching
                    val real = cityData.optJSONObject("real") ?: return@runCatching
                    out.add(
                        Observation(
                            city = provName,
                            temp = real.optString("temp"),
                            weather = real.optString("weather"),
                            windDir = real.optString("windDirect"),
                            windPower = real.optString("windPower"),
                            humidity = real.optString("humidity")
                        )
                    )
                }
            }
            out
        } catch (e: Exception) {
            Log.w(TAG, "天气实况拉取失败: ${e.message}")
            emptyList()
        }
    }

    data class Observation(
        val city: String,
        val temp: String,
        val weather: String,
        val windDir: String,
        val windPower: String,
        val humidity: String
    )

    /** 地图可视化栏目（保留 WebView） */
    val mapChannels = listOf(
        "降水量预报" to "$BASE/publish/precipitation.htm",
        "气温预报" to "$BASE/publish/temperature.htm",
        "大风预报" to "$BASE/publish/wind.htm",
        "强对流预报" to "$BASE/publish/severe.htm",
        "全球预报" to "$BASE/publish/global.htm",
        "环境气象" to "$BASE/publish/environment.htm",
        "交通气象" to "$BASE/publish/traffic.htm",
        "森林火险" to "$BASE/publish/forest.htm",
        "数值预报" to "$BASE/publish/nwp.htm",
        "山洪预警" to "$BASE/publish/mountain.htm",
        "地质灾害" to "$BASE/publish/geology.htm"
    )
}
