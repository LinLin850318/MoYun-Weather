package com.moyun.weather.dlam.ui.earthquake

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.data.earthquake.EarthquakeRepository
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.ThemeController
import kotlinx.coroutines.launch

/**
 * 地震详情页（墨迹天气风格）。
 *
 * 展示：
 *  - 震级大字体 + 地震等级描述
 *  - 震中位置、震源深度、发震时刻、最大烈度
 *  - 影响范围（根据震级估算）
 *  - 历史地震（同一区域近期地震）
 *  - 地震避难指南
 *  - 查看地图（跳转高德/百度地图）
 */
class EarthquakeDetailActivity : BaseActivity() {

    companion object {
        const val EXTRA_ID = "eq_id"
        const val EXTRA_TITLE = "eq_title"
        const val EXTRA_MAG = "eq_mag"
        const val EXTRA_PLACE = "eq_place"
        const val EXTRA_TIME = "eq_time"
        const val EXTRA_DEPTH = "eq_depth"
        const val EXTRA_LAT = "eq_lat"
        const val EXTRA_LNG = "eq_lng"
        const val EXTRA_SOURCE = "eq_source"
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.current()

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "地震速报"
        val mag = intent.getDoubleExtra(EXTRA_MAG, 0.0)
        val place = intent.getStringExtra(EXTRA_PLACE) ?: ""
        val time = intent.getStringExtra(EXTRA_TIME) ?: ""
        val depth = intent.getDoubleExtra(EXTRA_DEPTH, 0.0)
        val lat = intent.getDoubleExtra(EXTRA_LAT, 0.0)
        val lng = intent.getDoubleExtra(EXTRA_LNG, 0.0)
        val source = intent.getStringExtra(EXTRA_SOURCE) ?: "中国地震台网"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ThemeController.background(p)
            setPadding(UiKit.dp(16f), UiKit.dp(20f), UiKit.dp(16f), UiKit.dp(24f))
        }

        // 标题
        root.addView(UiKit.tv("地震速报", 22f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(4f))
        })
        root.addView(UiKit.tv(source, 12f, p.subTextColor).apply {
            setPadding(0, 0, 0, UiKit.dp(16f))
        })

        // 震级大卡片
        val magCard = UiKit.card(p)
        val magColor = when {
            mag >= 7.0 -> 0xFFE53935.toInt()
            mag >= 6.0 -> 0xFFFB8C00.toInt()
            mag >= 5.0 -> 0xFFFDD835.toInt()
            mag >= 4.0 -> 0xFF43A047.toInt()
            else -> p.accentColor
        }
        magCard.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }.also { row ->
            row.addView(UiKit.tv("M$mag", 48f, magColor, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            })
            row.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(UiKit.dp(16f), 0, 0, 0)
            }.also { info ->
                info.addView(UiKit.tv(EarthquakeRepository.magnitudeDesc(mag), 16f, p.textColor, bold = true))
                info.addView(UiKit.tv("最大烈度 ${EarthquakeRepository.estimateIntensity(mag, depth)}",
                    12f, p.subTextColor).apply {
                    setPadding(0, UiKit.dp(4f), 0, 0)
                })
            })
        })
        root.addView(magCard)

        // 基本信息
        val infoCard = UiKit.card(p)
        infoCard.addView(infoRow("震中位置", place))
        infoCard.addView(UiKit.divider(p))
        infoCard.addView(infoRow("发震时刻", time))
        infoCard.addView(UiKit.divider(p))
        infoCard.addView(infoRow("震源深度", "${depth}km"))
        infoCard.addView(UiKit.divider(p))
        infoCard.addView(infoRow("经纬度", "%.4f°N, %.4f°E".format(lat, lng)))
        root.addView(infoCard)

        // 查看地图
        val mapCard = UiKit.card(p)
        mapCard.addView(UiKit.actionRow(p, "查看震中地图", "跳转地图应用查看位置") {
            runCatching {
                val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(place)})")
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            }.getOrElse {
                // 回退到浏览器打开地震台网
                startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.ceic.ac.cn/")))
            }
        })
        root.addView(mapCard)

        // 影响范围说明
        val impactCard = UiKit.card(p)
        impactCard.addView(UiKit.tv("影响范围估算", 15f, p.textColor, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(8f))
        })
        impactCard.addView(UiKit.tv(impactText(mag, depth), 13f, p.textColor).apply {
            setLineSpacing(UiKit.dp(3f).toFloat(), 1f)
        })
        root.addView(impactCard)

        // 历史地震
        root.addView(UiKit.tv("近期地震", 16f, p.textColor, bold = true).apply {
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
        })
        val historyContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(historyContainer)
        historyContainer.addView(UiKit.tv("加载中…", 13f, p.subTextColor,
            gravity = Gravity.CENTER).apply {
            setPadding(0, UiKit.dp(12f), 0, UiKit.dp(12f))
        })

        // 避难指南
        root.addView(UiKit.tv("地震避难指南", 16f, p.textColor, bold = true).apply {
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
        })
        EarthquakeRepository.evacuationGuide.forEach { (title, content) ->
            val guideCard = UiKit.card(p)
            guideCard.addView(UiKit.tv(title, 14f, p.accentColor, bold = true))
            guideCard.addView(UiKit.tv(content, 12.5f, p.textColor).apply {
                setPadding(0, UiKit.dp(6f), 0, 0)
                setLineSpacing(UiKit.dp(2f).toFloat(), 1f)
            })
            root.addView(guideCard)
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            addView(root)
        }
        setContentView(scroll)
        window.setBackgroundDrawable(ThemeController.background(ThemeController.current()))

        // 加载历史地震
        lifecycleScope.launch {
            val history = EarthquakeRepository.fetchLatest(10)
            historyContainer.removeAllViews()
            if (history.isEmpty()) {
                historyContainer.addView(UiKit.tv("暂无历史地震数据", 13f, p.subTextColor,
                    gravity = Gravity.CENTER).apply {
                    setPadding(0, UiKit.dp(12f), 0, UiKit.dp(12f))
                })
            } else {
                history.forEach { eq ->
                    val item = UiKit.card(p)
                    item.addView(LinearLayout(this@EarthquakeDetailActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }.also { row ->
                        val magC = when {
                            eq.magnitude >= 6.0 -> 0xFFE53935.toInt()
                            eq.magnitude >= 5.0 -> 0xFFFB8C00.toInt()
                            else -> p.accentColor
                        }
                        row.addView(UiKit.tv("M${eq.magnitude}", 18f, magC, bold = true).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                UiKit.dp(70f), LinearLayout.LayoutParams.WRAP_CONTENT)
                        })
                        row.addView(LinearLayout(this@EarthquakeDetailActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0,
                                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        }.also { det ->
                            det.addView(UiKit.tv(eq.place, 13f, p.textColor, bold = true))
                            det.addView(UiKit.tv("${eq.time} · 深度${eq.depthKm}km",
                                11f, p.subTextColor).apply {
                                setPadding(0, UiKit.dp(2f), 0, 0)
                            })
                        })
                    })
                    historyContainer.addView(item)
                }
            }
        }
    }

    private fun infoRow(label: String, value: String): LinearLayout {
        val p = ThemeController.current()
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
            addView(UiKit.tv(label, 13f, p.subTextColor).apply {
                layoutParams = LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(UiKit.tv(value, 13f, p.textColor, bold = true))
        }
    }

    private fun impactText(mag: Double, depth: Double): String {
        val radius = when {
            mag >= 8.0 -> "1000公里以上"
            mag >= 7.0 -> "500-1000公里"
            mag >= 6.0 -> "200-500公里"
            mag >= 5.0 -> "100-200公里"
            mag >= 4.0 -> "50-100公里"
            else -> "50公里以内"
        }
        val feel = when {
            mag >= 7.0 -> "极强，可能造成严重破坏"
            mag >= 6.0 -> "强烈，可能造成损坏"
            mag >= 5.0 -> "中等，室内多数人有感"
            mag >= 4.0 -> "轻微，部分人有感"
            else -> "轻微，少数人有感"
        }
        return "震级 M$mag，震源深度 ${depth}km，预计有感范围约 $radius。震中附近烈度约 ${EarthquakeRepository.estimateIntensity(mag, depth)}，$feel。\n\n注：以上为估算值，实际影响受地质构造、建筑物抗震能力等因素影响，请以官方发布为准。"
    }
}
