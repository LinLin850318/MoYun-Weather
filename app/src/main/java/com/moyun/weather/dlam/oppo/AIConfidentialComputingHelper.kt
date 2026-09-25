package com.moyun.weather.dlam.oppo

import android.content.Context
import android.util.Log
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * OPPO AI机密计算系统(AI Confidential Computing)助手
 * 提供AI推理数据加密、隐私保护计算
 */
object AIConfidentialComputingHelper {

    private const val TAG = "AIConfidential"
    private const val PREFS_NAME = "ai_confidential"
    private const val KEY_ENCRYPTED = "encrypted_data"

    fun isSupported(): Boolean {
        return try {
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                (android.os.Build.MANUFACTURER.equals("OPPO", true) ||
                 android.os.Build.MANUFACTURER.equals("OnePlus", true))
        } catch (e: Exception) { false }
    }

    fun encryptWeatherData(context: Context, data: String): String {
        return try {
            val key = generateKey(context)
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val encrypted = cipher.doFinal(data.toByteArray(Charsets.UTF_8))
            android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.w(TAG, "encrypt failed: ${e.message}")
            data
        }
    }

    fun decryptWeatherData(context: Context, encryptedData: String): String {
        return try {
            val key = generateKey(context)
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, key)
            val decoded = android.util.Base64.decode(encryptedData, android.util.Base64.NO_WRAP)
            String(cipher.doFinal(decoded), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "decrypt failed: ${e.message}")
            ""
        }
    }

    private fun generateKey(context: Context): SecretKeySpec {
        val prefs = context.getSharedPreferences(PREFS_NAME, 0)
        var keyBytes = prefs.getString("aes_key", null)
        if (keyBytes == null) {
            val random = java.security.SecureRandom()
            val bytes = ByteArray(16)
            random.nextBytes(bytes)
            keyBytes = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            prefs.edit().putString("aes_key", keyBytes).apply()
        }
        val decoded = android.util.Base64.decode(keyBytes, android.util.Base64.NO_WRAP)
        return SecretKeySpec(decoded, "AES")
    }

    fun hashData(data: String): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val hash = md.digest(data.toByteArray(Charsets.UTF_8))
            hash.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            ""
        }
    }

    fun saveEncrypted(context: Context, data: String) {
        try {
            val encrypted = encryptWeatherData(context, data)
            context.getSharedPreferences(PREFS_NAME, 0).edit()
                .putString(KEY_ENCRYPTED, encrypted)
                .apply()
        } catch (e: Exception) {
            Log.w(TAG, "saveEncrypted failed: ${e.message}")
        }
    }

    fun loadEncrypted(context: Context): String {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, 0)
            val encrypted = prefs.getString(KEY_ENCRYPTED, "") ?: ""
            if (encrypted.isNotEmpty()) decryptWeatherData(context, encrypted) else ""
        } catch (e: Exception) {
            ""
        }
    }
}
