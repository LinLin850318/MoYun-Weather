package com.moyun.weather.dlam.data

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.moyun.weather.dlam.BuildConfig
import com.moyun.weather.dlam.data.net.Http
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 更新检测器
 *
 * 从 Gitee MoYun-UpdateService 仓库拉取版本配置与公告，
 * 网络不可用时返回 null，由调用方使用本地兜底。
 *
 * Raw 根地址: https://gitee.com/Xie-2010/MoYun-UpdateService/raw/master
 */
object UpdateChecker {

    private const val TAG = "UpdateChecker"
    private const val BASE =
        "https://gitee.com/Xie-2010/MoYun-UpdateService/raw/master"

    // 墨云天气配置文件
    private const val CONFIG_URL = "$BASE/config/moyun-weather.json"
    private const val ANNOUNCE_URL = "$BASE/announcements/index.json"

    private val gson = Gson()

    // ---- 数据类 ----

    data class UpdateConfig(
        val schemaVersion: Int = 1,
        val versionName: String = "",
        val versionCode: Int = 0,
        val latestVersion: String = "",
        val title: String = "",
        val changelog: String = "",
        val describe: String = "",
        val force: Boolean = false,
        val channel: String = "stable",
        val downloadUrl: String = "",
        val url: String = "",
        val apkUrl: String = "",
        val size: Long = 0L,
        val sha256: String = "",
        val downloadLinks: List<DownloadLink> = emptyList()
    )

    data class DownloadLink(
        val label: String = "",
        val url: String = "",
        val password: String? = null
    )

    data class AnnouncementIndex(
        val schemaVersion: Int = 1,
        val items: List<Announcement> = emptyList()
    )

    data class Announcement(
        val id: String = "",
        val title: String = "",
        val content: String = "",
        val target: String = "all",
        val type: String = "dismissible",
        val date: String = ""
    )

    data class UpdateResult(
        val hasUpdate: Boolean,
        val config: UpdateConfig?,
        val announcements: List<Announcement>,
        val error: String? = null
    )

    // ---- 本地兜底数据（网络不可用时使用） ----
    // Gitee 直链随版本号动态生成，避免硬编码旧版本链接

    fun giteeDirectUrl(versionName: String = BuildConfig.VERSION_NAME): String =
        // 发行版附件命名与上传保持一致：MoYun-Weather-v{版本号}-signedRelease.apk
        // （旧命名 MoYunWeather-v{版本}-release.apk 与实际附件不符，会 404）。
        "https://gitee.com/Xie-2010/MoYun-UpdateService/releases/download/v$versionName/MoYun-Weather-v$versionName-signedRelease.apk"

    val LOCAL_DOWNLOAD_LINKS: List<DownloadLink>
        get() = listOf(
            DownloadLink(
                label = "Gitee 直链下载",
                url = giteeDirectUrl()
            ),
            DownloadLink(
                label = "中国移动云盘（备用）",
                url = "https://yun.139.com/shareweb/#/w/i/2xTrGj4xL0Ee1/*k9yB0L7Gy2vT:/",
                password = null
            ),
            DownloadLink(
                label = "蓝葵云网盘（备用）",
                url = "https://wwaqg.lanzouu.com/b01gibkmqb",
                password = "1590"
            ),
            DownloadLink(
                label = "夸克网盘（备用）",
                url = "https://pan.quark.cn/s/1b4b6ec2d555"
            ),
            DownloadLink(
                label = "迅雷网盘（备用）",
                url = "https://pan.xunlei.com/s/VP1rYSPuV6asxMmtN7LiZj1MA1?pwd=nkx2#",
                password = "nkx2"
            )
        )

    /**
     * 检查更新（在 IO 线程执行）
     *
     * @return UpdateResult 包含是否有更新、配置信息和公告
     */
    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            AppLogger.logNetworkRequest(CONFIG_URL, "GET", "更新检测开始")

            // 1. 拉取版本配置
            val configJson = Http.get(CONFIG_URL)
            var config = gson.fromJson(configJson, UpdateConfig::class.java)

            // 2. 拉取公告
            val announcements = mutableListOf<Announcement>()
            try {
                val annJson = Http.get(ANNOUNCE_URL)
                val annIndex = gson.fromJson(annJson, AnnouncementIndex::class.java)
                // 过滤目标为 all 或 moyun-weather 的公告
                announcements.addAll(
                    annIndex.items.filter {
                        it.target == null || it.target == "all" || it.target == "moyun-weather"
                    }
                )
            } catch (e: Exception) {
                AppLogger.logErrorWithStack(TAG, "公告拉取失败（非致命）", e)
            }

            // 3. 比较版本号
            val hasUpdate = config.versionCode > BuildConfig.VERSION_CODE
            AppLogger.logDataLoad(
                "更新检测: 远程=${config.versionName}(${config.versionCode}) " +
                    "本地=${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE}) " +
                    "有更新=$hasUpdate"
            )

            // 部分旧清单没有 downloadLinks 数组，用单链字段补一条，避免更新弹窗无链接可点
            val links = config.downloadLinks.ifEmpty {
                listOfNotNull(
                    config.downloadUrl.takeIf { it.isNotBlank() }
                        ?: config.apkUrl.takeIf { it.isNotBlank() }
                        ?: config.url.takeIf { it.isNotBlank() }
                ).map { DownloadLink(label = "Gitee 直链", url = it) }
            }
            if (links.isNotEmpty()) {
                config = config.copy(downloadLinks = links)
            }

            UpdateResult(
                hasUpdate = hasUpdate,
                config = config,
                announcements = announcements
            )
        } catch (e: Exception) {
            AppLogger.logErrorWithStack(TAG, "更新检测失败", e)
            UpdateResult(
                hasUpdate = false,
                config = null,
                announcements = emptyList(),
                error = e.message
            )
        }
    }
}
