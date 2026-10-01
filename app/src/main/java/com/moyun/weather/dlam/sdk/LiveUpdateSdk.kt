package com.moyun.weather.dlam.sdk

import android.content.Context

/**
 * 墨云实况通知 · 外部调用 SDK 契约（公开 API）。
 *
 * ## 设计目标
 * 允许**第三方应用**在不依赖任何 AAR、不使用 AIDL 的前提下，调用墨云天气的
 * 「实况通知 / 上岛 / 流体云 / 灵动胶囊」能力，把任意业务投递到系统实时活动区。
 *
 * ## 三种调用方式（按集成成本由低到高）
 * 1. **Broadcast（推荐，零权限）**：`sendBroadcast(Intent(ACTION_PUSH)...)`。
 * 2. **startService / startForegroundService**：需要墨云天气已授予通知权限。
 * 3. **ContentProvider call()**：同步拿返回值（是否成功、当前是否已上岛）。
 *
 * ## 版本
 * 契约版本通过 [PROTOCOL_VERSION] 声明；跨版本调用时第三方应先读取
 * `content://<AUTHORITY>/meta` 校验 `protocolVersion`。
 *
 * ## 兼容性
 * 最低兼容 Android 8.0（API 26）。实时活动样式（ProgressStyle）在
 * Android 16（API 36）原生生效；其余厂商由 [VendorIslandBridge] 走各自私有通道。
 *
 * > 本契约是**稳定 ABI**：字段名（[EXTRA_*] / [ACTION_*]）一经发布不再变更，
 * > 只允许新增。第三方可放心硬编码。
 */
object LiveUpdateSdk {

    /** 协议版本号：每次不兼容变更时 +1。 */
    const val PROTOCOL_VERSION = 1

    // ==================== Action ====================

    /** 外部应用推送/更新一条实况通知。对应 [LiveUpdateContract.push]。 */
    const val ACTION_PUSH = "com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_PUSH"

    /** 外部应用停止并移除某条实况通知。对应 [LiveUpdateContract.cancel]。 */
    const val ACTION_CANCEL = "com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_CANCEL"

    /** 请求返回能力清单（版本号 / 是否支持原生 ProgressStyle / 已启用的厂商通道）。 */
    const val ACTION_CAPABILITIES = "com.moyun.weather.dlam.sdk.action.CAPABILITIES"

    /** 墨云天气回执广播（可选订阅）。第三方注册该 action 可获知投递结果。 */
    const val ACTION_RESULT = "com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_RESULT"

    // ==================== Extras（稳定 ABI） ====================

    /** 通知标题（必填）。String。 */
    const val EXTRA_TITLE = "com.moyun.weather.dlam.sdk.extra.TITLE"

    /** 通知正文（必填）。String。 */
    const val EXTRA_TEXT = "com.moyun.weather.dlam.sdk.extra.TEXT"

    /** 副标题 / 状态行。String，可选。 */
    const val EXTRA_SUBTITLE = "com.moyun.weather.dlam.sdk.extra.SUBTITLE"

    /**
     * 业务标识：同 `key` 的后续推送会**原地更新**同一条通知，不会堆叠。
     * 建议使用 `"<pkg>:<业务>"` 形式。String，缺省按调用方包名。可选。
     */
    const val EXTRA_KEY = "com.moyun.weather.dlam.sdk.extra.KEY"

    /** 进度 0..100（int，-1 表示不显示进度）。可选，用于 ProgressStyle 进度条。 */
    const val EXTRA_PROGRESS = "com.moyun.weather.dlam.sdk.extra.PROGRESS"

    /** 小图标资源名（如 `"w_cloudy"`），缺省用墨云默认图标。String，可选。 */
    const val EXTRA_ICON = "com.moyun.weather.dlam.sdk.extra.ICON"

    /** 是否常驻（不可滑动清除）。Boolean，缺省 true。可选。 */
    const val EXTRA_ONGOING = "com.moyun.weather.dlam.sdk.extra.ONGOING"

    /** 是否允许上岛 / 流体云展示。Boolean，缺省 true。可选。 */
    const val EXTRA_ALLOW_ISLAND = "com.moyun.weather.dlam.sdk.extra.ALLOW_ISLAND"

    /** 点击通知时拉起的第三方组件：`"pkg/.Activity"`。String，可选。 */
    const val EXTRA_CONTENT_INTENT = "com.moyun.weather.dlam.sdk.extra.CONTENT_INTENT"

    /**
     * 时间戳（毫秒）用于 ProgressStyle 的计时/倒计时。Long，可选。
     * 搭配 [EXTRA_TIMESTAMP_COUNTDOWN] 使用。
     */
    const val EXTRA_TIMESTAMP = "com.moyun.weather.dlam.sdk.extra.TIMESTAMP"

    /** 时间戳是否为倒计时。Boolean，缺省 false。可选。 */
    const val EXTRA_TIMESTAMP_COUNTDOWN = "com.moyun.weather.dlam.sdk.extra.TIMESTAMP_COUNTDOWN"

    /** 回执：投递是否成功。Boolean（仅 [ACTION_RESULT]）。 */
    const val EXTRA_RESULT_OK = "com.moyun.weather.dlam.sdk.extra.RESULT_OK"

    /** 回执：错误信息。String（仅 [ACTION_RESULT]）。 */
    const val EXTRA_RESULT_ERROR = "com.moyun.weather.dlam.sdk.extra.RESULT_ERROR"

    /** 回执：实际落库的通知 id。Int（仅 [ACTION_RESULT]）。 */
    const val EXTRA_RESULT_ID = "com.moyun.weather.dlam.sdk.extra.RESULT_ID"

    // ==================== 组件名（供第三方显式 Intent 使用） ====================

    /** 接收广播的 Receiver 全限定类名。 */
    const val RECEIVER_CLASS = "com.moyun.weather.dlam.sdk.LiveUpdateReceiver"

    /** ContentProvider authority 模板，`%s` 为墨云天气包名。 */
    private const val AUTHORITY_TEMPLATE = "%s.liveupdate.sdk"

    /** 返回 ContentProvider authority。 */
    fun authority(context: Context): String =
        String.format(AUTHORITY_TEMPLATE, context.packageName)

    /** 第三方已知墨云包名时可直接构造 authority。 */
    fun authority(packageName: String): String =
        String.format(AUTHORITY_TEMPLATE, packageName)
}
