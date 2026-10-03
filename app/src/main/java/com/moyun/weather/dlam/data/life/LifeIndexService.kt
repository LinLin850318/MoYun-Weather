package com.moyun.weather.dlam.data.life

import com.moyun.weather.dlam.data.model.LifeIndex
import com.moyun.weather.dlam.data.model.WeatherData
import java.util.Calendar

/**
 * 生活服务指数补充（墨迹天气风格）。
 * 当天气服务商未提供某些指数时，本地计算补充：
 *  - 限行尾号（全国主要城市）
 *  - 钓鱼指数
 *  - 过敏指数
 *  - 晾晒指数
 *  - 潮汐提示（沿海城市）
 */
object LifeIndexService {

    // 复用 data.model.LifeIndex（name/category/text 字段一致），避免类型遮蔽

    /** 全国主要城市限行规则（简化版，实际以当地交管部门为准） */
    private val trafficRules = mapOf(
        "北京" to "工作日限行尾号（轮换），周末不限行",
        "天津" to "工作日限行尾号（轮换），周末不限行",
        "上海" to "工作日外牌限行（7-10时、16-19时），周末不限行",
        "广州" to "开四停四（非粤A牌）",
        "深圳" to "工作日早晚高峰外地车限行",
        "杭州" to "工作日限行尾号（轮换），周末不限行",
        "成都" to "工作日限行尾号（轮换），周末不限行",
        "重庆" to "工作日限行尾号（轮换），周末不限行",
        "西安" to "工作日限行尾号（轮换），周末不限行",
        "郑州" to "工作日限行尾号（轮换），周末不限行",
        "武汉" to "工作日限行尾号（长江大桥/江汉桥）",
        "南京" to "长江大桥限行，其他路段不限",
        "石家庄" to "工作日限行尾号（轮换），周末不限行",
        "长春" to "暂无常态化限行",
        "吉林" to "暂无常态化限行",
        "舒兰" to "暂无常态化限行",
        "哈尔滨" to "暂无常态化限行",
        "沈阳" to "工作日限行尾号（轮换），周末不限行",
        "大连" to "暂无常态化限行",
        "青岛" to "暂无常态化限行",
        "济南" to "工作日限行尾号（轮换），周末不限行",
        "合肥" to "暂无常态化限行",
        "福州" to "暂无常态化限行",
        "厦门" to "暂无常态化限行",
        "南昌" to "暂无常态化限行",
        "长沙" to "暂无常态化限行",
        "南宁" to "暂无常态化限行",
        "海口" to "暂无常态化限行",
        "贵阳" to "暂无常态化限行",
        "昆明" to "暂无常态化限行",
        "兰州" to "暂无常态化限行",
        "西宁" to "暂无常态化限行",
        "银川" to "暂无常态化限行",
        "乌鲁木齐" to "暂无常态化限行",
        "呼和浩特" to "暂无常态化限行",
        "拉萨" to "暂无常态化限行"
    )

    /** 沿海城市（用于潮汐提示） */
    private val coastalCities = setOf(
        "大连", "营口", "盘锦", "锦州", "葫芦岛", "秦皇岛", "唐山", "天津",
        "沧州", "滨州", "东营", "潍坊", "烟台", "威海", "青岛", "日照",
        "连云港", "盐城", "南通", "上海", "嘉兴", "杭州", "绍兴", "宁波",
        "舟山", "台州", "温州", "宁德", "福州", "莆田", "泉州", "厦门",
        "漳州", "汕头", "汕尾", "惠州", "深圳", "珠海", "中山", "江门",
        "阳江", "茂名", "湛江", "北海", "钦州", "防城港", "海口", "三亚",
        "丹东"
    )

    fun supplementaryIndices(data: WeatherData?, city: String): List<LifeIndex> {
        val out = mutableListOf<LifeIndex>()
        val now = data?.now
        val temp = now?.temp?.toDouble() ?: 20.0
        val weather = now?.text ?: "晴"
        val humidity = now?.humidity?.toDouble() ?: 50.0
        val wind = now?.windScale ?: "1级"
        val cal = Calendar.getInstance()
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY

        // 限行尾号
        trafficRules[city]?.let { rule ->
            out.add(LifeIndex("🚗 限行", if (isWeekend) "不限行" else "工作日", rule))
        }

        // 钓鱼指数
        out.add(LifeIndex("🎣 钓鱼", fishingIndex(weather, temp, wind, humidity),
            fishingText(weather, temp, wind)))

        // 过敏指数
        out.add(LifeIndex("🌸 过敏", allergyIndex(weather, humidity),
            allergyText(weather, humidity)))

        // 晾晒指数
        out.add(LifeIndex("👕 晾晒", dryingIndex(weather, humidity, wind),
            dryingText(weather, humidity)))

        // 潮汐提示（沿海城市）
        if (coastalCities.contains(city)) {
            out.add(LifeIndex("🌊 潮汐", "沿海城市",
                "$city 为沿海城市，潮汐信息请查看当地海洋预报"))
        }

        return out
    }

    private fun fishingIndex(weather: String, temp: Double, wind: String, humidity: Double): String {
        val windLevel = wind.filter { it.isDigit() }.toIntOrNull() ?: 1
        return when {
            weather.contains("雨") || weather.contains("雪") -> "不宜"
            windLevel >= 5 -> "不宜"
            temp < 5 || temp > 35 -> "较不宜"
            humidity > 80 -> "一般"
            weather.contains("晴") || weather.contains("多云") -> "适宜"
            else -> "一般"
        }
    }

    private fun fishingText(weather: String, temp: Double, wind: String): String {
        return when {
            weather.contains("雨") -> "雨天鱼口活跃但视线差，注意安全"
            wind.contains("5") || wind.contains("6") -> "风力较大，抛竿困难"
            temp in 15.0..28.0 -> "气温适宜，鱼口活跃，推荐出钓"
            temp < 10 -> "水温低，鱼口轻，建议钓深"
            else -> "可出钓，注意天气变化"
        }
    }

    private fun allergyIndex(weather: String, humidity: Double): String {
        return when {
            weather.contains("雨") -> "低发"
            humidity > 70 -> "低发"
            weather.contains("晴") && humidity < 50 -> "易发"
            weather.contains("风") -> "易发"
            else -> "一般"
        }
    }

    private fun allergyText(weather: String, humidity: Double): String {
        return when {
            weather.contains("雨") -> "雨水可沉降花粉，过敏风险低"
            weather.contains("晴") && humidity < 50 -> "晴朗干燥，花粉/沙尘易扩散，敏感人群注意防护"
            weather.contains("风") -> "大风天气花粉扩散，建议佩戴口罩"
            else -> "过敏风险一般"
        }
    }

    private fun dryingIndex(weather: String, humidity: Double, wind: String): String {
        return when {
            weather.contains("雨") || weather.contains("雪") -> "不宜"
            humidity > 80 -> "较不宜"
            weather.contains("晴") && humidity < 60 -> "适宜"
            wind.contains("3") || wind.contains("4") -> "适宜"
            else -> "一般"
        }
    }

    private fun dryingText(weather: String, humidity: Double): String {
        return when {
            weather.contains("雨") -> "有降水，不宜晾晒"
            humidity > 80 -> "空气潮湿，衣物不易干"
            weather.contains("晴") && humidity < 60 -> "晴朗干燥，适合晾晒衣物"
            else -> "可晾晒，注意天气变化"
        }
    }
}
