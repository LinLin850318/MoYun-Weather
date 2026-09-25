package com.moyun.weather.dlam.oppo

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

/**
 * OPPO跨端设备(Cross-device)协同服务
 * 支持手机/平板/手表/电视间天气数据同步
 */
class CrossDeviceService : Service() {

    companion object {
        private const val TAG = "CrossDevice"
        const val ACTION_SYNC_WEATHER = "com.moyun.weather.dlam.crossdevice.SYNC_WEATHER"
        const val ACTION_GET_WEATHER = "com.moyun.weather.dlam.crossdevice.GET_WEATHER"
        const val EXTRA_WEATHER_DATA = "weather_data"
        const val EXTRA_DEVICE_TYPE = "device_type"
    }

    private val binder = CrossDeviceBinder()

    inner class CrossDeviceBinder : android.os.Binder() {
        fun getService(): CrossDeviceService = this@CrossDeviceService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SYNC_WEATHER -> syncWeatherData(intent)
            ACTION_GET_WEATHER -> broadcastWeatherData()
        }
        return START_STICKY
    }

    private fun syncWeatherData(intent: Intent) {
        try {
            val data = intent.getStringExtra(EXTRA_WEATHER_DATA)
            val deviceType = intent.getStringExtra(EXTRA_DEVICE_TYPE) ?: "unknown"
            Log.d(TAG, "syncWeatherData from $deviceType: ${data?.take(50)}")
            if (!data.isNullOrEmpty()) {
                getSharedPreferences("weather_prefs", 0).edit()
                    .putString("cross_device_data", data)
                    .putLong("cross_device_sync_time", System.currentTimeMillis())
                    .apply()
            }
        } catch (e: Exception) {
            Log.w(TAG, "syncWeatherData failed: ${e.message}")
        }
    }

    private fun broadcastWeatherData() {
        try {
            val prefs = getSharedPreferences("weather_prefs", 0)
            val data = android.os.Bundle().apply {
                putString("city", prefs.getString("current_city", ""))
                putString("temp", prefs.getString("current_temp", ""))
                putString("text", prefs.getString("current_text", ""))
                putString("high", prefs.getString("today_high", ""))
                putString("low", prefs.getString("today_low", ""))
            }
            val broadcast = Intent("com.moyun.weather.dlam.crossdevice.WEATHER_BROADCAST")
            broadcast.putExtras(data)
            sendBroadcast(broadcast)
        } catch (e: Exception) {
            Log.w(TAG, "broadcastWeatherData failed: ${e.message}")
        }
    }
}
