package com.moyun.weather.dlam.notif

import android.content.Context
import android.util.Log
import com.spark.noticeflow.sdk.ConnectionState
import com.spark.noticeflow.sdk.NoticeFlowClient
import com.spark.noticeflow.sdk.SdkConstants
import com.spark.noticeflow.sdk.SdkPostRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * 实时活动桥（LiveActivityBridge）。
 *
 * 按实况通知 SDK 1.1.0 的接入约定实现：
 *  - bind → ping 自检 → postCustom/update/dismiss，业务失败再回落到系统通知通道；
 *  - sessionId 先做本地校验（≤64，字符集 `[A-Za-z0-9_.:-]`），非法直接拒绝，避免抛异常；
 *  - 宿主未安装 / 未授权时不静默成功，统一走回退通道；
 *  - 连接状态与最近请求用并发容器维护，可从任意线程调用。
 */
object LiveActivityBridge {
    private const val TAG = "LiveActivityBridge"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lastRequests = ConcurrentHashMap<String, SdkPostRequest>()

    @Volatile
    private var attached = false

    @Volatile
    private var authorized: Boolean? = null

    private val sessionPattern = Regex("^[A-Za-z0-9_.:-]{1,64}$")

    @JvmStatic
    fun attach(context: Context) {
        if (attached) return
        attached = true
        val app = context.applicationContext
        scope.launch {
            runCatching {
                val client = NoticeFlowClient.get(app)
                client.addConnectionListener { state ->
                    when (state) {
                        is ConnectionState.Connected -> {
                            Log.i(TAG, "host connected v=${state.version}")
                            scope.launch { refreshAuthorization(app) }
                        }
                        is ConnectionState.Reconnecting ->
                            Log.w(TAG, "reconnecting attempt=${state.attempt}")
                        is ConnectionState.Disconnected ->
                            Log.w(TAG, "disconnected reason=${state.reason} msg=${state.message}")
                        else -> Unit
                    }
                }
                if (!client.bind()) {
                    // 宿主未安装或服务不可见：不阻断应用启动，后续调用会自动再 bind。
                    Log.w(TAG, "host bind failed (not installed?)")
                    return@launch
                }
                client.startHeartbeat()
                refreshAuthorization(app)
            }.onFailure { Log.w(TAG, "attach failed: ${it.message}") }
        }
    }

    /** ping 自检：未授权 / 总开关关闭时记录状态，避免把失败当成功。 */
    private suspend fun refreshAuthorization(app: Context) {
        runCatching {
            val ping = NoticeFlowClient.get(app).ping()
            authorized = ping.success
            if (!ping.success) Log.w(TAG, "sdk unauthorized: ${ping.message}")
        }
    }

    @JvmStatic
    fun show(
        context: Context,
        sessionId: String,
        title: String,
        text: String,
        progress: Int? = null,
        progressMax: Int? = null,
        capsule: String? = null,
        timeoutSec: Int = 0,
    ) {
        val app = context.applicationContext
        if (!isValidSession(sessionId)) {
            Log.w(TAG, "invalid sessionId: $sessionId")
            SystemChannelBridge.postLive(app, title, text)
            return
        }
        val request = SdkPostRequest(
            sessionId = sessionId,
            title = title.take(64),
            text = text.take(256),
            capsule = capsule?.take(256),
            progress = progress,
            progressMax = progressMax,
            timeoutSec = timeoutSec.coerceIn(0, 86400),
            islandTarget = SdkConstants.ISLAND_TARGET_AUTO,
        )
        lastRequests[sessionId] = request

        scope.launch {
            val submitted = runCatching {
                val client = NoticeFlowClient.get(app)
                // 文档建议：先 bind / ping 再上岛；显式检查能更早暴露"宿主未装/未授权"。
                if (!client.isConnected) client.bind()
                val ping = client.ping()
                if (!ping.success) return@runCatching false
                val result = client.postCustom(request)
                result.code == SdkConstants.CODE_OK
            }.getOrElse { false }

            if (!submitted) {
                Log.d(TAG, "post rejected, fallback to system channel")
                SystemChannelBridge.postLive(app, request.title, request.text)
            }
        }
    }

    @JvmStatic
    fun update(
        context: Context,
        sessionId: String,
        title: String,
        text: String,
        progress: Int? = null,
        progressMax: Int? = null,
    ) {
        val app = context.applicationContext
        if (!isValidSession(sessionId)) return
        val base = lastRequests[sessionId] ?: SdkPostRequest(sessionId = sessionId, title = title)
        val request = base.copy(
            title = title.take(64),
            text = text.take(256),
            progress = progress ?: base.progress,
            progressMax = progressMax ?: base.progressMax,
        )
        lastRequests[sessionId] = request

        scope.launch {
            val ok = runCatching {
                val client = NoticeFlowClient.get(app)
                val result = client.update(request)
                if (result.code == SdkConstants.CODE_ERROR_INVALID_CONTENT) {
                    // 会话已被宿主撤下：按文档重新 postCustom，而不是反复 update。
                    client.postCustom(request).code == SdkConstants.CODE_OK
                } else {
                    result.code == SdkConstants.CODE_OK
                }
            }.getOrElse { false }
            if (!ok) SystemChannelBridge.updateLive(app, request.title, request.text)
        }
    }

    @JvmStatic
    fun hide(context: Context, sessionId: String) {
        val app = context.applicationContext
        lastRequests.remove(sessionId)
        scope.launch {
            runCatching {
                NoticeFlowClient.get(app).dismiss(sessionId) // 幂等：不存在也返回 OK
            }.onFailure { Log.w(TAG, "dismiss failed: ${it.message}") }
        }
        SystemChannelBridge.stopLive(app)
    }

    /** 唤醒：岛被系统 / 通道撤掉后，用最近一次内容重新上岛。 */
    @JvmStatic
    fun wake(context: Context, sessionId: String) {
        val request = lastRequests[sessionId] ?: return
        val app = context.applicationContext
        scope.launch {
            val ok = runCatching {
                NoticeFlowClient.get(app).postCustom(request).code == SdkConstants.CODE_OK
            }.getOrElse { false }
            if (!ok) SystemChannelBridge.postLive(app, request.title, request.text)
        }
    }

    /** 批量撤岛：本应用在宿主上的全部会话。 */
    @JvmStatic
    fun hideAll(context: Context) {
        val app = context.applicationContext
        lastRequests.clear()
        scope.launch {
            runCatching { NoticeFlowClient.get(app).dismissAll() }
            SystemChannelBridge.stopLive(app)
        }
    }

    private fun isValidSession(sessionId: String): Boolean =
        sessionId.isNotBlank() && sessionPattern.matches(sessionId)
}
