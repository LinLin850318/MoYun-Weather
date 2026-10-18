package com.moyun.weather.dlam.ui.weather

import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import com.moyun.weather.dlam.MoyunApp

/**
 * 天气动画管理器。
 * 集成自 ColorOS 天气（com.coloros.weather2）、vivo 天气（com.vivo.weather）等
 * 动画资产，在「关于 → 个性化设置」中可切换动画样式：
 * 静态图标 / ColorOS 动画 / vivo 动画 / OPPO 动画 / 小米动画。
 *
 * ## 资产格式与加载方式（重要）
 * - ColorOS：`assets/weather_anims/coloros/` 下的 `.lottie` 文件 —— **dotLottie（ZIP 容器）**，
 *   不能用 `setAnimation(String)`（那只吃裸 JSON），必须走
 *   [LottieCompositionFactory.fromZipStream] / `fromJsonInputStream`。
 * - vivo：`assets/weather_anims/vivo/` 下的 `.zip` 文件 —— ZIP 内为 `source.json` + `images/`，
 *   同样必须走 [LottieCompositionFactory.fromZipStream]。
 *
 * 过去用 `view.setAnimation(path)` 加载这些 ZIP 资产会**静默失败**，而 [loadInto]
 * 又无条件返回 true → 图标被隐藏成空白。现在改为异步组合加载，只有真正加载成功
 * 才返回 true（回调式），失败保持静态图标。
 */
object WeatherAnimManager {

    const val STYLE_STATIC = "static"
    const val STYLE_COLOROS = "coloros"
    const val STYLE_VIVO = "vivo"
    const val STYLE_OPPO = "oppo"
    const val STYLE_XIAOMI = "xiaomi"

    fun currentStyle(): String = MoyunApp.prefs.weatherAnimStyle

    fun setStyle(style: String) {
        MoyunApp.prefs.weatherAnimStyle = style
    }

    /**
     * 根据天气文本和昼夜，返回对应的 Lottie 动画 asset 路径。
     * 返回 null 表示该天气类型无对应动画，调用方应回退到静态图标。
     */
    fun animFor(weatherText: String?, isDay: Boolean = true): String? {
        val style = currentStyle()
        if (style == STYLE_STATIC) return null
        val t = weatherText ?: ""
        return when (style) {
            // v1.9.65：OPPO 动画样式与 ColorOS 动画样式合二为一——
            // 融合样式优先使用 OPPO 原版 Lottie（雨/雪/暴雨），其余沿用 ColorOS；
            // 旧版已选 OPPO 动画的用户（prefs 残留）自动并入融合样式。
            STYLE_COLOROS, STYLE_OPPO -> colorosAnimFor(t)
            STYLE_VIVO -> vivoAnimFor(t, isDay)
            STYLE_XIAOMI -> xiaomiAnimFor(t, isDay)
            else -> null
        }
    }

    /**
     * OPPO 天气动画（1:1 复刻，v1.9.65 起与 ColorOS 合并为「融合动画」）。
     * 资产来自 OPPO 天气 APK 解包：assets/weather_anims/oppo/ 下 rain/snow/heavy_rain 等
     * 原版 Lottie；由 [colorosAnimFor] 统一分发（旧 STYLE_OPPO 值兼容映射到融合样式）。
     */
    private fun oppoAnimFor(text: String, isDay: Boolean): String? = colorosAnimFor(text)

    /** 小米天气动画（1:1 复刻，待解包 assets 后填充路径） */
    private fun xiaomiAnimFor(text: String, isDay: Boolean): String? = null

    /**
     * ColorOS×OPPO 融合动画（v1.9.65）：
     * 雨/雪/暴雨优先使用 OPPO 原版 Lottie（assets/weather_anims/oppo/，
     * 解包自 OPPO 天气 APK，动画更精细），缺失时回退 ColorOS 资产。
     */
    private fun colorosAnimFor(text: String): String? {
        return when {
            text.contains("暴雨") || text.contains("大暴雨") || text.contains("特大暴雨") ->
                "weather_anims/oppo/heavy_rain.lottie"
            text.contains("雨") -> "weather_anims/oppo/rain.lottie"
            text.contains("雪") -> "weather_anims/oppo/snow.lottie"
            else -> null // 晴/多云/阴等由 OPPO gdxlite 引擎的 GL 着色器动画负责（coloros17 背景）
        }
    }

    /** vivo 天气动画（晴/夜间/雾/霾/沙尘/台风） */
    private fun vivoAnimFor(text: String, isDay: Boolean): String? {
        return when {
            text.contains("台风") -> if (isDay) "weather_anims/vivo/day_typhoon.zip"
                else "weather_anims/vivo/night_typhoon.zip"
            text.contains("雾") -> "weather_anims/vivo/night_fog.zip"
            text.contains("霾") || text.contains("雾霾") -> "weather_anims/vivo/night_haze.zip"
            text.contains("沙") || text.contains("沙尘") -> "weather_anims/vivo/night_sand.zip"
            text.contains("晴") || text.contains("多云") || text.contains("阴") ->
                if (isDay) "weather_anims/vivo/day_sunny.zip"
                else "weather_anims/vivo/night_clear.zip"
            else -> null
        }
    }

    /**
     * 将动画加载到 LottieAnimationView。
     *
     * @param onLoaded 动画真正加载成功后回调（主线程）；未加载/失败不回调，
     *                 调用方据此保留静态图标，**杜绝「图标被隐藏后空白」**。
     */
    fun loadInto(
        view: LottieAnimationView,
        weatherText: String?,
        isDay: Boolean = true,
        onLoaded: (() -> Unit)? = null
    ): Boolean {
        val anim = animFor(weatherText, isDay)
        if (anim == null) {
            view.cancelAnimation()
            view.visibility = android.view.View.GONE
            return false
        }
        // 异步从 assets 加载（ZIP / dotLottie 容器需走 Composition API，不能 setAnimation(String)）
        runCatching {
            val ctx = view.context.applicationContext
            val factory = com.airbnb.lottie.LottieCompositionFactory.fromAsset(ctx, anim)
            factory.addListener { composition ->
                if (composition != null) {
                    view.setComposition(composition)
                    view.repeatCount = LottieDrawable.INFINITE
                    view.visibility = android.view.View.VISIBLE
                    view.playAnimation()
                    onLoaded?.invoke()
                }
            }
            factory.addFailureListener {
                view.cancelAnimation()
                view.visibility = android.view.View.GONE
            }
        }.onFailure {
            view.cancelAnimation()
            view.visibility = android.view.View.GONE
            return false
        }
        return true
    }
}
