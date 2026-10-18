package com.moyun.weather.dlam.ui.weather

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import com.oplus.weathereffect.AdditionInfo
import com.oplus.weathereffect.Period
import com.oplus.weathereffect.TimeInfo
import com.oplus.weathereffect.WeatherSurfaceView
import com.oplusos.gdxlite.GdxLite

/**
 * OPPO gdxlite + weathereffect 真引擎接入层（v1.9.65）
 *
 * 逐字节移植自 OPPO 天气（com.coloros.weather2）：
 * - com.oplusos.gdxlite：轻量 GL 引擎（着色器 / 纹理 / FBO / 帧率控制）
 * - com.oplus.weathereffect：天气动态效果引擎（0..58 号效果，粒子 + 背景渐变 + 全息场景）
 *
 * 本视图包装 OPPO 原版 [WeatherSurfaceView]（GLSurfaceView），把墨云天气文本
 * 映射为 OPPO WeatherBgType 类型索引 + AdditionInfo（含日出日落时刻），
 * 由引擎每帧自行 switchEffect 渲染，与 OPPO 天气应用内背景完全一致。
 *
 * 墨云 WeatherType(13 类) → OPPO WeatherBgType 索引映射依据：
 * WeatherTypeUtils.getWeatherScreenType（OPPO 主包）→ EffectHelper.getEffectId(type, period)。
 */
class OppoEngineBgView @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null
) : FrameLayout(context, attrs) {

    private var engineView: WeatherSurfaceView? = null
    private var running = false

    private var lastText: String? = null
    private var lastSunrise: String? = null   // "HH:mm"
    private var lastSunset: String? = null    // "HH:mm"
    private var lastWindDir: String? = null   // 如 "东北风"
    private var lastWindScale: String? = null // 如 "3级" / "5-6级"

    /** 墨云 13 类 → OPPO WeatherBgType 索引（0..25，配合 EFFECT_DAYTIME/NIGHT_TABLE） */
    private fun oppoTypeId(type: DynamicWeatherBackground.WeatherType): Int = when (type) {
        DynamicWeatherBackground.WeatherType.SUNNY -> 1
        DynamicWeatherBackground.WeatherType.CLOUDY -> 4
        DynamicWeatherBackground.WeatherType.OVERCAST -> 5
        DynamicWeatherBackground.WeatherType.RAIN -> 7
        DynamicWeatherBackground.WeatherType.SNOW -> 11
        DynamicWeatherBackground.WeatherType.THUNDER -> 9
        DynamicWeatherBackground.WeatherType.FOG -> 13
        DynamicWeatherBackground.WeatherType.HAZE -> 15
        DynamicWeatherBackground.WeatherType.WIND -> 19
        DynamicWeatherBackground.WeatherType.SAND -> 14
        DynamicWeatherBackground.WeatherType.HAIL -> 2
        DynamicWeatherBackground.WeatherType.SLEET -> 17
        DynamicWeatherBackground.WeatherType.SMOKE -> 15
    }

    /** 风力文本（"3级"/"5-6级"/"8级"）→ OPPO WindLevel：1-2级 LIGHT、3-5级 MIDDLE、6+ HEAVY */
    private fun parseWindLevel(scale: String?): com.oplus.weathereffect.WindLevel {
        val m = Regex("(\\d+)").find(scale ?: "") ?: return com.oplus.weathereffect.WindLevel.LIGHT
        val lv = m.groupValues[1].toIntOrNull() ?: return com.oplus.weathereffect.WindLevel.LIGHT
        return when {
            lv <= 2 -> com.oplus.weathereffect.WindLevel.LIGHT
            lv <= 5 -> com.oplus.weathereffect.WindLevel.MIDDLE
            else -> com.oplus.weathereffect.WindLevel.HEAVY
        }
    }

    /** 风向文本 → OPPO WindDirection：含"北/西"→ LEFTWIND，含"南/东"→ RIGHTWIND */
    private fun parseWindDirection(dir: String?): com.oplus.weathereffect.AdditionInfo.WindDirection {
        val d = dir ?: ""
        return if (d.contains("南") || d.contains("东")) {
            com.oplus.weathereffect.AdditionInfo.WindDirection.RIGHTWIND
        } else {
            com.oplus.weathereffect.AdditionInfo.WindDirection.LEFTWIND
        }
    }

    /** "HH:mm" / "HH:mm:ss" → 当日分钟数（0..1439） */
    private fun parseMinutes(s: String?): Int {
        if (s.isNullOrBlank()) return -1
        return runCatching {
            val parts = s.trim().split(":")
            if (parts.size >= 2) parts[0].toInt() * 60 + parts[1].toInt() else -1
        }.getOrDefault(-1)
    }

    @Synchronized
    private fun ensureEngine() {
        if (engineView != null) return
        // 引擎全局初始化（幂等）：设置 AssetManager，注册日志开关观察者
        runCatching { GdxLite.init(context.applicationContext) }
        // 防御：OPPO 引擎构造/资源初始化任何异常都不允许向上抛——
        // 一旦抛到主线程就是 Resources$NotFoundException 类致命崩溃（v1.9.65 事故）。
        // 构造失败时保持 engineView=null，外层调用（start/applyVisibility）走空安全，
        // 自动降级为墨云静态动态背景，绝不闪退。
        val view = runCatching {
            WeatherSurfaceView(context).apply {
                layoutParams = LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        }.getOrNull() ?: return
        // 先于 surface 创建设置天气参数（onSurfaceCreated 会读取 AdditionInfo 建背景）
        pushToEngine(view)
        addView(view)
        engineView = view
    }

    /** 把当前天气 + 天文信息推到引擎 */
    private fun pushToEngine(view: WeatherSurfaceView) {
        val type = DynamicWeatherBackground.parseWeatherType(lastText)
        val typeId = oppoTypeId(type)
        val sunriseMin = parseMinutes(lastSunrise)
        val sunsetMin = parseMinutes(lastSunset)
        val cal = java.util.Calendar.getInstance()
        val currentMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val info = TimeInfo()
        info.mCurrentTime = currentMin
        info.mSunriseTime = if (sunriseMin >= 0) sunriseMin else 360   // 默认 06:00
        info.mSunsetTime = if (sunsetMin >= 0) sunsetMin else 1080    // 默认 18:00
        val addition = AdditionInfo()
        addition.mTimeInfo = info
        addition.mPMValue = 0
        // v1.9.68：风力联动——OPPO 引擎雨丝倾斜/云速/雾浓度/帧率都按 WindLevel 分级
        addition.mWindLevel = parseWindLevel(lastWindScale)
        addition.mWindDirection = parseWindDirection(lastWindDir)
        view.setSrcEffectType(typeId)
        view.setDstEffectType(typeId)
        view.setSrcAdditionInfo(addition)
        view.setDstAdditionInfo(addition)
        view.setUseDstEffect(false)
        view.setDarkMode(false)
        // 周期检查：夜间映射为 night 表由 EffectHelper.getEffectId 内部完成
        @Suppress("unused")
        val period = Period.getPeriod(info)
    }

    /** 墨云天气文本 + 日出日落 + 风力 → 更新引擎效果 */
    fun setWeather(text: String?, sunrise: String? = null, sunset: String? = null,
                   windDir: String? = null, windScale: String? = null) {
        lastText = text
        if (sunrise != null) lastSunrise = sunrise
        if (sunset != null) lastSunset = sunset
        if (windDir != null) lastWindDir = windDir
        if (windScale != null) lastWindScale = windScale
        val v = engineView ?: return
        v.post { pushToEngine(v) }
    }

    /** 更新日出日落时刻（不影响当前天气类型） */
    fun setSunTimes(sunrise: String?, sunset: String?) {
        lastSunrise = sunrise
        lastSunset = sunset
        val v = engineView ?: return
        v.post { pushToEngine(v) }
    }

    /** 当前天空顶部颜色（取 OPPO WeatherBgType 白天/夜晚背景表），供玻璃工具条取色 */
    fun skyTopColorNow(): Int? {
        val typeId = engineView?.getSrcEffectType() ?: return null
        return runCatching {
            val t = com.oplus.weathereffect.WeatherBgType.getWeatherClearColor(
                typeId,
                Period.getPeriod(engineView?.getSrcAdditionInfo()?.mTimeInfo ?: TimeInfo()),
                engineView?.getSrcAdditionInfo() ?: AdditionInfo()
            )
            android.graphics.Color.rgb(
                (t.x * 255f).toInt().coerceIn(0, 255),
                (t.y * 255f).toInt().coerceIn(0, 255),
                (t.z * 255f).toInt().coerceIn(0, 255)
            )
        }.getOrNull()
    }

    fun start() {
        ensureEngine()
        if (running) return
        running = true
        engineView?.post {
            if (running) engineView?.onResume()
        }
    }

    fun stop() {
        running = false
        engineView?.post { engineView?.onPause() }
    }

    fun setSpeedMultiplier(m: Float) { /* OPPO 引擎按 deltaTime 自驱动，无需倍速 */ }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        running = false
        engineView?.onPause()
    }
}
