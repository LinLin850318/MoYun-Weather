package com.moyun.weather.dlam.ui.share

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.data.WeatherRepository
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.ui.UiKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

/**
 * 天气分享页（仿 OPPO ColorOS 天气）：
 *  - 左右滑动查看「曲线 / 列表」两种卡片；
 *  - 底部「保存」到相册 /「分享」到其他应用。
 */
class WeatherShareActivity : AppCompatActivity() {

    private var bitmaps: List<Pair<String, Bitmap>> = emptyList()
    private var shareWeatherText: String? = null
    private var shareIsNight: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF000000.toInt()
        setContentView(buildLoading())

        lifecycleScope.launch {
            val data = try {
                withContext(Dispatchers.IO) { WeatherRepository.load(this@WeatherShareActivity) }
            } catch (e: Exception) { null }
            if (data == null || data.isEmpty) {
                setContentView(buildEmpty())
                return@launch
            }
            // 先截取主界面正在渲染的动态天气背景（主线程 PixelCopy），再离屏合成分享卡
            // 分享卡统一用主题场景引擎离屏合成，避免整屏截图把状态栏与卡片一起带进去，
            // 导致分享图背景与用户实际所见主题背景不一致。
            // 读取分享前抓取的主页真实背景帧；没有则交给卡片按当前主题离屏合成
            val bgSnapshot: android.graphics.Bitmap? = withContext(Dispatchers.IO) {
                runCatching {
                    val f = java.io.File(cacheDir, "share_bg.png")
                    if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.absolutePath) else null
                }.getOrNull()
            }
            shareWeatherText = data.now?.text
            shareIsNight = com.moyun.weather.dlam.render.VivoIconAnim.isNightNow(
                data.astronomy?.sunrise, data.astronomy?.sunset)
            val vivoFrame = if (MoyunApp.prefs.theme == PrefsManager.THEME_DUSK) {
                com.moyun.weather.dlam.render.VivoIconAnim.renderFrame(
                    this@WeatherShareActivity,
                    com.moyun.weather.dlam.render.VivoIconAnim.assetFor(shareWeatherText, shareIsNight),
                    300
                )
            } else null
            bitmaps = withContext(Dispatchers.Default) {
                listOf(
                    PrefsManager.DAILY_VIEW_CURVE to WeatherShareCard.build(
                        this@WeatherShareActivity, data, PrefsManager.DAILY_VIEW_CURVE, 720, bgSnapshot,
                        vivoIconFrame = vivoFrame),
                    PrefsManager.DAILY_VIEW_LIST to WeatherShareCard.build(
                        this@WeatherShareActivity, data, PrefsManager.DAILY_VIEW_LIST, 720, bgSnapshot,
                        vivoIconFrame = vivoFrame)
                )
            }
            setContentView(buildContent())
        }
    }

    private fun buildLoading(): View = LinearLayout(this).apply {
        setBackgroundColor(0xFF000000.toInt())
        gravity = Gravity.CENTER
        addView(UiKit.tv("正在生成分享卡片…", 15f, 0xFFCCCCCC.toInt()))
    }

    private fun buildEmpty(): View = LinearLayout(this).apply {
        setBackgroundColor(0xFF000000.toInt())
        gravity = Gravity.CENTER
        orientation = LinearLayout.VERTICAL
        addView(UiKit.tv("暂无可分享的天气数据", 16f, 0xFFEEEEEE.toInt()))
        addView(UiKit.tv("请先加载天气后再分享", 13f, 0xFF999999.toInt()).apply {
            setPadding(0, UiKit.dp(10f), 0, 0)
        })
        addView(UiKit.tv("返回", 15f, 0xFF64B5F6.toInt()).apply {
            setPadding(0, UiKit.dp(28f), 0, 0)
            setOnClickListener { finish() }
        })
    }

    private fun buildContent(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF000000.toInt())
        }
        // 顶部返回 + 标题
        val topBar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(16f), UiKit.dp(14f), UiKit.dp(16f), UiKit.dp(8f))
        }
        val back = UiKit.tv("‹", 34f, 0xFFFFFFFF.toInt()).apply {
            setPadding(UiKit.dp(4f), 0, UiKit.dp(18f), 0)
            setOnClickListener { finish() }
        }
        topBar.addView(back)
        topBar.addView(UiKit.tv("分享天气", 19f, 0xFFFFFFFF.toInt(), bold = true))
        root.addView(topBar)

        // 卡片 ViewPager
        val rv = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@WeatherShareActivity,
                RecyclerView.HORIZONTAL, false)
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val snap = PagerSnapHelper(); snap.attachToRecyclerView(rv)
        rv.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            inner class H(val page: android.widget.FrameLayout, val iv: ImageView) :
                RecyclerView.ViewHolder(page)
            override fun onCreateViewHolder(parent: android.view.ViewGroup, vt: Int): RecyclerView.ViewHolder {
                val page = android.widget.FrameLayout(this@WeatherShareActivity)
                page.layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.MATCH_PARENT
                )
                val iv = ImageView(this@WeatherShareActivity).apply {
                    layoutParams = android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                page.addView(iv)
                if (MoyunApp.prefs.theme == PrefsManager.THEME_DUSK) {
                    val anim = com.moyun.weather.dlam.render.VivoIconAnim.createView(
                        this@WeatherShareActivity,
                        com.moyun.weather.dlam.render.VivoIconAnim.assetFor(shareWeatherText, shareIsNight)
                    )
                    val s = UiKit.dp(74f)
                    anim.layoutParams = android.widget.FrameLayout.LayoutParams(s, s).apply {
                        gravity = Gravity.TOP or Gravity.START
                        marginStart = UiKit.dp(48f)
                        topMargin = UiKit.dp(34f)
                    }
                    anim.alpha = 0.96f
                    page.addView(anim)
                }
                return H(page, iv)
            }
            override fun getItemCount(): Int = bitmaps.size
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                (holder as H).iv.setImageBitmap(bitmaps[position].second)
                (holder as H).page.contentDescription = "天气分享卡"
            }
        }
        rv.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        root.addView(rv)

        // 圆点
        val dots = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(8f), 0, UiKit.dp(8f))
        }
        val dotViews = Array(bitmaps.size) { i ->
            View(this).apply {
                val s = UiKit.dp(7f)
                layoutParams = LinearLayout.LayoutParams(s, s).apply {
                    marginStart = UiKit.dp(4f); marginEnd = UiKit.dp(4f)
                }
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(if (i == 0) 0xFFFFFFFF.toInt() else 0x55FFFFFF)
                }
            }.also { dots.addView(it) }
        }
        rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(r: RecyclerView, dx: Int, dy: Int) {
                val sv = snap.findSnapView(r.layoutManager) ?: return
                val pos = r.layoutManager?.getPosition(sv) ?: 0
                dotViews.forEachIndexed { i, v ->
                    (v.background as android.graphics.drawable.GradientDrawable)
                        .setColor(if (i == pos) 0xFFFFFFFF.toInt() else 0x55FFFFFF)
                }
            }
        })
        root.addView(dots)

        // 底部按钮
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(UiKit.dp(20f), UiKit.dp(8f), UiKit.dp(20f), UiKit.dp(24f))
        }
        val saveBtn = makeBtn("保存", 0xFF333333.toInt(), 0xFFFFFFFF.toInt())
        val shareBtn = makeBtn("分享", 0xFF2990F5.toInt(), 0xFFFFFFFF.toInt())
        saveBtn.setOnClickListener {
            val pos = currentPage(rv, snap)
            saveToGallery(bitmaps[pos].second)
        }
        shareBtn.setOnClickListener {
            val pos = currentPage(rv, snap)
            shareImage(bitmaps[pos].second)
        }
        btnRow.addView(saveBtn)
        btnRow.addView(shareBtn)
        root.addView(btnRow)
        return root
    }

    private fun currentPage(rv: RecyclerView, snap: PagerSnapHelper): Int {
        val sv = snap.findSnapView(rv.layoutManager) ?: return 0
        return rv.layoutManager?.getPosition(sv) ?: 0
    }

    private fun makeBtn(text: String, bg: Int, fg: Int): TextView {
        return UiKit.tv(text, 15f, fg, bold = true, gravity = Gravity.CENTER).apply {
            layoutParams = LinearLayout.LayoutParams(0, UiKit.dp(48f), 1f).apply {
                marginStart = UiKit.dp(8f); marginEnd = UiKit.dp(8f)
            }
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = UiKit.dp(24f).toFloat()
                setColor(bg)
            }
        }
    }

    private fun saveToGallery(bmp: Bitmap) {
        val name = "墨云天气_${System.currentTimeMillis()}.jpg"
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/墨云天气")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { it.writeJpeg(bmp) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    contentResolver.update(uri, values, null, null)
                }
                toast("已保存到相册")
            }
        } catch (e: Exception) {
            toast("保存失败：${e.message}")
        }
    }

    private fun shareImage(bmp: Bitmap) {
        try {
            val path = "${cacheDir}/share_weather.jpg"
            java.io.File(path).outputStream().use { it.writeJpeg(bmp) }
            val file = java.io.File(path)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this, "${packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "分享天气"))
        } catch (e: Exception) {
            toast("分享失败：${e.message}")
        }
    }

    private fun OutputStream.writeJpeg(bmp: Bitmap) {
        bmp.compress(Bitmap.CompressFormat.JPEG, 95, this)
        flush()
    }

    private fun toast(msg: String) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
    }
}
