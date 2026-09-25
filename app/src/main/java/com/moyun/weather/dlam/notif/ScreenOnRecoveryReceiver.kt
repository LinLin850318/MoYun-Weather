package com.moyun.weather.dlam.notif

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * 亮屏恢复接收器
 * 参考实况通知APP的ScreenOnRecoveryReceiver方案
 * 屏幕点亮时检查并恢复保活服务
 */
class ScreenOnRecoveryReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ScreenOnRecovery"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SCREEN_ON -> {
                Log.d(TAG, "屏幕点亮，检查保活服务")
                val prefs = com.moyun.weather.dlam.MoyunApp.prefs
                if (prefs.keepAlive) {
                    try {
                        if (!WeatherKeepAliveService.isRunning) {
                            Log.d(TAG, "前台服务未运行，亮屏恢复启动")
                            WeatherKeepAliveService.start(context)
                        }
                        // 重新调度保活闹钟
                        KeepAliveTickReceiver.schedule(context)
                    } catch (e: Exception) {
                        Log.e(TAG, "亮屏恢复失败", e)
                    }
                }
            }
            Intent.ACTION_USER_PRESENT -> {
                Log.d(TAG, "用户解锁，检查保活服务")
                val prefs = com.moyun.weather.dlam.MoyunApp.prefs
                if (prefs.keepAlive && !WeatherKeepAliveService.isRunning) {
                    WeatherKeepAliveService.start(context)
                }
            }
        }
    }
}
