package com.moyun.weather.dlam.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.model.FeatureFlags
import com.moyun.weather.dlam.data.provider.Credentials
import com.moyun.weather.dlam.data.provider.OpenMeteoProvider
import com.moyun.weather.dlam.ui.city.CompareActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 双城天气对比小组件（4x2）：展示收藏城市前两座的城市名 / 气温 / 天气。
 * 数据走免 Key 的 Open-Meteo；不足两座城市时提示去城市管理。点击进入双城对比页。
 */
class CompareWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) {
            val views = RemoteViews(context.packageName, R.layout.widget_compare)
            val pi = PendingIntent.getActivity(
                context, 0,
                Intent(context, CompareActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_compare_root, pi)

            val cities = CityManager.cities()
            if (cities.size < 2) {
                showEmpty(views)
                manager.updateAppWidget(id, views)
                continue
            }
            views.setTextViewText(R.id.cc_city1, cities[0].name)
            views.setTextViewText(R.id.cc_city2, cities[1].name)
            views.setTextViewText(R.id.cc_temp1, "--")
            views.setTextViewText(R.id.cc_temp2, "--")
            views.setTextViewText(R.id.cc_text1, "加载中")
            views.setTextViewText(R.id.cc_text2, "加载中")
            manager.updateAppWidget(id, views)

            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val d1 = runCatching {
                    OpenMeteoProvider.fetch(cities[0].geo(), FeatureFlags(), Credentials("", "", "", ""))
                }.getOrNull()
                val d2 = runCatching {
                    OpenMeteoProvider.fetch(cities[1].geo(), FeatureFlags(), Credentials("", "", "", ""))
                }.getOrNull()
                d1?.now?.let {
                    views.setTextViewText(R.id.cc_temp1, "${it.temp}°")
                    views.setTextViewText(R.id.cc_text1, it.text)
                } ?: views.setTextViewText(R.id.cc_text1, "获取失败")
                d2?.now?.let {
                    views.setTextViewText(R.id.cc_temp2, "${it.temp}°")
                    views.setTextViewText(R.id.cc_text2, it.text)
                } ?: views.setTextViewText(R.id.cc_text2, "获取失败")
                manager.updateAppWidget(id, views)
            }
        }
    }

    private fun showEmpty(views: RemoteViews) {
        views.setViewVisibility(R.id.cc_col1, View.GONE)
        views.setViewVisibility(R.id.cc_col2, View.GONE)
        views.setViewVisibility(R.id.cc_divider, View.GONE)
        views.setViewVisibility(R.id.cc_hint, View.VISIBLE)
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val cn = ComponentName(context, CompareWidget::class.java)
            runCatching {
                val ids = mgr.getAppWidgetIds(cn)
                if (ids.isNotEmpty()) {
                    context.sendBroadcast(Intent(context, CompareWidget::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    })
                }
            }
        }
    }
}
