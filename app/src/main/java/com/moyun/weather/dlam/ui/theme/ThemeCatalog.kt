package com.moyun.weather.dlam.ui.theme

import com.moyun.weather.dlam.data.PrefsManager

/**
 * 单一主题目录：
 * 所有换肤入口（天气页、设置页、关于页）都从这里取 key 与展示名，
 * 避免出现「设置页 5 套、关于页 6 套、实际只生效 4 套」的不一致。
 *
 * v2.11：晨曦与星云合并，只保留星云；朝霞不再作为独立主题，
 * 改由 SunriseGlowView 在日出/日落窗口为所有主题自动叠加。
 */
object ThemeCatalog {

    data class Entry(val key: String, val name: String)

    val entries: List<Entry> = listOf(
        Entry(PrefsManager.THEME_CLASSIC, "墨韵"),
        Entry(PrefsManager.THEME_NEBULA, "星云"),
        Entry(PrefsManager.THEME_FLOW, "流光"),
        Entry(PrefsManager.THEME_DUSK, "暮霭"),
    )

    val keys: Array<String> = entries.map { it.key }.toTypedArray()
    val names: Array<String> = entries.map { it.name }.toTypedArray()

    fun indexOf(key: String?): Int = entries.indexOfFirst { it.key == migrate(key) }.takeIf { it >= 0 } ?: 0

    fun nameOf(key: String?): String = entries.getOrNull(indexOf(key))?.name ?: "墨韵"

    /** 旧 key / 已下线主题统一收口到仍存在的主题。 */
    fun migrate(key: String?): String = when (key) {
        PrefsManager.THEME_NEBULA, PrefsManager.THEME_FLOW, PrefsManager.THEME_DUSK -> key
        // 晨曦与星云视觉重合，统一保留星云；朝霞回归为所有主题的时段光效
        PrefsManager.THEME_DAWN, PrefsManager.THEME_SUNRISE -> PrefsManager.THEME_NEBULA
        else -> PrefsManager.THEME_CLASSIC
    }
}
