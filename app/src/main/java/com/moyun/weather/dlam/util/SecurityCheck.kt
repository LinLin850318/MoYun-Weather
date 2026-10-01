package com.moyun.weather.dlam.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log

/**
 * 签名校检（防重打包 / 防篡改）
 *
 * 启动时比对自身 APK 签名证书的 SHA-256 与官方发布证书（MOYUN.jks）是否一致。
 * 若不一致，说明安装包被第三方重签名（篡改），应拒绝运行。
 *
 * 注意：debug 构建也复用 release 签名配置（见 app/build.gradle.kts），
 * 因此使用同一证书，校检在 debug 下同样通过，不会误伤开发调试。
 */
object SecurityCheck {

    private const val TAG = "SecurityCheck"

    // 官方发布证书(MOYUN.jks) SHA-256，与已发布产物、keytool 导出值一致
    private const val OFFICIAL_CERT_SHA256 =
        "cccd3c6afa1d81d8a4c8b21de57c2ba3ec683ed60acf752706b930325230e33d"

    fun isOfficialSignature(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            val pkg = pm.getPackageInfo(context.packageName, flags)
            val certs: List<android.content.pm.Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.signingInfo?.let { info ->
                    if (info.hasMultipleSigners()) {
                        info.apkContentsSigners.toList()
                    } else {
                        info.signingCertificateHistory.toList()
                    }
                }.orEmpty()
            } else {
                @Suppress("DEPRECATION")
                pkg.signatures?.toList().orEmpty()
            }

            val md = java.security.MessageDigest.getInstance("SHA-256")
            certs.any { sig ->
                val hash = md.digest(sig.toByteArray())
                val hex = hash.joinToString("") { "%02x".format(it) }
                hex.equals(OFFICIAL_CERT_SHA256, ignoreCase = true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "签名校检异常", e)
            false
        }
    }
}
