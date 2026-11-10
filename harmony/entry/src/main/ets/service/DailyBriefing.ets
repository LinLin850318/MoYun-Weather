import { WeatherBundle } from './WeatherService';

/**
 * 每日播报 / 行动建议 / 穿搭 / 霞光观景。
 * 与 Android 版 DailyBriefing 对齐：抬头按日轮换（不重复昨天），
 * 建议把气象数据翻译成「今天要做什么」，而不是复述天气。
 */
export class DailyBriefing {
  private static headlines: string[] = [
    '今天的天色值得抬头',
    '出门前先看一眼云',
    '把天气穿在身上',
    '风起时，记得加一件',
    '雨来之前，先收好心情',
    '今天的空气很适合散步',
    '慢一点，天色会等你',
    '把窗打开，让今天进来',
    '适合早睡的夜晚',
    '今日份的温柔是晴天'
  ]

  static headline(dateKey: string): string {
    let h = 0
    for (let i = 0; i < dateKey.length; i++) h = (h * 31 + dateKey.charCodeAt(i)) % 997
    return DailyBriefing.headlines[h % DailyBriefing.headlines.length]
  }

  static advice(b: WeatherBundle | null, hour: number): string {
    if (b == null) return '正在获取实时天气，稍后给出今天的行动建议。'
    const t = Number(b.now.temp)
    const text = b.now.text
    const wind = Number(b.now.windScale)
    const parts: string[] = []
    if (text.indexOf('雨') >= 0) parts.push('带伞，路面湿滑，通勤多留 10 分钟')
    else if (text.indexOf('雪') >= 0) parts.push('穿防滑鞋，减速慢行，注意手脚保暖')
    else if (text.indexOf('雾') >= 0 || text.indexOf('霾') >= 0) parts.push('能见度低，开车开雾灯，敏感人群减少户外停留')
    else if (text.indexOf('雷') >= 0) parts.push('避开空旷地带与树下，雷雨时段尽量在室内')
    else if (t >= 30) parts.push('补水、避开正午暴晒，户外活动放到傍晚')
    else if (t <= 0) parts.push('羽绒 + 围巾，裸露皮肤注意防风')
    else parts.push(hour < 11 ? '适合把重要的事放在上午，体力与注意力都在高点' : '下午适合轻量收尾，别把计划排太满')

    if (wind >= 5) parts.push('风力偏大，骑行与高空作业注意安全')

    // 穿搭：按温度分档，给出可直接执行的搭配
    const outfit = DailyBriefing.outfit(t, hour, text)
    parts.push(`穿搭：${outfit}`)
    return parts.join('；') + '。'
  }

  static outfit(t: number, hour: number, text: string): string {
    const rainy = text.indexOf('雨') >= 0
    if (t >= 29) return '短袖 + 透气长裤，浅色更耐晒' + (rainy ? '，备一件轻薄防泼水外套' : '')
    if (t >= 23) return '薄长袖或短袖 + 薄外套，早晚温差大时披上'
    if (t >= 17) return '长袖衬衫 + 针织开衫，下装选直筒裤'
    if (t >= 10) return '卫衣 + 薄风衣，围巾可选'
    if (t >= 3) return '毛衣 + 呢料外套，注意颈部与脚踝保暖'
    if (t >= -5) return '羽绒服 + 加绒裤，帽子手套齐全'
    return '厚羽绒 + 抓绒内层 + 雪地靴，尽量减少暴露时间'
  }

  static glow(b: WeatherBundle | null, hour: number): string {
    if (b == null || b.daily.length === 0) return '获取日出日落后，给出今天的朝霞/晚霞窗口与观景方位。'
    const d = b.daily[0]
    const sr = d.sunrise.substring(11, 16)
    const ss = d.sunset.substring(11, 16)
    const cloudy = b.now.text.indexOf('云') >= 0 || b.now.text.indexOf('阴') >= 0
    const clear = b.now.text.indexOf('晴') >= 0
    let score = '一般'
    if (clear || cloudy) score = '较好'
    if (b.now.text.indexOf('雨') >= 0 || b.now.text.indexOf('雾') >= 0) score = '偏低'
    return `日出 ${sr}，日落 ${ss}；今日霞光可见度：${score}。\n朝霞建议提前 25 分钟到开阔东向高处；晚霞提前 20 分钟面向西侧水岸或楼顶，云层越多，燃烧感越强。`
  }
}
