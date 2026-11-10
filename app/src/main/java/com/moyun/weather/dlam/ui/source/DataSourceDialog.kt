package com.moyun.weather.dlam.ui.source

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.UiKit

/**
 * 天气服务商选择 + API 凭据配置。
 * 供引导页与「关于 - 数据源管理」复用。
 */
object DataSourceDialog {

    data class Meta(
        val id: String,
        val name: String,
        val desc: String,
        val needsKey: Boolean,
        val needsBase: Boolean,
        val keyHint: String,
        val baseHint: String
    )

    val metas = listOf(
        Meta(
            PrefsManager.PROVIDER_CMA, "中国气象局（推荐·免费免Key）",
            "基于中国天气网公开数据，无需 API Key",
            false, false, "", ""
        ),
        Meta(
            PrefsManager.PROVIDER_OPENMETEO, "Open-Meteo",
            "开源全球天气，无需 API Key，含实况/逐小时/逐日/空气质量/日出日落",
            false, false, "", ""
        ),
        Meta(
            PrefsManager.PROVIDER_CAIYUN, "彩云天气",
            "彩云开放平台 token，申请地址：dashboard.caiyunapp.com",
            true, false,
            "彩云 API Token（必填）", ""
        ),
        Meta(
            PrefsManager.PROVIDER_QWEATHER, "和风天气",
            "和风控制台 KEY；免费版默认使用 devapi.qweather.com",
            true, false,
            "和风 API Key（必填）", "自定义 Host（可选，如 https://api.qweather.com）"
        ),
        Meta(
            PrefsManager.PROVIDER_MOJI, "墨迹天气",
            "墨迹无公开开放 API，请填写你自己的中转接口地址（需返回墨云统一 JSON）",
            false, true,
            "接口 Token（如需要）", "接口 Base URL（必填）"
        ),
        Meta(
            PrefsManager.PROVIDER_CUSTOM, "自定义服务",
            "支持 OpenWeatherMap / Open-Meteo / AccuWeather / 高德 / 百度等兼容网关，" +
                "URL 支持占位符 {lat}{lng}{key}{user}",
            false, true,
            "API Key（可选）", "接口 Base URL（必填）"
        )
    )

    fun providerName(id: String): String = metas.firstOrNull { it.id == id }?.name
        ?: if (id.isBlank()) "未配置" else id

    class ConfigView(context: Context) : LinearLayout(context) {

        private val radios = HashMap<String, RadioButton>()
        private val group = RadioGroup(context)
        private val desc = TextView(context)
        private val keyLayout = TextInputLayout(context)
        private val baseLayout = TextInputLayout(context)
        private val userLayout = TextInputLayout(context)
        private val nameLayout = TextInputLayout(context)
        private val cityLayout = TextInputLayout(context)
        val keyEdit = TextInputEditText(context)
        val baseEdit = TextInputEditText(context)
        val userEdit = TextInputEditText(context)
        val nameEdit = TextInputEditText(context)
        val cityEdit = TextInputEditText(context)

        init {
            orientation = VERTICAL
            val pad = UiKit.dp(20f)
            setPadding(pad, pad, pad, 0)
            // 磨砂弹窗适配：输入框去掉 Material 浅色 box，改用主题文字色 + 下划线强调色
            val tp = com.moyun.weather.dlam.ui.theme.ThemeController.current()
            listOf(keyEdit, baseEdit, userEdit, nameEdit, cityEdit).forEach { et ->
                et.setTextColor(tp.textColor)
                et.setHintTextColor(tp.subTextColor)
            }
            listOf(keyLayout, baseLayout, userLayout, nameLayout, cityLayout).forEach { tl ->
                tl.boxBackgroundMode = com.google.android.material.textfield.TextInputLayout.BOX_BACKGROUND_NONE
                tl.boxStrokeColor = tp.accentColor
                tl.hintTextColor = androidx.core.content.ContextCompat.getColorStateList(context, android.R.color.transparent)
            }

            metas.forEach { m ->
                val rb = RadioButton(context).apply {
                    text = m.name
                    id = generateViewId()
                }
                group.addView(rb)
                radios[m.id] = rb
            }
            addView(group)

            desc.setTextColor(0xFF8A9099.toInt())
            desc.textSize = 12f
            desc.setPadding(0, UiKit.dp(6f), 0, UiKit.dp(10f))
            addView(desc)

            // 必须使用 LinearLayout.LayoutParams：TextInputLayout.addView 内部
            // 会强转为 LinearLayout.LayoutParams，传通用 ViewGroup.LayoutParams 会闪退
            val etLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            keyLayout.addView(keyEdit, etLp)
            baseLayout.addView(baseEdit, etLp)
            userLayout.addView(userEdit, etLp)
            nameLayout.addView(nameEdit, etLp)
            cityLayout.addView(cityEdit, etLp)
            addView(keyLayout)
            addView(baseLayout)
            addView(userLayout)
            addView(nameLayout)
            addView(cityLayout)

            group.setOnCheckedChangeListener { _, _ -> refreshHints() }
        }

        fun selectedId(): String {
            val checkedId = group.checkedRadioButtonId
            return radios.entries.firstOrNull { it.value.id == checkedId }?.key
                ?: PrefsManager.PROVIDER_CAIYUN
        }

        fun prefill() {
            val prefs = MoyunApp.prefs
            val defaultRb = radios[prefs.providerId] ?: radios.values.first()
            defaultRb.isChecked = true
            // 凭据加密存储：界面绝不回显明文，留空即沿用已保存密文
            keyEdit.setText("")
            // 令牌一律不以明文出现：已保存/内置时用 * 占位；留空即沿用原值。
            keyEdit.hint = if (prefs.apiKey.isNotBlank() || PrefsManager.BUILTIN_QWEATHER_KEY.isNotBlank())
                "********（已内置，留空保持不变）" else "请输入令牌"
            baseEdit.setText(prefs.baseUrl)
            userEdit.setText(prefs.apiUser)
            nameEdit.setText(prefs.customName)
            cityEdit.setText(prefs.manualCity)
            refreshHints()
        }

        private fun refreshHints() {
            val meta = metas.first { it.id == selectedId() }
            desc.text = meta.desc
            keyLayout.hint = meta.keyHint
            baseLayout.hint = meta.baseHint
            userLayout.hint = "用户 ID / 账号（可选）"
            nameLayout.hint = "自定义服务显示名称（可选）"
            cityLayout.hint = "手动城市名称（定位失败时使用，可选）"

            keyLayout.visibility = if (meta.needsKey) VISIBLE else GONE
            if (meta.needsKey) {
                keyLayout.hint = if (MoyunApp.prefs.apiKey.isNotBlank() ||
                    (meta.id == PrefsManager.PROVIDER_QWEATHER && PrefsManager.BUILTIN_QWEATHER_KEY.isNotBlank()))
                    "********（已内置，留空保持不变）" else meta.keyHint
            }
            baseLayout.visibility = if (meta.needsBase) VISIBLE else
                if (meta.id == PrefsManager.PROVIDER_QWEATHER) VISIBLE else GONE
            userLayout.visibility = if (meta.id == PrefsManager.PROVIDER_CUSTOM) VISIBLE else GONE
            nameLayout.visibility = if (meta.id == PrefsManager.PROVIDER_CUSTOM) VISIBLE else GONE
        }

        /** 返回错误信息；null 表示校验通过 */
        fun validate(): String? {
            val meta = metas.first { it.id == selectedId() }
            if (meta.needsKey && keyEdit.text.isNullOrBlank() && MoyunApp.prefs.apiKey.isBlank()) {
                return "请填写 ${meta.name} 的 API Key"
            }
            if (meta.needsBase && baseEdit.text.isNullOrBlank()) {
                return "请填写 ${meta.name} 的接口地址"
            }
            return null
        }

        fun save() {
            MoyunApp.prefs.providerId = selectedId()
            // 留空表示沿用已保存的加密凭据，避免把界面空值覆盖掉
            val typed = keyEdit.text?.toString().orEmpty().trim()
            if (typed.isNotEmpty()) MoyunApp.prefs.apiKey = typed
            MoyunApp.prefs.baseUrl = baseEdit.text?.toString().orEmpty().trim()
            MoyunApp.prefs.apiUser = userEdit.text?.toString().orEmpty().trim()
            MoyunApp.prefs.customName = nameEdit.text?.toString().orEmpty().trim()
            MoyunApp.prefs.manualCity = cityEdit.text?.toString().orEmpty().trim()
        }
    }

    fun show(context: Context, onSaved: () -> Unit) {
        val config = ConfigView(context)
        config.prefill()
        val scroll = ScrollView(context).apply { addView(config) }
        MaterialAlertDialogBuilder(context)
            .setTitle("数据源管理")
            .setView(scroll)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ -> }
            .create()
            .apply {
                setOnShowListener {
                    getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {
                            val err = config.validate()
                            if (err != null) {
                                com.google.android.material.snackbar.Snackbar.make(
                                    config, err,
                                    com.google.android.material.snackbar.Snackbar.LENGTH_SHORT
                                ).show()
                            } else {
                                config.save()
                                dismiss()
                                onSaved()
                            }
                        }
                }
            }
            .apply {
                show()
                com.moyun.weather.dlam.ui.theme.FrostedGlass.apply(window, com.moyun.weather.dlam.ui.theme.ThemeController.current())
            }
    }
}
