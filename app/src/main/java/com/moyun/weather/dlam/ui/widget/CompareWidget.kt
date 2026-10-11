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
 *
 * ## 修复“不实时更新 / 不显示信息”
 * 1. **不再只依赖一次异步拉取**：AppWidgetProvider 进程可能随时被杀，异步 Coroutine 结果
 *    丢失时组件就永远停在「加载中」。现在**先写入缓存快照（立即可显示）**，
 *    再异步拉取最新数据覆盖 —— 即便拉取失败也有可读内容。
 * 2. **写入跨进程缓存**：拉取成功后把两城快照写入 [WidgetData] 共享存储，
 *    下次 onUpdate（厂商卡片广播 / 定时 / 打开 APP）无需网络即可立即显示。
 * 3. **onReceive 支持自定义刷新 action**：APP 内数据刷新后主动通知本组件。
 * 4. 所有 RemoteViews 操作包 runCatching，单点异常不会导致「载入失败」。
 */
class CompareWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pi = clickPi(context)
        for (id in ids) {
            runCatching {
                val v = buildInitialViews(context, pi)
                manager.updateAppWidget(id, v)
                // 异步拉最新数据（失败也有缓存兜底，不会白屏）
                refreshAsync(context, manager, id, pi)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH -> {
                val mgr = AppWidgetManager.getInstance(context)
                val cn = ComponentName(context, CompareWidget::class.java)
                val ids = runCatching { mgr.getAppWidgetIds(cn) }.getOrDefault(IntArray(0))
                if (ids.isNotEmpty()) onUpdate(context, mgr, ids)
            }
        }
    }

    /** 立即用缓存快照构建视图（无网络也能显示） */
    private fun buildInitialViews(context: Context, pi: PendingIntent): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_compare)
        v.safeClick(R.id.widget_compare_root, pi)
        v.safeBg(R.id.widget_bg)
        v.setImageViewResource(
            R.id.widget_bg,
            cardBgRes(WidgetData.compareWeatherText(context), isNightNow("", ""))
        )
        v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
        v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
        v.safeAnimBg(R.id.widget_anim, WidgetWeatherAnim.animResFor(WidgetData.compareWeatherText(context)))

        val cities = runCatching { CityManager.cities() }.getOrNull() ?: emptyList()
        if (cities.size < 2) {
            showEmpty(v)
            return v
        }
        showContent(v)
        val snap = WidgetData.compareSnapshot(context)
        v.safeText(R.id.cc_city1, snap?.first?.city ?: cities[0].name)
        v.safeText(R.id.cc_city2, snap?.second?.city ?: cities[1].name)
        v.safeText(R.id.cc_temp1, snap?.first?.temp ?: "--")
        v.safeText(R.id.cc_temp2, snap?.second?.temp ?: "--")
        v.safeText(R.id.cc_text1, snap?.first?.text ?: "加载中")
        v.safeText(R.id.cc_text2, snap?.second?.text ?: "加载中")
        return v
    }

    /** 异步拉取两城最新实况并更新 + 写入缓存 */
    private fun refreshAsync(context: Context, manager: AppWidgetManager, id: Int, pi: PendingIntent) {
        val cities = runCatching { CityManager.cities() }.getOrNull() ?: return
        if (cities.size < 2) return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val d1 = runCatching {
                OpenMeteoProvider.fetch(cities[0].geo(), FeatureFlags(), Credentials("", "", "", ""))
            }.getOrNull()
            val d2 = runCatching {
                OpenMeteoProvider.fetch(cities[1].geo(), FeatureFlags(), Credentials("", "", "", ""))
            }.getOrNull()

            // 写入跨进程缓存：下次无需网络即可显示
            runCatching {
                WidgetData.saveCompareSnapshot(
                    context,
                    d1?.now?.temp?.let { "$it°" } ?: "--",
                    d1?.now?.text ?: "获取失败",
                    cities[0].name,
                    d2?.now?.temp?.let { "$it°" } ?: "--",
                    d2?.now?.text ?: "获取失败",
                    cities[1].name
                )
            }

            val v = RemoteViews(context.packageName, R.layout.widget_compare)
            v.safeClick(R.id.widget_compare_root, pi)
            v.safeBg(R.id.widget_bg)
        v.setImageViewResource(
            R.id.widget_bg,
            cardBgRes(WidgetData.compareWeatherText(context), isNightNow("", ""))
        )
            v.safeClick(R.id.widget_refresh, WidgetRefresher.buttonPi(context))
            v.safeClick(R.id.widget_switch_style, WidgetRefresher.stylePi(context))
            // 用两城中“更显著”的天气决定动画/背景
            v.safeAnimBg(R.id.widget_anim, WidgetWeatherAnim.animResFor(d1?.now?.text ?: d2?.now?.text ?: ""))
            showContent(v)
            v.safeText(R.id.cc_city1, cities[0].name)
            v.safeText(R.id.cc_city2, cities[1].name)
            if (d1?.now != null) {
                v.safeText(R.id.cc_temp1, "${d1.now.temp}°")
                v.safeText(R.id.cc_text1, d1.now.text)
            } else {
                v.safeText(R.id.cc_text1, "获取失败")
            }
            if (d2?.now != null) {
                v.safeText(R.id.cc_temp2, "${d2.now.temp}°")
                v.safeText(R.id.cc_text2, d2.now.text)
            } else {
                v.safeText(R.id.cc_text2, "获取失败")
            }
            runCatching { manager.updateAppWidget(id, v) }
        }
    }

    private fun clickPi(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, CompareActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun showEmpty(v: RemoteViews) {
        runCatching { v.setViewVisibility(R.id.cc_col1, View.GONE) }
        runCatching { v.setViewVisibility(R.id.cc_col2, View.GONE) }
        runCatching { v.setViewVisibility(R.id.cc_divider, View.GONE) }
        runCatching { v.setViewVisibility(R.id.cc_hint, View.VISIBLE) }
    }

    private fun showContent(v: RemoteViews) {
        runCatching { v.setViewVisibility(R.id.cc_col1, View.VISIBLE) }
        runCatching { v.setViewVisibility(R.id.cc_col2, View.VISIBLE) }
        runCatching { v.setViewVisibility(R.id.cc_divider, View.VISIBLE) }
        runCatching { v.setViewVisibility(R.id.cc_hint, View.GONE) }
    }

    companion object {
        const val ACTION_REFRESH = "com.moyun.weather.dlam.widget.COMPARE_REFRESH"

        fun refreshAll(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val cn = ComponentName(context, CompareWidget::class.java)
                if (mgr.getAppWidgetIds(cn).isNotEmpty()) {
                    context.sendBroadcast(Intent(context, CompareWidget::class.java).apply {
                        action = ACTION_REFRESH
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
    // 跟随当前组件样式换肤（多云底），避免样式切换后双城卡不跟随
    runCatching { setImageViewResource(viewId, WidgetWeatherAnim.widgetBgFor("多云")) }
}

/** 设置动画层资源；resId=0 时隐藏动画层 */
private fun RemoteViews.safeAnimBg(viewId: Int, resId: Int) {
    runCatching {
        if (resId != 0) {
            setImageViewResource(viewId, resId)
            setViewVisibility(viewId, View.VISIBLE)
        } else {
            setViewVisibility(viewId, View.GONE)
        }
    }
}
