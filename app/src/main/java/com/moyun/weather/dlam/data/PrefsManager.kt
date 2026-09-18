package com.moyun.weather.dlam.data

import android.content.Context
import android.content.SharedPreferences
import com.moyun.weather.dlam.data.model.FeatureFlags

class PrefsManager(context: Context) {

    private val sp: SharedPreferences =
        context.getSharedPreferences("moyun_weather_prefs", Context.MODE_PRIVATE)

    // ---- 数据源与凭据 ----
    var providerId: String
        get() = sp.getString(KEY_PROVIDER, "") ?: ""
        set(v) = sp.edit().putString(KEY_PROVIDER, v).apply()

    var apiKey: String
        get() = sp.getString(KEY_KEY, "") ?: ""
        set(v) = sp.edit().putString(KEY_KEY, v).apply()

    var baseUrl: String
        get() = sp.getString(KEY_BASE, "") ?: ""
        set(v) = sp.edit().putString(KEY_BASE, v).apply()

    var apiUser: String
        get() = sp.getString(KEY_USER, "") ?: ""
        set(v) = sp.edit().putString(KEY_USER, v).apply()

    var customName: String
        get() = sp.getString(KEY_CUSTOM_NAME, "") ?: ""
        set(v) = sp.edit().putString(KEY_CUSTOM_NAME, v).apply()

    var manualCity: String
        get() = sp.getString(KEY_CITY, "") ?: ""
        set(v) = sp.edit().putString(KEY_CITY, v).apply()

    // ---- 主题 ----
    var theme: String
        get() = sp.getString(KEY_THEME, THEME_OPPO) ?: THEME_OPPO
        set(v) = sp.edit().putString(KEY_THEME, v).apply()

    /** 悬浮底拦不透明度 0-100 */
    var navAlpha: Int
        get() = sp.getInt(KEY_NAV_ALPHA, 55)
        set(v) = sp.edit().putInt(KEY_NAV_ALPHA, v.coerceIn(0, 100)).apply()

    // ---- 引导 ----
    var onboarded: Boolean
        get() = sp.getBoolean(KEY_ONBOARDED, false)
        set(v) = sp.edit().putBoolean(KEY_ONBOARDED, v).apply()

    var lastLat: Float
        get() = sp.getFloat(KEY_LAT, 0f)
        set(v) = sp.edit().putFloat(KEY_LAT, v).apply()

    var lastLng: Float
        get() = sp.getFloat(KEY_LNG, 0f)
        set(v) = sp.edit().putFloat(KEY_LNG, v).apply()

    var lastCity: String
        get() = sp.getString(KEY_LAST_CITY, "") ?: ""
        set(v) = sp.edit().putString(KEY_LAST_CITY, v).apply()

    var lastSummary: String
        get() = sp.getString(KEY_SUMMARY, "") ?: ""
        set(v) = sp.edit().putString(KEY_SUMMARY, v).apply()

    fun featureFlags(): FeatureFlags = FeatureFlags(
        realtime = sp.getBoolean("feat_realtime", true),
        hourly = sp.getBoolean("feat_hourly", true),
        daily = sp.getBoolean("feat_daily", true),
        air = sp.getBoolean("feat_air", true),
        indices = sp.getBoolean("feat_indices", true),
        alert = sp.getBoolean("feat_alert", true),
        minutely = sp.getBoolean("feat_minutely", true),
        notification = sp.getBoolean("feat_notification", false),
        astronomy = sp.getBoolean("feat_sunmoon", true)
    )

    fun setFeature(key: String, value: Boolean) = sp.edit().putBoolean(key, value).apply()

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
