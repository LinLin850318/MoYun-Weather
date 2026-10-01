package com.moyun.weather.dlam.ui.typhoon

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.lifecycle.lifecycleScope
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 台风路径图：原生拉取中央气象台台风网 JSONP，注入 Leaflet 页面绘制实测+预报路径。 */
class TyphoonActivity : BaseActivity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            loadUrl("file:///android_asset/typhoon.html")
        }
        setContentView(web)

        lifecycleScope.launch {
            // 修复「台风预警不显示」：拉取失败此前被静默吞掉、页面显示"无活跃台风"，
            // 用户无法区分是没台风还是网络/接口故障。现在重试 2 次 + 失败原因透传到页面。
            var lastError: String? = null
            val tracks = withContext(Dispatchers.IO) {
                repeat(2) { attempt ->
                    runCatching { TyphoonRepository.fetchActive() }
                        .onSuccess { if (it.isNotEmpty() || attempt == 1) return@withContext it }
                        .getOrElse {
                            AppLogger.logErrorWithStack("Typhoon", "台风数据拉取失败(第${attempt + 1}次)", it)
                            lastError = it.message ?: it.javaClass.simpleName
                        }
                    if (attempt == 0) kotlinx.coroutines.delay(1200)
                }
                emptyList<com.moyun.weather.dlam.ui.typhoon.TyphoonTrack>()
            }
            val payload = JSONObject()
            if (tracks.isEmpty() && lastError != null) payload.put("error", lastError)
            val arr = JSONArray()
            tracks.forEach { t ->
                val o = JSONObject()
                o.put("name", t.name)
                val pts = JSONArray()
                t.points.forEach { p ->
                    pts.put(JSONObject().apply {
                        put("lat", p.lat); put("lng", p.lng)
                        put("grade", p.grade); put("wind", p.wind)
                        put("pressure", p.pressure); put("time", p.time)
                        put("forecast", p.forecast)
                    })
                }
                o.put("points", pts); arr.put(o)
            }
            payload.put("storms", arr)
            val js = "javascript:renderTyphoon(${payload.toString()})"
            web.evaluateJavascript(js, null)
        }
    }

    override fun onDestroy() {
        runCatching {
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
