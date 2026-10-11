package com.moyun.weather.dlam.engine

import android.content.Context
import android.os.PowerManager
import com.moyun.weather.dlam.MoyunApp

/**
 * 设备电源状态读取（供 Aurora 后端决策与 Tidal 调度使用）。
 */
object PowerState {

    /** 是否处于省电模式（低功耗模式下降低 GPU 渲染与资源预加载） */
    val isPowerSave: Boolean
        get() {
            val ctx = MoyunApp.get()
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
            return runCatching { pm.isPowerSaveMode }.getOrDefault(false)
        }

    /** 屏幕是否点亮（息屏时停止资源预加载） */
    val isScreenOn: Boolean
        get() {
            val ctx = MoyunApp.get()
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            return runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 20) pm.isInteractive else @Suppress("DEPRECATION") pm.isScreenOn
            }.getOrDefault(true)
        }
}
