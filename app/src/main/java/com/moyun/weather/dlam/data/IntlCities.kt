package com.moyun.weather.dlam.data

/**
 * 国际主要城市（中文名 + 英文名 + 坐标）。
 *
 * 用于补齐城市搜索中的国外城市（视频参考中出现的纽约、巴黎等）。
 * 覆盖六大洲主要国家/地区的代表城市，与本地中国城市列表合并参与搜索。
 */
object IntlCities {

    data class IntlCity(val name: String, val en: String, val country: String,
                        val lat: Double, val lng: Double)

    // 名称、英文、国家/地区、纬度、经度
    val ALL: List<IntlCity> = listOf(
        // 东亚
        IntlCity("东京", "Tokyo", "日本", 35.68, 139.69),
        IntlCity("大阪", "Osaka", "日本", 34.69, 135.50),
        IntlCity("京都", "Kyoto", "日本", 35.01, 135.77),
        IntlCity("名古屋", "Nagoya", "日本", 35.18, 136.91),
        IntlCity("札幌", "Sapporo", "日本", 43.06, 141.35),
        IntlCity("福冈", "Fukuoka", "日本", 33.59, 130.40),
        IntlCity("首尔", "Seoul", "韩国", 37.57, 126.98),
        IntlCity("釜山", "Busan", "韩国", 35.18, 129.08),
        IntlCity("仁川", "Incheon", "韩国", 37.46, 126.64),
        IntlCity("平壤", "Pyongyang", "朝鲜", 39.03, 125.75),
        IntlCity("乌兰巴托", "Ulaanbaatar", "蒙古", 47.92, 106.92),
        // 东南亚
        IntlCity("新加坡", "Singapore", "新加坡", 1.35, 103.82),
        IntlCity("曼谷", "Bangkok", "泰国", 13.75, 100.50),
        IntlCity("清迈", "Chiang Mai", "泰国", 18.79, 98.99),
        IntlCity("河内", "Hanoi", "越南", 21.03, 105.85),
        IntlCity("胡志明市", "Ho Chi Minh", "越南", 10.82, 106.63),
        IntlCity("金边", "Phnom Penh", "柬埔寨", 11.56, 104.92),
        IntlCity("万象", "Vientiane", "老挝", 17.97, 102.63),
        IntlCity("仰光", "Yangon", "缅甸", 16.84, 96.17),
        IntlCity("内比都", "Naypyidaw", "缅甸", 19.76, 96.08),
        IntlCity("吉隆坡", "Kuala Lumpur", "马来西亚", 3.14, 101.69),
        IntlCity("雅加达", "Jakarta", "印度尼西亚", -6.21, 106.85),
        IntlCity("巴厘岛", "Bali", "印度尼西亚", -8.41, 115.19),
        IntlCity("马尼拉", "Manila", "菲律宾", 14.60, 120.98),
        IntlCity("宿务", "Cebu", "菲律宾", 10.32, 123.90),
        IntlCity("斯里巴加湾", "Bandar Seri Begawan", "文莱", 4.90, 114.94),
        IntlCity("帝力", "Dili", "东帝汶", -8.56, 125.57),
        // 南亚
        IntlCity("新德里", "New Delhi", "印度", 28.61, 77.21),
        IntlCity("孟买", "Mumbai", "印度", 19.08, 72.88),
        IntlCity("加尔各答", "Kolkata", "印度", 22.57, 88.36),
        IntlCity("班加罗尔", "Bangalore", "印度", 12.97, 77.59),
        IntlCity("伊斯兰堡", "Islamabad", "巴基斯坦", 33.68, 73.05),
        IntlCity("卡拉奇", "Karachi", "巴基斯坦", 24.86, 67.01),
        IntlCity("达卡", "Dhaka", "孟加拉国", 23.81, 90.41),
        IntlCity("科伦坡", "Colombo", "斯里兰卡", 6.93, 79.85),
        IntlCity("加德满都", "Kathmandu", "尼泊尔", 27.72, 85.32),
        IntlCity("廷布", "Thimphu", "不丹", 27.47, 89.64),
        IntlCity("马累", "Male", "马尔代夫", 4.18, 73.51),
        // 中亚
        IntlCity("阿斯塔纳", "Astana", "哈萨克斯坦", 51.17, 71.43),
        IntlCity("阿拉木图", "Almaty", "哈萨克斯坦", 43.22, 76.85),
        IntlCity("塔什干", "Tashkent", "乌兹别克斯坦", 41.30, 69.24),
        IntlCity("比什凯克", "Bishkek", "吉尔吉斯斯坦", 42.87, 74.60),
        IntlCity("杜尚别", "Dushanbe", "塔吉克斯坦", 38.56, 68.78),
        IntlCity("阿什哈巴德", "Ashgabat", "土库曼斯坦", 37.95, 58.38),
        // 西亚
        IntlCity("迪拜", "Dubai", "阿联酋", 25.20, 55.27),
        IntlCity("阿布扎比", "Abu Dhabi", "阿联酋", 24.45, 54.38),
        IntlCity("利雅得", "Riyadh", "沙特阿拉伯", 24.71, 46.68),
        IntlCity("麦加", "Mecca", "沙特阿拉伯", 21.43, 39.83),
        IntlCity("多哈", "Doha", "卡塔尔", 25.29, 51.53),
        IntlCity("科威特城", "Kuwait City", "科威特", 29.38, 47.98),
        IntlCity("麦纳麦", "Manama", "巴林", 26.23, 50.59),
        IntlCity("马斯喀特", "Muscat", "阿曼", 23.59, 58.38),
        IntlCity("安卡拉", "Ankara", "土耳其", 39.93, 32.86),
        IntlCity("伊斯坦布尔", "Istanbul", "土耳其", 41.01, 28.98),
        IntlCity("德黑兰", "Tehran", "伊朗", 35.69, 51.39),
        IntlCity("巴格达", "Baghdad", "伊拉克", 33.31, 44.37),
        IntlCity("大马士革", "Damascus", "叙利亚", 33.51, 36.29),
        IntlCity("贝鲁特", "Beirut", "黎巴嫩", 33.89, 35.50),
        IntlCity("安曼", "Amman", "约旦", 31.95, 35.93),
        IntlCity("耶路撒冷", "Jerusalem", "以色列/巴勒斯坦", 31.78, 35.21),
        IntlCity("特拉维夫", "Tel Aviv", "以色列", 32.08, 34.78),
        IntlCity("萨那", "Sanaa", "也门", 15.35, 44.21),
        // 欧洲
        IntlCity("伦敦", "London", "英国", 51.51, -0.13),
        IntlCity("曼彻斯特", "Manchester", "英国", 53.48, -2.24),
        IntlCity("爱丁堡", "Edinburgh", "英国", 55.95, -3.19),
        IntlCity("都柏林", "Dublin", "爱尔兰", 53.35, -6.26),
        IntlCity("巴黎", "Paris", "法国", 48.86, 2.35),
        IntlCity("马赛", "Marseille", "法国", 43.30, 5.37),
        IntlCity("里昂", "Lyon", "法国", 45.76, 4.84),
        IntlCity("柏林", "Berlin", "德国", 52.52, 13.40),
        IntlCity("慕尼黑", "Munich", "德国", 48.14, 11.58),
        IntlCity("法兰克福", "Frankfurt", "德国", 50.11, 8.68),
        IntlCity("罗马", "Rome", "意大利", 41.90, 12.50),
        IntlCity("米兰", "Milan", "意大利", 45.46, 9.19),
        IntlCity("威尼斯", "Venice", "意大利", 45.44, 12.32),
        IntlCity("马德里", "Madrid", "西班牙", 40.42, -3.70),
        IntlCity("巴塞罗那", "Barcelona", "西班牙", 41.39, 2.17),
        IntlCity("里斯本", "Lisbon", "葡萄牙", 38.72, -9.14),
        IntlCity("阿姆斯特丹", "Amsterdam", "荷兰", 52.37, 4.90),
        IntlCity("布鲁塞尔", "Brussels", "比利时", 50.85, 4.35),
        IntlCity("苏黎世", "Zurich", "瑞士", 47.38, 8.54),
        IntlCity("日内瓦", "Geneva", "瑞士", 46.20, 6.14),
        IntlCity("维也纳", "Vienna", "奥地利", 48.21, 16.37),
        IntlCity("布拉格", "Prague", "捷克", 50.08, 14.44),
        IntlCity("华沙", "Warsaw", "波兰", 52.23, 21.01),
        IntlCity("布达佩斯", "Budapest", "匈牙利", 47.50, 19.04),
        IntlCity("布加勒斯特", "Bucharest", "罗马尼亚", 44.43, 26.10),
        IntlCity("雅典", "Athens", "希腊", 37.98, 23.73),
        IntlCity("索非亚", "Sofia", "保加利亚", 42.70, 23.32),
        IntlCity("贝尔格莱德", "Belgrade", "塞尔维亚", 44.79, 20.45),
        IntlCity("萨格勒布", "Zagreb", "克罗地亚", 45.81, 15.98),
        IntlCity("哥本哈根", "Copenhagen", "丹麦", 55.68, 12.57),
        IntlCity("奥斯陆", "Oslo", "挪威", 59.91, 10.75),
        IntlCity("斯德哥尔摩", "Stockholm", "瑞典", 59.33, 18.07),
        IntlCity("赫尔辛基", "Helsinki", "芬兰", 60.17, 24.94),
        IntlCity("雷克雅未克", "Reykjavik", "冰岛", 64.15, -21.94),
        IntlCity("莫斯科", "Moscow", "俄罗斯", 55.76, 37.62),
        IntlCity("圣彼得堡", "Saint Petersburg", "俄罗斯", 59.94, 30.31),
        IntlCity("基辅", "Kyiv", "乌克兰", 50.45, 30.52),
        IntlCity("明斯克", "Minsk", "白俄罗斯", 53.90, 27.57),
        // 北美
        IntlCity("华盛顿", "Washington", "美国", 38.91, -77.04),
        IntlCity("纽约", "New York", "美国", 40.71, -74.01),
        IntlCity("洛杉矶", "Los Angeles", "美国", 34.05, -118.24),
        IntlCity("旧金山", "San Francisco", "美国", 37.77, -122.42),
        IntlCity("芝加哥", "Chicago", "美国", 41.88, -87.63),
        IntlCity("休斯顿", "Houston", "美国", 29.76, -95.37),
        IntlCity("西雅图", "Seattle", "美国", 47.61, -122.33),
        IntlCity("波士顿", "Boston", "美国", 42.36, -71.06),
        IntlCity("迈阿密", "Miami", "美国", 25.76, -80.19),
        IntlCity("拉斯维加斯", "Las Vegas", "美国", 36.17, -115.14),
        IntlCity("夏威夷", "Hawaii", "美国", 21.31, -157.86),
        IntlCity("多伦多", "Toronto", "加拿大", 43.65, -79.38),
        IntlCity("温哥华", "Vancouver", "加拿大", 49.28, -123.12),
        IntlCity("蒙特利尔", "Montreal", "加拿大", 45.50, -73.57),
        IntlCity("渥太华", "Ottawa", "加拿大", 45.42, -75.70),
        IntlCity("墨西哥城", "Mexico City", "墨西哥", 19.43, -99.13),
        IntlCity("坎昆", "Cancun", "墨西哥", 21.16, -86.85),
        IntlCity("哈瓦那", "Havana", "古巴", 23.11, -82.37),
        IntlCity("巴拿马城", "Panama City", "巴拿马", 8.98, -79.53),
        IntlCity("危地马拉城", "Guatemala City", "危地马拉", 14.63, -90.51),
        IntlCity("圣何塞", "San Jose", "哥斯达黎加", 9.93, -84.08),
        // 南美
        IntlCity("巴西利亚", "Brasilia", "巴西", -15.80, -47.88),
        IntlCity("圣保罗", "Sao Paulo", "巴西", -23.55, -46.63),
        IntlCity("里约热内卢", "Rio de Janeiro", "巴西", -22.91, -43.17),
        IntlCity("布宜诺斯艾利斯", "Buenos Aires", "阿根廷", -34.60, -58.38),
        IntlCity("利马", "Lima", "秘鲁", -12.05, -77.04),
        IntlCity("圣地亚哥", "Santiago", "智利", -33.45, -70.67),
        IntlCity("波哥大", "Bogota", "哥伦比亚", 4.71, -74.07),
        IntlCity("加拉加斯", "Caracas", "委内瑞拉", 10.49, -66.88),
        IntlCity("基多", "Quito", "厄瓜多尔", -0.18, -78.47),
        IntlCity("拉巴斯", "La Paz", "玻利维亚", -16.50, -68.13),
        IntlCity("蒙得维的亚", "Montevideo", "乌拉圭", -34.90, -56.19),
        IntlCity("亚松森", "Asuncion", "巴拉圭", -25.26, -57.57),
        // 大洋洲
        IntlCity("堪培拉", "Canberra", "澳大利亚", -35.28, 149.13),
        IntlCity("悉尼", "Sydney", "澳大利亚", -33.87, 151.21),
        IntlCity("墨尔本", "Melbourne", "澳大利亚", -37.81, 144.96),
        IntlCity("布里斯班", "Brisbane", "澳大利亚", -27.47, 153.03),
        IntlCity("珀斯", "Perth", "澳大利亚", -31.95, 115.86),
        IntlCity("惠灵顿", "Wellington", "新西兰", -41.29, 174.78),
        IntlCity("奥克兰", "Auckland", "新西兰", -36.85, 174.76),
        IntlCity("莫尔兹比港", "Port Moresby", "巴布亚新几内亚", -9.45, 147.19),
        IntlCity("苏瓦", "Suva", "斐济", -18.14, 178.42),
        // 非洲
        IntlCity("开罗", "Cairo", "埃及", 30.04, 31.24),
        IntlCity("亚历山大", "Alexandria", "埃及", 31.20, 29.92),
        IntlCity("拉各斯", "Lagos", "尼日利亚", 6.52, 3.38),
        IntlCity("内罗毕", "Nairobi", "肯尼亚", -1.29, 36.82),
        IntlCity("约翰内斯堡", "Johannesburg", "南非", -26.20, 28.04),
        IntlCity("开普敦", "Cape Town", "南非", -33.92, 18.42),
        IntlCity("亚的斯亚贝巴", "Addis Ababa", "埃塞俄比亚", 9.03, 38.74),
        IntlCity("卡萨布兰卡", "Casablanca", "摩洛哥", 33.57, -7.59),
        IntlCity("阿尔及尔", "Algiers", "阿尔及利亚", 36.75, 3.06),
        IntlCity("突尼斯", "Tunis", "突尼斯", 36.81, 10.18),
        IntlCity("阿克拉", "Accra", "加纳", 5.56, -0.19),
        IntlCity("达累斯萨拉姆", "Dar es Salaam", "坦桑尼亚", -6.79, 39.28),
        IntlCity("金沙萨", "Kinshasa", "刚果（金）", -4.32, 15.31),
        IntlCity("喀土穆", "Khartoum", "苏丹", 15.50, 32.53),
        IntlCity("的黎波里", "Tripoli", "利比亚", 32.89, 13.19)
    )

    /** 搜索国际城市（中文/英文/国家名）。 */
    fun search(query: String): List<SavedCity> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        return ALL.filter {
            it.name.contains(q) || it.en.contains(q, ignoreCase = true) ||
                it.country.contains(q)
        }.map {
            SavedCity(
                name = it.name,
                lat = it.lat,
                lng = it.lng,
                region = "${it.country} · ${it.en}",
                type = CityType.CITY
            )
        }.take(20)
    }
}
