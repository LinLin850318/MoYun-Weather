package com.moyun.weather.dlam.ui.radar

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.MoyunApp

/**
 * 全球雷达降水图：WebView + Leaflet + OpenStreetMap + RainViewer（均免 Key）。
 * RainViewer 提供全球雷达回波拼图与临近预报帧。
 */
class RadarMapActivity : AppCompatActivity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = MoyunApp.prefs
        // 优先选中城市，其次上次定位
        val sel = CityManager.selected()
        val lat = sel?.lat ?: prefs.lastLat.takeIf { it != 0f }?.toDouble()
        val lng = sel?.lng ?: prefs.lastLng.takeIf { it != 0f }?.toDouble()
        val qs = if (lat != null && lng != null) "?lat=$lat&lng=$lng&z=6" else ""

        web = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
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
            loadUrl("file:///android_asset/radar.html$qs")
        }
        setContentView(web)
    }

    override fun onDestroy() {
        runCatching {
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
