package com.moyun.weather.dlam.sdk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * 外部调用 SDK 的广播入口。
 *
 * 第三方应用调用示例（Kotlin）：
 *
 * ```kotlin
 * val i = Intent("com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_PUSH").apply {
 *     setPackage("com.moyun.weather.dlam")            // 建议显式指定
 *     putExtra(LiveUpdateSdk.EXTRA_TITLE, "外卖配送中")
 *     putExtra(LiveUpdateSdk.EXTRA_TEXT, "骑手已取餐，预计 12 分钟送达")
 *     putExtra(LiveUpdateSdk.EXTRA_KEY, "com.demo.app:delivery:9527")
 *     putExtra(LiveUpdateSdk.EXTRA_PROGRESS, 42)
 *     putExtra(LiveUpdateSdk.EXTRA_CONTENT_INTENT, "com.demo.app/.OrderDetailActivity")
 * }
 * context.sendBroadcast(i)
 * ```
 *
 * 停止：
 * ```kotlin
 * context.sendBroadcast(Intent("com.moyun.weather.dlam.sdk.action.LIVE_UPDATE_CANCEL").apply {
 *     setPackage("com.moyun.weather.dlam")
 *     putExtra(LiveUpdateSdk.EXTRA_KEY, "com.demo.app:delivery:9527")
 * })
 * ```
 *
 * 无需任何权限；墨云天气侧已 `exported=true`。
 */
class LiveUpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val caller = callerPackage(context)
        when (intent.action) {
            LiveUpdateSdk.ACTION_PUSH -> {
                val c = LiveUpdateEngine.LiveUpdateContract(
                    title = intent.getStringExtra(LiveUpdateSdk.EXTRA_TITLE),
                    text = intent.getStringExtra(LiveUpdateSdk.EXTRA_TEXT),
                    subtitle = intent.getStringExtra(LiveUpdateSdk.EXTRA_SUBTITLE),
                    key = intent.getStringExtra(LiveUpdateSdk.EXTRA_KEY),
                    progress = intent.getIntExtra(LiveUpdateSdk.EXTRA_PROGRESS, -1),
                    iconRes = intent.getStringExtra(LiveUpdateSdk.EXTRA_ICON),
                    ongoing = intent.getBooleanExtra(LiveUpdateSdk.EXTRA_ONGOING, true),
                    allowIsland = intent.getBooleanExtra(LiveUpdateSdk.EXTRA_ALLOW_ISLAND, true),
                    contentIntentUri = intent.getStringExtra(LiveUpdateSdk.EXTRA_CONTENT_INTENT),
                    timestamp = intent.getLongExtra(LiveUpdateSdk.EXTRA_TIMESTAMP, 0L),
                    timestampCountdown = intent.getBooleanExtra(LiveUpdateSdk.EXTRA_TIMESTAMP_COUNTDOWN, false),
                    callerPkg = caller
                )
                val r = LiveUpdateEngine.push(context, c)
                reply(context, caller, r)
            }
            LiveUpdateSdk.ACTION_CANCEL -> {
                val r = LiveUpdateEngine.cancel(context, caller, intent.getStringExtra(LiveUpdateSdk.EXTRA_KEY))
                reply(context, caller, r)
            }
        }
    }

    /**
     * 尽力获取调用方包名。
     *
     * `getSendingUid()` / `getCallingPackage()` 是 API 34 才加入 `BroadcastReceiver` 的方法，
     * 在更低 compileSdk 上不可直接引用，故**反射调用**；取不到时退回 `unknown.caller`
     * （SDK 侧按包名隔离 ID 空间，退回值不影响功能正确性，仅影响多应用并发隔离）。
     */
    private fun callerPackage(context: Context): String {
        runCatching {
            val m = BroadcastReceiver::class.java.getMethod("getSendingUid")
            val uid = m.invoke(this) as? Int ?: return@runCatching
            val pkgs = context.packageManager.getPackagesForUid(uid)
            if (!pkgs.isNullOrEmpty()) return pkgs[0]
        }
        runCatching {
            val m = BroadcastReceiver::class.java.getMethod("getSentFromPackage")
            val pkg = m.invoke(this) as? String
            if (!pkg.isNullOrBlank()) return pkg
        }
        return "unknown.caller"
    }

    /** 回执广播（best-effort；第三方可选订阅）。 */
    private fun reply(context: Context, caller: String, r: LiveUpdateEngine.Result) {
        runCatching {
            val out = Intent(LiveUpdateSdk.ACTION_RESULT).apply {
                setPackage(caller)
                putExtra(LiveUpdateSdk.EXTRA_RESULT_OK, r.ok)
                putExtra(LiveUpdateSdk.EXTRA_RESULT_ERROR, r.error)
                putExtra(LiveUpdateSdk.EXTRA_RESULT_ID, r.id)
            }
            context.sendBroadcast(out)
        }
    }
}
