package com.moyun.weather.dlam.ui.earthquake

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.util.AppLogger

/**
 * 地震预警订阅页面（墨迹天气风格）
 *
 * 功能：
 * - 启用地震预警开关
 * - 悬浮窗权限管理（地震来临时弹窗预警）
 * - 预警演示（倒计时动画演示）
 * - 预警网覆盖范围说明
 * - 实时定位预警
 * - 关注城市预警
 * - 自定义预警烈度（白天/夜晚分别设置，烈度2.0-5.0四档）
 */
class EarthquakeSubscribeActivity : BaseActivity() {

    private lateinit var enableSwitch: Switch
    private lateinit var overlaySwitch: Switch
    private lateinit var locationCityText: TextView
    private lateinit var followCitiesText: TextView

    private val prefs: PrefsManager get() = MoyunApp.prefs

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val palette = ThemeController.pagePalette()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }

        // 顶部标题栏
        val titleBar = FrameLayout(this).apply {
            setPadding(UiKit.dp(16f), UiKit.dp(14f), UiKit.dp(16f), UiKit.dp(14f))
            background = ThemeController.card(palette)
        }
        val backBtn = TextView(this).apply {
            text = "‹"
            textSize = 28f
            setTextColor(palette.textColor)
            setOnClickListener { finish() }
        }
        val titleText = TextView(this).apply {
            text = "地震预警订阅"
            textSize = 18f
            setTextColor(palette.textColor)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        titleBar.addView(backBtn)
        titleBar.addView(titleText)
        root.addView(titleBar)

        // 悬浮窗权限提示条
        val overlayBanner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = ThemeController.card(palette)
            setPadding(UiKit.dp(16f), UiKit.dp(10f), UiKit.dp(16f), UiKit.dp(10f))
            visibility = if (hasOverlayPermission()) View.GONE else View.VISIBLE
        }
        val bannerText = TextView(this).apply {
            text = "未获取悬浮窗权限，无法获取有声的地震预警"
            textSize = 13f
            setTextColor(palette.accentColor)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val bannerBtn = TextView(this).apply {
            text = "去开启"
            textSize = 13f
            setTextColor(palette.accentColor)
            setOnClickListener { requestOverlayPermission() }
        }
        overlayBanner.addView(bannerText)
        overlayBanner.addView(bannerBtn)
        root.addView(overlayBanner)

        val scrollContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, UiKit.dp(8f), 0, 0)
        }

        // 启用地震预警
        scrollContent.addView(createSwitchRow(
            "启用地震预警",
            "当地震预警网监测到会发生引起强烈晃动的地震时，APP将向您推送地震预警信息",
            prefs.earthquakeEnabled
        ) { buttonView, isChecked ->
            prefs.earthquakeEnabled = isChecked
            if (isChecked && !hasOverlayPermission()) {
                showOverlayPermissionDialog()
            }
            Toast.makeText(this, if (isChecked) "地震预警已启用" else "地震预警已关闭", Toast.LENGTH_SHORT).show()
        }.also { enableSwitch = it.findViewById(R.id.switch_widget) ?: Switch(this) })

        scrollContent.addView(createDivider())

        // 悬浮窗权限
        scrollContent.addView(createSwitchRow(
            "悬浮窗权限",
            "开启此权限，当地震来临时我们将以弹窗的形式为您预警",
            hasOverlayPermission()
        ) { _, isChecked ->
            if (isChecked) {
                if (!hasOverlayPermission()) requestOverlayPermission()
            }
        }.also { overlaySwitch = it.findViewById(R.id.switch_widget) ?: Switch(this) })

        scrollContent.addView(createDivider())

        // 预警演示
        scrollContent.addView(createActionRow("预警演示", "") {
            EarthquakeDemoDialog.show(this)
        })

        scrollContent.addView(createDivider())

        // 预警网覆盖范围
        scrollContent.addView(createActionRow("预警网覆盖范围", "") {
            showCoverageDialog()
        })

        scrollContent.addView(createDivider())

        // 实时定位预警
        val sel = CityManager.selected()
        val cityName = sel?.name ?: prefs.lastCity.takeIf { it.isNotBlank() } ?: "当前位置"
        scrollContent.addView(createActionRowWithValue("实时定位预警", cityName) {
            Toast.makeText(this, "实时定位预警已开启", Toast.LENGTH_SHORT).show()
        }.also { locationCityText = it.findViewById(R.id.value_text) ?: TextView(this) })

        scrollContent.addView(createDivider())

        // 关注城市预警
        scrollContent.addView(createActionRowWithValue("关注城市预警", "添加") {
            Toast.makeText(this, "关注城市预警功能", Toast.LENGTH_SHORT).show()
        }.also { followCitiesText = it.findViewById(R.id.value_text) ?: TextView(this) })

        scrollContent.addView(createDivider())

        // 自定义预警烈度
        scrollContent.addView(createActionRow("自定义预警烈度", "") {
            showIntensityDialog()
        })

        root.addView(scrollContent)
        setContentView(com.moyun.weather.dlam.ui.theme.PageShell.wrap(this, root))
    }

    private fun createDivider(): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(1f)
        )
        setBackgroundColor(ThemeController.current().dividerColor)
    }

    private fun createSwitchRow(
        title: String,
        desc: String,
        checked: Boolean,
        listener: CompoundButton.OnCheckedChangeListener
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(UiKit.dp(16f), UiKit.dp(16f), UiKit.dp(16f), UiKit.dp(16f))
            gravity = Gravity.CENTER_VERTICAL
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val titleTv = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(ThemeController.current().textColor)
        }
        val descTv = TextView(this).apply {
            text = desc
            textSize = 12f
            setTextColor(ThemeController.current().subTextColor)
            setPadding(0, UiKit.dp(4f), 0, 0)
        }
        textCol.addView(titleTv)
        textCol.addView(descTv)
        val sw = Switch(this).apply {
            id = R.id.switch_widget
            isChecked = checked
            setOnCheckedChangeListener(listener)
        }
        row.addView(textCol)
        row.addView(sw)
        return row
    }

    private fun createActionRow(title: String, desc: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(UiKit.dp(16f), UiKit.dp(16f), UiKit.dp(16f), UiKit.dp(16f))
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener { onClick() }
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val titleTv = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(ThemeController.current().textColor)
        }
        if (desc.isNotBlank()) {
            val descTv = TextView(this).apply {
                text = desc
                textSize = 12f
                setTextColor(ThemeController.current().subTextColor)
                setPadding(0, UiKit.dp(4f), 0, 0)
            }
            textCol.addView(descTv)
        }
        textCol.addView(titleTv, 0)
        val arrow = TextView(this).apply {
            text = "›"
            textSize = 24f
            setTextColor(ThemeController.current().subTextColor)
        }
        row.addView(textCol)
        row.addView(arrow)
        return row
    }

    private fun createActionRowWithValue(title: String, value: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(UiKit.dp(16f), UiKit.dp(16f), UiKit.dp(16f), UiKit.dp(16f))
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener { onClick() }
        }
        val titleTv = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(ThemeController.current().textColor)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val valueTv = TextView(this).apply {
            id = R.id.value_text
            text = value
            textSize = 14f
            setTextColor(ThemeController.current().subTextColor)
        }
        val arrow = TextView(this).apply {
            text = "›"
            textSize = 24f
            setTextColor(ThemeController.current().subTextColor)
            setPadding(UiKit.dp(8f), 0, 0, 0)
        }
        row.addView(titleTv)
        row.addView(valueTv)
        row.addView(arrow)
        return row
    }

    private fun hasOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else true
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, REQ_OVERLAY)
        }
    }

    private fun showOverlayPermissionDialog() {
        val dialog = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).create()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(24f), UiKit.dp(24f), UiKit.dp(24f), UiKit.dp(24f))
            background = ThemeController.dialogCard(ThemeController.current())
        }
        // 预警预览图
        val preview = FrameLayout(this).apply {
            setBackgroundColor(0x66FB8C00.toInt())
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(140f)
            )
        }
        val previewContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val alertLabel = TextView(this).apply {
            text = "🚨 地震预警"
            textSize = 14f
            setTextColor(ThemeController.current().textColor)
        }
        val countdown = TextView(this).apply {
            text = "18秒后"
            textSize = 36f
            setTextColor(ThemeController.current().textColor)
            setPadding(0, UiKit.dp(8f), 0, 0)
        }
        val alertDesc = TextView(this).apply {
            text = "地震波将到四川省成都市"
            textSize = 14f
            setTextColor(ThemeController.current().textColor)
        }
        val alertDist = TextView(this).apply {
            text = "震中距离您239km"
            textSize = 12f
            setTextColor(ThemeController.current().subTextColor)
        }
        previewContent.addView(alertLabel)
        previewContent.addView(countdown)
        previewContent.addView(alertDesc)
        previewContent.addView(alertDist)
        preview.addView(previewContent)
        container.addView(preview)

        val dialogTitle = TextView(this).apply {
            text = "开启悬浮窗权限"
            textSize = 20f
            setTextColor(ThemeController.current().textColor)
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(16f), 0, UiKit.dp(8f))
        }
        val dialogDesc = TextView(this).apply {
            text = "开启此权限，当地震来临时我们将以弹窗的形式为您预警"
            textSize = 14f
            setTextColor(ThemeController.current().subTextColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, UiKit.dp(20f))
        }
        val authBtn = Button(this).apply {
            text = "去授权"
            textSize = 16f
            setTextColor(ThemeController.current().textColor)
            setBackgroundColor(ThemeController.current().accentColor)
            setOnClickListener {
                dialog.dismiss()
                requestOverlayPermission()
            }
        }
        container.addView(dialogTitle)
        container.addView(dialogDesc)
        container.addView(authBtn)
        dialog.setView(container)
        dialog.show()
    }

    private fun showCoverageDialog() {
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("预警网覆盖范围")
            .setMessage(
                "地震预警网覆盖全国主要地震带区域，包括：\n\n" +
                "• 南北地震带（川滇地区）\n" +
                "• 华北地震区（京津冀鲁豫）\n" +
                "• 西北地震区（甘宁青新）\n" +
                "• 东南沿海地震带\n" +
                "• 东北深震区\n\n" +
                "预警信息来源于中国地震台网中心及各省级地震局。"
            )
            .setPositiveButton("确定", null)
            .show()
    }

    @SuppressLint("SetTextI18n")
    private fun showIntensityDialog() {
        val dialog = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).create()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(16f))
            background = ThemeController.dialogCard(ThemeController.current())
        }

        // 标题栏
        val titleBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, UiKit.dp(16f))
        }
        val cancelBtn = TextView(this).apply {
            text = "取消"
            textSize = 16f
            setTextColor(ThemeController.current().subTextColor)
            setOnClickListener { dialog.dismiss() }
        }
        val dialogTitle = TextView(this).apply {
            text = "自定义预警烈度"
            textSize = 18f
            setTextColor(ThemeController.current().textColor)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val confirmBtn = TextView(this).apply {
            text = "确定"
            textSize = 16f
            setTextColor(ThemeController.current().accentColor)
            setOnClickListener { dialog.dismiss() }
        }
        titleBar.addView(cancelBtn)
        titleBar.addView(dialogTitle)
        titleBar.addView(confirmBtn)
        container.addView(titleBar)

        // 烈度档位标签
        val labels = listOf("几乎无感\n烈度2.0", "轻微震颤\n烈度3.0", "普遍有感\n烈度4.0", "强烈摇晃\n烈度5.0")

        // 白天
        val dayLabel = TextView(this).apply {
            text = "白天（7-23时）"
            textSize = 18f
            setTextColor(ThemeController.current().textColor)
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
        }
        container.addView(dayLabel)

        val daySeek = SeekBar(this).apply {
            max = 3
            progress = prefs.earthquakeDayIntensity - 2
            setPadding(0, 0, 0, UiKit.dp(4f))
        }
        container.addView(daySeek)

        val dayLabelsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, UiKit.dp(16f))
        }
        labels.forEach { label ->
            val tv = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(ThemeController.current().subTextColor)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            dayLabelsRow.addView(tv)
        }
        container.addView(dayLabelsRow)

        // 夜晚
        val nightLabel = TextView(this).apply {
            text = "夜晚（23-7时）"
            textSize = 18f
            setTextColor(ThemeController.current().textColor)
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
        }
        container.addView(nightLabel)

        val nightSeek = SeekBar(this).apply {
            max = 3
            progress = prefs.earthquakeNightIntensity - 2
            setPadding(0, 0, 0, UiKit.dp(4f))
        }
        container.addView(nightSeek)

        val nightLabelsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, UiKit.dp(8f))
        }
        labels.forEach { label ->
            val tv = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(ThemeController.current().subTextColor)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            nightLabelsRow.addView(tv)
        }
        container.addView(nightLabelsRow)

        confirmBtn.setOnClickListener {
            prefs.earthquakeDayIntensity = daySeek.progress + 2
            prefs.earthquakeNightIntensity = nightSeek.progress + 2
            dialog.dismiss()
            Toast.makeText(this, "预警烈度已保存", Toast.LENGTH_SHORT).show()
        }

        dialog.setView(container)
        dialog.show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_OVERLAY) {
            overlaySwitch.isChecked = hasOverlayPermission()
            if (hasOverlayPermission()) {
                Toast.makeText(this, "悬浮窗权限已开启", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val REQ_OVERLAY = 1001
    }
}
