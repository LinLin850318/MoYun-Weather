package com.moyun.weather.dlam.ui.earthquake

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.util.AppLogger

/**
 * 地震预警演示弹窗（墨迹天气风格）
 *
 * 演示流程：
 * 1. 黄色预警卡：地震波XX秒后到达，震中距离
 * 2. 倒计时动画（数字递减）
 * 3. 橙色到达卡：地震波已到达，请注意避险
 * 4. 警报音播放
 */
object EarthquakeDemoDialog {

    private var soundPool: SoundPool? = null
    private var alarmSoundId: Int = 0
    private var ringtone: android.media.Ringtone? = null
    private var handler: Handler? = null
    private var currentDialog: Dialog? = null

    @SuppressLint("SetTextI18n")
    fun show(context: Context) {
        dismiss()
        handler = Handler(Looper.getMainLooper())

        val dialog = Dialog(context, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setCancelable(true)
            setCanceledOnTouchOutside(true)
        }
        currentDialog = dialog

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF1A1A1A.toInt())
            setPadding(0, 0, 0, UiKit.dp(16f))
        }

        // 预警卡片区域（黄色/橙色渐变）
        val cardContainer = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(180f)
            )
        }

        // 黄色预警卡（倒计时阶段）
        val warningCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFFFFC107.toInt())
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val alertIcon = TextView(context).apply {
            text = "🚨⚡"
            textSize = 32f
            setPadding(0, UiKit.dp(12f), 0, 0)
        }
        val countdownRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(8f), 0, 0)
        }
        val countdownLabel = TextView(context).apply {
            text = "地震波"
            textSize = 20f
            setTextColor(0xFF000000.toInt())
        }
        val countdownNum = TextView(context).apply {
            text = "18"
            textSize = 56f
            setTextColor(0xFF000000.toInt())
            setPadding(UiKit.dp(8f), 0, UiKit.dp(8f), 0)
        }
        val countdownUnit = TextView(context).apply {
            text = "秒后到达"
            textSize = 20f
            setTextColor(0xFF000000.toInt())
        }
        countdownRow.addView(countdownLabel)
        countdownRow.addView(countdownNum)
        countdownRow.addView(countdownUnit)

        val distText = TextView(context).apply {
            text = "震中距离您1234km"
            textSize = 14f
            setTextColor(0xFF333333.toInt())
            setBackgroundColor(0x33000000)
            setPadding(UiKit.dp(24f), UiKit.dp(6f), UiKit.dp(24f), UiKit.dp(6f))
        }
        warningCard.addView(alertIcon)
        warningCard.addView(countdownRow)
        warningCard.addView(distText)

        // 橙色到达卡
        val arrivedCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFFFF6D00.toInt())
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val arrivedIcon = TextView(context).apply {
            text = "🚨⚡"
            textSize = 32f
        }
        val arrivedText1 = TextView(context).apply {
            text = "地震波已到达"
            textSize = 28f
            setTextColor(0xFF000000.toInt())
            setPadding(0, UiKit.dp(12f), 0, 0)
        }
        val arrivedText2 = TextView(context).apply {
            text = "请注意避险"
            textSize = 28f
            setTextColor(0xFF000000.toInt())
            setPadding(0, UiKit.dp(4f), 0, 0)
        }
        arrivedCard.addView(arrivedIcon)
        arrivedCard.addView(arrivedText1)
        arrivedCard.addView(arrivedText2)

        cardContainer.addView(warningCard)
        cardContainer.addView(arrivedCard)
        root.addView(cardContainer)

        // 底部说明区
        val bottomArea = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(UiKit.dp(24f), UiKit.dp(20f), UiKit.dp(24f), 0)
        }
        val bottomTitle = TextView(context).apply {
            text = "地震预警"
            textSize = 20f
            setTextColor(0xFFFFFFFF.toInt())
        }
        val bottomDesc = TextView(context).apply {
            text = "地震波来临前，手机将会进行提醒及播报。"
            textSize = 14f
            setTextColor(0xFFAAAAAA.toInt())
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(10f), 0, UiKit.dp(20f))
        }
        val playSoundBtn = Button(context).apply {
            text = "点击试听警报音"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF2196F3.toInt())
            setOnClickListener { playAlarmSound(context) }
        }
        val nextBtn = Button(context).apply {
            text = "下一个提示"
            textSize = 16f
            setTextColor(0xFF2196F3.toInt())
            setBackgroundColor(0x00000000)
            setPadding(0, UiKit.dp(12f), 0, 0)
            setOnClickListener {
                // 重新演示
                warningCard.visibility = View.VISIBLE
                arrivedCard.visibility = View.GONE
                countdownNum.text = "18"
                startCountdown(countdownNum, warningCard, arrivedCard, context)
            }
        }
        bottomArea.addView(bottomTitle)
        bottomArea.addView(bottomDesc)
        bottomArea.addView(playSoundBtn)
        bottomArea.addView(nextBtn)
        root.addView(bottomArea)

        // 关闭按钮
        val closeBtn = TextView(context).apply {
            text = "✕"
            textSize = 18f
            setTextColor(0xFF888888.toInt())
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(12f), 0, 0)
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(closeBtn)

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.85f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()

        // 开始倒计时
        startCountdown(countdownNum, warningCard, arrivedCard, context)

        dialog.setOnDismissListener {
            handler?.removeCallbacksAndMessages(null)
            stopAlarmSound()
        }
    }

    private fun startCountdown(
        countdownNum: TextView,
        warningCard: View,
        arrivedCard: View,
        context: Context
    ) {
        var count = 18
        val animator = ValueAnimator.ofInt(18, 0).apply {
            duration = 6000 // 6秒演示完18秒倒计时
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                val value = animation.animatedValue as Int
                if (value != count) {
                    count = value
                    countdownNum.text = count.toString()
                    if (count <= 3) {
                        playAlarmSound(context)
                    }
                }
            }
        }
        animator.start()

        handler?.postDelayed({
            warningCard.visibility = View.GONE
            arrivedCard.visibility = View.VISIBLE
            playAlarmSound(context)
        }, 6000)
    }

    private fun playAlarmSound(context: Context) {
        try {
            // 已在播放则不重复触发
            if (ringtone?.isPlaying == true) return
            // 停止旧实例
            ringtone?.stop()
            // 取系统真实默认警报音（content URI，Ringtone 可正确解析）
            val uri = android.media.RingtoneManager.getActualDefaultRingtoneUri(
                context, android.media.RingtoneManager.TYPE_ALARM
            ) ?: android.media.RingtoneManager.getActualDefaultRingtoneUri(
                context, android.media.RingtoneManager.TYPE_NOTIFICATION
            )
            val rt = if (uri != null) {
                android.media.RingtoneManager.getRingtone(context, uri)
            } else null
            if (rt == null) {
                // 最后兜底：用 MediaPlayer 直接播放默认警报
                val fallbackUri = android.media.RingtoneManager.getDefaultUri(
                    android.media.RingtoneManager.TYPE_ALARM
                )
                val mp = android.media.MediaPlayer()
                mp.setDataSource(context, fallbackUri)
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                mp.isLooping = true
                mp.prepare(); mp.start()
                mediaPlayer = mp
                return
            }
            rt.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone = rt
            rt.play()
        } catch (e: Exception) {
            AppLogger.logErrorWithStack("EarthquakeDemo", "播放警报音失败", e)
        }
    }

    private var mediaPlayer: android.media.MediaPlayer? = null

    private fun stopAlarmSound() {
        try { ringtone?.stop() } catch (_: Exception) {}
        ringtone = null
        try {
            mediaPlayer?.let { if (it.isPlaying) it.stop(); it.release() }
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    fun dismiss() {
        handler?.removeCallbacksAndMessages(null)
        stopAlarmSound()
        currentDialog?.dismiss()
        currentDialog = null
        soundPool?.release()
        soundPool = null
    }
}

// 临时UiKit引用（避免重复import）
private object UiKit {
    fun dp(v: Float): Int = (v * android.content.res.Resources.getSystem().displayMetrics.density).toInt()
}
