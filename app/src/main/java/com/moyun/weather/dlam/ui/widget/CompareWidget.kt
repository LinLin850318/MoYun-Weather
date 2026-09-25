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
 * 双城天气对比小组件（4x2）。
 * 所有操作包裹runCatching，避免单个异常导致载入失败。
 */
class CompareWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, CompareActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        for (id in ids) {
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_compare)
                v.safeClick(R.id.widget_compare_root, pi)
                v.safeBg(R.id.widget_compare_root)

                val cities = runCatching { CityManager.cities() }.getOrNull() ?: emptyList()
                if (cities.size < 2) {
                    showEmpty(v)
                    manager.updateAppWidget(id, v)
                    return@runCatching
                }
                v.safeText(R.id.cc_city1, cities[0].name)
                v.safeText(R.id.cc_city2, cities[1].name)
                v.safeText(R.id.cc_temp1, "--")
                v.safeText(R.id.cc_temp2, "--")
                v.safeText(R.id.cc_text1, "加载中")
                v.safeText(R.id.cc_text2, "加载中")
                manager.updateAppWidget(id, v)

                // 异步获取天气数据
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    runCatching {
                        val d1 = runCatching {
                            OpenMeteoProvider.fetch(cities[0].geo(), FeatureFlags(), Credentials("", "", "", ""))
                        }.getOrNull()
                        val d2 = runCatching {
                            OpenMeteoProvider.fetch(cities[1].geo(), FeatureFlags(), Credentials("", "", "", ""))
                        }.getOrNull()
                        val v2 = RemoteViews(context.packageName, R.layout.widget_compare)
                        v2.safeClick(R.id.widget_compare_root, pi)
                        v2.safeBg(R.id.widget_compare_root)
                        v2.safeText(R.id.cc_city1, cities[0].name)
                        v2.safeText(R.id.cc_city2, cities[1].name)
                        d1?.now?.let {
                            v2.safeText(R.id.cc_temp1, "${it.temp}°")
                            v2.safeText(R.id.cc_text1, it.text)
                        } ?: v2.safeText(R.id.cc_text1, "获取失败")
                        d2?.now?.let {
                            v2.safeText(R.id.cc_temp2, "${it.temp}°")
                            v2.safeText(R.id.cc_text2, it.text)
                        } ?: v2.safeText(R.id.cc_text2, "获取失败")
                        manager.updateAppWidget(id, v2)
                    }
                }
            }
        }
    }

    private fun showEmpty(v: RemoteViews) {
        runCatching { v.setViewVisibility(R.id.cc_col1, View.GONE) }
        runCatching { v.setViewVisibility(R.id.cc_col2, View.GONE) }
        runCatching { v.setViewVisibility(R.id.cc_divider, View.GONE) }
        runCatching { v.setViewVisibility(R.id.cc_hint, View.VISIBLE) }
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

private fun RemoteViews.safeText(viewId: Int, text: String) {
    runCatching { setTextViewText(viewId, text) }
}

private fun RemoteViews.safeClick(viewId: Int, pi: PendingIntent) {
    runCatching { setOnClickPendingIntent(viewId, pi) }
}

private fun RemoteViews.safeBg(viewId: Int) {
    runCatching { setInt(viewId, "setBackgroundResource", R.drawable.widget_sky_bg) }
}
