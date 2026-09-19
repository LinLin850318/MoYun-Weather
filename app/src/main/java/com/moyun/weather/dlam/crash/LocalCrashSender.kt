package com.moyun.weather.dlam.crash

import android.content.Context
import com.moyun.weather.dlam.util.AppLogger
import org.acra.ReportField
import org.acra.config.CoreConfiguration
import org.acra.data.CrashReportData
import org.acra.sender.ReportSender
import org.acra.sender.ReportSenderException
import org.acra.sender.ReportSenderFactory
import java.io.File

/**
 * ACRA 本地崩溃报告工厂
 *
 * 不依赖远程服务：崩溃时由 [LocalCrashSender] 将结构化报告写入本地文件，
 * 并同步到应用日志系统，用户可在「运行日志」或 acra 目录查看。
 */
class LocalCrashSenderFactory : ReportSenderFactory {
    override fun create(context: Context, config: CoreConfiguration): ReportSender =
        LocalCrashSender(context.applicationContext)
}

class LocalCrashSender(private val appContext: Context) : ReportSender {

    @Throws(ReportSenderException::class)
    override fun send(context: Context, report: CrashReportData) {
        val dir = File(appContext.filesDir, "acra").apply { mkdirs() }
        val ts = System.currentTimeMillis()

        // 1. 完整 JSON 报告落盘
        val written = runCatching {
            File(dir, "crash-$ts.json").writeText(report.toJSON())
        }.isSuccess
        if (!written) {
            runCatching {
                File(dir, "crash-$ts.txt")
                    .writeText(report.getString(ReportField.STACK_TRACE).orEmpty())
            }
        }

        // 2. 同步写入应用日志（崩溃摘要 + 堆栈）
        val stack = report.getString(ReportField.STACK_TRACE)
        val message = stack
            ?.lineSequence()
            ?.firstOrNull { it.isNotBlank() }
            ?: "unknown exception"
        AppLogger.logCrash("ACRA 捕获崩溃: $message")
        stack?.takeIf { it.isNotBlank() }?.let {
            AppLogger.error("Crash", it)
        }
        AppLogger.flushAndWait()
    }
}
