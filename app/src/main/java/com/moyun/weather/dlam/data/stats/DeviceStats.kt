package com.moyun.weather.dlam.data.stats

import android.os.Build
import android.provider.Settings
import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.oppo.AIConfidentialComputingHelper
import com.moyun.weather.dlam.util.AppLogger
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * 设备统计上报（强制、每次启动上报一次）。
 *
 * 向自建统计服务器（MoYun-Console，默认端口 8770）上报以下匿名设备信息：
 * 设备标识符(Android ID)、设备型号、手机厂商、手机系统(Android)、系统版本号、安卓版本、APP 版本。
 * 字段契约见 MoYun-UpdateService/stats/contract.json（app key = moyun-weather，contractVersion = 2）。
 *
 * 采集项已在应用内隐私政策与首启告知中披露；按产品需求不提供关闭开关、每次启动上报一次。
 *
 * ==================== 传输层说明 ====================
 * 本模块**只动传输层，上报字段结构一字未改**（buildPayload() 与历次改造完全一致），
 * 以保证服务端 contract.json v2 契约与既有落库逻辑继续生效。
 *
 * 【端点路径】服务端 do_POST 内三个免登录上报口与历史写端点**共用同一个
 * `_collect_device()` 实现**（契约校验 / 落库 / audit 留痕完全一致，零新增采集字段）：
 *   - POST {base}/api/stats/all             上报 + 返回全量聚合统计   ← 默认
 *   - POST {base}/api/stats/refresh         上报（body 可空）+ 触发重算聚合
 *   - POST {base}/api/stats/versions?app=…  上报 + 返回该 app 版本分布
 *   - POST {base}/moyun/stats/collect       纯写端点，不回聚合        ← 兜底
 * 四个口任选其一即可；差异只在「落库后回什么视图」。默认走 /api/stats/all（上报并回全量，最通用）。
 *
 * 【404 降级】若首选口返回 404，说明对端服务端版本旧、尚未加上这些新口。
 * 此时在**同一个地址**上自动改用 /moyun/stats/collect 重发一次（该端点自始存在，必定可用），
 * 且**只降级一次**，不做多轮重试。
 *
 * 【地址策略】内网优先、外网回退：
 *   1. 先打内网 http://192.168.0.113:8770（连不上则 2.5s 内快速失败，不拖慢冷启动）；
 *   2. 连接失败 / 超时（IOException，含 SocketTimeoutException）才回退到外网；
 *   3. HTTP 4xx/5xx **不触发地址回退** —— 那是服务端明确拒收（缺字段、app key 未注册等），
 *      换地址重发没有意义，还会把一次可诊断的拒收变成两次噪音。
 *
 * 【可配置】见 PrefsManager.statsCollectPath / statsNetMode / statsLanBase / statsWanBase / statsEndpoint，
 * 便于内网开发时强制走内网、不产生外网穿透流量，或临时切回 collect 验证。
 */
object DeviceStats {

    private const val TAG = "DeviceStats"

    /**
     * 默认上报（写入）路径：上报并回全量聚合，服务端三个新口里最通用的一个。
     * 可由 PrefsManager.statsCollectPath 覆盖；留空即回落到这里。
     */
    private const val DEFAULT_COLLECT_PATH = "/api/stats/all"

    /**
     * 兜底上报路径：历史纯写端点，自服务端起就有，三个 api/stats 口全部 404 时用它重发一次。
     */
    private const val FALLBACK_COLLECT_PATH = "/moyun/stats/collect"

    private const val HTTP_NOT_FOUND = 404

    /**
     * 内网统计服务器（优先）。
     * 服务端需以 bind=0.0.0.0 监听，否则仅本机可达、局域网打不通。
     */
    private const val DEFAULT_LAN_BASE = ""

    /**
     * 外网统计服务器（回退），经花生壳穿透映射到本机 8770。
     *
     * 拼写说明：原始需求里写作 `http://103595991glam vicp.fun`（"103595991" 与 "glam" 之间
     * 少了一个点、"glam" 与 "vicp" 之间的点又被写成了空格），属于笔误。
     * 花生壳免费域名的标准格式为 <标识>.<二级域>.vicp.fun，故采用 103595991.glam.vicp.fun。
     */
    private const val DEFAULT_WAN_BASE = ""

    /** 内网快超时：冷启动路径上不能为了一个统计请求卡住主线程之外的启动体验。 */
    private const val LAN_CONNECT_TIMEOUT_MS = 2500
    private const val LAN_READ_TIMEOUT_MS = 4000

    /** 外网经穿透转发，链路更长，给足超时。 */
    private const val WAN_CONNECT_TIMEOUT_MS = 6000
    private const val WAN_READ_TIMEOUT_MS = 8000

    /**
     * 上报候选地址。
     * 注意这里存的是 **base（不含上报路径）**，路径在发请求时才拼——
     * 这样 404 降级可以在同一个 host 上换路径重发，而不需要重建候选列表。
     *
     * @param lan true=内网地址（短超时、快速失败以尽快回退）
     * @param customFullUrl true=base 本身就是用户填的完整 URL（statsEndpoint）。
     *        这种情况下路径不可控，404 不做降级（详见 postWithFailover）。
     */
    private data class Candidate(val base: String, val lan: Boolean, val customFullUrl: Boolean = false) {
        fun urlFor(path: String): String = if (customFullUrl) base else base.trimEnd('/') + path
    }

    /** 单次 POST 的结果：HTTP 码 + 适度解析出的聚合信息（不含任何单设备标识）。 */
    private data class PostResult(
        val code: Int,
        val ok: Boolean?,
        val ingested: Boolean?,
        val total: Int?,
        val ts: String?,
        val allVersions: Int
    )

    /**
     * 每次应用启动调用一次（onCreate）：强制上报，不受开关约束。
     */
    fun reportOnLaunch() {
        try {
            val payload = buildPayload()
            val path = resolveCollectPath()
            val candidates = resolveCandidates()
            if (candidates.isEmpty()) {
                AppLogger.warn(TAG, "统计上报未配置任何可用地址，本次跳过")
                return
            }
            postWithFailover(candidates, path, payload)
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "统计初始化失败", e)
        }
    }

    /**
     * 上报路径：优先取 PrefsManager.statsCollectPath，留空回落默认 /api/stats/all。
     * 自动补齐前导斜杠，避免手填 "api/stats/all" 拼出非法 URL。
     */
    private fun resolveCollectPath(): String {
        val custom = MoyunApp.prefs.statsCollectPath.trim()
        if (custom.isEmpty()) return DEFAULT_COLLECT_PATH
        return if (custom.startsWith("/")) custom else "/$custom"
    }

    /**
     * 按配置解析上报地址列表，返回顺序即尝试顺序（内网在前）。
     *
     * statsEndpoint（历史字段，完整 URL）为最高优先级：一旦用户显式填了它，
     * 就完全按填写的地址发，不再做内网/外网回退与 404 降级，
     * 保证「可手动指定任意端点」的能力不被任何策略覆盖。
     */
    private fun resolveCandidates(): List<Candidate> {
        val prefs = MoyunApp.prefs

        val custom = prefs.statsEndpoint.trim()
        if (custom.isNotEmpty()) {
            return listOf(Candidate(custom, lan = custom.contains("192.168."), customFullUrl = true))
        }

        // 发行版不再内置开发机的内网/穿透地址：地址不通会每次冷启动刷超时与
        // UnknownHostException，既拖慢启动也污染日志。只有用户/运维显式配置后才上报。
        val lanBase = prefs.statsLanBase.trim().ifBlank { DEFAULT_LAN_BASE }
        val wanBase = prefs.statsWanBase.trim().ifBlank { DEFAULT_WAN_BASE }
        val list = ArrayList<Candidate>(2)
        if (lanBase.isNotBlank()) list.add(Candidate(lanBase, lan = true))
        if (wanBase.isNotBlank()) list.add(Candidate(wanBase, lan = false))
        if (list.isEmpty()) return emptyList()
        val lan = list.firstOrNull { it.lan } ?: list.first()
        val wan = list.lastOrNull { !it.lan } ?: list.last()

        return when (prefs.statsNetMode) {
            PrefsManager.STATS_NET_MODE_LAN -> listOf(lan)
            PrefsManager.STATS_NET_MODE_WAN -> listOf(wan)
            //默认内网优先、外网回退
            else -> listOf(lan, wan)
        }
    }

    private fun buildPayload(): JSONObject {
        val ctx = MoyunApp.instance
        val abi = runCatching { Build.SUPPORTED_ABIS.firstOrNull() ?: Build.CPU_ABI }.getOrDefault("unknown")
        val androidId = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        }.getOrDefault("")

        return JSONObject().apply {
            // 一级必填
            put("app", "moyun-weather")
            put("installId",
                AIConfidentialComputingHelper.hashData(MoyunApp.prefs.installId).take(32)
                    .ifBlank { MoyunApp.prefs.installId })
            put("version", BuildConfig.VERSION_NAME)
            put("model", Build.MODEL)
            // 二级建议
            put("deviceName", Build.DEVICE)
            put("osRelease", Build.VERSION.RELEASE)
            put("osBuild", Build.DISPLAY)
            put("abi", abi)
            // 三级可选
            put("deviceId", androidId)            // 设备标识符
            put("brand", Build.BRAND)             // 手机品牌
            put("manufacturer", Build.MANUFACTURER) // 手机厂商
            put("osType", "Android")              // 手机系统
            put("sdkInt", Build.VERSION.SDK_INT)  // 安卓版本（API 级别）
            put("sdkName", Build.VERSION.CODENAME)
            put("pkg", BuildConfig.APPLICATION_ID)
            put("channel", "official")
            put("versionCode", BuildConfig.VERSION_CODE)
            put("note", "cold-start")
            put("time", System.currentTimeMillis())
        }
    }

    /**
     * 在独立线程上按候选顺序上报。
     *
     * ---------- 控制流（404 降级与 lan/wan 回退如何共存）----------
     * 只有一个 for 循环，遍历的是**地址**候选（lan / wan），**没有嵌套的第二层循环**。
     * 404 降级不是「重新走一遍候选列表」，而是在**当前这一个 candidate 内部**
     * 换一次路径再发一次（同 host、同超时），因此：
     *
     *   for (candidate in [lan, wan]) {
     *       POST candidate + path            // 首选口
     *       if (404 && 可降级) {
     *           POST candidate + collect     // 同地址换路径，仅此一次，不循环
     *       }
     *       return                            // 拿到任何 HTTP 码即结束本次上报
     *   }
     *
     * 关键约束：
     *   1. 降级复用同一个 candidate 对象 —— 不重建列表、不碰内网/外网顺序，
     *      所以「换路径」与「换地址」两个维度不会互相嵌套或乘积放大
     *      （最坏情况 2 地址 × 2 路径 = 4 次请求，且每条路径最多试一次）。
     *   2. 降级后**不再二次降级**：第二次无论返回什么，都在下一步 return，
     *      不存在「collect 也 404 → 再降级」的循环。
     *   3. 降级得到 404/4xx 后**不触发外网回退**：这与既有策略一致 ——
     *      lan 与 wan 指向同一台服务端（wan 只是它的穿透映射），
     *      一个地址说 404，换另一个地址必然同样 404，只会把一次可诊断的
     *      「服务端版本旧」变成两次噪音。
     *   4. 只有 IOException（连不上/超时）才换下一个地址。降级请求同样写在try 块内，
     *      所以它一旦超时也会被同一个 catch 捕获并正常切到下一地址 —— 这正是「复用
     *      现有回退机制」而非另建一套。整条链路请求数上界恒为 2 地址 × 2 路径 = 4 次，
     *      且每条路径各只试一次，不存在任何无界重试。
     *   5. statsEndpoint（完整 URL）不参与降级：路径不可控，猜不出该拼哪个 collect。
     */
    private fun postWithFailover(candidates: List<Candidate>, path: String, payload: JSONObject) {
        Thread {
            var lastError: Exception? = null
            for ((index, candidate) in candidates.withIndex()) {
                val isLast = index == candidates.lastIndex
                try {
                    var result = post(candidate, path, payload)
                    var usedFallback = false

                    if (result.code == HTTP_NOT_FOUND && canDowngrade(candidate, path)) {
                        AppLogger.warn(
                            TAG,
                            "统计上报口 404（服务端版本旧?），同地址降级重发一次：" +
                                "host=${hostOf(candidate.base)} via=${viaOf(candidate)}"
                        )
                        // 同 host 换路径，仅此一次；不循环、不换地址
                        result = post(candidate, FALLBACK_COLLECT_PATH, payload)
                        usedFallback = true
                    }

                    //拿到 HTTP 响应码即视为链路打通：4xx/5xx 是服务端拒收，不再回退。
                    AppLogger.logUserAction(
                        TAG,
                        "统计上报完成 host=${hostOf(candidate.base)} code=${result.code} " +
                            "via=${viaOf(candidate)} path=${if (usedFallback) FALLBACK_COLLECT_PATH else path}" +
                            " " + describe(result)
                    )
                    return@Thread
                } catch (e: IOException) {
                    // 仅连接失败 / 超时回退；这类异常说明这个地址根本不可达。
                    lastError = e
                    if (isLast) break
                    AppLogger.warn(
                        TAG,
                        "统计地址不可达，切换下一地址：host=${hostOf(candidate.base)} " +
                            "cause=${e.javaClass.simpleName}"
                    )
                } catch (e: Exception) {
                    // 协议级异常（JSON 构造、URL 非法等）重试无意义，直接终止。
                    AppLogger.logErrorWithStack(TAG, "统计上报异常终止 host=${hostOf(candidate.base)}", e)
                    return@Thread
                }
            }
            AppLogger.logErrorWithStack(
                TAG,
                "统计上报失败（已尝试 ${candidates.size} 个地址，全部不可达）",
                lastError
            )
        }.start()
    }

    /**
     * 是否允许走 404 降级。
     * - 用户填了完整 URL（statsEndpoint）：不允许，路径不可控；
     * - 已经就是 collect 本身：不允许，否则等于原地重发同一个不存在的口。
     */
    private fun canDowngrade(candidate: Candidate, path: String): Boolean =
        !candidate.customFullUrl && !path.equals(FALLBACK_COLLECT_PATH, ignoreCase = true)

    /**
     * 汇总一行可安全落日志的字段。
     *
     * 只取聚合量与状态位：ok / ingested / 设备总数 / 服务端聚合时间 / 版本档位数。
     * **刻意不输出整个响应体** —— 响应里含 versions、models 等明细，虽不含设备标识，
     * 但整包进日志既无诊断价值又会撑爆日志；任何 installId / deviceId / AndroidID
     * 原文更是绝不出现。缺失字段（老端点只回 {"ok":true}）直接省略，不打印 null 噪声。
     */
    private fun describe(r: PostResult): String {
        val ok = r.ok ?: return "no-agg"
        return buildString {
            append("ok=").append(ok)
            r.ingested?.let { append(" ingested=").append(it) }
            r.total?.let { append(" total=").append(it) }
            r.ts?.let { append(" ts=").append(it) }
            if (r.allVersions > 0) append(" allVersions=").append(r.allVersions)
        }
    }

    /**
     * 单次上报，返回 HTTP 码 + 适度解析的聚合信息。
     *
     * 刻意**不**用 conn.inputStream 直接取响应：4xx 时 inputStream 会抛 FileNotFoundException，
     * 那是一个 IOException，会被上层误判成「地址不可达」而触发无意义的回退。
     * 这里先取 responseCode（对4xx 同样正常返回，不抛），再按需读 body。
     */
    private fun post(candidate: Candidate, path: String, payload: JSONObject): PostResult {
        val url = candidate.urlFor(path)
        val connectTimeout = if (candidate.lan) LAN_CONNECT_TIMEOUT_MS else WAN_CONNECT_TIMEOUT_MS
        val readTimeout = if (candidate.lan) LAN_READ_TIMEOUT_MS else WAN_READ_TIMEOUT_MS

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            this.connectTimeout = connectTimeout
            this.readTimeout = readTimeout
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            // 必须读响应体：4xx 可能是被服务端拒收（缺字段/未知 app），与网络不通要区分。
            // 但只解析出聚合字段用于日志，不打印内容，避免把 installId / deviceId 写进日志。
            val body = runCatching { conn.inputStream?.bufferedReader()?.readText() }.getOrNull()
                ?: runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull()
            val parsed = parseResponse(body)
            if (BuildConfig.DEBUG) {
                AppLogger.debug(
                    TAG,
                    "统计响应 host=${hostOf(candidate.base)} code=$code bodyLen=${body?.length ?: -1}"
                )
            }
            return PostResult(
                code = code,
                ok = parsed.ok,
                ingested = parsed.ingested,
                total = parsed.total,
                ts = parsed.ts,
                allVersions = parsed.allVersions
            )
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 适度解析响应体。
     *
     * 服务端形状：
     *   {"ok":true,"endpoint":...,"ingested":true,"stats":{...},
     *    "refreshed_at":...,"_ts":..., "total":…, "active_today":…, "new_7d":…}
     * 其中 all/refresh 用了 `**out` 展开，total 等键在**顶层**也有，这里顶层优先、
     * 顶层缺失再回落到 stats 里，兼容两种形状。versions 口另含
     * all_versions:[{"k":"1.9.26","n":3}]，这里只取档位数不取明细。
     *
     * 任何解析异常都吞掉（返回 null 字段）：响应解析失败不该让上报本身变成失败。
     */
    private data class Parsed(
        val ok: Boolean? = null,
        val ingested: Boolean? = null,
        val total: Int? = null,
        val ts: String? = null,
        val allVersions: Int = 0
    )

    private fun parseResponse(body: String?): Parsed {
        if (body.isNullOrBlank()) return Parsed()
        return runCatching {
            val root = JSONObject(body)
            val stats = root.optJSONObject("stats")
            val topTotal = root.optInt("total", -1)
            val nestedTotal = stats?.optInt("total", -1) ?: -1
            Parsed(
                ok = if (root.has("ok")) root.optBoolean("ok") else null,
                ingested = if (root.has("ingested")) root.optBoolean("ingested") else null,
                total = if (topTotal >= 0) topTotal else if (nestedTotal >= 0) nestedTotal else null,
                ts = root.optString("_ts").takeIf { it.isNotEmpty() },
                allVersions = root.optJSONArray("all_versions")?.length() ?: 0
            )
        }.getOrElse { Parsed() }
    }

    /** 只取 host 写日志，不记录完整 URL 与任何设备标识。 */
    private fun hostOf(url: String): String =
        runCatching { URI(url).host }.getOrNull() ?: "unknown"

    /** 日志里的地址来源标签。 */
    private fun viaOf(candidate: Candidate): String = if (candidate.lan) "lan" else "wan"
}
