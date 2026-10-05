package com.moyun.weather.dlam.ui.onboarding

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.moyun.weather.dlam.ui.BaseActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.hjq.permissions.OnPermissionCallback
import com.hjq.permissions.XXPermissions
import com.hjq.permissions.permission.PermissionLists
import com.hjq.permissions.permission.base.IPermission
import com.moyun.weather.dlam.MainActivity
import com.moyun.weather.dlam.MoyunApp
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.data.PrefsManager
import com.moyun.weather.dlam.location.LocationHelper
import com.moyun.weather.dlam.ui.UiKit
import com.moyun.weather.dlam.util.AppLogger
import com.moyun.weather.dlam.ui.source.DataSourceDialog
import com.moyun.weather.dlam.ui.source.MapSourceDialog

class OnboardingActivity : BaseActivity() {

    private var step = 0
    private lateinit var title: TextView
    private lateinit var desc: TextView
    private lateinit var stepContent: FrameLayout
    private lateinit var btnPrimary: MaterialButton
    private lateinit var btnSecondary: TextView

    private var locStatus: TextView? = null
    private var notifStatus: TextView? = null
    private var configView: DataSourceDialog.ConfigView? = null

    /** 使用 XXPermissions 发起权限申请（定位 + 通知） */
    private fun requestXxPermissions() {
        XXPermissions.with(this)
            .permissions(
                arrayOf(
                    PermissionLists.getAccessFineLocationPermission(),
                    PermissionLists.getAccessCoarseLocationPermission(),
                    PermissionLists.getPostNotificationsPermission()
                )
            )
            .request(object : OnPermissionCallback {
                override fun onPermissionResult(
                    granted: MutableList<IPermission>,
                    denied: MutableList<IPermission>
                ) {
                    granted.forEach { AppLogger.logPermission(it.permissionName, true) }
                    denied.forEach { AppLogger.logPermission(it.permissionName, false) }
                    refreshPermStatus()
                    // 授予了定位权限即自动进入下一步
                    if (LocationHelper.hasPermission(this@OnboardingActivity) && step == 1) {
                        gotoStep(2)
                    }
                }
            })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (MoyunApp.prefs.onboarded) {
            goMain()
            return
        }
        setContentView(R.layout.activity_onboarding)

        findViewById<android.view.View>(R.id.root).background =
            android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF0E0F13.toInt(), 0xFF14161C.toInt())
            )

        title = findViewById(R.id.tvTitle)
        desc = findViewById(R.id.tvDesc)
        stepContent = findViewById(R.id.stepContent)
        btnPrimary = findViewById(R.id.btnPrimary)
        btnSecondary = findViewById(R.id.btnSecondary)

        btnPrimary.setOnClickListener { onPrimary() }
        btnSecondary.setOnClickListener {
            if (step == 1) gotoStep(2) else finishFlow(false)
        }

        gotoStep(0)
    }

    private fun onPrimary() {
        when (step) {
            0 -> gotoStep(1)
            1 -> {
                // 权限已授予时直接进入下一步，避免重复弹系统授权框导致卡住
                if (LocationHelper.hasPermission(this)) {
                    gotoStep(2)
                    return
                }
                // 通过 XXPermissions 统一申请（内部自动处理版本差异与拒绝后引导）
                requestXxPermissions()
            }
            2 -> {
                val cv = configView
                if (cv == null) {
                    finishFlow(false)
                    return
                }
                val err = cv.validate()
                if (err != null) {
                    com.google.android.material.snackbar.Snackbar.make(
                        stepContent, err,
                        com.google.android.material.snackbar.Snackbar.LENGTH_LONG
                    ).show()
                } else {
                    cv.save()
                    finishFlow(true)
                }
            }
        }
    }

    private fun gotoStep(s: Int) {
        step = s
        stepContent.removeAllViews()
        when (s) {
            0 -> {
                title.text = "欢迎使用墨云天气"
                desc.text = "墨染天际，云知冷暖\nMoYun Weather · By DLAM"
                btnPrimary.text = "开始使用"
                btnSecondary.text = ""
                btnSecondary.visibility = View.GONE
                stepContent.addView(TextView(this).apply {
                    text = "· 多天气数据源自由切换\n" +
                        "· 彩云 / 和风 / 墨迹 / 中国气象局 / 自定义\n" +
                        "· 实况、预报、空气、预警、分钟降水\n" +
                        "· 三套 UI 主题 · 悬浮底拦 · 通知栏天气"
                    setTextColor(0xFFB9BDC6.toInt())
                    textSize = 14f
                    setLineSpacing(UiKit.dp(6f).toFloat(), 1f)
                    setPadding(UiKit.dp(8f), UiKit.dp(30f), UiKit.dp(8f), 0)
                })

                // 首次启动隐私告知（采集项披露）：设备统计会在每次启动时上报匿名设备信息
                stepContent.addView(TextView(this).apply {
                    text = "隐私告知：本应用在每次启动时会向墨云统计服务上报匿名设备信息" +
                        "（设备标识符、设备型号、手机厂商、手机系统、系统版本号、安卓版本、APP 版本），" +
                        "用于兼容性统计。采集项详见隐私政策。"
                    setTextColor(0xFF9BA0A8.toInt())
                    textSize = 12f
                    setLineSpacing(UiKit.dp(4f).toFloat(), 1f)
                    setPadding(UiKit.dp(8f), UiKit.dp(16f), UiKit.dp(8f), 0)
                })
                stepContent.addView(TextView(this).apply {
                    text = "查看隐私政策"
                    setTextColor(0xFF9BC9FF.toInt())
                    textSize = 13f
                    setPadding(UiKit.dp(8f), UiKit.dp(6f), UiKit.dp(8f), 0)
                    setOnClickListener { showPrivacyPolicy() }
                })
            }
            1 -> {
                title.text = "授予必要权限"
                desc.text = "定位用于获取当地天气，通知用于天气提醒与气象预警"
                btnPrimary.text = "授予权限并继续"
                btnSecondary.text = "暂不授予"
                btnSecondary.visibility = View.VISIBLE
                buildPermissionStep()
            }
            2 -> {
                title.text = "选择天气服务"
                desc.text = "选择服务商并填写 API 凭据，数据均由官方接口直接获取"
                btnPrimary.text = "完成"
                btnSecondary.text = "稍后设置"
                btnSecondary.visibility = View.VISIBLE
                val cv = DataSourceDialog.ConfigView(this)
                cv.prefill()
                configView = cv
                // 用垂直 LinearLayout 包裹，避免 FrameLayout 中子视图叠加导致文字重影
                val container = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                val scroll = android.widget.ScrollView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
                    )
                }
                scroll.addView(cv)
                container.addView(scroll)
                val mapEntry = TextView(this).apply {
                    text = "🗺  地图图源设置（可选）：底图 / 雷达 / 卫星云图 / 厂商 Key，默认免Key即用"
                    setTextColor(0xFF9BC9FF.toInt())
                    textSize = 13f
                    setPadding(0, UiKit.dp(12f), 0, UiKit.dp(4f))
                    setOnClickListener { MapSourceDialog.show(this@OnboardingActivity) }
                }
                container.addView(mapEntry)
                stepContent.addView(container)
            }
        }
    }

    private fun buildPermissionStep() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val locRow = buildPermRow("定位权限", "获取当前位置的天气") { locStatus = it }
        val notifRow = buildPermRow("通知权限", "接收天气提醒与气象预警") { notifStatus = it }
        box.addView(locRow)
        box.addView(notifRow)
        stepContent.addView(box)
        refreshPermStatus()
    }

    private fun buildPermRow(
        titleText: String,
        subText: String,
        statusRef: (TextView) -> Unit
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiKit.dp(10f), 0, UiKit.dp(10f))
        }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(this).apply {
            text = titleText
            setTextColor(0xFFF2F3F5.toInt())
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
        })
        texts.addView(TextView(this).apply {
            text = subText
            setTextColor(0xFF9BA0A8.toInt())
            textSize = 12f
            setPadding(0, UiKit.dp(3f), 0, 0)
        })
        val status = TextView(this).apply {
            textSize = 13f
        }
        statusRef(status)
        row.addView(texts)
        row.addView(status)
        return row
    }

    private fun refreshPermStatus() {
        val locGranted = LocationHelper.hasPermission(this)
        locStatus?.apply {
            text = if (locGranted) "已授予" else "未授予"
            setTextColor(if (locGranted) 0xFF4CD964.toInt() else 0xFFFF9F0A.toInt())
        }
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        notifStatus?.apply {
            text = if (notifGranted) "已授予" else "未授予"
            setTextColor(if (notifGranted) 0xFF4CD964.toInt() else 0xFFFF9F0A.toInt())
        }
        if (step == 1) {
            btnPrimary.text = if (locGranted) "下一步" else "授予权限并继续"
        }
    }

    private fun finishFlow(configured: Boolean) {
        MoyunApp.prefs.onboarded = true
        goMain()
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    /** 首启隐私政策弹窗：披露设备统计采集项 */
    private fun showPrivacyPolicy() {
        val policy = StringBuilder()
            .append("墨云天气 · 设备统计隐私政策\n\n")
            .append("为进行兼容性统计与崩溃分析，本应用会在每次启动时向墨云统计服务")
            .append("（MoYun-UpdateService/stats）上报以下匿名信息：\n\n")
            .append("· 设备标识符（Android ID，应用级、不可跨应用关联）\n")
            .append("· 设备型号、设备硬件名\n")
            .append("· 手机厂商、手机品牌\n")
            .append("· 手机系统（Android）及系统版本号\n")
            .append("· 安卓版本（API 级别）\n")
            .append("· APP 版本号\n")
            .append("· 安装 ID（随机 UUID，卸载即失效）\n\n")
            .append("我们不收集位置、通讯录、账号等个人数据；安装 ID 为去重主键，")
            .append("设备标识符仅用于设备维度统计，均不做个人身份关联。")
            .toString()
        AlertDialog.Builder(this)
            .setTitle("隐私政策")
            .setMessage(policy)
            .setPositiveButton("我知道了", null)
            .show()
    }
}
