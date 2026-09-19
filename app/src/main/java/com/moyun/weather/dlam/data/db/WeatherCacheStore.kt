package com.moyun.weather.dlam.data.db

import org.litepal.LitePal

/** 天气缓存读写：单行表，保存最近一次成功获取的天气数据 */
object WeatherCacheStore {

    fun save(city: String, provider: String, payload: String) {
        runCatching {
            LitePal.deleteAll(WeatherCache::class.java)
            WeatherCache().apply {
                id = 1
                this.city = city
                this.provider = provider
                this.payload = payload
                updatedAt = System.currentTimeMillis()
            }.save()
        }
    }

    fun latest(): WeatherCache? = runCatching {
        LitePal.findFirst(WeatherCache::class.java)
    }.getOrNull()
}
