package com.moyun.weather.dlam.ui.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/** 桌面天气组件入口；卡片内容统一由 [VendorWidgets] 按实际尺寸整卡绘制。 */
class CompareWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        VendorWidgets.update(context, manager, ids, VendorWidgetKind.COMPARE)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        newOptions: android.os.Bundle
    ) {
        VendorWidgets.update(context, manager, intArrayOf(id), VendorWidgetKind.COMPARE)
    }
}
