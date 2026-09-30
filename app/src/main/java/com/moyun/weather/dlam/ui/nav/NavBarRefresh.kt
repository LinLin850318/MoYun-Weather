package com.moyun.weather.dlam.ui.nav

/**
 * 底栏实时刷新通道：设置页（AboutFragment / SettingsActivity）拖动「悬浮底栏透明度」
 * 等滑块后，原本只写 Prefs、需重启才生效。这里由 MainActivity 注册刷新动作，
 * 设置页改完立即 notify，底栏（传统 View 与 Compose 玻璃）实时重应用。
 */
object NavBarRefresh {
    private var onChange: (() -> Unit)? = null

    fun register(action: () -> Unit) {
        onChange = action
    }

    fun unregister(action: () -> Unit) {
        if (onChange === action) onChange = null
    }

    /** 设置项改变后调用，立即刷新底栏。 */
    fun notifyChange() {
        try {
            onChange?.invoke()
        } catch (_: Exception) {
        }
    }
}
