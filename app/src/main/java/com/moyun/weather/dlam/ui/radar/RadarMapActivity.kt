package com.moyun.weather.dlam.ui.radar

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.source.MapSourceDialog
import java.net.URLEncoder

/**
 * 天气地图：WebView + Leaflet。
 * 底图 / 雷达 / 卫星云图叠加层与各厂商 Key 由「地图图源管理」配置后注入页面；
 * 免 Key 默认为 OpenStreetMap + RainViewer 全球雷达。
 */
class RadarMapActivity : AppCompatActivity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)

        web = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
        root.addView(web)

        val gear = TextView(this).apply {
            text = "⚙ 图源"
            textSize = 13f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xCC14305A.toInt())
            setPadding(UiKit.dp(14f), UiKit.dp(9f), UiKit.dp(14f), UiKit.dp(9f))
            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                val m = UiKit.dp(16f)
                setMargins(m, m, m, m)
            }
            layoutParams = lp
            setOnClickListener {
                MapSourceDialog.show(this@RadarMapActivity) { loadMap() }
            }
        }
        root.addView(gear)

        setContentView(root)
        loadMap()
    }

    private fun loadMap() {
        val prefs: PrefsManager = MoyunApp.prefs
        val sel = CityManager.selected()
        val lat = sel?.lat ?: prefs.lastLat.takeIf { it != 0f }?.toDouble()
        val lng = sel?.lng ?: prefs.lastLng.takeIf { it != 0f }?.toDouble()
        val qs = buildString {
            append("?base=").append(prefs.mapBase)
            append("&overlay=").append(prefs.mapOverlay)
            append("&owm=").append(enc(prefs.mapKey(PrefsManager.MAP_KEY_OWM)))
            append("&tw=").append(enc(prefs.mapKey(PrefsManager.MAP_KEY_TOMORROW)))
            append("&xwid=").append(enc(prefs.mapKey(PrefsManager.MAP_KEY_XWEATHER_ID)))
            append("&xwsec=").append(enc(prefs.mapKey(PrefsManager.MAP_KEY_XWEATHER_SECRET)))
            if (lat != null && lng != null) append("&lat=").append(lat).append("&lng=").append(lng).append("&z=6")
        }
        web.loadUrl("file:///android_asset/radar.html$qs")
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    override fun onDestroy() {
        runCatching {
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
