package com.moyun.weather.dlam.ui.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.util.AppLogger

/**
 * 小组件统一刷新入口。
 *
 * ## 修复“大部分小组件不实时更新”
 * 之前 [WidgetUpdateService] 逐个 `sendBroadcast(Intent(context, clazz))` 直接拉起 Provider，
 * 在部分 ROM（尤其后台限制严格的 OPPO/小米/vivo）会被拦截，导致组件停在旧数据。
 *
 * 现在统一走本对象的 [refreshAll]：
 * 1. 对**每个 Provider** 用 `getAppWidgetIds` 遍历，只要有实例就发标准 `ACTION_APPWIDGET_UPDATE`
 *    广播（带 ids extra），这是 AppWidget 框架最可靠的触发方式；
 * 2. 同时把全厂商服务卡片（OPPO AppCard / vivo 原子 / 荣耀 / 小米 / 华为 / 三星）广播再发一遍；
 * 3. 用 [schedule] 注册 AlarmManager 每 30 分钟兜底刷新（`updatePeriodMillis` 最小 30 分钟、
 *    且厂商常裁剪，Alarm 是更可靠的兜底）。
 *
 * 所有操作均可安全重复调用，内部逐项 try/catch。
 */
object WidgetRefresher {

    /** 全部小组件 Provider（新增组件时同步登记），并绑定统一的整卡绘制类型 */
    private val ALL_PROVIDERS: List<Pair<Class<*>, VendorWidgetKind>> = listOf(
        WeatherWidget::class.java to VendorWidgetKind.LARGE,
        OppoCardWidget::class.java to VendorWidgetKind.CARD,
        CompareWidget::class.java to VendorWidgetKind.COMPARE,
        RealtimeTinyWidget::class.java to VendorWidgetKind.TINY,
        RealtimeSmallWidget::class.java to VendorWidgetKind.SMALL,
        RealtimeMediumWidget::class.java to VendorWidgetKind.MEDIUM,
        RealtimeLargeWidget::class.java to VendorWidgetKind.LARGE,
        DailyWidget::class.java to VendorWidgetKind.DAILY,
        SunriseMediumWidget::class.java to VendorWidgetKind.SUNRISE,
        SunriseSmallWidget::class.java to VendorWidgetKind.SUNRISE,
        UvWidget::class.java to VendorWidgetKind.UV,
        AlertWidget::class.java to VendorWidgetKind.ALERT,
        TyphoonWidget::class.java to VendorWidgetKind.TYPHOON
    )

    /**
     * 立即刷新全部小组件（含厂商服务卡片广播）。
     *
     * 不再只发 APPWIDGET_UPDATE 广播：OPPO/ColorOS 在应用升级后会限制后台广播，
     * 旧组件容易继续停留在升级前的 RemoteViews（表现为旧排版、旧底图、底部标题残留）。
     * 这里直接对每个已存在的组件调用整卡位图更新，广播仅用于厂商卡片中心。
     */
    fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        for ((clazz, kind) in ALL_PROVIDERS) {
            try {
                val cn = ComponentName(context, clazz)
                val ids = mgr.getAppWidgetIds(cn)
                if (ids.isNotEmpty()) {
                    VendorWidgets.update(context, mgr, ids, kind)
                    context.sendBroadcast(Intent(context, clazz).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    })
                }
            } catch (e: Exception) {
                AppLogger.logErrorWithStack("WidgetRefresher", "刷新 ${clazz.simpleName} 失败", e)
            }
        }
        sendVendorCardUpdate(context)
    }

    /** 发送全厂商服务卡片更新广播 */
    private fun sendVendorCardUpdate(context: Context) {
        val cardIds = arrayOf(
            "weather_classic", "weather_compare", "weather_realtime_tiny",
            "weather_realtime_small", "weather_realtime_medium", "weather_realtime_large",
            "weather_daily", "weather_sunrise_small", "weather_sunrise_medium",
            "weather_uv", "weather_alert", "weather_typhoon"
        )
        send(context, "android.appcard.action.APPCARD_UPDATE", "com.oplus.appcard", cardIds, "cardIds")
        send(context, "com.vivo.atomwidget.action.UPDATE", "com.vivo.atomwidget", cardIds, "widgetIds")
        send(context, "com.hihonor.servicewidget.action.UPDATE", "com.hihonor.servicewidget", cardIds, "cardIds")
        send(context, "com.miui.widget.action.UPDATE", "com.miui.home", cardIds, "widgetIds")
        send(context, "com.huawei.widget.action.UPDATE", "com.huawei.android.launcher", cardIds, "cardIds")
        send(context, "com.samsung.widget.action.UPDATE", "com.sec.android.app.launcher", cardIds, "cardIds")
    }

    private fun send(context: Context, action: String, pkg: String, ids: Array<String>, key: String) {
        try {
            context.sendBroadcast(Intent(action).apply {
                setPackage(pkg)
                putExtra("packageName", context.packageName)
                putExtra(key, ids)
            })
        } catch (_: Exception) { /* 非对应厂商设备忽略 */ }
    }

    /**
     * 注册 AlarmManager 兜底刷新（每 30 分钟）。
     * 与 `updatePeriodMillis` 互补，绕开厂商对周期更新的裁剪。
     */
    fun schedule(context: Context) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = alarmPi(context)
            val interval = 30 * 60 * 1000L
            am.setInexactRepeating(
                AlarmManager.RTC,
                System.currentTimeMillis() + interval,
                interval,
                pi
            )
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("WidgetRefresher", "注册 Alarm 失败", e)
        }
    }

    private fun alarmPi(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0xA11A,
            Intent(context, WidgetAlarmReceiver::class.java).apply {
                action = ACTION_ALARM_REFRESH
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /**
     * 小组件上「刷新」按钮的点击 PendingIntent。
     *
     * RemoteViews 必须挂载**真实可点击的 View 元素** + PendingIntent 才能响应用户点击；
     * 此前小组件无任何按钮元素，用户无法手动刷新/切换。点击后触发一次全量刷新。
     */
    fun buttonPi(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0xB0770,
            Intent(context, WidgetAlarmReceiver::class.java).apply {
                action = ACTION_BUTTON_REFRESH
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    // 注：原cityPi()（切换城市按钮的 PendingIntent）已随该按钮一并移除。
    // 原因：它的唯一用途就是给已删除的 R.id.widget_switch_city 挂点击事件；
    // 视图没了以后再调用只会凭空创建一个无人引用的 PendingIntent（纯浪费，且误导后来人）。
    // 下方 cycleCity() / ACTION_SWITCH_CITY 作为「桌面换城市」能力保留，见其注释。

    /** 小组件上「切换样式」按钮的点击 PendingIntent。 */
    fun stylePi(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0x57E1,
            Intent(context, WidgetAlarmReceiver::class.java).apply {
                action = ACTION_SWITCH_STYLE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /**
     * 循环切换到「下一个城市」。
     *
     * 候选序列 = [跟随定位] + [已保存城市...]，首项即「当前位置」。
     *
     * ## 保留原因（按钮已移除，逻辑仍留）
     * 「切换城市」按钮按产品需求已从所有布局删除，本方法**当前没有 UI 入口**。
     * 但它承载了「城市切换 → 取数 → 落盘 → 二次刷新」这条链里最易错的一段
     * （见下方关于 widgetPendingCity 的说明），删除后再接回来需要重新踩一遍坑。
     * 因此保留为可复用能力：后续若在通知栏动作、组件右键菜单或新组件上做换城市，
     * 直接 `WidgetRefresher.cycleCity()` + 发 [ACTION_SWITCH_CITY] 即可，无需重写取数时序。
     *
     * ## 关键修复：不再直接写`widgetCity`
     * 旧实现在这里 `prefs.widgetCity = name`，而此时温度/AQI/天气**仍是上一座城市的**，
     * 于是所有组件立刻显示成「新城市名 + 旧城市天气」，例如"舒兰 11° 阴"配"北京"的名字；
     * 若后续取数失败（离线/超时），这个错配还会**永久停留**在桌面。
     * 现在只登记 [PrefsManager.widgetPendingCity]，由 [WidgetData.writeSnapshot]
     * 在拿到该城市真实数据后统一落盘，保证「城市名与数据同源同刻」。
     *
     * @return 切换后的城市显示名（供调用方做日志/提示，不直接写入快照）
     */
    fun cycleCity(): String {
        val cities = CityManager.cities()
        val n = cities.size + 1 // 0 号位 = 跟随定位
        val cur = CityManager.selectedIndex()
        val curPos = if (cur < 0) 0 else (cur + 1).coerceAtMost(n - 1)
        val nextPos = (curPos + 1) % n
        val nextSel = nextPos - 1
        CityManager.setSelected(nextSel)
        val name = cities.getOrNull(nextSel)?.name?.ifBlank { "我的位置" } ?: "我的位置"
        // 只登记意图，不写city —— 避免"新名字 + 旧数据"
        runCatching { MoyunApp.prefs.widgetPendingCity = name }
        return name
    }

    /**
     * 「切换样式」按钮：在「厂商原生卡片效果」与「自研引擎实时天色」之间切换。
     */
    fun cycleStyle(): String {
        val cur = runCatching { MoyunApp.prefs.widgetCardMode }
            .getOrDefault(PrefsManager.WIGET_CARD_VENDOR)
        val next = if (cur == PrefsManager.WIGET_CARD_SKY)
            PrefsManager.WIGET_CARD_VENDOR else PrefsManager.WIGET_CARD_SKY
        runCatching { MoyunApp.prefs.widgetCardMode = next }
        return next
    }

    const val ACTION_ALARM_REFRESH = "com.moyun.weather.dlam.widget.ALARM_REFRESH"
    const val ACTION_BUTTON_REFRESH = "com.moyun.weather.dlam.widget.BUTTON_REFRESH"
    const val ACTION_SWITCH_CITY = "com.moyun.weather.dlam.widget.SWITCH_CITY"
    const val ACTION_SWITCH_STYLE = "com.moyun.weather.dlam.widget.SWITCH_STYLE"
}
