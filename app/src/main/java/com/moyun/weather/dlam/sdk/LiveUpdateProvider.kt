package com.moyun.weather.dlam.sdk

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle

/**
 * 外部调用 SDK 的**同步**入口（ContentProvider.call）。
 *
 * 相比广播，`call()` 能拿返回值，适合需要在投递后立即判断成败的场景。
 *
 * 第三方调用示例：
 * ```kotlin
 * val uri = Uri.parse("content://com.moyun.weather.dlam.liveupdate.sdk/push")
 * val args = Bundle().apply {
 *     putString("title", "导航中")
 *     putString("text", "前方 300 米右转")
 *     putString("key", "com.demo.app:nav")
 * }
 * val ret = contentResolver.call(uri, "push", null, args)
 * val ok = ret?.getBoolean("ok") == true
 * ```
 *
 * 支持的方法（`call(method, arg, extras)`）：
 * - `push`   —— 投递/更新实况通知（extras 同广播 extras，键名见下）
 * - `cancel` —— 取消（extras: `key`）
 * - `capabilities` —— 返回能力清单
 * - `meta`   —— 返回 `{protocolVersion, packageName}`
 */
class LiveUpdateProvider : ContentProvider() {

    companion object {
        const val AUTHORITY_SUFFIX = ".liveupdate.sdk"
        const val METHOD_PUSH = "push"
        const val METHOD_CANCEL = "cancel"
        const val METHOD_CAPABILITIES = "capabilities"
        const val METHOD_META = "meta"
    }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val ctx = context ?: return err("context 不可用")
        val caller = callerPackage() ?: "unknown.caller"
        return when (method) {
            METHOD_PUSH -> {
                if (extras == null) return err("extras 不能为空")
                val c = LiveUpdateEngine.LiveUpdateContract(
                    title = extras.getString("title"),
                    text = extras.getString("text"),
                    subtitle = extras.getString("subtitle"),
                    key = extras.getString("key"),
                    progress = extras.getInt("progress", -1),
                    iconRes = extras.getString("icon"),
                    ongoing = extras.getBoolean("ongoing", true),
                    allowIsland = extras.getBoolean("allowIsland", true),
                    contentIntentUri = extras.getString("contentIntent"),
                    timestamp = extras.getLong("timestamp", 0L),
                    timestampCountdown = extras.getBoolean("timestampCountdown", false),
                    callerPkg = caller
                )
                LiveUpdateEngine.push(ctx, c).toBundle()
            }
            METHOD_CANCEL -> {
                LiveUpdateEngine.cancel(ctx, caller, extras?.getString("key")).toBundle()
            }
            METHOD_CAPABILITIES -> LiveUpdateEngine.capabilities(ctx)
            METHOD_META -> Bundle().apply {
                putInt("protocolVersion", LiveUpdateSdk.PROTOCOL_VERSION)
                putString("packageName", ctx.packageName)
                putString("sdk", "moyun-live-update")
            }
            else -> err("未知方法：$method")
        }
    }

    private fun callerPackage(): String? {
        val cp = callingPackage
        if (Build.VERSION.SDK_INT >= 19 && !cp.isNullOrBlank()) return cp
        return cp
    }

    private fun LiveUpdateEngine.Result.toBundle(): Bundle = Bundle().apply {
        putBoolean("ok", ok)
        putString("error", error)
        putInt("id", id)
    }

    private fun err(msg: String): Bundle = Bundle().apply {
        putBoolean("ok", false)
        putString("error", msg)
    }

    // ---- 本 Provider 不承载结构化数据，只做 Binder call 通道 ----
    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?
    ): Int = 0
}
