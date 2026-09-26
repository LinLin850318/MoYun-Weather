package com.moyun.weather.dlam.ui.source

import android.content.Context
import android.view.Gravity
import android.view.ContextThemeWrapper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController

/**
 * 地图图源管理：底图、雷达/云图/温雨雪叠加层、各 Key 型厂商凭据。
 * 供首次引导、关于页、功能页、雷达页复用。
 *
 * 弹窗固定使用浅色表面 + 深色文字（Theme.MoYun.Dialog），
 * 避免在深色/BiliPil 等主题下出现文字与背景同色不可读的硬编码问题。
 */
object MapSourceDialog {

    private val TEXT get() = ThemeController.current().textColor
    private val SUB get() = ThemeController.current().subTextColor

    private data class Ov(val id: String, val name: String, val enabled: Boolean = true)

    private val bases = listOf(
        PrefsManager.MAP_BASE_OSM to "OpenStreetMap（全球）",
        PrefsManager.MAP_BASE_AMAP to "高德地图（国内偏移优化）",
        PrefsManager.MAP_BASE_DARK to "Carto 深色"
    )

    private val overlays = listOf(
        Ov(PrefsManager.MAP_OVERLAY_RAINVIEWER, "RainViewer 雷达降水（全球·动画·免Key）"),
        Ov(PrefsManager.MAP_OVERLAY_RAINVIEWER_SAT, "全球卫星云图（RainViewer 红外·免Key）"),
        Ov(PrefsManager.MAP_OVERLAY_NOAA, "NOAA NEXRAD 雷达（美国本土·免Key）"),
        Ov(PrefsManager.MAP_OVERLAY_OWM, "OpenWeatherMap 降水（需 OWM Key）"),
        Ov(PrefsManager.MAP_OVERLAY_OWM_SNOW, "OpenWeatherMap 积雪（需 OWM Key）"),
        Ov(PrefsManager.MAP_OVERLAY_OWM_CLOUDS, "OpenWeatherMap 云量（需 OWM Key）"),
        Ov(PrefsManager.MAP_OVERLAY_OWM_WIND, "OpenWeatherMap 风场（需 OWM Key）"),
        Ov(PrefsManager.MAP_OVERLAY_OWM_TEMP, "OpenWeatherMap 温度（需 OWM Key）"),
        Ov(PrefsManager.MAP_OVERLAY_TOMORROW, "Tomorrow.io 降水强度（需 Key）"),
        Ov(PrefsManager.MAP_OVERLAY_TOMORROW_TEMP, "Tomorrow.io 温度（需 Key）"),
        Ov(PrefsManager.MAP_OVERLAY_XWEATHER, "Xweather / Aeris 雷达（需 ID + Secret）"),
        Ov(PrefsManager.MAP_OVERLAY_WINDY_SAT, "Windy 卫星云图（全球·免Key）"),
        Ov(PrefsManager.MAP_OVERLAY_WINDY_RADAR, "Windy 雷达降水（全球·免Key）"),
        Ov(PrefsManager.MAP_OVERLAY_QWEATHER, "和风天气地图（企业版瓦片，暂未开放）", enabled = false)
    )

    fun show(context: Context, onSaved: (() -> Unit)? = null) {
        val dc = context
        val palette = ThemeController.current()
        val prefs = MoyunApp.prefs
        val pad = UiKit.dp(16f)

        val dialog = android.app.Dialog(dc)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val root = LinearLayout(dc).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = ThemeController.dialogCard(palette)
        }

        // 标题栏：标题 + 明显的X关闭按钮
        val titleBar = LinearLayout(dc).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        titleBar.addView(TextView(dc).apply {
            text = "地图图源管理"
            textSize = 17f
            setTextColor(palette.textColor)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        // 大尺寸X关闭按钮，48dp触摸区域
        val closeBtn = android.widget.ImageButton(dc).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setPadding(UiKit.dp(8f), UiKit.dp(8f), UiKit.dp(8f), UiKit.dp(8f))
            scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(40f), UiKit.dp(40f))
            setOnClickListener { dialog.dismiss() }
            contentDescription = "关闭"
        }
        titleBar.addView(closeBtn)
        root.addView(titleBar)

        // 分割线（TextView替代裸View）
        root.addView(TextView(dc).apply {
            setBackgroundColor(palette.dividerColor)
            text = ""
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(1f)
            ).apply { setMargins(0, UiKit.dp(8f), 0, UiKit.dp(8f)) }
        })

        fun title(t: String) = TextView(dc).apply {
            text = t; textSize = 14f; setTextColor(palette.textColor)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, UiKit.dp(10f), 0, UiKit.dp(4f))
        }

        root.addView(title("底图"))
        val baseGroup = RadioGroup(dc)
        val baseBtns = bases.map { (baseId, name) ->
            RadioButton(dc).apply {
                text = name; setTextColor(palette.textColor); setId(ViewIdGen.next()); tag = baseId
                setPadding(0, UiKit.dp(6f), 0, UiKit.dp(6f))
                if (baseId == prefs.mapBase) isChecked = true
                baseGroup.addView(this)
            }
        }
        root.addView(baseGroup)

        root.addView(title("雷达 / 云图 / 温雨雪叠加层"))
        val ovGroup = RadioGroup(dc)
        overlays.forEach { ov ->
            ovGroup.addView(RadioButton(dc).apply {
                text = ov.name; setTextColor(palette.textColor); tag = ov.id; setId(ViewIdGen.next())
                setPadding(0, UiKit.dp(6f), 0, UiKit.dp(6f))
                if (ov.id == prefs.mapOverlay) isChecked = true
                isEnabled = ov.enabled
            })
        }
        root.addView(ovGroup)

        root.addView(title("Key 型图源凭据（不填则对应图层锁定，免Key图层不受影响）"))
        val owmEdit = keyField(dc, "OpenWeatherMap App ID（含降水/积雪/云量/风/温度）", prefs.mapKey(PrefsManager.MAP_KEY_OWM))
        val twEdit = keyField(dc, "Tomorrow.io API Key（降水/温度）", prefs.mapKey(PrefsManager.MAP_KEY_TOMORROW))
        val xidEdit = keyField(dc, "Xweather / Aeris Client ID", prefs.mapKey(PrefsManager.MAP_KEY_XWEATHER_ID))
        val xsecEdit = keyField(dc, "Xweather / Aeris Client Secret", prefs.mapKey(PrefsManager.MAP_KEY_XWEATHER_SECRET))
        listOf(owmEdit, twEdit, xidEdit, xsecEdit).forEach { root.addView(it.first) }

        root.addView(TextView(dc).apply {
            text = "说明：免Key图层（RainViewer 雷达/云图、NOAA、OSM/高德底图）可直接使用；" +
                "OpenWeatherMap/Tomorrow/Xweather 填入 Key 后在地图图层列表自动解锁。" +
                "台风路径请使用功能页「台风路径图」（中央气象台官方数据，免Key）。"
            textSize = 11.5f; setTextColor(palette.subTextColor)
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
        })

        // 底部按钮栏：保存 + 关闭（使用 TextView + 显式 GradientDrawable，
        // 避免 Material 主题下 Button 被自动替换为 MaterialButton 出现白块/白字）
        val btnBar = LinearLayout(dc).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, UiKit.dp(8f), 0, 0)
        }
        val cancelBtn = TextView(dc).apply {
            text = "关闭"
            textSize = 14f
            setTextColor(palette.subTextColor)
            setPadding(UiKit.dp(16f), UiKit.dp(10f), UiKit.dp(16f), UiKit.dp(10f))
            setOnClickListener { dialog.dismiss() }
        }
        // 根据 accent 亮度自动选择文字颜色，杜绝白字白底
        val accent = palette.accentColor
        val lum = (0.299f * android.graphics.Color.red(accent) +
                0.587f * android.graphics.Color.green(accent) +
                0.114f * android.graphics.Color.blue(accent)) / 255f
        val saveTextColor = if (lum > 0.6f) 0xFF1F1F1F.toInt() else 0xFFFFFFFF.toInt()
        val saveBg = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = UiKit.dp(10f).toFloat()
            setColor(accent)
        }
        val saveBtn = TextView(dc).apply {
            text = "保存"
            textSize = 14f
            // 修复：OPPO/ColorOS 主题 accentColor 为白色，白底白字会显示成「右下角白块」
            setTextColor(
                if (androidx.core.graphics.ColorUtils.calculateLuminance(palette.accentColor) > 0.5f)
                    0xFF1E2327.toInt() else 0xFFFFFFFF.toInt()
            )
            setBackgroundColor(palette.accentColor)
            setPadding(UiKit.dp(20f), UiKit.dp(10f), UiKit.dp(20f), UiKit.dp(10f))
            setOnClickListener {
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
                dialog.dismiss()
            }
        }
        btnBar.addView(cancelBtn)
        btnBar.addView(saveBtn)
        root.addView(btnBar)

        val scroll = ScrollView(dc).apply { addView(root); setBackgroundColor(android.graphics.Color.TRANSPARENT) }
        dialog.setContentView(scroll)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.92f).toInt(),
            (context.resources.displayMetrics.heightPixels * 0.85f).toInt()
        )
        dialog.show()
        // 根背景透明，磨砂模糊由窗口提供
        root.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(dialog.window, palette)
    }

    private fun keyField(context: Context, hint: String, value: String): Pair<LinearLayout, EditText> {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, UiKit.dp(6f), 0, 0)
        }
        box.addView(TextView(context).apply { text = hint; textSize = 12f; setTextColor(SUB) })
        val edit = EditText(context).apply {
            setText(value); setSingleLine(true); textSize = 13f; setTextColor(TEXT)
            setHintTextColor(SUB)
        }
        box.addView(edit)
        return box to edit
    }

    private object ViewIdGen {
        private var v = 0x7f020000
        fun next(): Int = v++
    }
}
