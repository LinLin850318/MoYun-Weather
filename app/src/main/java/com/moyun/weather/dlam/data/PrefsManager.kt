package com.moyun.weather.dlam.data

import android.content.Context
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.tencent.mmkv.MMKV

class PrefsManager(context: Context) {

    // 使用 MMKV 承载全部应用偏好（高性能 mmap 键值存储）
    private val kv: MMKV = MMKV.mmkvWithID("moyun_weather_prefs").also { mmkv ->
        // 一次性迁移：将旧版本 SharedPreferences 数据导入 MMKV
        val sp = context.getSharedPreferences("moyun_weather_prefs", Context.MODE_PRIVATE)
        if (sp.all.isNotEmpty()) {
            mmkv.importFromSharedPreferences(sp)
            sp.edit().clear().apply()
        }
    }

    // ---- 数据源与凭据 ----
    var providerId: String
        get() = kv.decodeString(KEY_PROVIDER, "") ?: ""
        set(v) { kv.encode(KEY_PROVIDER, v) }

    /**
     * 上游数据服务令牌：落盘一律为加密凭据（enc1: 前缀），读取时自动解密；
     * 历史明文自动兼容。界面层不得回显明文，见 TokenVault。
     */
    var apiKey: String
        get() = com.moyun.weather.dlam.data.security.TokenVault.open(
            kv.decodeString(KEY_KEY, "") ?: ""
        )
        set(v) {
            kv.encode(KEY_KEY,
                if (v.isBlank()) "" else com.moyun.weather.dlam.data.security.TokenVault.seal(v))
        }

    /** 已保存的密文原串（供设置页判断"已保存却不显示明文"）。 */
    fun apiKeySealedRaw(): String = kv.decodeString(KEY_KEY, "") ?: ""

    var baseUrl: String
        get() = kv.decodeString(KEY_BASE, "") ?: ""
        set(v) { kv.encode(KEY_BASE, v) }

    var apiUser: String
        get() = kv.decodeString(KEY_USER, "") ?: ""
        set(v) { kv.encode(KEY_USER, v) }

    var customName: String
        get() = kv.decodeString(KEY_CUSTOM_NAME, "") ?: ""
        set(v) { kv.encode(KEY_CUSTOM_NAME, v) }

    var manualCity: String
        get() = kv.decodeString(KEY_CITY, "") ?: ""
        set(v) { kv.encode(KEY_CITY, v) }

    // ---- 可编辑卡片：主页卡片顺序与隐藏项（逗号分隔的卡片 key） ----
    var cardOrder: String
        get() = kv.decodeString("card_order", "") ?: ""
        set(v) { kv.encode("card_order", v) }

    var cardHidden: String
        get() = kv.decodeString("card_hidden", "") ?: ""
        set(v) { kv.encode("card_hidden", v) }

    /** 卡片自定义展示项："key=item1|item2;key2=..."，长按卡片编辑写入。 */
    var cardOptions: String
        get() = kv.decodeString("card_options", "") ?: ""
        set(v) { kv.encode("card_options", v) }

    fun cardOption(key: String, item: String, default: Boolean = true): Boolean {
        val raw = cardOptions
        if (raw.isBlank()) return default
        val group = raw.split(";").firstOrNull { it.startsWith("$key=") } ?: return default
        val items = group.substringAfter("=").split("|")
        return item in items
    }

    fun setCardOption(key: String, item: String, enabled: Boolean) {
        val map = cardOptions.split(";").filter { it.contains("=") }
            .associate { it.substringBefore("=") to it.substringAfter("=") }
            .toMutableMap()
        val items = map[key].orEmpty().split("|").filter { it.isNotBlank() }.toMutableSet()
        if (enabled) items.add(item) else items.remove(item)
        map[key] = items.joinToString("|")
        cardOptions = map.entries.joinToString(";") { "${it.key}=${it.value}" }
    }

    // ---- 地图图源 ----
    /** 底图：osm / amap / dark */
    var mapBase: String
        get() = kv.decodeString(KEY_MAP_BASE, MAP_BASE_OSM) ?: MAP_BASE_OSM
        set(v) { kv.encode(KEY_MAP_BASE, v) }

    /** 雷达/云图叠加层，见 MAP_OVERLAY_* */
    var mapOverlay: String
        get() = kv.decodeString(KEY_MAP_OVERLAY, MAP_OVERLAY_RAINVIEWER) ?: MAP_OVERLAY_RAINVIEWER
        set(v) { kv.encode(KEY_MAP_OVERLAY, v) }

    /** 各 Key 型地图厂商的凭据，slot 见 MAP_KEY_* */
    fun mapKey(slot: String): String = kv.decodeString("map_key_$slot", "") ?: ""
    fun setMapKey(slot: String, value: String) { kv.encode("map_key_$slot", value.trim()) }

    // ---- 紧急预警 ----
    /** 仅提示当前定位城市与关注城市（true）；false=全国 */
    var warnRegionOnly: Boolean
        get() = kv.decodeBool(KEY_WARN_REGION_ONLY, true)
        set(v) { kv.encode(KEY_WARN_REGION_ONLY, v) }
    /** 分类：all/meteo/geo/ocean/eq */
    var warnCategory: String
        get() = kv.decodeString(KEY_WARN_CATEGORY, "all") ?: "all"
        set(v) { kv.encode(KEY_WARN_CATEGORY, v) }

    // ---- 组件实验室（可全局生效）----
    /** MaterialKolor 种子色（0=关闭动态取色，使用主题默认强调色） */
    var dynamicSeed: Int
        get() = kv.decodeInt(KEY_DYN_SEED, 0)
        set(v) { kv.encode(KEY_DYN_SEED, v) }
    /** Shapes 卡片圆角（dp，0=跟随主题） */
    var shapeRadius: Int
        get() = kv.decodeInt(KEY_SHAPE_RADIUS, 0)
        set(v) { kv.encode(KEY_SHAPE_RADIUS, v) }
    /** LiquidGlass 卡片玻璃不透明度百分比（-1=跟随主题，0..100 越小越透） */
    var glassAlpha: Int
        get() = kv.decodeInt(KEY_GLASS_ALPHA, -1)
        set(v) { kv.encode(KEY_GLASS_ALPHA, v) }

    /** 圆角风格：0=Circular 传统圆角，1=Continuous 连续曲率 */
    var shapeMode: Int
        get() = kv.decodeInt(KEY_SHAPE_MODE, 0)
        set(v) { kv.encode(KEY_SHAPE_MODE, v) }

    /** 液态玻璃模糊强度（0-60），实验室持久化 */
    var glassBlur: Int
        get() = kv.decodeInt(KEY_GLASS_BLUR, 26)
        set(v) { kv.encode(KEY_GLASS_BLUR, v) }

    /** 液态玻璃高光透明度（0-60，存为 x100 的 Int），实验室持久化 */
    var glassHighlight: Int
        get() = kv.decodeInt(KEY_GLASS_HIGHLIGHT, 22)
        set(v) { kv.encode(KEY_GLASS_HIGHLIGHT, v) }

    /** 液态玻璃总开关：新版默认关闭（去除顶栏/底栏动态模糊，让动态天气背景清晰透出）；
     *  需要旧版液态玻璃观感时可在「设置-主题相关设置」手动开启。 */
    var liquidGlassEnabled: Boolean
        get() = kv.decodeBool(KEY_LIQUID_GLASS_ENABLED, false)
        set(v) { kv.encode(KEY_LIQUID_GLASS_ENABLED, v) }

    /** 卡片背景透明度（0-100，百分比），0=完全透明，100=完全不透明 */
    var cardAlpha: Int
        get() = kv.decodeInt(KEY_CARD_ALPHA, 35)
        set(v) { kv.encode(KEY_CARD_ALPHA, v.coerceIn(0, 100)) }

    // ---- 设备统计 ----
    // 注意：按产品需求统计上报为强制、无关闭开关、每次启动上报一次。
    // 以下几项只影响「发到哪里、怎么发」，不影响「是否发」。

    /**
     * 统计上报地址模式，取值见下方 STATS_NET_MODE_* 常量：
     *   "auto"（默认）= 内网优先，连接失败/超时自动回退外网
     *   "lan"          = 强制内网（内网开发时避免走外网穿透流量）
     *   "wan"          = 强制外网
     * 注意这是**地址路由**开关，不是上报开关——任何取值下都仍然每次启动上报一次。
     */
    var statsNetMode: String
        get() = kv.decodeString(KEY_STATS_NET_MODE, STATS_NET_MODE_AUTO) ?: STATS_NET_MODE_AUTO
        set(v) { kv.encode(KEY_STATS_NET_MODE, v) }

    /** 内网统计服务器 base URL（含协议与端口，不含上报路径）。留空则用代码内默认。 */
    var statsLanBase: String
        get() = kv.decodeString(KEY_STATS_LAN_BASE, "") ?: ""
        set(v) { kv.encode(KEY_STATS_LAN_BASE, v.trim()) }

    /** 外网统计服务器 base URL（回退用）。留空则用代码内默认。 */
    var statsWanBase: String
        get() = kv.decodeString(KEY_STATS_WAN_BASE, "") ?: ""
        set(v) { kv.encode(KEY_STATS_WAN_BASE, v.trim()) }

    /**
     * 统计上报完整 URL（含路径）。一旦非空即优先于上面两项、不再做回退，
     * 用于临时指向任意端点做验证。默认留空，走内置的「内网优先 + 外网回退」策略。
     */
    var statsEndpoint: String
        get() = kv.decodeString(KEY_STATS_ENDPOINT, "") ?: ""
        set(v) { kv.encode(KEY_STATS_ENDPOINT, v.trim()) }

    /**
     * 统计上报**路径**（不含域名，如 `/api/stats/all`）。
     *
     * 与 [statsEndpoint]（完整 URL）的分工：
     *   - 本项只换路径，域名仍走「内网优先 + 外网回退」策略；
     *   - 留空 = 用代码内默认 `/api/stats/all`（上报并回全量聚合）。
     *
     * 可在不发版的情况下切到 `/moyun/stats/collect`（纯写端点）或服务端新开的其他上报口，
     * 用于验证服务端版本差异。注意这不是上报开关——任何取值下都仍然每次启动上报一次。
     */
    var statsCollectPath: String
        get() = kv.decodeString(KEY_STATS_COLLECT_PATH, "") ?: ""
        set(v) { kv.encode(KEY_STATS_COLLECT_PATH, v.trim()) }

    val installId: String
        get() {
            var id = kv.decodeString(KEY_INSTALL_ID, "") ?: ""
            if (id.isBlank()) { id = java.util.UUID.randomUUID().toString().replace("-", ""); kv.encode(KEY_INSTALL_ID, id) }
            return id
        }

    /**
     * GL 天气渲染是否曾发生致命崩溃（原生 GPU fault / 未捕获异常）。
     * 由全局崩溃看门狗在 GL 线程崩溃时置 true，MainActivity 启动时读取：
     * 一旦为 true 即永久走 Canvas 渲染，保证 APP 至少能正常打开（见 MoyunApp 看门狗）。
     * 用户清除应用数据即可重置（重新尝试 GL）。
     */
    var weatherGlBroken: Boolean
        get() = kv.decodeBool(KEY_WEATHER_GL_BROKEN, false)
        set(v) { kv.encode(KEY_WEATHER_GL_BROKEN, v) }

    /**
     * 自愈标记：GL 上下文建立、即将首帧绘制前由渲染器置 true。
     * 若本次启动在首帧前崩溃（含原生 GPU fault，Java 层 / ACRA 均抓不到），
     * 标记保持 true；下次启动 [MoyunApp] 据此把 [weatherGlBroken] 置 true 并降级 Canvas。
     * 首帧成功渲染后由渲染器清 false（见 GLWeatherView.onDrawFrame）。
     */
    var glCrashedLastTime: Boolean
        get() = kv.decodeBool(KEY_GL_CRASHED_LAST_TIME, false)
        set(v) { kv.encode(KEY_GL_CRASHED_LAST_TIME, v) }

    // ---- 主题 ----
    /**
     * 当前主题 key（自动做旧值迁移）：
     * 旧 key（oppo/notif/bilipai/coloros/endfield）按规则映射到新五套皮肤之一；
     * 未知/空值回退到 [THEME_CLASSIC]。
     */
    var theme: String
        get() = migrateTheme(kv.decodeString(KEY_THEME, THEME_CLASSIC) ?: THEME_CLASSIC)
        set(v) { kv.encode(KEY_THEME, v) }

    /**
     * 跟随系统深浅色：开启后，明/暗双主题对（BiliPai 原生 ↔ 实况通知）按系统日夜模式自动切换；
     * OPPO 天气 / ColorOS 17 这类"全天候深蓝设计"主题不受影响（它们本身就是深色设计）。
     */
    var followSystemDark: Boolean
        get() = kv.decodeBool(KEY_FOLLOW_SYSTEM_DARK, false)
        set(v) { kv.encode(KEY_FOLLOW_SYSTEM_DARK, v) }

    /** 悬浮底拦不透明度 0-100 */
    var navAlpha: Int
        get() = kv.decodeInt(KEY_NAV_ALPHA, 55)
        set(v) { kv.encode(KEY_NAV_ALPHA, v.coerceIn(0, 100)) }

    /** 底栏 UI 样式：glass 液态玻璃(动态模糊) / pill 浮动胶囊 / compact 紧凑横条 / icon 极简图标 */
    var navStyle: String
        get() = kv.decodeString(KEY_NAV_STYLE, NAV_STYLE_GLASS) ?: NAV_STYLE_GLASS
        set(v) { kv.encode(KEY_NAV_STYLE, v) }

    /** 隐藏后台入口：运行时把应用任务从"最近任务"列表排除（AppTask.setExcludeFromRecents） */
    var hideFromRecents: Boolean
        get() = kv.decodeBool(KEY_HIDE_FROM_RECENTS, false)
        set(v) { kv.encode(KEY_HIDE_FROM_RECENTS, v) }

    /** 弹窗毛玻璃透明度 0-100（仅影响玻璃底色，文字始终不透视） */
    var dialogGlassAlpha: Int
        get() = kv.decodeInt(KEY_DIALOG_GLASS_ALPHA, 84)
        set(v) { kv.encode(KEY_DIALOG_GLASS_ALPHA, v.coerceIn(30, 100)) }

    /** 多日天气预报视图：CURVE=曲线 / LIST=列表 */
    var dailyViewMode: String
        get() = kv.decodeString(KEY_DAILY_VIEW_MODE, DAILY_VIEW_CURVE) ?: DAILY_VIEW_CURVE
        set(v) { kv.encode(KEY_DAILY_VIEW_MODE, v) }

    /** 天气分享卡片样式：CURVE=曲线 / LIST=列表 */
    var shareStyle: String
        get() = kv.decodeString(KEY_SHARE_STYLE, DAILY_VIEW_CURVE) ?: DAILY_VIEW_CURVE
        set(v) { kv.encode(KEY_SHARE_STYLE, v) }

    /**
     * 分享卡背景生成方案：
     *  - [SHARE_BG_ART]  绝美天气背景：按主题 + 天气 + 时辰离屏生成纯天色插画，不带界面元素；
     *  - [SHARE_BG_LIVE] 实时天气显示背景：优先使用主界面当前帧，所见即所分享。
     */
    var shareBgMode: String
        get() = kv.decodeString(KEY_SHARE_BG_MODE, SHARE_BG_ART) ?: SHARE_BG_ART
        set(v) { kv.encode(KEY_SHARE_BG_MODE, v) }

    /** 是否启用液态玻璃动态模糊底栏/顶栏（由 navStyle 派生，单一数据源避免状态不一致） */
    var glassNav: Boolean
        get() = navStyle == NAV_STYLE_GLASS
        set(v) { navStyle = if (v) NAV_STYLE_GLASS else NAV_STYLE_PILL }

    /** 底拦 UI 配色：独立于全局主题（theme 跟随全局 / dark 深色玻璃 / light 浅色玻璃 / accent 主题色实心） */
    var navUiMode: String
        get() = kv.decodeString(KEY_NAV_UI_MODE, NAV_UI_THEME) ?: NAV_UI_THEME
        set(v) { kv.encode(KEY_NAV_UI_MODE, v) }

    /** 天气动画样式：static / coloros / vivo */
    var weatherAnimStyle: String
        get() = kv.decodeString(KEY_WEATHER_ANIM_STYLE, "static") ?: "static"
        set(v) { kv.encode(KEY_WEATHER_ANIM_STYLE, v) }

    /** 随天气动态背景风格：随界面主题联动，不再单独暴露入口 */
    var dynamicBgStyle: String
        get() = kv.decodeString("dynamic_bg_style", "coloros17") ?: "coloros17"
        set(v) { kv.encode("dynamic_bg_style", v) }

    /**
     * 主题联动写入：选择「界面主题」时，一次性同步决定
     * 界面主题 / 天气动画样式 / 小组件样式 / 动态背景开关，
     * 设置页不再为后三者提供独立入口（三者随主题联动）。
     * 动画样式沿用 WeatherAnimManager 的内部值：static/coloros/vivo/oppo/xiaomi。
     */
    fun applyThemeLinked(theme: String) {
        this.theme = theme
        when (theme) {
            THEME_NEBULA -> {
                weatherAnimStyle = "coloros"   // 极光
                widgetStyle = WIDGET_STYLE_OPPO
            }
            THEME_FLOW -> {
                weatherAnimStyle = "coloros"   // 流光（复用融合雨/雪动画）
                widgetStyle = WIDGET_STYLE_OPPO
            }
            THEME_DAWN -> {
                weatherAnimStyle = "oppo"      // 晨曦
                widgetStyle = WIDGET_STYLE_CLASSIC
            }
            THEME_DUSK -> {
                weatherAnimStyle = "vivo"      // 暮色
                widgetStyle = WIDGET_STYLE_CLASSIC
            }
            THEME_SUNRISE -> {
                weatherAnimStyle = "oppo"     // 朝霞：暖金云澜
                widgetStyle = WIDGET_STYLE_OPPO
            }
            else -> { // classic 经典
                weatherAnimStyle = "oppo"     // 云澜
                widgetStyle = WIDGET_STYLE_CLASSIC
            }
        }
        // 动态天气背景随主题强制开启，不再提供关闭开关
        dynamicBg = true
    }

    /** 本地 AI 模型 id */
    var aiModelId: String
        get() = kv.decodeString(KEY_AI_MODEL_ID, "") ?: ""
        set(v) { kv.encode(KEY_AI_MODEL_ID, v) }

    /** 自定义模型地址 */
    var aiCustomUrl: String
        get() = kv.decodeString(KEY_AI_CUSTOM_URL, "") ?: ""
        set(v) { kv.encode(KEY_AI_CUSTOM_URL, v) }

    /** 云端 API 地址（OpenAI 兼容） */
    var aiCloudApiBase: String
        get() = kv.decodeString(KEY_AI_CLOUD_API_BASE, "") ?: ""
        set(v) { kv.encode(KEY_AI_CLOUD_API_BASE, v) }

    /** 云端 API Key */
    var aiCloudApiKey: String
        get() = kv.decodeString(KEY_AI_CLOUD_API_KEY, "") ?: ""
        set(v) { kv.encode(KEY_AI_CLOUD_API_KEY, v) }

    // ---- 引导 ----
    var onboarded: Boolean
        get() = kv.decodeBool(KEY_ONBOARDED, false)
        set(v) { kv.encode(KEY_ONBOARDED, v) }

    var lastLat: Float
        get() = kv.decodeFloat(KEY_LAT, 0f)
        set(v) { kv.encode(KEY_LAT, v) }

    var lastLng: Float
        get() = kv.decodeFloat(KEY_LNG, 0f)
        set(v) { kv.encode(KEY_LNG, v) }

    var lastCity: String
        get() = kv.decodeString(KEY_LAST_CITY, "") ?: ""
        set(v) { kv.encode(KEY_LAST_CITY, v) }

    var lastSummary: String
        get() = kv.decodeString(KEY_SUMMARY, "") ?: ""
        set(v) { kv.encode(KEY_SUMMARY, v) }

    /** 「上岛」开关：高重要性预警通知以 Heads-up 横幅 / 锁屏 / 全屏意图方式弹出 */
    var islandEnabled: Boolean
        get() = kv.decodeBool(KEY_ISLAND, true)
        set(v) { kv.encode(KEY_ISLAND, v) }

    /** 地震预警开关 */
    var earthquakeEnabled: Boolean
        get() = kv.decodeBool(KEY_EARTHQUAKE_ENABLED, false)
        set(v) { kv.encode(KEY_EARTHQUAKE_ENABLED, v) }

    /** 地震预警白天烈度阈值（2-5） */
    var earthquakeDayIntensity: Int
        get() = kv.decodeInt(KEY_EARTHQUAKE_DAY_INTENSITY, 4)
        set(v) { kv.encode(KEY_EARTHQUAKE_DAY_INTENSITY, v) }

    /** 地震预警夜晚烈度阈值（2-5） */
    var earthquakeNightIntensity: Int
        get() = kv.decodeInt(KEY_EARTHQUAKE_NIGHT_INTENSITY, 3)
        set(v) { kv.encode(KEY_EARTHQUAKE_NIGHT_INTENSITY, v) }

    /** 已处理地震的最新时间基线（epoch 毫秒，0=尚未初始化，首次只建基线不报警） */
    var eqBaselineTime: Long
        get() = kv.decodeLong(KEY_EQ_BASELINE, 0L)
        set(v) { kv.encode(KEY_EQ_BASELINE, v) }

    /** 大字模式（参考准雨天气大字版）：主界面文字整体放大 */
    var bigFont: Boolean
        get() = kv.decodeBool(KEY_BIG_FONT, false)
        set(v) { kv.encode(KEY_BIG_FONT, v) }
    var dynamicBg: Boolean
        get() = kv.decodeBool(KEY_DYNAMIC_BG, true)
        set(v) { kv.encode(KEY_DYNAMIC_BG, v) }
    var useGLRenderer: Boolean
        get() = kv.decodeBool(KEY_USE_GL, true)
        set(v) { kv.encode(KEY_USE_GL, v) }
    /** 天气振动反馈（v1.9.68）：雨/雷/冰雹/沙尘等天气动效触发仿真振动 */
    var weatherVibration: Boolean
        get() = kv.decodeBool(KEY_WEATHER_VIBRATION, false)
        set(v) { kv.encode(KEY_WEATHER_VIBRATION, v) }
    /** 天气音效（v1.9.68）：与振动节奏同步的程序化合成天气声（雨/雷/风/雪/雹），默认关 */
    var weatherSound: Boolean
        get() = kv.decodeBool(KEY_WEATHER_SOUND, false)
        set(v) { kv.encode(KEY_WEATHER_SOUND, v) }
    var keepAlive: Boolean
        get() = kv.decodeBool(KEY_KEEP_ALIVE, true)
        set(v) { kv.encode(KEY_KEEP_ALIVE, v) }
    var dailyNotify: Boolean
        get() = kv.decodeBool(KEY_DAILY_NOTIFY, false)
        set(v) { kv.encode(KEY_DAILY_NOTIFY, v) }
    /** 城市搜索数据源：auto=自动(多源聚合), cma=中国天气网, qweather=和风, caiyun=彩云, openmeteo=Open-Meteo, nominatim=Nominatim */
    var citySearchSource: String
        get() = kv.decodeString(KEY_CITY_SEARCH_SOURCE, "auto") ?: "auto"
        set(v) { kv.encode(KEY_CITY_SEARCH_SOURCE, v) }
    /** TTS模型源：auto=自动(系统优先+离线兜底), offline=仅离线, system=仅系统 */
    var ttsModelSource: String
        get() = kv.decodeString(KEY_TTS_MODEL_SOURCE, "auto") ?: "auto"
        set(v) { kv.encode(KEY_TTS_MODEL_SOURCE, v) }
    /** 每日7点推送：最后成功推送的日期 yyyy-MM-dd，用于保活心跳补触发去重 */
    var lastDailyPushDate: String
        get() = kv.decodeString("last_daily_push_date", "") ?: ""
        set(v) { kv.encode("last_daily_push_date", v) }

    /** 天气变化检测：上一次天气分类 */
    var lastWeatherCat: String
        get() = kv.decodeString("last_weather_cat", "") ?: ""
        set(v) { kv.encode("last_weather_cat", v) }
    /** 天气变化检测：上一次气温（Int.MIN_VALUE=未知） */
    var lastWeatherTemp: Int
        get() = kv.decodeInt("last_weather_temp", Int.MIN_VALUE)
        set(v) { kv.encode("last_weather_temp", v) }
    /** 天气变化检测：上一次推送时间 */
    var lastChangeNotifyMs: Long
        get() = kv.decodeLong("last_change_notify_ms", 0L)
        set(v) { kv.encode("last_change_notify_ms", v) }

    // ---- 桌面小组件快照（主界面刷新时写入）----
    var widgetCity: String
        get() = kv.decodeString(KEY_W_CITY, "") ?: ""
        set(v) { kv.encode(KEY_W_CITY, v) }
    var widgetTemp: String
        get() = kv.decodeString(KEY_W_TEMP, "") ?: ""
        set(v) { kv.encode(KEY_W_TEMP, v) }
    var widgetText: String
        get() = kv.decodeString(KEY_W_TEXT, "") ?: ""
        set(v) { kv.encode(KEY_W_TEXT, v) }
    var widgetRange: String
        get() = kv.decodeString(KEY_W_RANGE, "") ?: ""
        set(v) { kv.encode(KEY_W_RANGE, v) }
    var widgetAqi: String
        get() = kv.decodeString(KEY_W_AQI, "") ?: ""
        set(v) { kv.encode(KEY_W_AQI, v) }
    var widgetAqiCategory: String
        get() = kv.decodeString(KEY_W_AQI_CAT, "") ?: ""
        set(v) { kv.encode(KEY_W_AQI_CAT, v) }
    var widgetHourly: String
        get() = kv.decodeString(KEY_W_HOURLY, "") ?: ""
        set(v) { kv.encode(KEY_W_HOURLY, v) }
    var widgetDaily: String
        get() = kv.decodeString(KEY_W_DAILY, "") ?: ""
        set(v) { kv.encode(KEY_W_DAILY, v) }
    var widgetSunrise: String
        get() = kv.decodeString(KEY_W_SUNRISE, "") ?: ""
        set(v) { kv.encode(KEY_W_SUNRISE, v) }
    var widgetSunset: String
        get() = kv.decodeString(KEY_W_SUNSET, "") ?: ""
        set(v) { kv.encode(KEY_W_SUNSET, v) }
    var widgetUv: String
        get() = kv.decodeString(KEY_W_UV, "") ?: ""
        set(v) { kv.encode(KEY_W_UV, v) }
    var widgetUvLevel: String
        get() = kv.decodeString(KEY_W_UV_LEVEL, "") ?: ""
        set(v) { kv.encode(KEY_W_UV_LEVEL, v) }
    var widgetAlertTitle: String
        get() = kv.decodeString(KEY_W_ALERT_TITLE, "") ?: ""
        set(v) { kv.encode(KEY_W_ALERT_TITLE, v) }
    var widgetAlertContent: String
        get() = kv.decodeString(KEY_W_ALERT_CONTENT, "") ?: ""
        set(v) { kv.encode(KEY_W_ALERT_CONTENT, v) }
    var widgetAlertLevel: String
        get() = kv.decodeString(KEY_W_ALERT_LEVEL, "") ?: ""
        set(v) { kv.encode(KEY_W_ALERT_LEVEL, v) }
    var widgetAlertTime: String
        get() = kv.decodeString(KEY_W_ALERT_TIME, "") ?: ""
        set(v) { kv.encode(KEY_W_ALERT_TIME, v) }
    var widgetAlertRegion: String
        get() = kv.decodeString(KEY_W_ALERT_REGION, "") ?: ""
        set(v) { kv.encode(KEY_W_ALERT_REGION, v) }
    var widgetTyphoonName: String
        get() = kv.decodeString(KEY_W_TYPHOON_NAME, "") ?: ""
        set(v) { kv.encode(KEY_W_TYPHOON_NAME, v) }
    var widgetTyphoonStatus: String
        get() = kv.decodeString(KEY_W_TYPHOON_STATUS, "") ?: ""
        set(v) { kv.encode(KEY_W_TYPHOON_STATUS, v) }
    var widgetTyphoonDist: String
        get() = kv.decodeString(KEY_W_TYPHOON_DIST, "") ?: ""
        set(v) { kv.encode(KEY_W_TYPHOON_DIST, v) }
    var widgetTyphoonSpeed: String
        get() = kv.decodeString(KEY_W_TYPHOON_SPEED, "") ?: ""
        set(v) { kv.encode(KEY_W_TYPHOON_SPEED, v) }
    var widgetTyphoonPower: String
        get() = kv.decodeString(KEY_W_TYPHOON_POWER, "") ?: ""
        set(v) { kv.encode(KEY_W_TYPHOON_POWER, v) }
    var widgetTyphoonPressure: String
        get() = kv.decodeString(KEY_W_TYPHOON_PRESSURE, "") ?: ""
        set(v) { kv.encode(KEY_W_TYPHOON_PRESSURE, v) }

    /**
     * 桌面小组件样式（卡片底色风格）。
     * classic=墨韵渐变；minimal=极简透明；oppo=炫彩天气。
     * 可由小组件上的「切换样式」按钮直接循环切换。
     */
    var widgetStyle: String
        get() = kv.decodeString(KEY_W_STYLE, WIDGET_STYLE_CLASSIC) ?: WIDGET_STYLE_CLASSIC
        set(v) { kv.encode(KEY_W_STYLE, v) }

    /**
     * 小组件卡片主题：vendor=厂商随包卡片效果，sky=自研引擎按实时天气/时辰渲染的天气背景。
     * 由小组件右上角「切换样式」按钮在两者之间直接切换。
     */
    var widgetCardMode: String
        get() = kv.decodeString(KEY_W_CARD_MODE, WIGET_CARD_VENDOR) ?: WIGET_CARD_VENDOR
        set(v) { kv.encode(KEY_W_CARD_MODE, v) }

    /**
     * 原生引擎自愈开关：上一次启动在引擎初始化后 15s 内异常退出，
     * 本次及以后直接跳过该引擎、回退自研渲染，避免部分 ROM 上反复原生闪退。
     */
    var coePending: Boolean
        get() = kv.decodeBool(KEY_COE_PENDING, false)
        set(v) { kv.encode(KEY_COE_PENDING, v) }

    var coeDisabled: Boolean
        get() = kv.decodeBool(KEY_COE_DISABLED, false)
        set(v) { kv.encode(KEY_COE_DISABLED, v) }

    /**
     * 小组件快照的**写入时刻**（epoch 毫秒，0=从未写入）。
     *
     * 此前小组件没有任何"数据新鲜度"标记，导致两个无法根治的问题：
     * 1. 20 分钟兜底闹钟只重绘视图、不重新取数，组件可以无限期停留在旧快照上；
     * 2. 取数失败回退LitePal 离线缓存时，组件无法区分"刚刷新的旧数据"与"实时数据"。
     * 写入方统一维护该时间戳，读方据此判断是否需要重新取数。
     */
    var widgetSnapshotAt: Long
        get() = kv.decodeLong(KEY_W_SNAPSHOT_AT, 0L)
        set(v) { kv.encode(KEY_W_SNAPSHOT_AT, v) }

    /**
     * 小组件「切换城市」的目标城市名（非空表示"正在切换到该城市，数据尚未取回"）。
     *
     * 旧实现在[WidgetRefresher.cycleCity] 里直接写 `widgetCity`，
     * 于是组件会先显示**新城市名 + 上一座城市的温度/AQI**，取数失败时就永久错配。
     * 改为只登记待切换城市、由快照统一落盘，从根上避免"城市名与数据不同源"。
     */
    var widgetPendingCity: String
        get() = kv.decodeString(KEY_W_PENDING_CITY, "") ?: ""
        set(v) { kv.encode(KEY_W_PENDING_CITY, v) }

    fun featureFlags(): FeatureFlags = FeatureFlags(
        realtime = kv.decodeBool("feat_realtime", true),
        hourly = kv.decodeBool("feat_hourly", true),
        daily = kv.decodeBool("feat_daily", true),
        air = kv.decodeBool("feat_air", true),
        indices = kv.decodeBool("feat_indices", true),
        alert = kv.decodeBool("feat_alert", true),
        minutely = kv.decodeBool("feat_minutely", true),
        notification = kv.decodeBool("feat_notification", false),
        astronomy = kv.decodeBool("feat_sunmoon", true)
    )

    fun setFeature(key: String, value: Boolean) { kv.encode(key, value) }

    companion object {
        const val PROVIDER_CAIYUN = "caiyun"
        const val PROVIDER_QWEATHER = "qweather"
        const val PROVIDER_MOJI = "moji"
        const val PROVIDER_CMA = "cma"
        const val PROVIDER_CUSTOM = "custom"
        const val PROVIDER_OPENMETEO = "openmeteo"

        // ---- 统计上报地址模式（配合 DeviceStats 的内网优先/外网回退策略）----
        /** 内网优先，失败自动回退外网。默认。 */
        const val STATS_NET_MODE_AUTO = "auto"
        /** 强制内网：内网开发时避免产生外网穿透流量。 */
        const val STATS_NET_MODE_LAN = "lan"
        /** 强制外网：内网不通时省掉等待内网超时的开销。 */
        const val STATS_NET_MODE_WAN = "wan"

        const val THEME_OPPO = "oppo"
        const val THEME_NOTIF = "notif"
        const val THEME_BILIPAI = "bilipai"
        const val THEME_ENDFIELD = "endfield"

        // ---- v2.0.0 五套皮肤体系（新 key）----
        /** 墨韵（深蓝渐变，原 oppo 配色） */
        const val THEME_CLASSIC = "classic"
        /** 星云（深蓝极光，原 coloros 配色） */
        const val THEME_NEBULA = "nebula"
        /** 流光（青紫极光） */
        const val THEME_FLOW = "flow"
        /** 晨曦（暖金日出） */
        const val THEME_DAWN = "dawn"
        /** 暮霭（紫橙暮色） */
        const val THEME_DUSK = "dusk"
        /** 朝霞（暖金破晓，六套皮肤新增） */
        const val THEME_SUNRISE = "sunrise"

        /**
         * 旧主题 key → 新主题 key 迁移：
         *  - coloros → nebula
         *  - oppo     → classic
         *  - notif / bilipai / endfield → classic
         *  - 其他未知 → classic
         * 已经是新 key 的原样返回。
         */
        fun migrateTheme(raw: String): String = when (raw) {
            THEME_COLOROS -> THEME_NEBULA
            THEME_OPPO -> THEME_CLASSIC
            THEME_NOTIF, THEME_BILIPAI, THEME_ENDFIELD -> THEME_CLASSIC
            THEME_CLASSIC, THEME_NEBULA, THEME_FLOW, THEME_DAWN, THEME_DUSK,
            THEME_SUNRISE -> raw
            else -> THEME_CLASSIC
        }

        const val NAV_STYLE_GLASS = "glass"
        const val NAV_STYLE_PILL = "pill"
        const val NAV_STYLE_COMPACT = "compact"
        const val NAV_STYLE_ICON = "icon"
        /** 果冻液态：1:1 对齐 FusionUpdater 悬浮底栏的胶囊样式（标签常显 + 弹性 Q 弹） */
        const val NAV_STYLE_CAPSULE = "capsule"

        const val NAV_UI_THEME = "theme"
        const val NAV_UI_DARK = "dark"
        const val NAV_UI_LIGHT = "light"
        const val NAV_UI_ACCENT = "accent"

        // ---- 桌面小组件卡片样式（可由小组件按钮循环切换）----
        /** 墨韵渐变（默认） */
        const val WIDGET_STYLE_CLASSIC = "classic"
        /** 极简透明 */
        const val WIDGET_STYLE_MINIMAL = "minimal"
        /**
         * OPPO 原生（新增，v1.9.34）：1:1 对齐 com.coloros.weather2 v17.8.2
         * 的 `weather_quick_card_big.xml` —— 28dp 卡片圆角、OPPO 天空色系、
         * 边距 14/16/2dp、字号 14/30/40dp、天气图标 30dp@12dp、投影 #26000000 r5。
         */
        const val WIDGET_STYLE_OPPO = "oppo"
        /** 小组件卡片主题：厂商原生卡片效果 / 自研实时天气背景 */
        const val WIGET_CARD_VENDOR = "vendor"
        const val WIGET_CARD_SKY = "sky"

        /** 小组件样式循环顺序 */
        val WIDGET_STYLES = listOf(
            WIDGET_STYLE_CLASSIC, WIDGET_STYLE_MINIMAL, WIDGET_STYLE_OPPO
        )
        /** 小组件样式的展示名 */
        fun widgetStyleName(style: String): String = when (style) {
            WIDGET_STYLE_MINIMAL -> "极简透明"
            WIDGET_STYLE_OPPO -> "炫彩天气"
            else -> "墨韵渐变"
        }

        const val THEME_COLOROS = "coloros"

        const val MAP_BASE_OSM = "osm"
        const val MAP_BASE_AMAP = "amap"
        const val MAP_BASE_DARK = "dark"

        const val MAP_OVERLAY_RAINVIEWER = "rv_radar"
        const val MAP_OVERLAY_RAINVIEWER_SAT = "rv_sat"
        const val MAP_OVERLAY_NOAA = "noaa_radar"
        const val MAP_OVERLAY_OWM = "owm_precip"
        const val MAP_OVERLAY_TOMORROW = "tomorrow_radar"
        const val MAP_OVERLAY_QWEATHER = "qweather_map"
        const val MAP_OVERLAY_XWEATHER = "xweather_radar"
        const val MAP_OVERLAY_OWM_TEMP = "owm_temp"
        const val MAP_OVERLAY_OWM_SNOW = "owm_snow"
        const val MAP_OVERLAY_OWM_CLOUDS = "owm_clouds"
        const val MAP_OVERLAY_OWM_WIND = "owm_wind"
        const val MAP_OVERLAY_TOMORROW_TEMP = "tomorrow_temp"
        const val MAP_OVERLAY_WINDY_SAT = "windy_sat"
        const val MAP_OVERLAY_WINDY_RADAR = "windy_radar"

        /** 内置和风天气开发者 Key（数据接口；地图瓦片需企业版，不在此列） */
        /**
         * 内置和风天气令牌：不再以明文常量形式存在，
         * 由 [com.moyun.weather.dlam.data.security.TokenVault] 运行期解密供应。
         */
        val BUILTIN_QWEATHER_KEY: String
            get() = com.moyun.weather.dlam.data.security.TokenVault.defaultQWeatherKey()

        const val MAP_KEY_OWM = "owm"
        const val MAP_KEY_TOMORROW = "tomorrow"
        const val MAP_KEY_QWEATHER = "qweather"
        const val MAP_KEY_XWEATHER_ID = "xweather_id"
        const val MAP_KEY_XWEATHER_SECRET = "xweather_secret"

        private const val KEY_LIQUID_GLASS_ENABLED = "liquid_glass_enabled"
        private const val KEY_MAP_BASE = "map_base"
        private const val KEY_MAP_OVERLAY = "map_overlay"
        private const val KEY_WARN_REGION_ONLY = "warn_region_only"
        private const val KEY_WARN_CATEGORY = "warn_category"
        private const val KEY_DYN_SEED = "lab_dyn_seed"
        private const val KEY_SHAPE_RADIUS = "lab_shape_radius"
        private const val KEY_GLASS_ALPHA = "lab_glass_alpha"
    private const val KEY_SHAPE_MODE = "lab_shape_mode"
    private const val KEY_GLASS_BLUR = "lab_glass_blur"
    private const val KEY_GLASS_HIGHLIGHT = "lab_glass_highlight"
        private const val KEY_CARD_ALPHA = "card_alpha"
        private const val KEY_STATS_ENDPOINT = "stats_endpoint"
        private const val KEY_STATS_NET_MODE = "stats_net_mode"
        private const val KEY_STATS_LAN_BASE = "stats_lan_base"
        private const val KEY_STATS_WAN_BASE = "stats_wan_base"
        private const val KEY_STATS_COLLECT_PATH = "stats_collect_path"
        private const val KEY_INSTALL_ID = "install_id"
        private const val KEY_WEATHER_GL_BROKEN = "weather_gl_broken"
        private const val KEY_GL_CRASHED_LAST_TIME = "gl_crashed_last_time"

        private const val KEY_PROVIDER = "provider"
        private const val KEY_CITY_SEARCH_SOURCE = "city_search_source"
        private const val KEY_TTS_MODEL_SOURCE = "tts_model_source"
        private const val KEY_KEY = "api_key"
        private const val KEY_BASE = "api_base"
        private const val KEY_USER = "api_user"
        private const val KEY_CUSTOM_NAME = "custom_name"
        private const val KEY_CITY = "manual_city"
        private const val KEY_THEME = "theme"
        private const val KEY_FOLLOW_SYSTEM_DARK = "follow_system_dark"
        private const val KEY_NAV_ALPHA = "nav_alpha"
        private const val KEY_NAV_STYLE = "nav_style"
        private const val KEY_HIDE_FROM_RECENTS = "hide_from_recents"
        private const val KEY_DIALOG_GLASS_ALPHA = "dialog_glass_alpha"
        private const val KEY_DAILY_VIEW_MODE = "daily_view_mode"
        private const val KEY_SHARE_STYLE = "share_style"
        private const val KEY_SHARE_BG_MODE = "share_bg_mode"
        const val SHARE_BG_ART = "art"      // 绝美天气背景
        const val SHARE_BG_LIVE = "live"    // 实时天气显示背景
        const val DAILY_VIEW_CURVE = "curve"
        const val DAILY_VIEW_LIST = "list"
    private const val KEY_NAV_UI_MODE = "nav_ui_mode"
    private const val KEY_WEATHER_ANIM_STYLE = "weather_anim_style"
    private const val KEY_AI_MODEL_ID = "ai_model_id"
    private const val KEY_AI_CUSTOM_URL = "ai_custom_url"
    private const val KEY_AI_CLOUD_API_BASE = "ai_cloud_api_base"
    private const val KEY_AI_CLOUD_API_KEY = "ai_cloud_api_key"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_LAT = "last_lat"
        private const val KEY_LNG = "last_lng"
        private const val KEY_LAST_CITY = "last_city"
        private const val KEY_SUMMARY = "last_summary"
        private const val KEY_ISLAND = "island_enabled"
        private const val KEY_BIG_FONT = "big_font"
        private const val KEY_DYNAMIC_BG = "dynamic_bg"
        private const val KEY_USE_GL = "use_gl_renderer"
        private const val KEY_WEATHER_VIBRATION = "weather_vibration"
        private const val KEY_WEATHER_SOUND = "weather_sound"
        private const val KEY_KEEP_ALIVE = "keep_alive"
        private const val KEY_DAILY_NOTIFY = "daily_notify"
        private const val KEY_W_CITY = "widget_city"
        private const val KEY_W_TEMP = "widget_temp"
        private const val KEY_W_TEXT = "widget_text"
        private const val KEY_W_RANGE = "widget_range"
        private const val KEY_W_AQI = "widget_aqi"
        private const val KEY_W_AQI_CAT = "widget_aqi_cat"
        private const val KEY_W_HOURLY = "widget_hourly"
        private const val KEY_W_DAILY = "widget_daily"
        private const val KEY_W_SUNRISE = "widget_sunrise"
        private const val KEY_W_SUNSET = "widget_sunset"
        private const val KEY_W_UV = "widget_uv"
        private const val KEY_W_UV_LEVEL = "widget_uv_level"
        private const val KEY_W_ALERT_TITLE = "widget_alert_title"
        private const val KEY_W_ALERT_CONTENT = "widget_alert_content"
        private const val KEY_W_ALERT_LEVEL = "widget_alert_level"
        private const val KEY_W_ALERT_TIME = "widget_alert_time"
        private const val KEY_W_ALERT_REGION = "widget_alert_region"
        private const val KEY_W_TYPHOON_NAME = "widget_typhoon_name"
        private const val KEY_W_TYPHOON_STATUS = "widget_typhoon_status"
        private const val KEY_W_TYPHOON_DIST = "widget_typhoon_dist"
        private const val KEY_W_TYPHOON_SPEED = "widget_typhoon_speed"
        private const val KEY_W_TYPHOON_POWER = "widget_typhoon_power"
        private const val KEY_W_TYPHOON_PRESSURE = "widget_typhoon_pressure"
        private const val KEY_W_STYLE = "widget_style"
        private const val KEY_W_CARD_MODE = "widget_card_mode"
        private const val KEY_COE_PENDING = "coe_pending"
        private const val KEY_COE_DISABLED = "coe_disabled"
        private const val KEY_W_SNAPSHOT_AT = "widget_snapshot_at"
        private const val KEY_W_PENDING_CITY = "widget_pending_city"
        private const val KEY_EARTHQUAKE_ENABLED = "earthquake_enabled"
        private const val KEY_EARTHQUAKE_DAY_INTENSITY = "earthquake_day_intensity"
        private const val KEY_EARTHQUAKE_NIGHT_INTENSITY = "earthquake_night_intensity"
        private const val KEY_EQ_BASELINE = "eq_baseline_time"

        /** 功能页开关的 key 与默认值 */
        val FEATURE_KEYS = listOf(
            "feat_realtime",
            "feat_hourly",
            "feat_daily",
            "feat_air",
            "feat_indices",
            "feat_alert",
            "feat_minutely",
            "feat_notification",
            "feat_sunmoon"
        )
        val FEATURE_DEFAULTS = listOf(true, true, true, true, true, true, true, false, true)
    }
}
