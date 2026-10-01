package com.moyun.weather.dlam.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.moyun.weather.dlam.R
import com.moyun.weather.dlam.util.SecurityCheck

/**
 * 篡改拦截页：当应用签名校检未通过（被重打包/篡改）时由 MoyunApp 拉起，
 * 展示安全警告并终止进程。二次确认签名已恢复官方后直接放行（防御性）。
 */
class TamperActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (SecurityCheck.isOfficialSignature(this)) {
            finish()
            return
        }

        setContentView(R.layout.activity_tamper)
        findViewById<TextView>(R.id.tamper_msg).text =
            "检测到应用签名与官方发布不一致，可能为被篡改 / 重打包版本。\n\n" +
            "为保障你的设备安全，应用已停止运行。请从官方渠道（Gitee MoYun-Releases）重新获取安装包。"
        findViewById<Button>(R.id.tamper_exit).setOnClickListener {
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    }
}
