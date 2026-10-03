package com.moyun.weather.dlam.ui.about

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.FileProvider
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * v1.9.18：应用内 APK 下载器（不跳转浏览器）。
 *
 * - 支持 Gitee 发行版直链（gitee.com / release-attachments.secure.gitee.com）与
 *   蓝奏云直链（*.lanzou*.com 真实文件地址）。
 * - 下载过程中弹出进度条对话框（百分比 + 已下载/总大小）。
 * - 下载完成后通过 FileProvider 唤起系统安装器，无需用户进通知栏点。
 *
 * 仅用于可信直链（官方 Gitee Release / 用户配置的直链）。
 */
object AppUpdater {

    private const val TAG = "AppUpdater"

    /** 判断该链接是否为可应用内下载的 APK 直链。 */
    fun isDirectApkLink(url: String): Boolean {
        val u = url.lowercase()
        return u.endsWith(".apk")
                || u.contains("gitee.com/xie-2010/moyun-releases/releases/download/")
                || u.contains("release-attachments.secure.gitee.com")
                || (u.contains("lanzou") && (u.contains(".apk") || u.contains("/dl/") || u.contains("/file/")))
    }

    /** 在 [context] 中弹进度框并下载 [url]，完成后唤起安装。 */
    fun downloadAndInstall(context: Context, url: String, label: String) {
        val ctx = context.applicationContext
        val dialog = Dialog(context).apply {
            setContentView(R.layout.dialog_download_progress)
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            window?.setDimAmount(0.5f)
        }
        val bar = dialog.findViewById<ProgressBar>(R.id.dl_progress)
        val txt = dialog.findViewById<TextView>(R.id.dl_text)
        txt.text = "正在下载 $label …"
        bar.progress = 0
        dialog.show()

        val ui = Handler(Looper.getMainLooper())
        GlobalScope.launch(Dispatchers.IO) {
            try {
                val outFile = File(ctx.getExternalFilesDir("updates"), "MoYun-update.apk")
                outFile.parentFile?.mkdirs()
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "MoYunWeather-AppUpdater/1.9.18")
                }
                conn.connect()
                val code = conn.responseCode
                if (code !in 200..299) throw IllegalStateException("下载失败 HTTP $code")
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        var done = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            done += read
                            if (total > 0) {
                                val pct = (done * 100 / total).toInt()
                                ui.post {
                                    bar.progress = pct
                                    txt.text = "正在下载 $label … $pct%  (${kb(done)}/${kb(total)})"
                                }
                            } else {
                                ui.post { txt.text = "正在下载 $label … ${kb(done)}" }
                            }
                        }
                        out.flush()
                    }
                }
                withContext(Dispatchers.Main) {
                    txt.text = "下载完成，正在安装…"
                    install(ctx, outFile)
                    dialog.dismiss()
                }
            } catch (e: Exception) {
                AppLogger.logErrorWithStack(TAG, "应用内下载失败", e)
                withContext(Dispatchers.Main) {
                    txt.text = "下载失败：${e.message}\n将跳转浏览器下载"
                    ui.postDelayed({
                        dialog.dismiss()
                        try {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) { }
                    }, 1200)
                }
            }
        }
    }

    private fun install(ctx: Context, file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(intent)
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "唤起安装器失败", e)
        }
    }

    private fun kb(v: Long): String = when {
        v >= 1024 * 1024 -> "%.1fMB".format(v / 1024.0 / 1024.0)
        v >= 1024 -> "${v / 1024}KB"
        else -> "${v}B"
    }
}
