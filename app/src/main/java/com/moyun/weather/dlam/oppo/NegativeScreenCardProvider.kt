package com.moyun.weather.dlam.oppo

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.util.Log

/**
 * OPPO负一屏(Negative Screen)卡片提供者
 * 向负一屏提供天气卡片数据
 */
class NegativeScreenCardProvider : ContentProvider() {

    companion object {
        private const val TAG = "NegativeScreenCard"
        private const val AUTHORITY = "com.moyun.weather.dlam.negative.card"
    }

    override fun onCreate(): Boolean {
        Log.d(TAG, "NegativeScreenCardProvider created")
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        return when (method) {
            "getCardData" -> buildCardData()
            "getCardList" -> buildCardList()
            else -> null
        }
    }

    private fun buildCardData(): Bundle {
        val bundle = Bundle()
        try {
            val prefs = context?.getSharedPreferences("weather_prefs", 0)
            bundle.putString("card_type", "weather")
            bundle.putString("card_name", "天气")
            bundle.putString("city", prefs?.getString("current_city", "我的位置"))
            bundle.putString("temp", prefs?.getString("current_temp", "--"))
            bundle.putString("text", prefs?.getString("current_text", "晴"))
            bundle.putString("high", prefs?.getString("today_high", "--"))
            bundle.putString("low", prefs?.getString("today_low", "--"))
            bundle.putString("icon", prefs?.getString("current_icon", "w_clear"))
            bundle.putLong("update_time", System.currentTimeMillis())
            bundle.putInt("card_size", 2) // 1=小, 2=中, 3=大
        } catch (e: Exception) {
            Log.w(TAG, "buildCardData failed: ${e.message}")
        }
        return bundle
    }

    private fun buildCardList(): Bundle {
        val bundle = Bundle()
        bundle.putStringArray("card_types", arrayOf("weather", "weather_alert", "weather_forecast"))
        bundle.putStringArray("card_names", arrayOf("实时天气", "气象预警", "多日预报"))
        return bundle
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, sa: Array<out String>?, so: String?): Cursor
        = MatrixCursor(arrayOf("result"))
    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.negative.card"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, sa: Array<out String>?): Int = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, sa: Array<out String>?): Int = 0
}
