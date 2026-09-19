package com.moyun.weather.dlam.data.net

import com.drake.net.NetConfig
import com.moyun.weather.dlam.util.AppLogger
import okhttp3.OkHttpClient
import okhttp3.Request

object Http {

    // 复用 Net 框架初始化时统一配置的 OkHttpClient
    val client: OkHttpClient get() = NetConfig.okHttpClient

    fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val start = System.currentTimeMillis()
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> builder.header(k, v) }
        builder.header(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 13) MoYunWeather/1.0 (com.moyun.weather.dlam)"
        )
        try {
            client.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                AppLogger.logNetworkRequest(url, "GET", "HTTP ${resp.code}")
                AppLogger.logPerformance(
                    "网络请求耗时",
                    "${System.currentTimeMillis() - start}ms / HTTP ${resp.code}"
                )
                if (!resp.isSuccessful) throw RuntimeException("HTTP ${resp.code}")
                return body
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("Network", "请求失败: $url", e)
            throw e
        }
    }
}
