package com.moyun.weather.dlam.data.security

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 天气数据服务凭据保险箱。
 *
 * - 内置默认令牌以 AES-GCM 密文常量形式存放，运行期解密使用，源码/界面均无明文；
 * - 用户自填令牌写入偏好前统一加密（enc1: 前缀 + Base64(iv+ciphertext)），
 *   界面输入框不再回显明文，留空表示沿用旧凭据；
 * - 密钥由固定盐经 SHA-256 派生，保证换机/重装后默认令牌仍可用。
 */
object TokenVault {

    private const val PREFIX = "enc1:"
    private const val AAD_DEFAULT = "moyun-qweather-default"
    private const val AAD_USER = "moyun-user-token"
    private const val SALT = "moyun.token.vault.v1|com.moyun.weather.dlam|MoYun@2026"

    /** 默认和风令牌密文（AES-GCM，iv 前置）。明文不出现在任何可读位置。 */
    private const val DEFAULT_QW_ENC =
        "TBU+5gVPs1/6NRuSK1o94H02tuZGIQ2atQ0Zer78HbmcjnRQCl4ijmlhOefKUayBYkEB4hCBjmRmPj6/"

    private val keyBytes: ByteArray by lazy {
        MessageDigest.getInstance("SHA-256").digest(SALT.toByteArray(Charsets.UTF_8))
    }

    private fun cipher(mode: Int): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            SecretKeySpec(keyBytes, "AES").let { init(mode, it) }
        }

    private fun encryptRaw(plain: String, aad: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"))
        c.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val ct = c.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(c.iv + ct, Base64.NO_WRAP)
    }

    private fun decryptRaw(enc: String, aad: String): String? = runCatching {
        val raw = Base64.decode(enc, Base64.NO_WRAP)
        if (raw.size < 13) return null
        val iv = raw.copyOfRange(0, 12)
        val ct = raw.copyOfRange(12, raw.size)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        c.updateAAD(aad.toByteArray(Charsets.UTF_8))
        String(c.doFinal(ct), Charsets.UTF_8)
    }.getOrNull()

    /** 加密用户令牌后落盘（带版本前缀）。 */
    fun seal(plain: String): String {
        if (plain.isBlank()) return ""
        return PREFIX + encryptRaw(plain.trim(), AAD_USER)
    }

    /** 读取凭据：兼容历史明文，若为密文则解密；失败返回空串。 */
    fun open(stored: String): String {
        if (stored.isBlank()) return ""
        if (!stored.startsWith(PREFIX)) return stored // 历史明文，原样兼容
        return decryptRaw(stored.removePrefix(PREFIX), AAD_USER).orEmpty()
    }

    /** 默认和风令牌（解密失败时返回空串，由调用方决定是否禁用该源）。 */
    fun defaultQWeatherKey(): String =
        decryptRaw(DEFAULT_QW_ENC, AAD_DEFAULT).orEmpty()

    /** 是否已写入加密凭据（用于设置页显示"已保存"而非明文）。 */
    fun isSealed(stored: String): Boolean = stored.startsWith(PREFIX)
}
