package com.moyun.weather.dlam.data.alert

import android.util.Log
import com.moyun.weather.dlam.data.model.WeatherAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 紧急预警聚合仓库。
 *
 * 已接入：
 *  - 国家 / 省市气象局预警信号（沿用各天气 provider 解析出的 WeatherAlert 列表）。
 *
 * 预留（无公开免鉴权 JSON 接口，先做数据模型与展示 UI，联网探测失败即回退示例占位）：
 *  - 四川高新减灾研究所 ICL 地震预警（其商用 SDK / 私有推送，未提供公开拉取接口）
 *  - 中国地震台网正式 / 速报（公开页面，无稳定公开 JSON）
 */
object AlertRepository {

    private const val TAG = "AlertRepository"

    /** 把天气 provider 解析出的气象预警信号转成统一模型 */
    fun fromWeatherAlerts(raw: List<WeatherAlert>): List<EmergencyAlert> =
        raw.mapIndexed { i, a ->
            EmergencyAlert(
                id = "wx-$i-${a.title.hashCode()}",
                source = EmergencyAlert.Source.CMA_CITY,
                title = a.title.ifBlank { "气象预警" },
                level = a.level.ifBlank { "蓝色" },
                type = a.type.ifBlank { a.title.take(2) },
                content = a.content.ifBlank { a.level },
                region = a.sender.ifBlank { "当地气象台" },
                publishTime = a.time.ifBlank { now() },
                expireTime = "以官方解除为准"
            )
        }

    /**
     * 尝试拉取地震类速报。无公开免鉴权接口时返回空列表，
     * 由 UI 层展示「预留接入」说明，绝不伪造数据。
     */
    suspend fun fetchEarthquake(): List<EmergencyAlert> = withContext(Dispatchers.IO) {
        val result = mutableListOf<EmergencyAlert>()
        // 中国地震台网速报：尝试公开 JSON（可能 404 / 限域，失败即返回空）
        result += tryCeic()
        // ICL 地震预警：无公开拉取接口，仅保留接入点
        result
    }

    private fun tryCeic(): List<EmergencyAlert> {
        return try {
            val conn = (URL("https://news.ceic.ac.cn/").openConnection() as HttpURLConnection)
                .apply { connectTimeout = 4000; readTimeout = 4000; requestMethod = "GET" }
            val code = conn.responseCode
            conn.disconnect()
            // 无稳定公开 JSON 结构，探测可达性仅作为「预留接入点」证据，不解析
            Log.i(TAG, "CEIC reachable=$code, JSON 未公开，按预留处理")
            emptyList()
        } catch (e: Exception) {
            Log.i(TAG, "CEIC 不可达: ${e.message}")
            emptyList()
        }
    }

    /** 预留接入说明条目（UI 展示用，标注为「预留」非真实数据） */
    fun reservedPlaceholders(): List<EmergencyAlert> = listOf(
        EmergencyAlert(
            id = "res-icl",
            source = EmergencyAlert.Source.ICL,
            title = "四川高新减灾所 · 地震预警（预留接入）",
            level = "预留",
            type = "地震预警",
            content = "该数据源需商用 SDK / 私有推送通道，墨云已完成数据模型与展示 UI，待接入鉴权后自动填充真实速报。",
            region = "全国 / 四川为主",
            publishTime = "—",
            expireTime = "—"
        ),
        EmergencyAlert(
            id = "res-cea",
            source = EmergencyAlert.Source.CEA,
            title = "中国地震台网 · 正式 / 速报（预留接入）",
            level = "预留",
            type = "地震速报",
            content = "中国地震台网公开页面暂无稳定免鉴权 JSON 接口，已预留列表 / 详情 / 上岛推送通道，接入后自动启用。",
            region = "全国",
            publishTime = "—",
            expireTime = "—"
        )
    )

    private fun now(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
}
