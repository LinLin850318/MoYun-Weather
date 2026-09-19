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

    // ---- 主题 ----
    var theme: String
        get() = kv.decodeString(KEY_THEME, THEME_OPPO) ?: THEME_OPPO
        set(v) { kv.encode(KEY_THEME, v) }

    /** 悬浮底拦不透明度 0-100 */
    var navAlpha: Int
        get() = kv.decodeInt(KEY_NAV_ALPHA, 55)
        set(v) { kv.encode(KEY_NAV_ALPHA, v.coerceIn(0, 100)) }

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

        const val THEME_OPPO = "oppo"
        const val THEME_NOTIF = "notif"
        const val THEME_BILIPAI = "bilipai"

        private const val KEY_PROVIDER = "provider"
        private const val KEY_KEY = "api_key"
        private const val KEY_BASE = "api_base"
        private const val KEY_USER = "api_user"
        private const val KEY_CUSTOM_NAME = "custom_name"
        private const val KEY_CITY = "manual_city"
        private const val KEY_THEME = "theme"
        private const val KEY_NAV_ALPHA = "nav_alpha"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_LAT = "last_lat"
        private const val KEY_LNG = "last_lng"
        private const val KEY_LAST_CITY = "last_city"
        private const val KEY_SUMMARY = "last_summary"
        private const val KEY_ISLAND = "island_enabled"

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
