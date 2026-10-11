package com.moyun.weather.dlam.data

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * 应用内 APK 直链下载器。
 *
 * 早期实现用 `Intent.ACTION_VIEW` 直接拉起浏览器/系统下载界面，体验割裂。
 * 现统一改为 [DownloadManager] 前台下载：进度显示在通知栏，完成后自动弹出安装
 * Intent（Android 8+ 需 `ACTION_INSTALL_PACKAGE` + `FLAG_GRANT_READ_URI_PERMISSION`），
 * **全程不跳转浏览器**。
 *
 * 注意：DownloadManager 在 Android 10+ 对 `file://` 安装做了限制，这里用
 * `content://` 的 FileProvider 暴露 APK，并在 `AndroidManifest` 中声明
 * `androidx.core.content.FileProvider` 的 `<provider>`（authorities = 包名.fileprovider）。
 */
object InAppDownloader {

    private const val TAG = "InAppDownloader"
    const val AUTHORITY_SUFFIX = ".fileprovider"

    /** Gitee 直链命名与上传保持一致：MoYun-Weather-v{版本}-signedRelease.apk */
    private fun apkFileName(versionName: String): String =
        "MoYun-Weather-v$versionName-signedRelease.apk"

    /**
     * 发起应用内下载。返回 `true` 表示已成功入队。
     *
     * @param ctx 调用方 Context
     * @param url 直链（Gitee releases/download/...）
     * @param versionName 目标版本号（用于文件名与通知标题）
     * @param onStatus 可选：进度/完成回调用（便于 UI 显示"正在下载"）
     */
    suspend fun download(
        ctx: Context,
        url: String,
        versionName: String,
        onStatus: ((state: State) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val fileName = apkFileName(versionName)
            val dest = File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
            // 若已存在旧文件先删除，避免 DownloadManager 因重名失败
            if (dest.exists()) dest.delete()

            val req = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle("墨云天气 v$versionName 更新包")
                setDescription("正在下载，完成后将自动提示安装")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(
                    ctx, Environment.DIRECTORY_DOWNLOADS, fileName
                )
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // 媒体扫描排除，安装用 FileProvider
                }
            }
            val id = dm.enqueue(req)
            AppLogger.logUserAction("应用内下载", "已入队 Gitee 直链: $url (id=$id)")
            onStatus?.invoke(State.Enqueued(id))

            // 等待下载完成（轮询 + 广播兜底）
            val done = waitForCompletion(ctx, dm, id, onStatus)
            if (done) {
                onStatus?.invoke(State.Completed(dest))
                // 自动唤起安装
                promptInstall(ctx, dest)
                true
            } else {
                onStatus?.invoke(State.Failed("下载未完成或被系统暂停"))
                false
            }
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "应用内下载失败", e)
            onStatus?.invoke(State.Failed(e.message ?: "未知错误"))
            false
        }
    }

    /** 轮询下载进度，最多等待 10 分钟 */
    private suspend fun waitForCompletion(
        ctx: Context,
        dm: DownloadManager,
        id: Long,
        onStatus: ((State) -> Unit)?
    ): Boolean {
        val deadline = System.currentTimeMillis() + 10 * 60 * 1000L
        while (System.currentTimeMillis() < deadline) {
            val q = DownloadManager.Query().setFilterById(id)
            val c: Cursor? = dm.query(q)
            c?.use {
                if (it.moveToFirst()) {
                    val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val soFar = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    if (total > 0) {
                        val pct = (soFar * 100 / total).toInt()
                        onStatus?.invoke(State.Progress(pct))
                    }
                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> return true
                        DownloadManager.STATUS_FAILED -> return false
                        DownloadManager.STATUS_PAUSED -> {
                            // 暂停（如等待 Wi-Fi）继续等待
                        }
                    }
                }
            }
            kotlinx.coroutines.delay(1000)
        }
        return false
    }

    /**
     * 下载完成后唤起系统安装器（不跳浏览器）。
     *
     * 兼容性要点：
     *  - FileProvider 必须以 content:// 暴露外部下载目录（file_paths.xml 的 external-files-path）
     *  - 优先 ACTION_INSTALL_PACKAGE；部分 ROM（含 ColorOS）对 ACTION_INSTALL_PACKAGE 无接收者，
     *    回落 ACTION_VIEW + package-archive
     *  - 未授予「安装未知应用」时引导到系统授权页，否则系统安装器会被直接拒绝
     */
    fun promptInstall(ctx: Context, apk: File) {
        if (!apk.exists() || apk.length() == 0L) {
            AppLogger.logUserAction(TAG, "唤起安装失败：APK 不存在或为空 ${apk.path}")
            return
        }
        // Android 8+ 未授权「安装未知应用」时系统会静默拒绝，先引导授权
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !ctx.packageManager.canRequestPackageInstalls()
        ) {
            AppLogger.logUserAction(TAG, "未授权安装未知应用，引导到系统设置")
            try {
                ctx.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + ctx.packageName)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
                AppLogger.logErrorWithStack(TAG, "跳转安装授权设置失败", e)
            }
            return
        }
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                ctx, BuildConfig.APPLICATION_ID + AUTHORITY_SUFFIX, apk
            )
            // ① 优先系统标准安装动作
            val primary = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (primary.resolveActivity(ctx.packageManager) != null) {
                ctx.startActivity(primary)
                AppLogger.logUserAction(TAG, "已拉起系统安装器 ACTION_INSTALL_PACKAGE")
                return
            }
            // ② 部分 ROM 只响应 ACTION_VIEW
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            if (fallback.resolveActivity(ctx.packageManager) != null) {
                ctx.startActivity(fallback)
                AppLogger.logUserAction(TAG, "已拉起系统安装器 ACTION_VIEW")
                return
            }
            AppLogger.logUserAction(TAG, "系统无可用安装器，APK 位于: ${apk.path}")
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "唤起安装失败（可手动在下载目录找到 APK）", e)
        }
    }

    /** 下载状态回调 */
    sealed class State {
        data class Enqueued(val id: Long) : State()
        data class Progress(val percent: Int) : State()
        data class Completed(val file: File) : State()
        data class Failed(val reason: String) : State()
    }
}
