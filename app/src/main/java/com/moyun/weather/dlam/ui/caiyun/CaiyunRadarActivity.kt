package com.moyun.weather.dlam.ui.caiyun

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.moyun.weather.dlam.data.CityManager
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.data.caiyun.CaiyunRadarRepository
import com.moyun.weather.dlam.ui.BaseActivity
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 彩云天气雷达图动画播放页
 *
 * 接入彩云 v1 雷达图 API，支持：
 * - 实况雷达（过去20帧，4-6分钟一帧）
 * - 预报雷达（未来2小时，25帧）
 * - 实况+预报合并时间序列动画
 * - 单站雷达/雷达拼图切换
 * - 手动拖动进度条 + 自动播放
 *
 * 文档：https://docs.caiyunapp.com/weather-api/v1/6-radar.html
 */
class CaiyunRadarActivity : BaseActivity() {

    private val scope = CoroutineScope(Job() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var radarImage: ImageView
    private lateinit var timeLabel: TextView
    private lateinit var progress: ProgressBar
    private lateinit var seekBar: SeekBar
    private lateinit var playBtn: Button
    private lateinit var levelSpinner: Spinner
    private lateinit var modeSpinner: Spinner

    private var frames: List<CaiyunRadarRepository.RadarFrame> = emptyList()
    private var bitmaps: MutableList<Bitmap?> = mutableListOf()
    private var currentFrame = 0
    private var isPlaying = false
    private var loadJob: Job? = null

    private val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0A1628.toInt())
            setPadding(UiKit.dp(12f), UiKit.dp(12f), UiKit.dp(12f), UiKit.dp(12f))
        }

        // 标题
        val title = TextView(this).apply {
            text = "彩云雷达图"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 0, 0, UiKit.dp(8f))
        }
        root.addView(title)

        // 控制栏：雷达类型 + 模式
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, UiKit.dp(8f))
        }

        levelSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@CaiyunRadarActivity,
                android.R.layout.simple_spinner_dropdown_item,
                arrayOf("雷达拼图", "单站雷达")
            )
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        modeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@CaiyunRadarActivity,
                android.R.layout.simple_spinner_dropdown_item,
                arrayOf("实况+预报", "仅实况", "仅预报")
            )
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        controls.addView(levelSpinner)
        controls.addView(modeSpinner)
        root.addView(controls)

        // 雷达图片区域
        val imageContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        radarImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        progress = ProgressBar(this).apply {
            visibility = View.GONE
        }
        imageContainer.addView(radarImage)
        imageContainer.addView(progress)
        root.addView(imageContainer)

        // 时间标签
        timeLabel = TextView(this).apply {
            text = "加载中..."
            textSize = 14f
            setTextColor(0xFFB0C4DE.toInt())
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(4f), 0, UiKit.dp(4f))
        }
        root.addView(timeLabel)

        // 进度条
        seekBar = SeekBar(this).apply {
            max = 0
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && frames.isNotEmpty()) {
                        currentFrame = progress
                        showFrame(progress)
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) { stopPlay() }
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        root.addView(seekBar)

        // 播放控制
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(8f), 0, 0)
        }
        playBtn = Button(this).apply {
            text = "▶ 播放"
            setOnClickListener { togglePlay() }
        }
        val refreshBtn = Button(this).apply {
            text = "刷新"
            setOnClickListener { loadRadar() }
        }
        btnRow.addView(playBtn)
        btnRow.addView(refreshBtn)
        root.addView(btnRow)

        setContentView(root)
        loadRadar()
    }

    private fun loadRadar() {
        loadJob?.cancel()
        stopPlay()
        progress.visibility = View.VISIBLE
        timeLabel.text = "加载雷达数据..."

        val token = MoyunApp.prefs.apiKey.takeIf { it.isNotBlank() } ?: run {
            Toast.makeText(this, "请先在数据源设置中填写彩云天气API Token", Toast.LENGTH_LONG).show()
            progress.visibility = View.GONE
            timeLabel.text = "未配置彩云API Token"
            return
        }

        val sel = CityManager.selected()
        val lat = sel?.lat ?: MoyunApp.prefs.lastLat.takeIf { it != 0f }?.toDouble() ?: 39.9
        val lng = sel?.lng ?: MoyunApp.prefs.lastLng.takeIf { it != 0f }?.toDouble() ?: 116.4
        val level = if (levelSpinner.selectedItemPosition == 0) 2 else 1
        val mode = modeSpinner.selectedItemPosition

        loadJob = scope.launch {
            try {
                val result = when (mode) {
                    0 -> CaiyunRadarRepository.fetchCombined(token, lng, lat, level)
                    1 -> CaiyunRadarRepository.fetchRealtime(token, lng, lat, level)
                    else -> CaiyunRadarRepository.fetchForecast(token, lng, lat, level)
                }

                if (result == null || result.frames.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        progress.visibility = View.GONE
                        timeLabel.text = "雷达数据获取失败（可能需要企业套餐Token）"
                        Toast.makeText(this@CaiyunRadarActivity, "雷达图API需企业套餐权限", Toast.LENGTH_LONG).show()
                    }
                    return@launch
                }

                frames = result.frames
                bitmaps = MutableList(frames.size) { null }
                currentFrame = 0

                withContext(Dispatchers.Main) {
                    seekBar.max = frames.size - 1
                    seekBar.progress = 0
                    timeLabel.text = "共${frames.size}帧，加载图片中..."
                }

                // 预加载所有图片
                frames.forEachIndexed { index, frame ->
                    try {
                        val bmp = withContext(Dispatchers.IO) {
                            try {
                                val conn = URL(frame.url).openConnection()
                                conn.connectTimeout = 15000
                                conn.readTimeout = 30000
                                BitmapFactory.decodeStream(conn.getInputStream())
                            } catch (e: Exception) { null }
                        }
                        bitmaps[index] = bmp
                        if (index == currentFrame) {
                            withContext(Dispatchers.Main) { showFrame(currentFrame) }
                        }
                    } catch (e: Exception) {
                        AppLogger.logErrorWithStack("CaiyunRadar", "加载第${index}帧失败", e)
                    }
                }

                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    showFrame(0)
                    Toast.makeText(this@CaiyunRadarActivity, "雷达图加载完成，共${frames.size}帧", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progress.visibility = View.GONE
                    timeLabel.text = "加载失败: ${e.message}"
                }
            }
        }
    }

    private fun showFrame(index: Int) {
        if (index < 0 || index >= frames.size) return
        val frame = frames[index]
        val bmp = bitmaps[index]
        if (bmp != null) {
            radarImage.setImageBitmap(bmp)
        }
        timeLabel.text = "${dateFormat.format(Date(frame.timestamp * 1000))}  (${index + 1}/${frames.size})"
        seekBar.progress = index
    }

    private fun togglePlay() {
        if (isPlaying) stopPlay() else startPlay()
    }

    private fun startPlay() {
        if (frames.isEmpty()) return
        isPlaying = true
        playBtn.text = "⏸ 暂停"
        playNextFrame()
    }

    private fun playNextFrame() {
        if (!isPlaying) return
        showFrame(currentFrame)
        currentFrame = (currentFrame + 1) % frames.size
        handler.postDelayed({ playNextFrame() }, 500)
    }

    private fun stopPlay() {
        isPlaying = false
        playBtn.text = "▶ 播放"
        handler.removeCallbacksAndMessages(null)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPlay()
        loadJob?.cancel()
        bitmaps.forEach { it?.recycle() }
    }
}
