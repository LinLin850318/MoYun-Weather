package com.moyun.weather.dlam.util

import android.content.Context
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * 应用日志记录器
 *
 * 移植自 xin-liu-notebook 项目的日志记录功能：
 * 记录应用操作日志，支持内存缓存和文件持久化，可导出。
 * 记录范围：Activity 生命周期、用户操作、导航、网络、性能、权限、崩溃等。
 */
object AppLogger {
    enum class Level { DEBUG, INFO, WARN, ERROR }

    data class LogEntry(
        val timestamp: Long,
        val level: Level,
        val tag: String,
        val message: String
    ) {
        fun format(): String {
            val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                .format(Date(timestamp))
            return "[$time] [${level.name}] [$tag] $message"
        }
    }

    private val logs = CopyOnWriteArrayList<LogEntry>()
    private const val MAX_LOGS = 5000
    private lateinit var logFile: File
    private var initialized = false
    private val ioExecutor = Executors.newSingleThreadExecutor()

    fun init(context: Context) {
        if (initialized) return
        logFile = File(context.filesDir, "app_logs.txt")
        if (!logFile.exists()) {
            try { logFile.createNewFile() } catch (_: Exception) {}
        }
        loadFromFile()
        initialized = true
        info("AppLogger", "日志系统初始化完成，最大日志数: $MAX_LOGS")
    }

    private fun loadFromFile() {
        try {
            if (logFile.exists() && logFile.length() > 0) {
                val lines = logFile.readLines()
                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                for (line in lines.takeLast(MAX_LOGS)) {
                    try {
                        val timeMatch = Regex("\\[(.*?)\\]").find(line)
                        if (timeMatch != null) {
                            val time = sdf.parse(timeMatch.groupValues[1])?.time
                                ?: System.currentTimeMillis()
                            val rest = line.substring(timeMatch.range.last + 1).trim()
                            val levelMatch = Regex("\\[(.*?)\\]").find(rest)
                            val level = if (levelMatch != null) {
                                runCatching { Level.valueOf(levelMatch.groupValues[1]) }
                                    .getOrDefault(Level.INFO)
                            } else Level.INFO
                            val rest2 = if (levelMatch != null)
                                rest.substring(levelMatch.range.last + 1).trim() else rest
                            val tagMatch = Regex("\\[(.*?)\\]").find(rest2)
                            val tag = if (tagMatch != null) tagMatch.groupValues[1] else "Unknown"
                            val message = if (tagMatch != null)
                                rest2.substring(tagMatch.range.last + 1).trim() else rest2
                            logs.add(LogEntry(time, level, tag, message))
                        }
                    } catch (_: Exception) { }
                }
            }
        } catch (_: Exception) { }
    }

    private fun appendToFile(entry: LogEntry) {
        ioExecutor.execute {
            try {
                FileWriter(logFile, true).use { writer ->
                    writer.write(entry.format() + "\n")
                }
            } catch (_: Exception) { }
        }
    }

    fun log(level: Level, tag: String, message: String) {
        val entry = LogEntry(System.currentTimeMillis(), level, tag, message)
        logs.add(entry)
        while (logs.size > MAX_LOGS) logs.removeAt(0)
        if (initialized) appendToFile(entry)
    }

    fun debug(tag: String, message: String) = log(Level.DEBUG, tag, message)
    fun info(tag: String, message: String) = log(Level.INFO, tag, message)
    fun warn(tag: String, message: String) = log(Level.WARN, tag, message)
    fun error(tag: String, message: String) = log(Level.ERROR, tag, message)

    /** 记录 Activity 生命周期事件 */
    fun logActivityEvent(activityName: String, event: String) {
        info("ActivityLifecycle", "$activityName - $event")
    }

    /** 记录用户操作事件 */
    fun logUserAction(action: String, detail: String = "") {
        info("UserAction", if (detail.isNotEmpty()) "$action - $detail" else action)
    }

    /** 记录导航事件 */
    fun logNavigation(from: String, to: String) {
        info("Navigation", "$from -> $to")
    }

    /** 记录网络请求 */
    fun logNetworkRequest(url: String, method: String, status: String = "") {
        debug("Network", "$method $url ${if (status.isNotEmpty()) "- $status" else ""}")
    }

    /** 记录性能指标 */
    fun logPerformance(metric: String, value: String) {
        debug("Performance", "$metric: $value")
    }

    /** 记录错误详情（包含异常堆栈） */
    fun logErrorWithStack(tag: String, message: String, throwable: Throwable? = null) {
        val stackTrace = throwable?.stackTraceToString().orEmpty()
        error(tag, if (stackTrace.isNotEmpty()) "$message\n$stackTrace" else message)
    }

    /** 记录权限调用 */
    fun logPermission(permission: String, granted: Boolean) {
        info("Permission", "$permission - ${if (granted) "已授予" else "被拒绝"}")
    }

    /** 记录数据加载 */
    fun logDataLoad(source: String, count: Int = 0) {
        debug("DataLoad", "$source 加载完成${if (count > 0) " - $count 条记录" else ""}")
    }

    /** 记录错误/超时 */
    fun logTimeout(operation: String, detail: String = "") {
        warn("Timeout", if (detail.isNotEmpty()) "$operation - $detail" else operation)
    }

    /** 记录应用启动 */
    fun logAppStart() {
        info("AppLifecycle", "应用启动")
    }

    /** 记录应用崩溃 */
    fun logCrash(message: String, throwable: Throwable? = null) {
        val stackTrace = throwable?.stackTraceToString().orEmpty()
        error("Crash", if (stackTrace.isNotEmpty()) "$message\n$stackTrace" else message)
    }

    fun getAllLogs(): List<LogEntry> = logs.toList()

    fun getLogsByLevel(level: Level): List<LogEntry> = logs.filter { it.level == level }

    fun clearLogs() {
        logs.clear()
        ioExecutor.execute {
            try { logFile.writeText("") } catch (_: Exception) { }
        }
        info("AppLogger", "日志已清空")
    }

    fun exportToString(): String {
        val sb = StringBuilder()
        sb.appendLine("===== 墨云天气 应用日志 =====")
        sb.appendLine("导出时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
        sb.appendLine("日志总数: ${logs.size}")
        sb.appendLine("记录范围: Activity生命周期、用户操作、导航、网络、性能、权限、错误")
        sb.appendLine("================================")
        sb.appendLine()
        for (entry in logs) sb.appendLine(entry.format())
        return sb.toString()
    }

    fun exportToFile(destFile: File): Boolean = try {
        destFile.writeText(exportToString())
        true
    } catch (e: Exception) {
        error("AppLogger", "导出日志失败: ${e.message}")
        false
    }

    fun getLogFile(): File = logFile

    /** 同步等待所有排队日志落盘（崩溃处理时调用） */
    fun flushAndWait(timeoutMs: Long = 1500) {
        if (!initialized) return
        val done = java.util.concurrent.CountDownLatch(1)
        ioExecutor.execute { done.countDown() }
        runCatching { done.await(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS) }
    }
}
