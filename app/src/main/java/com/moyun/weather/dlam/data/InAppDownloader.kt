package com.moyun.weather.dlam.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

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
     * 发起应用内下载。返回 `true` 表示下载完成并已校验、已拉起安装器。
     *
     * 关键修复：不再使用系统 DownloadManager。Gitee 直链会 302 到独立 CDN 域名，
     * 部分 ROM 的 DownloadManager 对这种跨域跳转直接判 FAILED，且失败原因不可读；
     * 这里改用 OkHttp 跟随重定向流式下载，进度、HTTP 状态码和实际错误都能回传。
     */
    suspend fun download(
        ctx: Context,
        url: String,
        versionName: String,
        expectedSha256: String? = null,
        onStatus: ((state: State) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val fileName = apkFileName(versionName)
        val dir = ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
            ?: ctx.filesDir
        val dest = File(dir, fileName)
        val part = File(dir, "$fileName.part")
        try {
            if (dest.exists()) dest.delete()
            if (part.exists()) part.delete()

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) MoYunWeather/1.0")
                .header("Accept", "application/vnd.android.package-archive,application/octet-stream,*/*")
                .build()
            // 复用全局 OkHttpClient（已配置代理/证书/超时），复制一份放宽读超时，避免大包慢网被掐断
            val client = Http.client.newBuilder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(90, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw RuntimeException("HTTP ${resp.code} ${resp.message}")
                }
                val body = resp.body ?: throw RuntimeException("响应为空")
                val total = body.contentLength()
                var written = 0L
                var lastPct = -1
                FileOutputStream(part).use { out ->
                    body.byteStream().use { input ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            written += n
                            if (total > 0) {
                                val pct = (written * 100 / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onStatus?.invoke(State.Progress(pct))
                                }
                            }
                        }
                        out.flush()
                    }
                }
                AppLogger.logUserAction("应用内下载", "流式下载完成 $written/$total 字节")
                if (written < 20L * 1024 * 1024) {
                    throw RuntimeException("安装包不完整（${written / 1024 / 1024}MB）")
                }
                if (total > 0 && written != total) {
                    throw RuntimeException("安装包大小不一致（$written/$total）")
                }
            }

            // 校验清单 sha256，防止 CDN 缓存旧包或半包
            if (!expectedSha256.isNullOrBlank()) {
                val actual = sha256(part)
                if (!actual.equals(expectedSha256, ignoreCase = true)) {
                    part.delete()
                    throw RuntimeException("校验失败：期望 ${expectedSha256.take(12)}… 实际 ${actual.take(12)}…")
                }
                AppLogger.logUserAction("应用内下载", "sha256 校验通过 ${actual.take(16)}…")
            }
            if (dest.exists()) dest.delete()
            if (!part.renameTo(dest)) {
                part.copyTo(dest, overwrite = true)
                part.delete()
            }

            onStatus?.invoke(State.Completed(dest))
            promptInstall(ctx, dest)
            true
        } catch (e: Exception) {
            runCatching { part.delete() }
            AppLogger.logErrorWithStack(TAG, "应用内下载失败", e)
            onStatus?.invoke(State.Failed(e.message ?: "未知错误"))
            false
        }
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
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
