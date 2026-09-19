package com.moyun.weather.dlam.ui.source

import android.content.Context
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController

/**
 * 地图图源管理：底图、雷达/云图叠加层、各 Key 型厂商凭据。
 * 供首次引导、关于页、功能页、雷达页复用。
 */
object MapSourceDialog {

    private data class Ov(val id: String, val name: String, val keySlot: String?)

    private val bases = listOf(
        PrefsManager.MAP_BASE_OSM to "OpenStreetMap（全球）",
        PrefsManager.MAP_BASE_AMAP to "高德地图（国内偏移优化）",
        PrefsManager.MAP_BASE_DARK to "Carto 深色"
    )

    private val overlays = listOf(
        Ov(PrefsManager.MAP_OVERLAY_RAINVIEWER, "RainViewer 雷达降水（全球·动画·免Key）", null),
        Ov(PrefsManager.MAP_OVERLAY_RAINVIEWER_SAT, "全球卫星云图（RainViewer 红外·动画·免Key）", null),
        Ov(PrefsManager.MAP_OVERLAY_NOAA, "NOAA NEXRAD 雷达（美国本土·免Key）", null),
        Ov(PrefsManager.MAP_OVERLAY_OWM, "OpenWeatherMap 全球降水（需 OWM Key）", PrefsManager.MAP_KEY_OWM),
        Ov(PrefsManager.MAP_OVERLAY_TOMORROW, "Tomorrow.io 降水强度（需 Key）", PrefsManager.MAP_KEY_TOMORROW),
        Ov(PrefsManager.MAP_OVERLAY_QWEATHER, "和风天气地图（企业版瓦片，暂未开放）", "qweather_disabled"),
        Ov(PrefsManager.MAP_OVERLAY_XWEATHER, "Xweather / Aeris 雷达（需 Client ID + Secret）", "xweather")
    )

    fun show(context: Context, onSaved: (() -> Unit)? = null) {
        val prefs = MoyunApp.prefs
        val p = ThemeController.current()
        val pad = UiKit.dp(16f)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, 0)
        }
        fun title(t: String) = TextView(context).apply {
            text = t; textSize = 14f; setTextColor(p.textColor)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, UiKit.dp(10f), 0, UiKit.dp(4f))
        }

        // 底图
        root.addView(title("底图"))
        val baseGroup = RadioGroup(context)
        val baseBtns = bases.map { (baseId, name) ->
            val rb = RadioButton(context).apply {
                text = name; setTextColor(p.textColor); setId(ViewIdGen.next()); tag = baseId
                if (baseId == prefs.mapBase) isChecked = true
            }
            baseGroup.addView(rb)
            rb
        }
        root.addView(baseGroup)

        // 叠加层
        root.addView(title("雷达 / 云图叠加层"))
        val ovGroup = RadioGroup(context)
        overlays.forEach { ov ->
            val disabled = ov.keySlot == "qweather_disabled"
            ovGroup.addView(RadioButton(context).apply {
                text = ov.name; setTextColor(p.textColor); tag = ov.id
                setId(ViewIdGen.next())
                if (ov.id == prefs.mapOverlay) isChecked = true
                isEnabled = !disabled
            })
        }
        root.addView(ovGroup)

        // Key 输入
        root.addView(title("Key 型图源凭据（不填则对应图层锁定，免Key图层不受影响）"))
        val owmEdit = keyField(context, "OpenWeatherMap App ID", prefs.mapKey(PrefsManager.MAP_KEY_OWM))
        val twEdit = keyField(context, "Tomorrow.io API Key", prefs.mapKey(PrefsManager.MAP_KEY_TOMORROW))
        val xidEdit = keyField(context, "Xweather / Aeris Client ID", prefs.mapKey(PrefsManager.MAP_KEY_XWEATHER_ID))
        val xsecEdit = keyField(context, "Xweather / Aeris Client Secret", prefs.mapKey(PrefsManager.MAP_KEY_XWEATHER_SECRET))
        listOf(owmEdit, twEdit, xidEdit, xsecEdit).forEach { root.addView(it.first) }

        root.addView(TextView(context).apply {
            text = "说明：免Key图层（RainViewer 雷达/云图、NOAA、OSM/高德底图）可直接使用；" +
                "OpenWeatherMap/Tomorrow/Xweather 填入 Key 后在地图右上角图层列表自动解锁。" +
                "风云/向日葵/EUMETSAT 等专用卫星与 Meteomatics/meteoblue/心知/彩云地图无公开免鉴权瓦片，未内置。"
            textSize = 11.5f; setTextColor(p.subTextColor)
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
        })

        val scroll = ScrollView(context).apply { addView(root) }

        MaterialAlertDialogBuilder(context)
            .setTitle("地图图源管理")
            .setView(scroll)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                baseBtns.firstOrNull { it.isChecked }?.let { prefs.mapBase = it.tag as String }
                for (i in 0 until ovGroup.childCount) {
                    val b = ovGroup.getChildAt(i) as RadioButton
                    if (b.isChecked) { prefs.mapOverlay = b.tag as String; break }
                }
                prefs.setMapKey(PrefsManager.MAP_KEY_OWM, owmEdit.second.text.toString())
                prefs.setMapKey(PrefsManager.MAP_KEY_TOMORROW, twEdit.second.text.toString())
                prefs.setMapKey(PrefsManager.MAP_KEY_XWEATHER_ID, xidEdit.second.text.toString())
                prefs.setMapKey(PrefsManager.MAP_KEY_XWEATHER_SECRET, xsecEdit.second.text.toString())
                onSaved?.invoke()
            }
            .show()
    }

    private fun keyField(context: Context, hint: String, value: String): Pair<LinearLayout, EditText> {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, UiKit.dp(6f), 0, 0)
        }
        box.addView(TextView(context).apply { text = hint; textSize = 12f; setTextColor(ThemeController.current().subTextColor) })
        val edit = EditText(context).apply {
            setText(value); setSingleLine(true); textSize = 13f
            setTextColor(ThemeController.current().textColor)
        }
        box.addView(edit)
        return box to edit
    }

    private object ViewIdGen {
        private var v = 0x7f010000
        fun next(): Int = v++
    }
}
