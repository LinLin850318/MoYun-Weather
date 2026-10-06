package com.moyun.weather.dlam.ui.widget

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.util.AppLogger

/**
 * OPPO/ColorOS AppCard 服务卡片 ContentProvider
 * 使墨云天气出现在OPPO卡片中心，支持小/中/大三种尺寸服务卡片
 */
class WeatherAppCardProvider : ContentProvider() {

    companion object {
        private const val AUTHORITY = "com.moyun.weather.dlam.appcard.provider"
        private const val CARD_SMALL = 1
        private const val CARD_MIDDLE = 2
        private const val CARD_BIG = 3

        private val CARD_COLUMNS = arrayOf(
            "_id", "card_id", "card_name", "card_desc", "card_type", "card_size",
            "city_name", "temperature", "weather_text", "weather_icon",
            "high_temp", "low_temp", "humidity", "wind_text", "update_time",
            "aqi", "aqi_text", "uv_text", "sunrise", "sunset",
            "forecast_day1", "forecast_day1_high", "forecast_day1_low", "forecast_day1_icon",
            "forecast_day2", "forecast_day2_high", "forecast_day2_low", "forecast_day2_icon",
            "forecast_day3", "forecast_day3_high", "forecast_day3_low", "forecast_day3_icon",
            "alert_title", "alert_level", "background_color", "text_color", "click_action"
        )
    }

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, "card/small", CARD_SMALL)
        addURI(AUTHORITY, "card/middle", CARD_MIDDLE)
        addURI(AUTHORITY, "card/big", CARD_BIG)
        addURI(AUTHORITY, "card/#", CARD_MIDDLE)
    }

    override fun onCreate(): Boolean {
        AppLogger.logUserAction("AppCard", "WeatherAppCardProvider onCreate")
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
                       selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val cursor = MatrixCursor(CARD_COLUMNS)
        try {
            // 与 App 内其它小组件共用同一份快照，避免灵动卡片显示另一套数据
            val ctx = context
            val s = if (ctx != null) runCatching { WidgetData.snapshot(ctx) }.getOrNull() else null
            val prefs = MoyunApp.prefs
            val cityName = s?.city?.takeIf { it.isNotBlank() } ?: prefs.widgetCity.ifBlank { "我的位置" }
            val temp = s?.temp?.takeIf { it.isNotBlank() && it != "--" } ?: prefs.widgetTemp.ifBlank { "--" }
            val weatherText = s?.text?.takeIf { it.isNotBlank() } ?: prefs.widgetText.ifBlank { "晴" }
            val range = s?.range?.takeIf { it.isNotBlank() } ?: prefs.widgetRange.ifBlank { "" }
            val aqi = s?.aqi?.takeIf { it.isNotBlank() } ?: prefs.widgetAqi.ifBlank { "--" }
            val sunrise = s?.sunrise?.takeIf { it.isNotBlank() } ?: prefs.widgetSunrise.ifBlank { "--" }
            val sunset = s?.sunset?.takeIf { it.isNotBlank() } ?: prefs.widgetSunset.ifBlank { "--" }
            val aqiText = s?.aqiCategory?.takeIf { it.isNotBlank() }
                ?: prefs.widgetAqiCategory.ifBlank { "--" }
            val uvText = s?.uvLevel?.takeIf { it.isNotBlank() }
                ?: prefs.widgetUvLevel.ifBlank { "--" }

            // 区间字符串形如 "3° ~ 18°"：拆分后**按数值排序**，不依赖书写顺序，
            // 避免上游字段顺序变化导致 high/low 反转。
            var highTemp = "--"
            var lowTemp = "--"
            if (range.contains("~") || range.contains("/") || range.contains(" ")) {
                val nums = Regex("""-?\d{1,2}""").findAll(range)
                    .map { it.value.toIntOrNull() }
                    .filterNotNull()
                    .toList()
                if (nums.size >= 2) {
                    val lo = nums.min()
                    val hi = nums.max()
                    lowTemp = "$lo°"
                    highTemp = "$hi°"
                }
            }

            val cardSize = when (uriMatcher.match(uri)) {
                CARD_SMALL -> 1; CARD_MIDDLE -> 2; CARD_BIG -> 3; else -> 2
            }

            cursor.addRow(arrayOf<Any>(
                1, "weather_card", "墨云天气", "$cityName $temp° $weatherText", 2, cardSize,
                cityName, temp, weatherText, "100", highTemp, lowTemp, "--", "--", "",
                // aqi_text 展示"类别 + 数值"（旧实现无数据时伪造为"优"，属误导性降级）
                aqi, if (aqi == "--") "AQI --" else "$aqiText $aqi".trim(), uvText, sunrise, sunset,
                "今天", highTemp, lowTemp, "100",
                "明天", "--", "--", "100",
                "后天", "--", "--", "100",
                "", "", "#FF1A73E8", "#FFFFFFFF", "com.moyun.weather.dlam.VIEW_WEATHER"
            ))
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("AppCard", "query failed", e)
            cursor.addRow(arrayOf<Any>(
                1, "weather_card", "墨云天气", "我的位置 --° 晴", 2, 2,
                "我的位置", "--", "晴", "100", "--", "--", "--", "--", "",
                "--", "AQI --", "--", "--", "--",
                "今天", "--", "--", "100", "明天", "--", "--", "100",
                "后天", "--", "--", "100", "", "", "#FF1A73E8", "#FFFFFFFF",
                "com.moyun.weather.dlam.VIEW_WEATHER"
            ))
        }
        return cursor
    }

    override fun getType(uri: Uri) = "vnd.android.cursor.item/vnd.moyun.weather.card"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
