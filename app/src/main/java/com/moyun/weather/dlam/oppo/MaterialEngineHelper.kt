package com.moyun.weather.dlam.oppo

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate

/**
 * OPPO物光引擎(Material Engine)助手
 * 提供动态取色、材质渲染、光影效果
 */
object MaterialEngineHelper {

    private const val TAG = "MaterialEngine"

    fun isSupported(): Boolean {
        return try {
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                (android.os.Build.MANUFACTURER.equals("OPPO", true) ||
                 android.os.Build.MANUFACTURER.equals("OnePlus", true))
        } catch (e: Exception) { false }
    }

    fun applyDynamicColor(context: Context, seedColor: Int) {
        try {
            if (isSupported()) {
                val prefs = context.getSharedPreferences("material_engine", 0)
                prefs.edit().putInt("seed_color", seedColor).apply()
                Log.d(TAG, "applyDynamicColor: #${Integer.toHexString(seedColor)}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "applyDynamicColor failed: ${e.message}")
        }
    }

    fun extractSeedColorFromWeather(weatherText: String, isNight: Boolean): Int {
        return when {
            weatherText.contains("雷") -> if (isNight) Color.parseColor("#1a1a2e") else Color.parseColor("#4a4a6a")
            weatherText.contains("雪") -> if (isNight) Color.parseColor("#2c3e50") else Color.parseColor("#a8c8e8")
            weatherText.contains("雨") -> if (isNight) Color.parseColor("#1a2a3a") else Color.parseColor("#5a8ab5")
            weatherText.contains("雾") || weatherText.contains("霾") -> Color.parseColor("#6a6a6a")
            weatherText.contains("阴") -> if (isNight) Color.parseColor("#2a2a3a") else Color.parseColor("#7a8a9a")
            weatherText.contains("云") -> if (isNight) Color.parseColor("#2a3a4a") else Color.parseColor("#8ab0d0")
            else -> if (isNight) Color.parseColor("#0a1628") else Color.parseColor("#4a90d9")
        }
    }

    fun isDarkMode(context: Context): Boolean {
        return (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    fun applyTheme(context: Context, weatherText: String) {
        try {
            val isNight = isDarkMode(context)
            val seedColor = extractSeedColorFromWeather(weatherText, isNight)
            applyDynamicColor(context, seedColor)
        } catch (e: Exception) {
            Log.w(TAG, "applyTheme failed: ${e.message}")
        }
    }
}
