package com.moyun.weather.dlam.notif

import android.content.Context
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.WeatherRepository
import com.moyun.weather.dlam.util.AppLogger
import com.tencent.mmkv.MMKV
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 特别关注城市预警巡检：遍历关注城市，出现新预警时推送通知。
 * 按「日期 + 城市 + 预警标题」去重，同一条预警当天不重复提醒；
 * 当前选中城市由主天气流程负责，此处跳过以免重复。
 */
object FavoriteAlertWatcher {

    private const val KEY_PREFIX = "fav_alert_"
    private val kv: MMKV by lazy { MMKV.mmkvWithID("moyun_favorite_alerts") }

    suspend fun check(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val favs = CityManager.favorites()
            if (favs.isEmpty()) return@runCatching
            val currentName = CityManager.selected()?.name
            val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

            favs.forEach { c ->
                // 当前选中城市的预警已由主流程处理，避免重复通知
                if (c.name == currentName) return@forEach
                val data = WeatherRepository.loadForGeo(c.geo()) ?: return@forEach
                data.alerts.forEach { a ->
                    val key = "$KEY_PREFIX${day}_${c.name}_${a.title}"
                    if (kv.decodeBool(key, false)) return@forEach
                    kv.encode(key, true)
                    WeatherNotifier.postFavoriteAlert(
                        context.applicationContext,
                        c.name,
                        a.title,
                        a.level,
                        a.content
                    )
                    AppLogger.logDataLoad("特别关注城市「${c.name}」发布预警：${a.title}")
                }
            }
        }.onFailure {
            AppLogger.logErrorWithStack("Favorite", "关注城市预警巡检失败", it)
        }
    }
}
