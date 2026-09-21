package com.moyun.weather.dlam.data.alert

/** 紧急预警统一模型：同时承载气象预警信号与地震速报 */
data class EmergencyAlert(
    val id: String,
    val source: Source,
    val title: String,
    val level: String,          // 蓝/黄/橙/红 或 震级
    val type: String,           // 暴雨/大风/地震 等
    val content: String,
    val region: String,
    val publishTime: String,    // 发布时间
    val expireTime: String,     // 失效/结束时间，可为空
    val latitude: Double? = null,
    val longitude: Double? = null,
    val magnitude: Double? = null,
    val depthKm: Double? = null,
    val detailUrl: String? = null,
    val iconUrl: String? = null,
    val stationLevel: String = ""  // 中央 / 省级 / 市级 / 县(区)级
) {
    enum class Source(val displayName: String) {
        CMA_CITY("国家 / 省市气象局"),
        NMC("中央气象台 · 国家预警"),
        ICL("四川高新减灾所（ICL 地震预警）"),
        CEA("中国地震台网（正式目录）");

        /** 该数据源是否已真正接入网络拉取 */
        val wired: Boolean
            get() = this == CMA_CITY || this == NMC || this == CEA
    }
}
