package com.moyun.weather.dlam.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.widget.RemoteViews
import com.moyun.weather.dlam.R

/**
 * 小组件「真实天空背景 + 随天气动效」渲染辅助（v1.9.12 重写）。
 *
 * ## 为什么重写（修复「小组件彻底报废」）
 * 旧实现把 `animation-list`（透明粒子层）当作主视觉：桌面宿主通常**只渲染第 1 帧**，
 * 而 v1.9.11 的帧是纯半透明粒子（无底），第 1 帧≈空 → 用户看到「空白/报废」。
 *
 * ## 新策略：静态真实天空为基线，动效为增强
 * 1. **静态真实天空位图**（`widget_sky_*.png`，体积云+大气渐变预渲染）作为 `widget_bg`
 *    的默认背景——**第 1 帧即完整天空**，任何桌面都必然可见，杜绝空白。
 * 2. 动画层 `widget_anim` 作为**可选增强**（支持动画的桌面会播放雨/雪/雷动效）；
 *    不支持/失败时保持 GONE，底图仍完整。
 * 3. 全链路 try/catch：任何资源异常都回退到静态天空，绝不抛异常（避免整组件载入失败）。
 *
 * 另提供 `applyStaticForBitmap`：把天空位图解码为 Bitmap 后用 setImageViewBitmap，
 * 供需要"不依赖资源名解析"的极简桌面使用（对 TransactionTooLarge 已做尺寸保护）。
 */
object WidgetWeatherAnim {

    /**
     * 静态天空位图：每个天气状态都有专属预渲染图（v1.9.13 扩展至 18 种），
     * 覆盖：晴/少云/多云/阴/小雨/中雨/大雨暴雨/雷/雷阵雨/雪/冰雹/霜/雾/霾/
     * 沙尘暴/夕阳/夜间/流星雨。判定顺序：特判在前、通用在后。
     */
    fun skyBitmapRes(text: String): Int = when {
        // 强对流优先（"雷阵雨"含"雨"，必须先判雷）
        text.contains("雷阵雨") -> R.drawable.widget_sky_thunderstorm
        text.contains("雷") -> R.drawable.widget_sky_thunder
        text.contains("冰雹") -> R.drawable.widget_sky_hail
        // 降水分级
        text.contains("暴雨") || text.contains("大雨") || text.contains("降雨") -> R.drawable.widget_sky_rain_heavy
        text.contains("小雨") || text.contains("阵雨") || text.contains("毛毛雨") -> R.drawable.widget_sky_rain_light
        text.contains("雨夹雪") || text.contains("冻雨") || text.contains("雨") -> R.drawable.widget_sky_rain
        // 固态降水/结冰
        text.contains("雪") -> R.drawable.widget_sky_snow
        text.contains("霜") || text.contains("冰") -> R.drawable.widget_sky_frost
        // 视程障碍
        text.contains("沙") || text.contains("尘") || text.contains("扬沙") || text.contains("浮尘") -> R.drawable.widget_sky_sandstorm
        text.contains("霾") -> R.drawable.widget_sky_haze
        text.contains("雾") -> R.drawable.widget_sky_fog
        // 夜间现象
        text.contains("流星") -> R.drawable.widget_sky_meteor
        // 时段现象
        text.contains("夕阳") || text.contains("日落") || text.contains("晚霞") || text.contains("黄昏") -> R.drawable.widget_sky_sunset
        // 云量
        text.contains("阴") -> R.drawable.widget_sky_overcast
        text.contains("多云") || text.contains("云") -> R.drawable.widget_sky_cloudy
        text.contains("少云") || text.contains("晴间") -> R.drawable.widget_sky_clear
        else -> R.drawable.widget_sky_sunny
    }

    /**
     * 天气文本 → 资源文件名 key（与 tools/gen_widget_sky.py 的 FACTORY key 完全一致）。
     * 用于拼出 `widget_sky_{key}` / `widget_sky_{key}_{phase}` 资源名。
     */
    fun weatherKey(text: String): String = when {
        // 强对流优先（"雷阵雨"含"雨"，必须先判雷）
        text.contains("雷阵雨") -> "thunderstorm"
        text.contains("雷") -> "thunder"
        text.contains("冰雹") -> "hail"
        // 降水分级
        text.contains("暴雨") || text.contains("大雨") || text.contains("降雨") -> "rain_heavy"
        text.contains("小雨") || text.contains("阵雨") || text.contains("毛毛雨") -> "rain_light"
        text.contains("雨夹雪") || text.contains("冻雨") || text.contains("雨") -> "rain"
        // 固态降水/结冰
        text.contains("雪") -> "snow"
        text.contains("霜") || text.contains("冰") -> "frost"
        // 视程障碍
        text.contains("沙") || text.contains("尘") || text.contains("扬沙") || text.contains("浮尘") -> "sandstorm"
        text.contains("霾") -> "haze"
        text.contains("雾") -> "fog"
        // 夜间现象
        text.contains("流星") -> "meteor"
        // 时段现象
        text.contains("夕阳") || text.contains("日落") || text.contains("晚霞") || text.contains("黄昏") -> "sunset"
        // 云量
        text.contains("阴") -> "overcast"
        text.contains("多云") || text.contains("云") -> "cloudy"
        text.contains("少云") || text.contains("晴间") -> "clear"
        else -> "sunny"
    }

    /**
     * 当前小时 → 时段（与工具类时段映射一致）：
     * 5-10 时 dawn（晨）/ 10-16 day（昼）/ 16-20 dusk（暮）/ 20-5 night（夜）。
     */
    fun phaseForHour(hour: Int): String = when {
        hour in 5..9 -> "dawn"
        hour in 10..15 -> "day"
        hour in 16..19 -> "dusk"
        else -> "night" // 20..23 与 0..4
    }

    private fun currentHour(): Int {
        val c = java.util.Calendar.getInstance()
        return c.get(java.util.Calendar.HOUR_OF_DAY)
    }

    /**
     * 天气 + 时段 → 真实天空背景资源 id。
     * 拼接 `widget_sky_{weather}_{phase}` 并用 getIdentifier 解析；
     * 找不到时回退旧的 `widget_sky_{weather}`，仍找不到则回退原映射兜底。
     */
    fun skyBitmapResWithPhase(context: Context, text: String, phase: String): Int {
        val key = weatherKey(text)
        val phasedId = context.resources.getIdentifier(
            "widget_sky_${key}_$phase", "drawable", context.packageName
        )
        if (phasedId != 0) return phasedId
        val baseId = context.resources.getIdentifier(
            "widget_sky_$key", "drawable", context.packageName
        )
        if (baseId != 0) return baseId
        return skyBitmapRes(text)
    }

    /**
     * 安全地把「真实天空背景」应用到小组件。
     *
     * ## v1.9.13 修复「首帧之后异常」
     * 实机反馈：部分桌面宿主对 `animation-list`（帧为 `layer-list` 定位形状）的
     * **逐帧缩放/取帧行为不一致** —— 第 1 帧按静态位图正常渲染，播放到后续帧时
     * 把小尺寸 layer-list 拉伸成整卡白椭圆，盖住文字与底图。
     *
     * 由于 v1.9.12 起静态天空位图 `widget_sky_*.png` **本身就已烘焙**对应天气的
     * 云层/雨雪/雾等视觉（首帧即完整天气），动画覆盖层是冗余且不稳定的 ——
     * 此处**不再给动画层赋值 animation-list**，固定置 GONE。
     * 随天气动效仍保留在 APP 内的 GL/Canvas 动态背景中（那是真实 View，不受此限）。
     *
     * @param views   目标 RemoteViews
     * @param animId  动画层 View 的 id（如 `R.id.widget_anim`）
     * @param bgId    静态背景层 View 的 id（如 `R.id.widget_bg`）
     * @param text    天气文本（如「小雨」「雷阵雨」「雾」）
     */
    fun apply(context: Context, views: RemoteViews, animId: Int, bgId: Int, text: String?, phase: String? = null) {
        val t = text ?: ""
        val ph = phase ?: phaseForHour(currentHour())
        // 1) 背景：程序化「天气 + 时段」竖向渐变天空（随实时时段变化），失败自动回退静态天空 drawable
        setSkyGradient(context, views, bgId, t, ph)
        // 2) 动画覆盖层固定停用（修复跨桌面 animation-list 缩放异常）
        runCatching { views.setViewVisibility(animId, android.view.View.GONE) }
    }

    /**
     * 把「天气 + 时段」对应的程序化竖向渐变天空位图设为背景（替代固定静态天空 drawable）。
     * 通过 [RemoteViews.setImageViewBitmap] 注入；生成或注入失败时回退到既有静态天空资源，保证不空白。
     *
     * @param bgId   背景 ImageView 的 id（如 [R.id.widget_bg] / [R.id.oppo_bg]）
     * @param text   天气文本（如「小雨」「雷阵雨」「多云」）
     * @param phase  时段（dawn/day/dusk/night）；为 null 时按当前小时自动取
     */
    fun setSkyGradient(context: Context, views: RemoteViews, bgId: Int, text: String, phase: String? = null) {
        val ph = if (phase != null && phase in PHASES) phase else phaseForHour(currentHour())
        runCatching {
            val (top, bottom) = SkyMiniPalette.colors(text, ph)
            views.setImageViewBitmap(bgId, makeGradientBitmap(top, bottom))
        }.onFailure {
            // 兜底：回到既有静态天空资源，绝不抛异常导致组件空白
            val res = skyBitmapResWithPhase(context, text, ph)
            runCatching { views.setImageViewResource(bgId, res) }
        }
    }

    /** 程序化生成一张竖向线性渐变位图（ARGB_8888，小尺寸由 ImageView fitXY 拉伸填充，规避 TransactionTooLarge）。 */
    private fun makeGradientBitmap(top: Int, bottom: Int): Bitmap {
        val bmp = Bitmap.createBitmap(GRAD_W, GRAD_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, GRAD_H.toFloat(), top, bottom, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, GRAD_W.toFloat(), GRAD_H.toFloat(), paint)
        return bmp
    }

    private const val GRAD_W = 120
    private const val GRAD_H = 256
    private val PHASES = setOf("dawn", "day", "dusk", "night")

    /**
     * 天气文本 → 动画 `@drawable`（animation-list）资源 id。
     * 返回 0 表示无专用动画，调用方应只用静态天空。
     * 优先级从「强对流/特殊天气」到「常规天气」排队，避免「雷阵雨」被「雨」抢先命中。
     */
    fun animResFor(text: String): Int = when {
        text.contains("雷") -> R.drawable.widget_thunder_anim
        text.contains("雪") || text.contains("霜") -> R.drawable.widget_snow_anim
        text.contains("流星") -> R.drawable.widget_meteor_anim
        text.contains("雾") || text.contains("霾") || text.contains("沙") -> R.drawable.widget_fog_anim
        text.contains("暴雨") || text.contains("大雨") -> R.drawable.widget_rain_anim
        text.contains("雨") -> R.drawable.widget_rain_anim
        text.contains("晴") || text.contains("多云") || text.contains("阴") || text.contains("云") ->
            R.drawable.widget_cloudy_anim
        else -> 0
    }

    /**
     * 静态渐变背景（旧接口保留，作为极端情况的二级兜底）。
     */
    fun widgetBgFor(text: String): Int = when {
        text.contains("雷") -> R.drawable.widget_bg_thunder
        text.contains("雪") || text.contains("霜") -> R.drawable.widget_bg_snow
        text.contains("雨") -> R.drawable.widget_bg_rain
        text.contains("雾") || text.contains("霾") || text.contains("阴") ||
            text.contains("多云") || text.contains("云") -> R.drawable.widget_bg_cloudy
        text.contains("流星") -> R.drawable.widget_bg_night
        else -> R.drawable.widget_bg_sunny
    }

    /**
     * 供 `WeatherWidget` 等直接调用的便捷方法：一次设好真实天空底图 + 动画增强层。
     * 组件布局固定为 `widget_weather.xml`（内含 `widget_anim` 动画层）。
     * phase 不传时按当前小时自动取时段（背景随天气 + 时间变化）。
     */
    fun applyToWeatherWidget(context: Context, views: RemoteViews, text: String?, phase: String? = null) {
        apply(context, views, R.id.widget_anim, R.id.widget_bg, text ?: "", phase)
    }

    /**
     * 通用便捷方法：适用于所有含 `widget_bg` + `widget_anim` 两层 ImageView 的组件布局
     * （realtime_tiny/small/medium/large、daily、sunrise、uv、alert、typhoon、compare、oppo_card）。
     * phase 不传时按当前小时自动取时段（背景随天气 + 时间变化）。
     */
    fun applyToWidget(context: Context, views: RemoteViews, text: String?, phase: String? = null) {
        apply(context, views, R.id.widget_anim, R.id.widget_bg, text ?: "", phase)
    }

    /** 供需要 Bitmap 直设的桌面使用（预留）。 */
    fun loadSkyBitmap(context: Context, text: String): android.graphics.Bitmap? = try {
        android.graphics.BitmapFactory.decodeResource(context.resources, skyBitmapRes(text))
    } catch (_: Throwable) { null }
}

/**
 * 天气 → 竖向渐变天空配色（程序化生成，随「天气类型 + 时段」变化）。
 *
 * 输入：天气文本（如「小雨」「雷阵雨」「多云」）+ 时段（dawn/day/dusk/night）
 * 输出：Pair<topColor, bottomColor>（ARGB Int，自上而下的竖向渐变两端色）。
 *
 * 覆盖档位：晴 / 少云 / 多云 / 阴 / 雨(含冰雹) / 雪(含霜) / 雾(含霾沙尘) / 雷 / 晚霞 / 夜。
 */
object SkyMiniPalette {

    /** 天气文本 → 配色档位 key（特判在后、通用在前，避免「雷阵雨」被「雨」抢先）。 */
    fun category(text: String): String = when {
        text.contains("雷") -> "thunder"
        text.contains("冰雹") -> "hail"
        text.contains("雪") || text.contains("霜") -> "snow"
        text.contains("雨") -> "rain"
        text.contains("雾") || text.contains("霾") -> "fog"
        text.contains("沙") || text.contains("尘") -> "sand"
        text.contains("阴") -> "overcast"
        text.contains("多云") || text.contains("云") -> "cloudy"
        text.contains("流星") -> "night"
        text.contains("夕阳") || text.contains("日落") || text.contains("晚霞") || text.contains("黄昏") -> "sunset"
        text.contains("少云") || text.contains("晴间") -> "clear"
        else -> "sunny"
    }

    /** 依据天气 + 时段返回竖向渐变两端色（top, bottom）。 */
    fun colors(text: String, phase: String): Pair<Int, Int> {
        val cat = category(text)
        val p = if (phase in PHASES) phase else "day"
        return when (cat) {
            "thunder" -> thunder(p)
            "hail" -> rain(p)
            "snow" -> snow(p)
            "rain" -> rain(p)
            "fog" -> fog(p)
            "sand" -> fog(p)
            "overcast" -> overcast(p)
            "cloudy" -> cloudy(p)
            "sunset" -> sunset(p)
            "night" -> night(p)
            "clear" -> clear(p)
            else -> sunny(p)
        }
    }

    private val PHASES = setOf("dawn", "day", "dusk", "night")

    // ---- 各档配色（top, bottom），按 dawn/day/dusk/night ----
    private fun sunny(p: String) = when (p) {
        "dawn" -> 0xFFB3E5FC.toInt() to 0xFFFFCCBC.toInt()  // 晨：淡蓝 → 暖桃
        "dusk" -> 0xFF7E8FE3.toInt() to 0xFFFF9E80.toInt()  // 暮：蓝紫 → 橙
        "night" -> 0xFF0D1B3E.toInt() to 0xFF1A237E.toInt() // 夜：深蓝
        else -> 0xFF5AC8FA.toInt() to 0xFF2196F3.toInt()    // day：蔚蓝
    }
    private fun clear(p: String) = when (p) {
        "dawn" -> 0xFFB3E5FC.toInt() to 0xFFFFD7B0.toInt()
        "dusk" -> 0xFF90A4F5.toInt() to 0xFFFFAB91.toInt()
        "night" -> 0xFF14234D.toInt() to 0xFF283593.toInt()
        else -> 0xFF80D3FB.toInt() to 0xFF29B6F6.toInt()
    }
    private fun cloudy(p: String) = when (p) {
        "dawn" -> 0xFFB0BEC5.toInt() to 0xFFFFCCBC.toInt()
        "dusk" -> 0xFF7986CB.toInt() to 0xFFB39DDB.toInt()
        "night" -> 0xFF1A237E.toInt() to 0xFF283593.toInt()
        else -> 0xFF90CAF9.toInt() to 0xFF64B5F6.toInt()
    }
    private fun overcast(p: String) = when (p) {
        "dawn" -> 0xFF90A4AE.toInt() to 0xFF78909C.toInt()
        "dusk" -> 0xFF607D8B.toInt() to 0xFF455A64.toInt()
        "night" -> 0xFF263238.toInt() to 0xFF37474F.toInt()
        else -> 0xFF78909C.toInt() to 0xFF546E7A.toInt()
    }
    private fun rain(p: String) = when (p) {
        "dawn" -> 0xFF607D8B.toInt() to 0xFF455A64.toInt()
        "dusk" -> 0xFF455A64.toInt() to 0xFF263238.toInt()
        "night" -> 0xFF101820.toInt() to 0xFF1C2A36.toInt()
        else -> 0xFF546E7A.toInt() to 0xFF37474F.toInt()
    }
    private fun snow(p: String) = when (p) {
        "dawn" -> 0xFFECEFF1.toInt() to 0xFFCFD8DC.toInt()
        "dusk" -> 0xFFCFD8DC.toInt() to 0xFFB0BEC5.toInt()
        "night" -> 0xFF37474F.toInt() to 0xFF546E7A.toInt()
        else -> 0xFFE1F5FE.toInt() to 0xFFB3E5FC.toInt()
    }
    private fun fog(p: String) = when (p) {
        "dawn" -> 0xFFCFD8DC.toInt() to 0xFFB0BEC5.toInt()
        "dusk" -> 0xFF90A4AE.toInt() to 0xFF78909C.toInt()
        "night" -> 0xFF37474F.toInt() to 0xFF455A64.toInt()
        else -> 0xFFB0BEC5.toInt() to 0xFF90A4AE.toInt()
    }
    private fun thunder(p: String) = when (p) {
        "dawn" -> 0xFF3F51B5.toInt() to 0xFF283593.toInt()
        "dusk" -> 0xFF1A237E.toInt() to 0xFF0D1B3E.toInt()
        "night" -> 0xFF0D0D2B.toInt() to 0xFF1A1A40.toInt()
        else -> 0xFF283593.toInt() to 0xFF1A237E.toInt()
    }
    private fun sunset(p: String) = 0xFF7E57C2.toInt() to 0xFFFF8A65.toInt() // 晚霞：紫 → 橙粉（不随小时变化）
    private fun night(p: String) = 0xFF0D1B3E.toInt() to 0xFF1A237E.toInt()   // 流星等夜间现象
}

