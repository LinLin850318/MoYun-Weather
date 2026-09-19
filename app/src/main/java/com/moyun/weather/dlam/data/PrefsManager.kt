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

    var apiKey: String
        get() = kv.decodeString(KEY_KEY, "") ?: ""
        set(v) { kv.encode(KEY_KEY, v) }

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

    // ---- 主题 ----
    var theme: String
        get() = kv.decodeString(KEY_THEME, THEME_OPPO) ?: THEME_OPPO
        set(v) { kv.encode(KEY_THEME, v) }

    /** 悬浮底拦不透明度 0-100 */
    var navAlpha: Int
        get() = kv.decodeInt(KEY_NAV_ALPHA, 55)
        set(v) { kv.encode(KEY_NAV_ALPHA, v.coerceIn(0, 100)) }

    /** 底栏 UI 样式：pill 浮动胶囊(图标在上) / compact 紧凑横条(图标左标签右) / icon 极简(仅图标) */
    var navStyle: String
        get() = kv.decodeString(KEY_NAV_STYLE, NAV_STYLE_PILL) ?: NAV_STYLE_PILL
        set(v) { kv.encode(KEY_NAV_STYLE, v) }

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

    /** 大字模式（参考准雨天气大字版）：主界面文字整体放大 */
    var bigFont: Boolean
        get() = kv.decodeBool(KEY_BIG_FONT, false)
        set(v) { kv.encode(KEY_BIG_FONT, v) }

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

        const val THEME_OPPO = "oppo"
        const val THEME_NOTIF = "notif"
        const val THEME_BILIPAI = "bilipai"

        const val NAV_STYLE_PILL = "pill"
        const val NAV_STYLE_COMPACT = "compact"
        const val NAV_STYLE_ICON = "icon"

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

        const val MAP_KEY_OWM = "owm"
        const val MAP_KEY_TOMORROW = "tomorrow"
        const val MAP_KEY_QWEATHER = "qweather"
        const val MAP_KEY_XWEATHER_ID = "xweather_id"
        const val MAP_KEY_XWEATHER_SECRET = "xweather_secret"

        private const val KEY_MAP_BASE = "map_base"
        private const val KEY_MAP_OVERLAY = "map_overlay"

        private const val KEY_PROVIDER = "provider"
        private const val KEY_KEY = "api_key"
        private const val KEY_BASE = "api_base"
        private const val KEY_USER = "api_user"
        private const val KEY_CUSTOM_NAME = "custom_name"
        private const val KEY_CITY = "manual_city"
        private const val KEY_THEME = "theme"
        private const val KEY_NAV_ALPHA = "nav_alpha"
        private const val KEY_NAV_STYLE = "nav_style"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_LAT = "last_lat"
        private const val KEY_LNG = "last_lng"
        private const val KEY_LAST_CITY = "last_city"
        private const val KEY_SUMMARY = "last_summary"
        private const val KEY_ISLAND = "island_enabled"
        private const val KEY_BIG_FONT = "big_font"
        private const val KEY_W_CITY = "widget_city"
        private const val KEY_W_TEMP = "widget_temp"
        private const val KEY_W_TEXT = "widget_text"
        private const val KEY_W_RANGE = "widget_range"
        private const val KEY_W_AQI = "widget_aqi"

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
