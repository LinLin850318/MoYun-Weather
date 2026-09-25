package com.moyun.weather.dlam.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.moyun.weather.dlam.notif.WeatherKeepAliveService

/**
 * 无障碍保活服务
 * 参考实况通知APP的KeepAliveAccessibilityService方案
 * 通过无障碍服务保持应用进程存活，同时监控前台服务状态
 */
class KeepAliveAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "KeepAliveAccessibility"
        var isRunning = false
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        Log.d(TAG, "无障碍保活服务已连接")
        // 确保前台保活服务运行
        WeatherKeepAliveService.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 不处理具体事件，仅用于保活
        // 定期检查前台服务是否存活
        try {
            if (!WeatherKeepAliveService.isRunning) {
                WeatherKeepAliveService.start(this)
            }
        } catch (_: Exception) {}
    }

    override fun onInterrupt() {
        Log.d(TAG, "无障碍保活服务中断")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isRunning = false
        Log.d(TAG, "无障碍保活服务解绑")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        // 服务被销毁时尝试重启前台服务
        try {
            WeatherKeepAliveService.start(this)
        } catch (_: Exception) {}
    }
}
