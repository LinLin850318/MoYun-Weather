package com.moyun.weather.dlam.ui.city

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.data.SavedCity
import com.moyun.weather.dlam.data.WeatherSpeech
import com.moyun.weather.dlam.data.model.CurrentWeather
import com.moyun.weather.dlam.data.model.WeatherData
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.ui.theme.Palette
import com.moyun.weather.dlam.ui.theme.ThemeController
import com.moyun.weather.dlam.ui.weather.DynamicWeatherBackground
import com.moyun.weather.dlam.ui.weather.WeatherBackgroundHolder

/**
 * 城市详情二级页（纯程序化布局，不依赖 XML/Compose）。
 * 复用 SettingsActivity 的「随天气动态背景」范式：
 *  - 根 FrameLayout 背景用 ThemeController.pageBackground(p)
 *  - 叠加 DynamicWeatherBackground 作为动态天空背景
 *  - onResume start() / onPause stop()
 *  - 文字统一使用 p.textColor / p.subTextColor（动态背景开启时强制白字）
 */
class CityDetailActivity : BaseActivity() {

    // 动态天气背景（可为 null，start/stop 前判空）
    private var weatherBg: DynamicWeatherBackground? = null

    // 供语音/添加按钮使用的解析后数据
    private var cityName: String = "当前位置"
    private var cityLat: Double = 0.0
    private var cityLng: Double = 0.0
    private var cityWeather: String = ""
    private var cityTemp: String = "—"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = ThemeController.pagePalette()
        ThemeController.applySystemBars(this, p)

        // ---- 解析 intent extras，缺失则回退到当前选中城市与实况天气文案 ----
        val rawCity = intent?.getStringExtra("city")
        val rawLat = intent?.getFloatExtra("lat", Float.NaN)
        val rawLng = intent?.getFloatExtra("lng", Float.NaN)
        val rawWeather = intent?.getStringExtra("weather")
        val rawTemp = intent?.getStringExtra("temp")

        val sel = CityManager.selected()
        cityName = rawCity?.takeIf { it.isNotBlank() } ?: sel?.name ?: "当前位置"
        cityLat = if (rawLat != null && !rawLat.isNaN()) rawLat.toDouble() else sel?.lat ?: 0.0
        cityLng = if (rawLng != null && !rawLng.isNaN()) rawLng.toDouble() else sel?.lng ?: 0.0
        cityWeather = rawWeather?.takeIf { it.isNotBlank() }
            ?: WeatherBackgroundHolder.currentWeatherText ?: ""
        cityTemp = rawTemp?.takeIf { it.isNotBlank() } ?: "—"

        // ---- 根布局 + 动态背景 ----
        val root = FrameLayout(this).apply { background = ThemeController.pageBackground(p) }
        setContentView(root)

        weatherBg = DynamicWeatherBackground(this)
        root.addView(weatherBg, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        weatherBg?.setWeather(cityWeather)

        // ---- 内容容器（纵向；中部 weight=1 把底部按钮顶到底部）----
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(18f), UiKit.dp(20f), UiKit.dp(18f), UiKit.dp(20f))
        }
        root.addView(content, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // 顶部返回栏
        content.addView(topBar(p))

        // 中部：城市名 + 大号温度(内嵌语音按钮) + 天气文案
        val mid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        mid.addView(UiKit.tv(cityName, 18f, p.textColor, bold = true,
            gravity = Gravity.CENTER).apply {
            setPadding(0, 0, 0, UiKit.dp(10f))
        })

        // 温度行：大号温度 + 圆形语音按钮（横向并列、垂直居中）
        val tempRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val t = cityTemp.removeSuffix("°").ifBlank { "—" }
        val tempDisplay = if (t == "—") "—" else "$t°"
        tempRow.addView(UiKit.tv(tempDisplay, 64f, p.textColor, bold = true,
            gravity = Gravity.CENTER))
        tempRow.addView(voiceButton(p))
        mid.addView(tempRow)

        if (cityWeather.isNotBlank()) {
            mid.addView(UiKit.tv(cityWeather, 15f, p.subTextColor,
                gravity = Gravity.CENTER).apply {
                setPadding(0, UiKit.dp(10f), 0, 0)
            })
        }
        content.addView(mid)

        // 底部双按钮：添加 / 特别关注
        content.addView(bottomActions(p))
    }

    override fun onResume() {
        super.onResume()
        weatherBg?.start()
    }

    override fun onPause() {
        super.onPause()
        weatherBg?.stop()
    }

    // ---------- 顶部返回栏 ----------
    private fun topBar(p: Palette): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val back = UiKit.tv("‹ 返回", 16f, p.textColor, bold = true)
        back.isClickable = true
        back.setOnClickListener { finish() }
        bar.addView(back)
        return bar
    }

    // ---------- 语音按钮（小圆形玻璃按钮，内嵌文字「播」）----------
    private fun voiceButton(p: Palette): FrameLayout {
        val size = UiKit.dp(44f)
        val btn = FrameLayout(this@CityDetailActivity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x33FFFFFF)
                setStroke(UiKit.dp(1f), 0x40FFFFFF)
            }
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginStart = UiKit.dp(12f)
            }
            isClickable = true
            setOnClickListener { speakCityWeather() }
        }
        val label = TextView(this@CityDetailActivity).apply {
            text = "播"
            textSize = 15f
            setTextColor(p.textColor)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
        }
        btn.addView(label)
        return btn
    }

    // ---------- 底部双按钮 ----------
    private fun bottomActions(p: Palette): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        row.addView(makeActionButton(p, "＋ 添加") {
            // 添加：把该城市加入已选城市列表
            CityManager.add(SavedCity(cityName, cityLat, cityLng))
            Toast.makeText(this@CityDetailActivity,
                "已添加到城市列表", Toast.LENGTH_SHORT).show()
        })
        val fav = makeActionButton(p, "★ 特别关注") {
            // 特别关注：当前无独立收藏机制，复用 add + setSelected 置顶为当前城市
            val idx = CityManager.add(SavedCity(cityName, cityLat, cityLng))
            CityManager.setSelected(idx)
            Toast.makeText(this@CityDetailActivity,
                "已特别关注，已置顶显示", Toast.LENGTH_SHORT).show()
        }
        val favLp = fav.layoutParams as LinearLayout.LayoutParams
        favLp.marginStart = UiKit.dp(10f)
        fav.layoutParams = favLp
        row.addView(fav)
        return row
    }

    /** 通用玻璃态圆角按钮（白字，weight=1） */
    private fun makeActionButton(p: Palette, label: String, onClick: () -> Unit): TextView {
        return UiKit.tv(label, 16f, p.textColor, bold = true,
            gravity = Gravity.CENTER).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = UiKit.dp(14f).toFloat()
                setColor(0x33FFFFFF)
                setStroke(UiKit.dp(1f), 0x40FFFFFF)
            }
            setPadding(0, UiKit.dp(14f), 0, UiKit.dp(14f))
            isClickable = true
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
    }

    // ---------- 语音播报：优先 WeatherSpeech.speak（含离线兜底），null 安全 + try/catch ----------
    private fun speakCityWeather() {
        try {
            val now = CurrentWeather(
                temp = cityTemp.filter { it.isDigit() }.toIntOrNull(),
                feelsLike = null,
                text = cityWeather,
                humidity = null,
                windDir = null,
                windScale = null,
                windSpeed = null,
                pressure = null,
                visibility = null,
                cloud = null,
                dewPoint = null,
                uvIndex = null,
                precipitation = null
            )
            val data = WeatherData(city = cityName, now = now)
            // WeatherSpeech.speak 内部已做系统/离线 TTS 兜底，且对未初始化引擎做了 pending 缓存
            WeatherSpeech.speak(this, data)
        } catch (e: Exception) {
            // 任何异常都静默降级，不阻塞 UI
            runCatching {
                Toast.makeText(this, "语音播报暂不可用", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
