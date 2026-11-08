package com.moyun.weather.dlam.astro

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale

/**
 * 朝霞 / 晚霞观景建议。
 *
 * 评分依据（全部本地可用，不依赖地图 SDK）：
 *  - 时间窗：日出/日落前后 40 分钟；
 *  - 云量：中高云 20%~60% 最有利于出霞，全晴或全阴都差；
 *  - 湿度与能见度：湿度 45%~85% 且能见度良好时通透度最佳；
 *  - 空气质量：AQI 越低，光色越干净；
 *  - 方位：朝霞看东（升起点方位角），晚霞看西（落下点方位角）。
 *
 * 地图能力用系统 `geo:` Intent 交给已安装的地图应用，不绑定任何第三方 SDK。
 */
object ViewingSpots {

    data class Score(
        val type: String,          // "sunrise" | "sunset"
        val percent: Int,
        val azimuth: Int,          // 推荐朝向（度，0=北，90=东，180=南，270=西）
        val window: String,        // 最佳时间窗
        val advice: String
    )

    /**
     * @param type sunrise/sunset
     * @param cloudCover 云量百分比（0..100），未知传 -1
     * @param humidity 相对湿度百分比
     * @param visibilityKm 能见度（公里），未知传 -1
     * @param aqi 空气质量指数，未知传 -1
     * @param sunrise "06:12"，sunset "18:04"
     */
    fun score(
        type: String,
        cloudCover: Int,
        humidity: Int,
        visibilityKm: Double,
        aqi: Int,
        sunrise: String,
        sunset: String,
    ): Score {
        val base = if (type == "sunset") sunset else sunrise
        val (h, m) = parseTime(base) ?: (6 to 0)
        var percent = 40
        if (cloudCover in 0..100) {
            percent += when {
                cloudCover in 20..60 -> 25
                cloudCover in 10..80 -> 10
                else -> -20
            }
        }
        if (humidity in 45..85) percent += 10 else if (humidity > 90) percent -= 10
        if (visibilityKm > 0) percent += if (visibilityKm >= 15) 12 else if (visibilityKm >= 8) 6 else -8
        if (aqi > 0) percent += if (aqi <= 50) 10 else if (aqi <= 100) 4 else -10
        percent = percent.coerceIn(5, 96)

        val center = h * 60 + m + if (type == "sunset") 18 else -18
        val from = formatMinutes(center - 40)
        val to = formatMinutes(center + 40)
        val azimuth = if (type == "sunset") 270 else 90
        val advice = when {
            percent >= 80 -> "云量、湿度与能见度都很配合，值得提前到位等光"
            percent >= 65 -> "条件不错，找一个西向无遮挡的高处更稳"
            percent >= 50 -> "有机会，重点看云隙，别只盯地平线"
            else -> "条件一般，若路过开阔地可以顺手看一眼"
        }
        return Score(type, percent, azimuth, "$from–$to", advice)
    }

    /** 打开系统地图并标注推荐观景点（以当前位置为中心，按方位给出建议）。 */
    fun openMap(context: Context, lat: Double?, lon: Double?, score: Score) {
        val uri = if (lat != null && lon != null) {
            Uri.parse(String.format(Locale.US, "geo:%.5f,%.5f?q=%.5f,%.5f(%s)",
                lat, lon, lat, lon, Uri.encode("观景点")))
        } else {
            Uri.parse("geo:0,0?q=" + Uri.encode("观景点"))
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            // 没有地图应用时退化为浏览器搜索，仍然可用
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(
                        "https://uri.amap.com/marker?position=" +
                            (if (lat != null && lon != null) "$lon,$lat" else "") +
                            "&name=" + Uri.encode("观景点")
                    )).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    /** 方位角转中文方位，便于在卡片上直说“朝东看”。 */
    fun azimuthText(deg: Int): String = when {
        deg < 45 || deg >= 315 -> "北"
        deg < 135 -> "东"
        deg < 225 -> "南"
        else -> "西"
    }

    private fun parseTime(text: String): Pair<Int, Int>? {
        val parts = text.trim().split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].take(2).toIntOrNull() ?: return null
        return h to m
    }

    private fun formatMinutes(total: Int): String {
        val t = ((total % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", t / 60, t % 60)
    }
}
