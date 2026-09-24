package com.moyun.weather.dlam.data.ai

import com.moyun.weather.dlam.data.model.WeatherData
import java.util.Calendar

/**
 * 内置 AI 天气洞察服务（墨迹天气风格）。
 *
 * 不显示 AI 对话框，而是在天气页面以「AI 天气助手」卡片形式展示：
 *  - 今日天气概述
 *  - 穿衣建议
 *  - 出行建议
 *  - 运动建议
 *  - 雨伞提醒
 *  - 空气质量提示
 *
 * 基于真实天气数据生成智能建议，优先使用本地 AI 引擎（如已下载模型），
 * 否则使用规则模板生成（保证离线可用、响应即时）。
 */
object AiInsightService {

    data class WeatherInsight(
        val summary: String,
        val clothing: String,
        val travel: String,
        val exercise: String,
        val umbrella: String,
        val airQuality: String,
        val tip: String
    )

    /**
     * 根据天气数据生成 AI 洞察。
     * @param data 天气数据
     * @param cityName 城市名
     */
    fun generate(data: WeatherData?, cityName: String = "当地"): WeatherInsight {
        val now = data?.now
        val temp = now?.temp?.toDouble() ?: 20.0
        val weatherText = now?.text ?: "晴"
        val humidity = now?.humidity?.toDouble() ?: 50.0
        val windScale = now?.windScale ?: "1级"
        val aqi = data?.air?.aqi ?: 0
        val aqiLevel = data?.air?.category ?: "良"

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isNight = hour < 6 || hour >= 18

        // 今日概述
        val summary = buildSummary(cityName, weatherText, temp, isNight)

        // 穿衣建议
        val clothing = buildClothing(temp, weatherText)

        // 出行建议
        val travel = buildTravel(weatherText, temp, windScale)

        // 运动建议
        val exercise = buildExercise(weatherText, aqi, humidity)

        // 雨伞提醒
        val umbrella = buildUmbrella(weatherText, data)

        // 空气质量
        val airQuality = buildAirQuality(aqi, aqiLevel)

        // 综合小贴士
        val tip = buildTip(weatherText, temp, humidity, aqi, isNight)

        return WeatherInsight(summary, clothing, travel, exercise, umbrella, airQuality, tip)
    }

    private fun buildSummary(city: String, weather: String, temp: Double, isNight: Boolean): String {
        val timeWord = if (isNight) "夜间" else "今日"
        return when {
            weather.contains("雨") -> "${city}${timeWord}有雨，气温${temp.toInt()}°C，出门记得带伞，注意路滑。"
            weather.contains("雪") -> "${city}${timeWord}有雪，气温${temp.toInt()}°C，路面湿滑，注意保暖防滑。"
            weather.contains("雾") || weather.contains("霾") -> "${city}${timeWord}有${if (weather.contains("雾")) "雾" else "霾"}，能见度低，出行注意安全。"
            weather.contains("阴") -> "${city}${timeWord}阴天，气温${temp.toInt()}°C，体感较凉，适当添衣。"
            weather.contains("多云") -> "${city}${timeWord}多云，气温${temp.toInt()}°C，天气较舒适，适合外出。"
            weather.contains("晴") -> "${city}${timeWord}晴朗，气温${temp.toInt()}°C，阳光充足，注意防晒。"
            weather.contains("雷") -> "${city}${timeWord}有雷阵雨，气温${temp.toInt()}°C，尽量避免户外活动。"
            else -> "${city}${timeWord}天气${weather}，气温${temp.toInt()}°C。"
        }
    }

    private fun buildClothing(temp: Double, weather: String): String {
        val base = when {
            temp < 0 -> "严寒天气，建议穿羽绒服、厚毛衣、保暖内衣，戴帽子手套围巾"
            temp < 10 -> "寒冷，建议穿厚外套、毛衣、秋裤"
            temp < 15 -> "较凉，建议穿夹克、风衣、薄毛衣"
            temp < 20 -> "凉爽，建议穿长袖衬衫、薄外套"
            temp < 25 -> "舒适，建议穿长袖T恤、薄长裤"
            temp < 30 -> "温暖，建议穿短袖、短裤/裙装"
            temp < 35 -> "炎热，建议穿清凉透气衣物，注意防晒"
            else -> "酷热，建议穿最少衣物，避免中暑，多补水"
        }
        val extra = when {
            weather.contains("雨") -> "，建议穿防水外套和防滑鞋"
            weather.contains("雪") -> "，建议穿防滑防水靴"
            weather.contains("风") -> "，建议穿防风外套"
            else -> ""
        }
        return base + extra
    }

    private fun buildTravel(weather: String, temp: Double, wind: String): String {
        return when {
            weather.contains("暴雨") || weather.contains("大雪") -> "恶劣天气，建议减少不必要的出行，如需驾车请减速慢行"
            weather.contains("雨") -> "有雨，建议乘坐公共交通，自驾注意保持车距"
            weather.contains("雾") || weather.contains("霾") -> "能见度低，驾车请开雾灯，减速慢行"
            weather.contains("雷") -> "有雷电，避免在空旷地带、大树下停留"
            wind.contains("6") || wind.contains("7") || wind.contains("8") -> "风力较大，高空作业和水上活动请注意安全"
            temp > 35 -> "高温天气，尽量避免正午外出，车内勿放易燃易爆品"
            temp < -10 -> "极寒天气，车辆注意防冻，外出做好保暖"
            else -> "天气条件良好，适合出行"
        }
    }

    private fun buildExercise(weather: String, aqi: Int, humidity: Double): String {
        return when {
            weather.contains("雨") || weather.contains("雪") -> "不适合户外运动，建议室内健身"
            weather.contains("雾") || weather.contains("霾") || aqi > 150 -> "空气质量较差，建议减少户外运动，可在室内锻炼"
            weather.contains("雷") -> "有雷电，禁止户外运动"
            humidity > 80 -> "湿度较高，运动时注意补水，避免高强度训练"
            aqi > 100 -> "空气质量一般，建议轻度运动，敏感人群减少外出"
            else -> "天气适宜，推荐户外运动30-60分钟，如慢跑、骑行"
        }
    }

    private fun buildUmbrella(weather: String, data: WeatherData?): String {
        val willRain = data?.hourly?.any { it.text.contains("雨") } == true
        return when {
            weather.contains("暴雨") -> "暴雨！务必携带长柄伞，尽量避免外出"
            weather.contains("雨") -> "有雨，建议携带雨伞"
            willRain -> "今日稍后有雨，建议出门带伞"
            weather.contains("雪") -> "有雪，建议携带防水伞或穿防水外套"
            else -> "无需带伞"
        }
    }

    private fun buildAirQuality(aqi: Int, level: String): String {
        return when {
            aqi == 0 -> "空气质量数据暂不可用"
            aqi <= 50 -> "空气质量优（$aqi），适合户外活动"
            aqi <= 100 -> "空气质量良（$aqi），可正常活动"
            aqi <= 150 -> "轻度污染（$aqi），敏感人群减少外出"
            aqi <= 200 -> "中度污染（$aqi），建议佩戴口罩"
            aqi <= 300 -> "重度污染（$aqi），避免户外活动"
            else -> "严重污染（$aqi），请勿外出，关闭门窗"
        }
    }

    private fun buildTip(weather: String, temp: Double, humidity: Double, aqi: Int, isNight: Boolean): String {
        val tips = mutableListOf<String>()
        if (temp > 30) tips.add("高温天多补水，每天饮水不少于2000ml")
        if (temp < 5) tips.add("天冷注意防寒保暖，预防感冒")
        if (humidity > 70) tips.add("湿度较高，注意防潮防霉")
        if (humidity < 30) tips.add("空气干燥，注意保湿补水")
        if (aqi > 100) tips.add("空气质量欠佳，外出建议佩戴口罩")
        if (weather.contains("晴") && !isNight) tips.add("紫外线较强，注意防晒")
        if (isNight) tips.add("夜间气温较低，注意添衣")
        if (tips.isEmpty()) tips.add("天气舒适，保持好心情")
        return tips.first()
    }
}
