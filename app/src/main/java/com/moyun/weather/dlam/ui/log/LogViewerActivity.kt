package com.moyun.weather.dlam.ui.log

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.util.AppLogger
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 运行日志查看页（移植 xin-liu-notebook 的 LogViewer 功能，View 实现）
 */
class LogViewerActivity : BaseActivity() {

    private var filter: AppLogger.Level? = null
    private lateinit var adapter: LogAdapter
    private lateinit var empty: TextView

    private class VH(val row: LinearLayout) : RecyclerView.ViewHolder(row) {
        val time: TextView get() = row.getChildAt(0) as TextView
        val body: TextView get() = row.getChildAt(1) as TextView
    }

    private inner class LogAdapter : RecyclerView.Adapter<VH>() {

        var items: List<AppLogger.LogEntry> = emptyList()
            private set

        private val palette get() = ThemeController.current()

        fun reload() {
            items = filter?.let { AppLogger.getLogsByLevel(it) } ?: AppLogger.getAllLogs()
            notifyDataSetChanged()
            empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val p = palette
            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(UiKit.dp(14f), UiKit.dp(10f), UiKit.dp(14f), UiKit.dp(10f))
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = UiKit.dp(6f)
                    marginStart = UiKit.dp(10f)
                    marginEnd = UiKit.dp(10f)
                }
                // 主题感知卡片背景
                background = ThemeController.card(p)
            }
            val time = TextView(ctx).apply { textSize = 10f }
            val body = TextView(ctx).apply {
                textSize = 12f
                typeface = Typeface.MONOSPACE
            }
            box.addView(time)
            box.addView(body)
            return VH(box)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val e = items[items.lastIndex - position] // 最新在上
            val p = palette
            // 主题感知颜色：时间戳和DEBUG用次要文字色，INFO用主文字色，WARN/ERROR用高对比度亮色
            val levelColor = when (e.level) {
                AppLogger.Level.DEBUG -> p.subTextColor
                AppLogger.Level.INFO -> p.textColor
                AppLogger.Level.WARN -> 0xFFFFB300.toInt()  // 亮橙，明暗背景均可见
                AppLogger.Level.ERROR -> 0xFFFF453A.toInt() // 亮红，明暗背景均可见
            }
            holder.time.text = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.getDefault())
                .format(Date(e.timestamp))
            holder.time.setTextColor(p.subTextColor)
            holder.body.text = "${e.level.name}  ${e.tag}\n${e.message}"
            holder.body.setTextColor(levelColor)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.pagePalette()
        window.statusBarColor = Color.TRANSPARENT

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setPadding(0, UiKit.dp(44f), 0, 0)
        }

        // 标题栏
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(18f), UiKit.dp(8f), UiKit.dp(12f), UiKit.dp(8f))
        }
        titleRow.addView(TextView(this).apply {
            text = "运行日志"
            setTextColor(p.textColor)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            val lp = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            layoutParams = lp
        })
        titleRow.addView(actionText("清空", p) {
            AppLogger.clearLogs()
            adapter.reload()
        })
        titleRow.addView(actionText("导出", p) { exportLogs() })
        root.addView(titleRow)

        // 过滤 chips
        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(UiKit.dp(14f), 0, UiKit.dp(14f), UiKit.dp(8f))
        }
        val chips = listOf<Pair<String, AppLogger.Level?>>(
            "全部" to null,
            "DEBUG" to AppLogger.Level.DEBUG,
            "INFO" to AppLogger.Level.INFO,
            "WARN" to AppLogger.Level.WARN,
            "ERROR" to AppLogger.Level.ERROR
        )
        chips.forEach { (label, level) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                setPadding(UiKit.dp(12f), UiKit.dp(6f), UiKit.dp(12f), UiKit.dp(6f))
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = UiKit.dp(8f) }
            chip.layoutParams = lp
            chip.setOnClickListener {
                filter = level
                refreshChips(chipRow)
                adapter.reload()
            }
            chipRow.addView(chip)
        }
        root.addView(chipRow)

        // 列表
        val rv = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@LogViewerActivity)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        adapter = LogAdapter()
        rv.adapter = adapter
        root.addView(rv)

        empty = TextView(this).apply {
            text = "暂无日志"
            setTextColor(p.subTextColor)
            gravity = Gravity.CENTER
        }
        root.addView(empty, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT))
        empty.setPadding(0, UiKit.dp(60f), 0, UiKit.dp(60f))

        setContentView(com.moyun.weather.dlam.ui.theme.PageShell.wrap(this, root))
        refreshChips(chipRow)
        adapter.reload()
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) adapter.reload()
    }

    private fun refreshChips(chipRow: LinearLayout) {
        val labels = listOf("全部", "DEBUG", "INFO", "WARN", "ERROR")
        val levels: List<AppLogger.Level?> =
            listOf(null, AppLogger.Level.DEBUG, AppLogger.Level.INFO,
                AppLogger.Level.WARN, AppLogger.Level.ERROR)
        for (i in 0 until chipRow.childCount) {
            val chip = chipRow.getChildAt(i) as TextView
            val selected = levels[i] == filter
            chip.background = ThemeController.pill(ThemeController.current())
            chip.setTextColor(if (selected)
                ThemeController.current().accentColor else ThemeController.current().subTextColor)
            chip.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    private fun actionText(label: String, p: com.moyun.weather.dlam.ui.theme.Palette,
                           onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        setTextColor(p.accentColor)
        textSize = 14f
        setPadding(UiKit.dp(10f), UiKit.dp(8f), UiKit.dp(10f), UiKit.dp(8f))
        setOnClickListener { onClick() }
    }

    private fun exportLogs() {
        try {
            val dest = File(cacheDir, "MoYun-Weather-Logs.txt")
            dest.writeText(AppLogger.exportToString())
            val uri = FileProvider.getUriForFile(
                this, "${packageName}.fileprovider", dest
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "墨云天气运行日志")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "导出运行日志"))
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("LogViewer", "导出失败", e)
        }
    }
}
