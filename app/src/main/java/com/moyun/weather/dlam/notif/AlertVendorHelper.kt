package com.moyun.weather.dlam.notif

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * 「上岛」厂商适配助手。
 *
 * Android 官方没有统一的「灵动胶囊 / 焦点通知 / 流体云」公开 API，
 * 这里只用公开的系统设置 Intent 引导用户到对应厂商的通知高级设置页手动开启；
 * 无公开 API 的厂商统一回退到官方高重要性渠道（Heads-up / 全屏意图）。
 *
 * 不伪造任何私域 SDK，文案诚实说明需系统侧手动开启。
 */
object AlertVendorHelper {

    enum class Vendor(val displayName: String) {
        XIAOMI("小米 / MIUI / HyperOS"),
        OPPO("OPPO / OnePlus / realme（ColorOS）"),
        VIVO("vivo（OriginOS）"),
        HUAWEI("华为 / 荣耀（HarmonyOS / MagicOS）"),
        SAMSUNG("三星（One UI）"),
        OTHER("其他厂商")
    }

    fun detect(): Vendor {
        val m = Build.MANUFACTURER?.lowercase().orEmpty()
        return when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> Vendor.XIAOMI
            m.contains("oppo") || m.contains("oneplus") || m.contains("realme") -> Vendor.OPPO
            m.contains("vivo") -> Vendor.VIVO
            m.contains("huawei") || m.contains("honor") -> Vendor.HUAWEI
            m.contains("samsung") -> Vendor.SAMSUNG
            else -> Vendor.OTHER
        }
    }

    /** 厂商对应的「上岛 / 悬浮通知 / 胶囊」开启引导文案（诚实说明需手动开启） */
    fun guideText(): String {
        return when (detect()) {
            Vendor.XIAOMI ->
                "检测到小米 / HyperOS：请到 系统设置 → 通知与控制中心 → 通知显示设置 → " +
                    "开启「悬浮通知 / 通知亮屏 / 通知光效」，并在本应用通知页把「紧急上岛」设为「重要」。"
            Vendor.OPPO ->
                "检测到 OPPO / ColorOS：请到 系统设置 → 通知与状态栏 → 通知管理 → 墨云天气，" +
                    "开启「悬浮通知 / 横幅提醒」；ColorOS 14+ 的「流体云」需在电池/通知高级设置中允许横幅。"
            Vendor.VIVO ->
                "检测到 vivo：请到 系统设置 → 状态栏与通知 → 管理通知 → 墨云天气，" +
                    "开启「横幅通知 / 悬浮窗 / 锁屏通知」。"
            Vendor.HUAWEI ->
                "检测到华为 / 荣耀：请到 系统设置 → 通知和状态栏 → 通知管理 → 墨云天气，" +
                    "开启「横幅通知 / 锁屏通知 / 通知亮屏」；鸿蒙「灵动胶囊」随横幅通知自动生效。"
            Vendor.SAMSUNG ->
                "检测到三星 One UI：请到 系统设置 → 通知 → 墨云天气，" +
                    "把「紧急上岛」渠道设为「屏幕弹出 / 全屏通知」。"
            Vendor.OTHER ->
                "当前厂商无公开的胶囊 / 上岛 API，墨云已用系统高重要性渠道做横幅 + 全屏意图兜底。" +
                    "请到 系统设置 → 应用 → 墨云天气 → 通知，确认「紧急上岛」渠道已开启横幅。"
        }
    }

    /**
     * 跳转厂商通知高级设置页。优先尝试各厂商私有 Activity，失败回退到本应用通知设置页。
     */
    fun openNotificationSettings(context: Context) {
        val pkg = context.packageName
        val attempts = mutableListOf<Intent>()

        // 1) 各厂商「通知高级 / 悬浮通知」设置页（公开约定，try 失败自动回退）
        when (detect()) {
            Vendor.XIAOMI -> {
                attempts += Intent().apply {
                    component = ComponentName(
                        "com.android.settings",
                        "com.android.settings.notification.NotificationSettingsActivity"
                    )
                    data = Uri.parse("package:$pkg")
                }
            }
            Vendor.OPPO, Vendor.VIVO -> {
                attempts += Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
            }
            Vendor.HUAWEI -> {
                attempts += Intent().apply {
                    component = ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.optimize.process.ProtectActivity"
                    )
                }
            }
            else -> {}
        }
        // 2) 通用：本应用的通知渠道设置
        attempts += Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
            .putExtra(Settings.EXTRA_CHANNEL_ID, "moyun_alert_island")
        // 3) 兜底：本应用详情页
        attempts += Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", pkg, null))

        for (intent in attempts) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // 尝试下一个 intent
            }
        }
    }
}
