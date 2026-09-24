package com.moyun.weather.dlam.data.caiyun

import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 彩云天气模式预报数据仓库（NWC）
 *
 * 接入彩云天气 v3 中国区域模式预报数据 API：
 * GET https://singer.caiyunhub.com/v3/nwc/china/nc
 *
 * 文档：https://docs.caiyunapp.com/weather-api/v3/meteorology/nwc.html
 *
 * 范围：15-55°N，70-150°E，空间分辨率2KM
 * 时间：每天UTC 00:00和12:00起报，未来72h逐小时
 *
 * 支持变量：能见度、气压、地表温度、气温、露点、湿度、风向、风速、降水、CAPE、云量
 *
 * 注意：NWC API 属于增值服务，需企业套餐 token。
 */
object CaiyunNwcRepository {

    private const val TAG = "CaiyunNwc"
    private const val HOST = "https://singer.caiyunhub.com/v3/nwc/china/nc"

    /**
     * 单变量下载信息
     */
    data class NwcVariable(
        val name: String,
        val url: String,
        val displayName: String,
        val unit: String
    )

    /**
     * NWC预报批次
     */
    data class NwcBatch(
        val startTime: String,
        val forecastHour: String,
        val ncUrl: String,
        val variables: List<NwcVariable>
    )

    /**
     * NWC数据结果
     */
    data class NwcResult(
        val batches: List<NwcBatch>
    )

    /** 变量名到显示名和单位的映射 */
    private val VARIABLE_META = mapOf(
        "vis_0m" to ("0m能见度" to "km"),
        "sp_0m" to ("海平面气压" to "hPa"),
        "st_0m" to ("地表温度" to "℃"),
        "t_2m" to ("2m气温" to "℃"),
        "td_2m" to ("2m露点温度" to "℃"),
        "rh_2m" to ("2m相对湿度" to "%"),
        "wd_10m" to ("10m风向" to "°"),
        "ws_10m" to ("10m风速" to "m/s"),
        "rain_0m" to ("地面降水量" to "mm"),
        "cape_0m" to ("对流有效位能CAPE" to "J/kg"),
        "tcc_0m" to ("总云量" to "%")
    )

    /**
     * 获取中国区域模式预报数据
     *
     * @param token 彩云API token
     * @return NWC预报批次列表，失败返回null
     */
    suspend fun fetch(token: String): NwcResult? = withContext(Dispatchers.IO) {
        try {
            val url = "$HOST?token=$token"
            AppLogger.info(TAG, "获取NWC模式预报数据")
            val json = Http.get(url)
            val obj = JSONObject(json)
            val results = obj.optJSONArray("results") ?: return@withContext null
            val batches = mutableListOf<NwcBatch>()
            for (i in 0 until results.length()) {
                val b = results.optJSONObject(i) ?: continue
                val vars = mutableListOf<NwcVariable>()
                val varsArr = b.optJSONArray("vars_nc_url")
                if (varsArr != null) {
                    for (j in 0 until varsArr.length()) {
                        val v = varsArr.optJSONObject(j) ?: continue
                        val name = v.optString("name")
                        val meta = VARIABLE_META[name] ?: (name to "")
                        vars.add(
                            NwcVariable(
                                name = name,
                                url = v.optString("url"),
                                displayName = meta.first,
                                unit = meta.second
                            )
                        )
                    }
                }
                batches.add(
                    NwcBatch(
                        startTime = b.optString("start_time"),
                        forecastHour = b.optString("forecast_num"),
                        ncUrl = b.optString("nc_url"),
                        variables = vars
                    )
                )
            }
            AppLogger.info(TAG, "NWC数据获取成功: ${batches.size}个批次")
            NwcResult(batches = batches)
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "NWC模式预报获取失败", e)
            null
        }
    }

    /**
     * 获取所有可用变量列表（带显示名和单位）
     */
    fun availableVariables(): List<Pair<String, String>> {
        return VARIABLE_META.map { (key, meta) -> key to "${meta.first} (${meta.second})" }
    }

    /**
     * 检查token是否有NWC API权限
     */
    suspend fun checkPermission(token: String): Boolean {
        return fetch(token) != null
    }
}
