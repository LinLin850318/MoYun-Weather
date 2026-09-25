package com.moyun.weather.dlam.oppo

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.util.Log

/**
 * OPPO小布建议(Breeno Suggestions)内容提供者
 * 向小布助手提供天气建议卡片数据
 */
class BreenoSuggestionProvider : ContentProvider() {

    companion object {
        private const val TAG = "BreenoSuggestion"
        private const val AUTHORITY = "com.moyun.weather.dlam.breeno.suggestion"
        private const val CODE_SUGGESTION = 1
        private const val CODE_WEATHER = 2
        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "suggestion", CODE_SUGGESTION)
            addURI(AUTHORITY, "weather", CODE_WEATHER)
        }
    }

    override fun onCreate(): Boolean {
        Log.d(TAG, "BreenoSuggestionProvider created")
        return true
    }

    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor {
        return when (uriMatcher.match(uri)) {
            CODE_SUGGESTION -> buildSuggestionCursor()
            CODE_WEATHER -> buildWeatherCursor()
            else -> MatrixCursor(arrayOf("id", "title", "content", "icon", "intent"))
        }
    }

    private fun buildSuggestionCursor(): Cursor {
        val cursor = MatrixCursor(arrayOf("id", "title", "content", "icon", "intent", "category", "priority"))
        try {
            val prefs = context?.getSharedPreferences("weather_prefs", 0)
            val city = prefs?.getString("current_city", "我的位置") ?: "我的位置"
            val temp = prefs?.getString("current_temp", "--") ?: "--"
            val text = prefs?.getString("current_text", "晴") ?: "晴"
            cursor.addRow(arrayOf("1", "$city 天气", "$text $temp°", "weather",
                "moyunweather://weather", "weather", "5"))
            cursor.addRow(arrayOf("2", "今日天气提醒", "点击查看详细天气", "alert",
                "moyunweather://alert", "weather", "3"))
        } catch (e: Exception) {
            Log.w(TAG, "buildSuggestionCursor failed: ${e.message}")
        }
        return cursor
    }

    private fun buildWeatherCursor(): Cursor {
        val cursor = MatrixCursor(arrayOf("city", "temp", "text", "high", "low", "aqi", "update_time"))
        try {
            val prefs = context?.getSharedPreferences("weather_prefs", 0)
            cursor.addRow(arrayOf(
                prefs?.getString("current_city", "") ?: "",
                prefs?.getString("current_temp", "") ?: "",
                prefs?.getString("current_text", "") ?: "",
                prefs?.getString("today_high", "") ?: "",
                prefs?.getString("today_low", "") ?: "",
                prefs?.getString("current_aqi", "") ?: "",
                System.currentTimeMillis().toString()
            ))
        } catch (e: Exception) {
            Log.w(TAG, "buildWeatherCursor failed: ${e.message}")
        }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.breeno.suggestion"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
