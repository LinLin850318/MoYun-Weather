package com.moyun.weather.dlam.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.moyun.weather.dlam.data.model.GeoPoint
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import com.tencent.mmkv.MMKV
import java.net.URLEncoder

/** 已保存城市 */
data class SavedCity(
    val name: String,
    val lat: Double,
    val lng: Double,
    val region: String = "",
    val type: CityType = CityType.DEFAULT,
    /** 特别关注：该城市出现异常天气/预警时会推送通知。 */
    val favorite: Boolean = false
) {
    fun geo(): GeoPoint = GeoPoint(lat = lat, lng = lng, city = name, district = region)
    val display: String
        get() {
            val typeLabel = when (type) {
                CityType.COUNTRY -> "国家"
                CityType.PROVINCE -> "省"
                CityType.STREET -> "街道"
                CityType.LANDMARK -> "地标"
                CityType.TOWNSHIP -> "乡镇"
                CityType.VILLAGE -> "村屯"
                CityType.COUNTY -> "区县"
                CityType.CITY -> ""
                CityType.DEFAULT -> ""
            }
            val nameWithType = when (type) {
                CityType.COUNTRY -> name
                CityType.PROVINCE -> if (name.endsWith("省") || name.endsWith("市") || name.contains("自治区") || name.contains("特别行政区")) name else "${name}省"
                CityType.STREET -> if (name.endsWith("街道")) name else "${name}街道"
                CityType.LANDMARK -> "${name}(地标)"
                CityType.TOWNSHIP -> when {
                    name.endsWith("镇") -> name
                    name.endsWith("乡") -> name
                    name.endsWith("嘎查") -> name
                    else -> "${name}乡镇"
                }
                CityType.VILLAGE -> when {
                    name.endsWith("村") -> name
                    name.endsWith("屯") -> name
                    name.endsWith("嘎查") -> name
                    else -> "${name}村"
                }
                CityType.COUNTY -> when {
                    name.endsWith("市") -> "$name(县级市)"
                    name.endsWith("区") || name.endsWith("县") || name.endsWith("旗") -> "$name($typeLabel)"
                    else -> name
                }
                else -> name
            }
            return if (region.isNotBlank() && region != name) "$nameWithType · $region" else nameWithType
        }
}

/** 城市搜索结果类型 */
enum class CityType {
    DEFAULT,    // 默认/未知
    COUNTRY,    // 国家
    PROVINCE,   // 省/直辖市/自治区
    CITY,       // 城市/地级市
    COUNTY,     // 区/县/县级市
    STREET,     // 街道
    TOWNSHIP,   // 乡镇
    VILLAGE,    // 村屯
    LANDMARK    // 地标/POI
}

/**
 * 多城市管理：MMKV 持久化收藏城市、当前选中城市；
 * 城市搜索使用 Open-Meteo 地理编码接口（免费、无需 Key、支持中文）。
 * selectedIndex = -1 表示跟随设备定位。
 */
object CityManager {

    private val kv: MMKV by lazy { MMKV.mmkvWithID("moyun_cities") }
    private val gson = Gson()
    private val listType = object : TypeToken<MutableList<SavedCity>>() {}.type

    private const val KEY_CITIES = "saved_cities"
    private const val KEY_SELECTED = "selected_index"

    fun cities(): MutableList<SavedCity> {
        val raw = kv.decodeString(KEY_CITIES, "").orEmpty()
        if (raw.isBlank()) return mutableListOf()
        return runCatching {
            gson.fromJson<MutableList<SavedCity>>(raw, listType)
        }.getOrNull() ?: mutableListOf()
    }

    private fun persist(list: List<SavedCity>) {
        kv.encode(KEY_CITIES, gson.toJson(list))
    }

    /** 当前选中城市下标；-1 = 跟随定位。 */
    fun selectedIndex(): Int = kv.decodeInt(KEY_SELECTED, -1)

    fun setSelected(index: Int) {
        kv.encode(KEY_SELECTED, index)
    }

    /** 当前选中的城市；返回 null 表示跟随设备定位。 */
    fun selected(): SavedCity? {
        val list = cities()
        val idx = selectedIndex()
        return list.getOrNull(idx)
    }

    fun add(city: SavedCity): Int {
        val list = cities()
        val exist = list.indexOfFirst { it.name == city.name && kotlin.math.abs(it.lat - city.lat) < 0.05 }
        if (exist >= 0) return exist
        list.add(city)
        persist(list)
        return list.lastIndex
    }

    fun removeAt(index: Int) {
        val list = cities()
        if (index !in list.indices) return
        list.removeAt(index)
        // 校正选中下标
        val sel = selectedIndex()
        when {
            sel == index -> setSelected(-1)
            sel > index -> setSelected(sel - 1)
        }
        persist(list)
    }

    /** 与某城市匹配：同名且坐标接近（用于在当前列表中重新定位，避免外部缓存 index 失效）。 */
    private fun indexOfCity(list: List<SavedCity>, city: SavedCity): Int =
        list.indexOfFirst { it.name == city.name && kotlin.math.abs(it.lat - city.lat) < 0.05 }

    /** 按城市对象选中（内部按当前列表定位 index，外部无需持有易变 index）。 */
    fun setSelectedCity(city: SavedCity) {
        val list = cities()
        val idx = indexOfCity(list, city)
        if (idx >= 0) setSelected(idx)
    }

    /** 按城市对象删除（内部按当前列表定位 index）。 */
    fun removeCity(city: SavedCity) {
        val list = cities()
        val idx = indexOfCity(list, city)
        if (idx >= 0) removeAt(idx)
    }

    /** 特别关注的城市列表。 */
    fun favorites(): List<SavedCity> = cities().filter { it.favorite }

    /** 切换某城市的特别关注状态，返回切换后是否为关注。 */
    fun toggleFavorite(city: SavedCity): Boolean {
        val list = cities()
        val idx = indexOfCity(list, city)
        if (idx < 0) return false
        list[idx] = list[idx].copy(favorite = !list[idx].favorite)
        persist(list)
        return list[idx].favorite
    }

    /**
     * 城市名搜索：多数据源聚合搜索
     * @param source 数据源：auto=自动聚合(默认), cma=中国天气网, qweather=和风, caiyun=彩云, nominatim=Nominatim
     * 支持详细显示到街道/附近地标/乡镇/村屯(区/县)
     * 结果按类型分类：城市/区县(默认展开)、街道/乡镇/村屯(默认折叠)、地标/POI(默认折叠)
     */
    fun search(query: String, source: String = "auto"): List<SavedCity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        // 本地城市列表优先搜索（内置省市县数据，快速响应）
        val localResults = CityListManager.searchLocal(q)
        if (localResults.isNotEmpty() && source == "local") {
            return localResults
        }
        // auto 模式：本地数据已覆盖全国省/市/县（3240 条权威数据）。
        // 若本地已有完全匹配或地级市前缀匹配，直接返回本地结果，
        // 避免多个在线源（Nominatim 等）返回重复/错误划分的同名地点。
        if (localResults.isNotEmpty() && source == "auto") {
            val strongLocal = localResults.any {
                it.name == q || it.name.startsWith(q) || q.startsWith(it.name)
            }
            // 查询为普通行政区划名（不含POI关键词）时优先本地
            val looksAdmin = q.length >= 2 && !q.contains(Regex("[0-9a-zA-Z#]"))
            if (strongLocal && looksAdmin) {
                return localResults
            }
        }

        fun detectType(name: String, admin4: String = "", admin3: String = "", region: String = ""): CityType {
            // 合并所有可用于判断行政区划的文本
            val all = "$name $admin4 $admin3 $region"
            // 已知地级市列表（绝对不能被判为县级市）
            val prefectureCities = setOf(
                "吉林市", "四平市", "辽源市", "通化市", "白山市", "松原市", "白城市", "延边市",
                "石家庄市", "唐山市", "秦皇岛市", "邯郸市", "邢台市", "保定市", "张家口市", "承德市", "沧州市", "廊坊市", "衡水市",
                "太原市", "大同市", "阳泉市", "长治市", "晋城市", "朔州市", "晋中市", "运城市", "忻州市", "临汾市", "吕梁市",
                "呼和浩特市", "包头市", "乌海市", "赤峰市", "通辽市", "鄂尔多斯市", "呼伦贝尔市", "巴彦淖尔市", "乌兰察布市",
                "沈阳市", "大连市", "鞍山市", "抚顺市", "本溪市", "丹东市", "锦州市", "营口市", "阜新市", "辽阳市", "盘锦市", "铁岭市", "朝阳市", "葫芦岛市",
                "长春市", "吉林市", "四平市", "辽源市", "通化市", "白山市", "松原市", "白城市",
                "哈尔滨市", "齐齐哈尔市", "鸡西市", "鹤岗市", "双鸭山市", "大庆市", "伊春市", "佳木斯市", "七台河市", "牡丹江市", "黑河市", "绥化市",
                "南京市", "无锡市", "徐州市", "常州市", "苏州市", "南通市", "连云港市", "淮安市", "盐城市", "扬州市", "镇江市", "泰州市", "宿迁市",
                "杭州市", "宁波市", "温州市", "嘉兴市", "湖州市", "绍兴市", "金华市", "衢州市", "舟山市", "台州市", "丽水市",
                "合肥市", "芜湖市", "蚌埠市", "淮南市", "马鞍山市", "淮北市", "铜陵市", "安庆市", "黄山市", "滁州市", "阜阳市", "宿州市", "六安市", "亳州市", "池州市", "宣城市",
                "福州市", "厦门市", "莆田市", "三明市", "泉州市", "漳州市", "南平市", "龙岩市", "宁德市",
                "南昌市", "景德镇市", "萍乡市", "九江市", "新余市", "鹰潭市", "赣州市", "吉安市", "宜春市", "抚州市", "上饶市",
                "济南市", "青岛市", "淄博市", "枣庄市", "东营市", "烟台市", "潍坊市", "济宁市", "泰安市", "威海市", "日照市", "临沂市", "德州市", "聊城市", "滨州市", "菏泽市",
                "郑州市", "开封市", "洛阳市", "平顶山市", "安阳市", "鹤壁市", "新乡市", "焦作市", "濮阳市", "许昌市", "漯河市", "三门峡市", "南阳市", "商丘市", "信阳市", "周口市", "驻马店市",
                "武汉市", "黄石市", "十堰市", "宜昌市", "襄阳市", "鄂州市", "荆门市", "孝感市", "荆州市", "黄冈市", "咸宁市", "随州市",
                "长沙市", "株洲市", "湘潭市", "衡阳市", "邵阳市", "岳阳市", "常德市", "张家界市", "益阳市", "郴州市", "永州市", "怀化市", "娄底市",
                "广州市", "韶关市", "深圳市", "珠海市", "汕头市", "佛山市", "江门市", "湛江市", "茂名市", "肇庆市", "惠州市", "梅州市", "汕尾市", "河源市", "阳江市", "清远市", "东莞市", "中山市", "潮州市", "揭阳市", "云浮市",
                "南宁市", "柳州市", "桂林市", "梧州市", "北海市", "防城港市", "钦州市", "贵港市", "玉林市", "百色市", "贺州市", "河池市", "来宾市", "崇左市",
                "海口市", "三亚市", "三沙市", "儋州市",
                "成都市", "自贡市", "攀枝花市", "泸州市", "德阳市", "绵阳市", "广元市", "遂宁市", "内江市", "乐山市", "南充市", "眉山市", "宜宾市", "广安市", "达州市", "雅安市", "巴中市", "资阳市",
                "贵阳市", "六盘水市", "遵义市", "安顺市", "毕节市", "铜仁市",
                "昆明市", "曲靖市", "玉溪市", "保山市", "昭通市", "丽江市", "普洱市", "临沧市",
                "拉萨市", "日喀则市", "昌都市", "林芝市", "山南市", "那曲市",
                "西安市", "铜川市", "宝鸡市", "咸阳市", "渭南市", "延安市", "汉中市", "榆林市", "安康市", "商洛市",
                "兰州市", "嘉峪关市", "金昌市", "白银市", "天水市", "武威市", "张掖市", "平凉市", "酒泉市", "庆阳市", "定西市", "陇南市",
                "西宁市", "海东市",
                "银川市", "石嘴山市", "吴忠市", "固原市", "中卫市",
                "乌鲁木齐市", "克拉玛依市", "吐鲁番市", "哈密市",
                "台北市", "高雄市", "台中市", "台南市", "新北市", "桃园市",
                "香港", "澳门"
            )
            // POI/地标关键词：仅多字关键词，避免单字误判城市名
            val poiKeywords = listOf(
                // 医疗
                "医院", "卫生院", "诊所", "疾控中心", "保健院", "妇幼保健院",
                // 教育
                "学校", "小学", "中学", "大学", "学院", "幼儿园", "职业技术", "师范",
                // 居住
                "小区", "花园", "家园", "公寓", "别墅", "山庄", "新村", "苑", "庭",
                // 政府机构
                "政府", "局", "委员会", "管委会", "办事处", "派出所", "法院", "检察院",
                "政务中心", "行政中心", "审批局", "税务局", "公安局", "人社局",
                // 农林水利
                "林场", "农场", "牧场", "渔场", "水库", "大坝", "水电站", "泵站", "灌区",
                "林业局", "水利局", "农业局", "畜牧局",
                // 交通
                "大桥", "桥", "隧道", "收费站", "服务区", "高速口", "火车站", "高铁站",
                "地铁站", "公交站", "客运站", "机场", "港口", "码头",
                // 商业
                "广场", "商场", "超市", "市场", "步行街", "购物中心", "建材城", "家具城",
                // 企业
                "公司", "集团", "工厂", "厂", "矿", "企业", "产业园", "工业园", "开发区",
                "高新区", "经开区", "保税区", "合作区",
                // 文旅
                "公园", "景区", "景点", "寺庙", "教堂", "博物馆", "图书馆", "体育馆",
                "体育场", "纪念馆", "美术馆", "风景区", "度假区", "游乐园", "动物园",
                "植物园", "影视城", "古镇", "古城",
                // 公共设施
                "大厦", "大楼", "中心", "酒店", "宾馆", "饭店", "餐厅", "银行", "邮局",
                "电信局", "移动公司", "联通公司", "供电局", "自来水公司", "燃气公司",
                // 其他
                "看守所", "拘留所", "监狱", "殡仪馆", "公墓", "垃圾处理厂", "污水处理厂"
            )
            val isPoi = poiKeywords.any { name.contains(it) }
            // 地级市优先：已知地级市绝对不能被判为县级市
            val isPrefectureCity = name in prefectureCities ||
                    (name.endsWith("市") && name.length >= 3 && admin3.isBlank() && !region.contains("市辖区") && !region.contains("县"))
            // 县级市判断：名称以"市"结尾，且上级区域含"市/州/盟/地区"（说明是县级市而非地级市）
            val isCountyLevelCity = !isPrefectureCity && name.endsWith("市") && name.length <= 4 &&
                    (all.contains("市") || all.contains("州") || all.contains("盟") || all.contains("地区"))
            return when {
                // 国家：名称含"国"且为国家名
                name in listOf("中国", "中华人民共和国", "China", "美国", "日本", "韩国", "俄罗斯", "印度", "英国", "法国", "德国", "加拿大", "澳大利亚", "巴西", "新加坡", "马来西亚", "泰国", "越南", "朝鲜", "蒙古")
                        || name.endsWith("国") && name.length <= 6 -> CityType.COUNTRY
                // 省级：名称含省/自治区/特别行政区，或是直辖市名称
                name.contains("省") || name.contains("自治区") || name.contains("特别行政区")
                        || name in listOf("北京", "上海", "天津", "重庆", "北京市", "上海市", "天津市", "重庆市")
                        || name in listOf("内蒙古", "广西", "西藏", "宁夏", "新疆", "香港", "澳门") -> CityType.PROVINCE
                // 地级市优先判断（在村屯/街道之前，避免"吉林市街道"误判）
                isPrefectureCity -> CityType.CITY
                // 村屯：名称以村/屯/嘎查结尾（最小行政单位，优先于乡镇判断）
                name.endsWith("村") || name.endsWith("屯") || name.endsWith("嘎查") -> CityType.VILLAGE
                // 街道：名称或上级区域含"街道"
                all.contains("街道") -> CityType.STREET
                // 乡镇：名称以镇/乡/苏木结尾（不含村/屯）
                name.endsWith("镇") || name.endsWith("乡") || name.endsWith("苏木") -> CityType.TOWNSHIP
                // 区县：名称或上级区域含"区/县/旗/自治县/林区"，或县级市
                all.contains("区") || all.contains("县") || all.contains("旗")
                        || all.contains("林区") || isCountyLevelCity -> CityType.COUNTY
                // 地标：名称包含POI关键词即为地标（无论所在地区）
                isPoi -> CityType.LANDMARK
                // 城市：名称含"市"（地级市），或短名称且上级有市/州/盟信息
                name.contains("市") || (name.length <= 6 && (all.contains("市") || all.contains("州") || all.contains("盟"))) -> CityType.CITY
                // 短名称 → 按城市处理（如吉林、大理、丽江、舒兰等县级市/城市名）
                name.length <= 6 -> CityType.CITY
                else -> CityType.DEFAULT
            }
        }

        // 按坐标去重：同一坐标只保留一条（类型最明确、region最详细的）
        val coordMap = HashMap<String, SavedCity>()
        fun typeScore(t: CityType): Int = when (t) {
            CityType.COUNTRY -> 7
            CityType.PROVINCE -> 6
            CityType.CITY -> 5
            CityType.COUNTY -> 4
            CityType.STREET -> 3
            CityType.LANDMARK -> 3
            CityType.TOWNSHIP -> 2
            CityType.VILLAGE -> 1
            CityType.DEFAULT -> 0
        }
        fun addCity(name: String, lat: Double, lng: Double, region: String, type: CityType = CityType.DEFAULT) {
            if (name.isBlank() || lat.isNaN() || lng.isNaN()) return
            val detected = if (type == CityType.DEFAULT) detectType(name, region = region) else type
            // 坐标精确到小数点后2位（约1km范围）作为去重key
            val coordKey = "${String.format("%.2f", lat)}|${String.format("%.2f", lng)}"
            val existing = coordMap[coordKey]
            if (existing != null) {
                // 已存在同坐标结果：保留类型更明确（非DEFAULT）、region更详细的
                val existingScore = typeScore(existing.type) + existing.region.length
                val newScore = typeScore(detected) + region.length
                if (newScore > existingScore) {
                    coordMap[coordKey] = SavedCity(name = name, lat = lat, lng = lng, region = region, type = detected)
                }
                return
            }
            coordMap[coordKey] = SavedCity(name = name, lat = lat, lng = lng, region = region, type = detected)
        }

        // 优先添加本地城市列表结果（内置省市县数据，坐标准确）
        localResults.forEach { city ->
            addCity(city.name, city.lat, city.lng, city.region, city.type)
        }

        // 国际城市（纽约/巴黎/东京/伦敦等，补齐国外城市搜索）
        IntlCities.search(q).forEach { city ->
            addCity(city.name, city.lat, city.lng, city.region, city.type)
        }

        val useCma = source == "auto" || source == "cma"
        val useQweather = source == "auto" || source == "qweather"
        val useCaiyun = source == "auto" || source == "caiyun"
        val useNominatim = source == "auto" || source == "nominatim"

        // 1. 和风天气(QWeather)城市搜索 — 中文城市结果最准确，优先
        if (useQweather) try {
            val qKey = "b65d4b0b15214314a7ceb6eeb61f8db5"
            val url = "https://geoapi.qweather.com/v2/city/lookup?location=" +
                URLEncoder.encode(q, "UTF-8") + "&key=$qKey&number=20&lang=zh"
            val body = Http.get(url)
            val obj = org.json.JSONObject(body)
            if (obj.optString("code") == "200") {
                val arr = obj.optJSONArray("location")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val name = o.optString("name").ifBlank { continue }
                        val lat = o.optString("lat", "").toDoubleOrNull() ?: continue
                        val lng = o.optString("lon", "").toDoubleOrNull() ?: continue
                        val adm1 = o.optString("adm1", "")
                        val adm2 = o.optString("adm2", "")
                        val region = listOf(adm2, adm1).filter { it.isNotBlank() && it != name }.joinToString(" ")
                        val qType = detectType(name, admin3 = adm2, region = region)
                        addCity(name, lat, lng, region, qType)
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "和风天气搜索失败", e)
        }

        // 2. 中国天气网(中国气象台)城市搜索
        if (useCma) try {
            val url = "http://toy1.weather.com.cn/search?cityname=" +
                URLEncoder.encode(q, "UTF-8")
            val body = Http.get(url)
            if (body.isNotBlank() && body != "()" && body != "[]") {
                val arr = org.json.JSONArray(body)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").ifBlank { continue }
                    val ref = o.optString("ref", "")
                    val cityCode = ref.substringBefore("~").ifBlank { continue }
                    try {
                        val detailUrl = "http://www.weather.com.cn/weather1d/$cityCode.shtml"
                        val detailBody = Http.get(detailUrl)
                        val latMatch = Regex("""var\s+latitude\s*=\s*["']?([\d.]+)""").find(detailBody)
                        val lonMatch = Regex("""var\s+longitude\s*=\s*["']?([\d.]+)""").find(detailBody)
                        val lat = latMatch?.groupValues?.get(1)?.toDoubleOrNull()
                        val lng = lonMatch?.groupValues?.get(1)?.toDoubleOrNull()
                        if (lat != null && lng != null) {
                            addCity(name, lat, lng, "中国天气网", CityType.CITY)
                        }
                    } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "中国天气网搜索失败", e)
        }

        // 3. 彩云天气(Caiyun)城市搜索
        if (useCaiyun) try {
            val url = "https://api.caiyunapp.com/v2/place?query=" +
                URLEncoder.encode(q, "UTF-8") + "&token=YOUR_TOKEN&lang=zh_CN"
            val body = Http.get(url)
            val obj = org.json.JSONObject(body)
            if (obj.optString("status") == "ok") {
                val arr = obj.optJSONArray("places")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val name = o.optString("name").ifBlank { continue }
                        val location = o.optJSONArray("location")
                        if (location != null && location.length() >= 2) {
                            val lng = location.optDouble(0, Double.NaN)
                            val lat = location.optDouble(1, Double.NaN)
                            val addr = o.optString("address", "")
                            addCity(name, lat, lng, addr, CityType.LANDMARK)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "彩云天气搜索失败", e)
        }

        // 5. Nominatim (OpenStreetMap) 搜索：支持街道/地标/乡镇/村屯等POI级详细地址
        if (useNominatim) try {
            val nUrl = "https://nominatim.openstreetmap.org/search?format=json&limit=15&accept-language=zh-CN&q=" +
                URLEncoder.encode(q, "UTF-8")
            val nBody = Http.get(nUrl, headers = mapOf("User-Agent" to "MoYunWeather/1.0"))
            val nArr = org.json.JSONArray(nBody)
            for (i in 0 until nArr.length()) {
                val o = nArr.getJSONObject(i)
                val lat = o.optString("lat", "").toDoubleOrNull() ?: continue
                val lng = o.optString("lon", "").toDoubleOrNull() ?: continue
                val displayName = o.optString("display_name", "")
                val osmType = o.optString("type", "")
                val parts = displayName.split(",").map { it.trim() }
                val name = parts.firstOrNull()?.ifBlank { continue } ?: continue
                val detail = parts.drop(1).filter {
                    it.isNotBlank() && it != name && it.length <= 20
                }.take(4).joinToString(" ")
                // 根据Nominatim类型判断
                val nType = when (osmType) {
                    "city", "town" -> CityType.CITY
                    "village", "hamlet" -> CityType.TOWNSHIP
                    "suburb", "neighbourhood", "quarter" -> CityType.COUNTY
                    "road", "street" -> CityType.STREET
                    "attraction", "museum", "park", "hotel", "restaurant", "shop", "school", "hospital", "station", "airport" -> CityType.LANDMARK
                    else -> detectType(name, region = detail)
                }
                addCity(name, lat, lng, detail, nType)
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Nominatim搜索失败", e)
        }

        // 6. 心知天气 Seniverse 城市搜索（需API Key，可在关于页面填写）
        val seniverseKey = MMKV.defaultMMKV().decodeString("seniverse_api_key", "") ?: ""
        if (seniverseKey.isNotBlank()) try {
            val sUrl = "https://api.seniverse.com/v3/location/search.json?key=$seniverseKey&q=" +
                URLEncoder.encode(q, "UTF-8") + "&limit=10&language=zh-Hans"
            val sBody = Http.get(sUrl)
            val sObj = org.json.JSONObject(sBody)
            val sArr = sObj.optJSONArray("results")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val o = sArr.getJSONObject(i)
                    val name = o.optString("name", "")
                    val lat = o.optString("latitude", "").toDoubleOrNull() ?: continue
                    val lng = o.optString("longitude", "").toDoubleOrNull() ?: continue
                    val country = o.optString("country", "")
                    val province = o.optString("province", "")
                    val city = o.optString("city", "")
                    val district = o.optString("district", "")
                    val region = listOf(district, city, province, country).filter { it.isNotBlank() }.joinToString(" ")
                    addCity(name, lat, lng, region)
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "心知天气搜索失败", e)
        }

        // 7. OpenWeatherMap 地理编码（需API Key）
        val owmKey = MMKV.defaultMMKV().decodeString("owm_api_key", "") ?: ""
        if (owmKey.isNotBlank()) try {
            val oUrl = "https://api.openweathermap.org/geo/1.0/direct?q=" +
                URLEncoder.encode(q, "UTF-8") + "&limit=10&appid=$owmKey&lang=zh_cn"
            val oBody = Http.get(oUrl)
            val oArr = org.json.JSONArray(oBody)
            for (i in 0 until oArr.length()) {
                val o = oArr.getJSONObject(i)
                val name = o.optString("name", "")
                val lat = o.optDouble("lat", Double.NaN)
                val lng = o.optDouble("lon", Double.NaN)
                val country = o.optString("country", "")
                val state = o.optString("state", "")
                val region = listOf(state, country).filter { it.isNotBlank() }.joinToString(" ")
                addCity(name, lat, lng, region)
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "OpenWeatherMap搜索失败", e)
        }

        // 8. 高德地图 城市搜索（需Web服务API Key）
        val amapKey = MMKV.defaultMMKV().decodeString("amap_api_key", "") ?: ""
        if (amapKey.isNotBlank()) try {
            val aUrl = "https://restapi.amap.com/v3/place/text?keywords=" +
                URLEncoder.encode(q, "UTF-8") + "&key=$amapKey&offset=15&page=1&extensions=base&language=zh_cn"
            val aBody = Http.get(aUrl)
            val aObj = org.json.JSONObject(aBody)
            val aArr = aObj.optJSONArray("pois")
            if (aArr != null) {
                for (i in 0 until aArr.length()) {
                    val o = aArr.getJSONObject(i)
                    val name = o.optString("name", "")
                    val location = o.optString("location", "").split(",")
                    if (location.size < 2) continue
                    val lng = location[0].toDoubleOrNull() ?: continue
                    val lat = location[1].toDoubleOrNull() ?: continue
                    val addr = o.optString("address", "")
                    val pname = o.optString("pname", "")
                    val cityname = o.optString("cityname", "")
                    val adname = o.optString("adname", "")
                    val type = o.optString("type", "")
                    val region = listOf(adname, cityname, pname).filter { it.isNotBlank() }.joinToString(" ")
                    val aType = when {
                        type.contains("风景名胜") || type.contains("景点") -> CityType.LANDMARK
                        type.contains("道路") || type.contains("街巷") -> CityType.STREET
                        type.contains("乡镇") || type.contains("村庄") -> CityType.TOWNSHIP
                        else -> detectType(name, region = region)
                    }
                    addCity(name, lat, lng, region, aType)
                }
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "高德地图搜索失败", e)
        }

        // 9. Tomorrow.io 地理编码（需API Key）
        val tomorrowKey = MMKV.defaultMMKV().decodeString("tomorrow_api_key", "") ?: ""
        if (tomorrowKey.isNotBlank()) try {
            val tUrl = "https://api.tomorrow.io/v4/geocoding?apikey=$tomorrowKey&location=" +
                URLEncoder.encode(q, "UTF-8")
            val tBody = Http.get(tUrl)
            val tArr = org.json.JSONArray(tBody)
            for (i in 0 until tArr.length()) {
                val o = tArr.getJSONObject(i)
                val name = o.optString("name", "")
                val lat = o.optDouble("lat", Double.NaN)
                val lng = o.optDouble("lon", Double.NaN)
                val country = o.optString("country", "")
                val state = o.optString("state", "")
                val county = o.optString("county", "")
                val region = listOf(county, state, country).filter { it.isNotBlank() }.joinToString(" ")
                addCity(name, lat, lng, region)
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Tomorrow.io搜索失败", e)
        }

        // 10. Weatherbit 城市搜索（需API Key）
        val wbKey = MMKV.defaultMMKV().decodeString("weatherbit_api_key", "") ?: ""
        if (wbKey.isNotBlank()) try {
            val wUrl = "https://api.weatherbit.io/v2.0/find/city?city=" +
                URLEncoder.encode(q, "UTF-8") + "&key=$wbKey&country=CN&lang=zh"
            val wBody = Http.get(wUrl)
            val wArr = org.json.JSONArray(wBody)
            for (i in 0 until wArr.length()) {
                val o = wArr.getJSONObject(i)
                val name = o.optString("city_name", "")
                val lat = o.optDouble("lat", Double.NaN)
                val lng = o.optDouble("lon", Double.NaN)
                val country = o.optString("country_code", "")
                val state = o.optString("state_code", "")
                val region = listOf(state, country).filter { it.isNotBlank() }.joinToString(" ")
                addCity(name, lat, lng, region)
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("CityManager", "Weatherbit搜索失败", e)
        }

        // 判断查询是否包含地标/POI关键词（仅当包含时才显示地标结果）
        val poiKeywordsForFilter = listOf(
            "医院","卫生院","诊所","学校","小学","中学","大学","学院","幼儿园","小区","花园","家园","公寓",
            "政府","局","委员会","管委会","办事处","派出所","法院","检察院","林场","农场","水库","大坝","水电站",
            "大桥","桥","隧道","火车站","高铁站","地铁站","机场","港口","广场","商场","超市","公司","集团",
            "工厂","厂","矿","公园","景区","景点","寺庙","博物馆","图书馆","体育馆","大厦","大楼","中心",
            "酒店","宾馆","饭店","银行","邮局","看守所","监狱","殡仪馆","公墓"
        )
        val queryHasPoi = poiKeywordsForFilter.any { q.contains(it) }

        // 省市同名特殊处理：吉林 → 同时标注吉林省/吉林市
        val isJilinQuery = q == "吉林" || q == "吉林市" || q == "吉林省"

        // 排序：国家 > 省级 > 市级 > 县级 > 街道/地标 > 乡镇 > 村屯
        // 同类型内按名称匹配度排序
        return coordMap.values.asSequence()
            // 纯城市名搜索时过滤地标结果（地标必须城市名+地标名才显示）
            .filter { city ->
                if (city.type == CityType.LANDMARK && !queryHasPoi) return@filter false
                true
            }
            // 吉林省市同名：确保吉林省和吉林市都出现且标注清晰
            .map { city ->
                if (isJilinQuery && city.name == "吉林") {
                    when {
                        city.region.contains("吉林市") || city.region.contains("市") ->
                            city.copy(name = "吉林市", type = CityType.CITY)
                        city.region.contains("吉林省") || city.region.contains("省") ->
                            city.copy(name = "吉林省", type = CityType.PROVINCE)
                        else -> city
                    }
                } else city
            }
            .sortedWith(compareByDescending<SavedCity> { city ->
            val typeOrder = when (city.type) {
                CityType.COUNTRY -> 7
                CityType.PROVINCE -> 6
                CityType.CITY -> 5
                CityType.COUNTY -> 4
                CityType.STREET -> 3
                CityType.LANDMARK -> 3
                CityType.TOWNSHIP -> 2
                CityType.VILLAGE -> 1
                CityType.DEFAULT -> 0
            }
            var score = typeOrder * 100
            if (city.name == q) score += 50
            else if (city.name.startsWith(q)) score += 30
            else if (city.name.contains(q)) score += 10
            if (city.region.contains(q)) score += 5
            score
        }).toList()
    }
}
