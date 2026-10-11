package com.moyun.weather.dlam.engine

import com.moyun.weather.dlam.MoyunApp
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingDeque

/**
 * Tidal 潮汐资源调度器（应用内实现，对标 ColorOS 潮汐引擎的资源/能效调度）。
 *
 * 职责：
 *  - 天气资源（组件背景、纹理、Lottie、着色器等）按需加载，统一 LRU + 引用计数缓存
 *  - 预加载相邻天气 / 相邻时段资源，切换时即时可用
 *  - 内存紧张（onTrimMemory）或省电 / 息屏时停止预加载并分级回收
 */
object TidalScheduler {

    private class Entry(val value: Any?, var refs: Int, var lastAccess: Long)

    private val cache = object : LinkedHashMap<String, Entry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean {
            // 仅在超容量且最旧项无引用时淘汰
            return size > maxEntries && (eldest?.value?.refs ?: 1) <= 0
        }
    }
    private val lock = Any()
    private var maxEntries = 48

    private val io = Executors.newSingleThreadExecutor { r ->
        Thread(r, "tidal-resource").apply { isDaemon = true }
    }

    /** 高优先级预加载队列（最近天气优先） */
    private val preloadQueue = LinkedBlockingDeque<Pair<String, () -> Any?>>()

    init {
        // 后台串行消费预加载任务
        io.execute {
            while (true) {
                val (key, loader) = preloadQueue.takeFirst()
                // 省电 / 息屏 / 已缓存则跳过
                if (PowerState.isPowerSave || !PowerState.isScreenOn) continue
                if (contains(key)) continue
                runCatching { put(key, loader()) }
            }
        }
    }

    /** 同步获取资源：命中缓存直接返回，否则用 loader 加载并缓存 */
    @Suppress("UNCHECKED_CAST")
    fun <T> acquire(key: String, loader: () -> T): T {
        synchronized(lock) {
            cache[key]?.let {
                it.refs++
                it.lastAccess = System.currentTimeMillis()
                return it.value as T
            }
        }
        val v = loader()
        synchronized(lock) {
            // loader 期间可能已被预加载
            val e = cache.getOrPut(key) { Entry(v, 0, System.currentTimeMillis()) }
            e.refs++
            e.value
        }
        return v
    }

    /** 释放一次引用（引用归零后仍保留在 LRU 中，供下次命中，直到被淘汰/回收） */
    fun release(key: String) = synchronized(lock) {
        cache[key]?.let { if (it.refs > 0) it.refs-- }
    }

    /** 异步预加载单个资源（插到队首） */
    fun preload(key: String, loader: () -> Any?) {
        if (PowerState.isPowerSave || !PowerState.isScreenOn) return
        preloadQueue.offerFirst(key to loader)
    }

    /**
     * 预加载当前天气的相邻资源（切换城市/天气时调用）。
     * @param keys 当前及相邻天气/时段的资源键
     */
    fun preloadAll(keys: List<String>, loader: (String) -> Any?) {
        if (PowerState.isPowerSave || !PowerState.isScreenOn) return
        // 相邻项放队尾（低优先级），当前项放队首
        keys.forEachIndexed { i, k ->
            val job = k to { loader(k) }
            if (i == 0) preloadQueue.offerFirst(job) else preloadQueue.offerLast(job)
        }
    }

    fun contains(key: String): Boolean = synchronized(lock) { cache.containsKey(key) }

    private fun put(key: String, value: Any?) = synchronized(lock) {
        if (!cache.containsKey(key)) cache[key] = Entry(value, 0, System.currentTimeMillis())
    }

    /**
     * 内存紧张分级回收（对接 Application.onTrimMemory）。
     *  - TRIM_RUNNING_LOW / TRIM_UI_HIDDEN：回收所有无引用项
     *  - TRIM_COMPLETE：清空全部缓存
     */
    fun trim(level: Int) {
        when (level) {
            android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE,
            android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> clear()
            android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW,
            android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN,
            android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> evictUnreferenced()
            else -> evictUnreferenced()
        }
    }

    /** 回收所有引用计数归零的缓存项 */
    fun evictUnreferenced() = synchronized(lock) {
        val it = cache.entries.iterator()
        while (it.hasNext()) {
            if (it.next().value.refs <= 0) it.remove()
        }
    }

    fun clear() = synchronized(lock) { cache.clear(); preloadQueue.clear() }

    /** 缓存统计（命中数 / 被引用数），供诊断 */
    fun stats(): String = synchronized(lock) {
        val referenced = cache.values.count { it.refs > 0 }
        "cached=${cache.size}, referenced=$referenced, queued=${preloadQueue.size}"
    }
}
