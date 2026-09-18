package com.moyun.weather.dlam.ui.about

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.source.DataSourceDialog
import com.moyun.weather.dlam.ui.theme.ThemeController

class AboutFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_about, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val content = view.findViewById<LinearLayout>(R.id.content)
        content.post { build(content) }
    }

    private fun build(content: LinearLayout) {
        content.removeAllViews()
        val p = ThemeController.current()
        val prefs = MoyunApp.prefs

        // ---- 应用头部 ----
        val header = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(10f), 0, UiKit.dp(18f))
        }
        header.addView(ImageView(requireContext()).apply {
            setImageResource(R.mipmap.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(72f), UiKit.dp(72f))
        })
        header.addView(UiKit.tv("墨云天气", 22f, p.textColor, bold = true).apply {
            setPadding(0, UiKit.dp(10f), 0, 0)
        })
        header.addView(UiKit.tv("MoYun Weather ${BuildConfig.VERSION_NAME}", 13f, p.subTextColor))
        header.addView(UiKit.tv(BuildConfig.APPLICATION_ID, 11f, p.subTextColor).apply {
            setPadding(0, UiKit.dp(2f), 0, 0)
        })
        content.addView(header)

        // ---- 个性化 ----
        content.addView(UiKit.sectionTitle("个性化设置", p))
        val persCard = UiKit.card(p)
        persCard.addView(UiKit.actionRow(p, "界面主题", themeName()) {
            showThemeDialog()
        })
        persCard.addView(UiKit.divider(p))
        persCard.addView(UiKit.actionRow(p, "悬浮底拦透明度", "${prefs.navAlpha}%") {
            showAlphaDialog()
        })
        content.addView(persCard)

        // ---- 数据与权限 ----
        content.addView(UiKit.sectionTitle("数据与服务", p))
        val svcCard = UiKit.card(p)
        svcCard.addView(UiKit.actionRow(p, "数据源管理", currentProviderName()) {
            DataSourceDialog.show(requireContext()) {
                (activity as? MainActivity)?.refreshWeather()
                content.post { build(content) }
            }
        })
        svcCard.addView(UiKit.divider(p))
        svcCard.addView(UiKit.actionRow(p, "权限管理", "定位、通知权限") {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", requireContext().packageName, null)
            }
            startActivity(intent)
        })
        content.addView(svcCard)

        // ---- 关于 ----
        content.addView(UiKit.sectionTitle("关于", p))
        val aboutCard = UiKit.card(p)
        aboutCard.addView(UiKit.actionRow(p, "检查更新", "v${BuildConfig.VERSION_NAME}") {
            com.google.android.material.snackbar.Snackbar.make(
                requireView(), "当前已是最新版本 v${BuildConfig.VERSION_NAME}",
                com.google.android.material.snackbar.Snackbar.LENGTH_SHORT
            ).show()
        })
        aboutCard.addView(UiKit.divider(p))
        aboutCard.addView(UiKit.actionRow(p, "开源许可", "第三方组件") {
            showOssDialog()
        })
        content.addView(aboutCard)

        content.addView(UiKit.tv(
            "墨云天气 MoYun Weather\n" +
                "一款纯净、可扩展的多源天气客户端\n" +
                "支持彩云 / 和风 / 墨迹 / 中国气象局 / 自定义服务\n" +
                "签名：MoYun By DLAM · By DLAM 2026",
            12f, p.subTextColor, gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(16f), 0, 0)
        })
    }

    private fun themeName() = when (MoyunApp.prefs.theme) {
        PrefsManager.THEME_NOTIF -> "实况通知"
        PrefsManager.THEME_BILIPAI -> "BiliPai 原生"
        else -> "OPPO 天气"
    }

    private fun currentProviderName(): String {
        val id = MoyunApp.prefs.providerId
        return DataSourceDialog.providerName(id)
    }

    private fun showThemeDialog() {
        val p = ThemeController.current()
        val names = arrayOf("OPPO 天气（蓝白渐变）", "实况通知（深色通知卡）", "BiliPai 原生（Material 粉）")
        val keys = arrayOf(
            PrefsManager.THEME_OPPO, PrefsManager.THEME_NOTIF, PrefsManager.THEME_BILIPAI
        )
        val checked = keys.indexOf(MoyunApp.prefs.theme).coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("界面主题")
            .setSingleChoiceItems(names, checked) { dialog, which ->
                MoyunApp.prefs.theme = keys[which]
                dialog.dismiss()
                (activity as? MainActivity)?.restyle()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showAlphaDialog() {
        val p = ThemeController.current()
        val prefs = MoyunApp.prefs
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(24f), UiKit.dp(16f), UiKit.dp(24f), 0)
        }
        val value = UiKit.tv("${prefs.navAlpha}%", 16f, p.textColor, bold = true,
            gravity = Gravity.CENTER)
        val seek = SeekBar(requireContext()).apply {
            max = 100
            progress = prefs.navAlpha
            setPadding(0, UiKit.dp(12f), 0, 0)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                value.text = "$progress%"
                prefs.navAlpha = progress
                (activity as? MainActivity)?.let { act ->
                    act.updateNavAlpha(progress)
                }
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        box.addView(value)
        box.addView(seek)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("悬浮底拦透明度")
            .setView(box)
            .setPositiveButton("完成", null)
            .show()
    }

    private fun showOssDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("开源许可")
            .setMessage(
                "AndroidX · Apache 2.0\n" +
                    "Material Components for Android · Apache 2.0\n" +
                    "OkHttp · Apache 2.0\n" +
                    "Kotlin Coroutines · Apache 2.0\n" +
                    "RecyclerView · Apache 2.0\n\n" +
                    "天气数据版权归各服务商所有。\n" +
                    "BiliPai UI 风格灵感源自 github.com/jay3-yy/BiliPai"
            )
            .setPositiveButton("确定", null)
            .show()
    }
}
