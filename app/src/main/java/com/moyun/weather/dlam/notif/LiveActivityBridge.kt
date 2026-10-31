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

/**
 * 实时活动桥（LiveActivityBridge）。
 *
 * 对上层业务暴露统一的「实时活动」上岛 API：show / update / hide / wake。
 * 底层优先走外部实况通知宿主 IPC（见 [NoticeFlowClient]）；宿主未安装、未授权
 * 或调用失败时，自动回落到系统通知通道（[SystemChannelBridge]），保证用户在
 * 任何机型上至少能看到一条高优先级的实时通知。
 *
 * 命名约束：本类与方法名不绑定任何具体系统通道品牌；具体落到哪条系统通道
 * （流体云 / 超级岛 / 原子通知 / 胶囊 / 灵动岛 / 通知岛）由宿主与系统服务决定。
 */
object LiveActivityBridge {
    private const val TAG = "LiveActivityBridge"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** 最近一次 show 的请求，供 wake() 重发；key = sessionId。 */
    private val lastRequests = HashMap<String, SdkPostRequest>()

    /** 进程内是否已经调用过 attach。 */
    @Volatile
    private var attached = false

    /**
     * 绑定实况通知宿主并启动心跳。应用启动时调用一次即可；
     * 宿主未安装时静默失败，不影响启动流程。
     */
    @JvmStatic
    fun attach(context: Context) {
        if (attached) return
        attached = true
        val app = context.applicationContext
        runCatching {
            val client = NoticeFlowClient.get(app)
            // 观察连接状态，便于日志/排障；未连上不抛异常。
            client.addConnectionListener { state ->
                when (state) {
                    is ConnectionState.Connected ->
                        Log.i(TAG, "host connected v=${state.version}")
                    is ConnectionState.Reconnecting ->
                        Log.w(TAG, "reconnecting attempt=${state.attempt}")
                    is ConnectionState.Disconnected ->
                        Log.w(TAG, "disconnected reason=${state.reason}")
                    else -> Unit
                }
            }
            client.bind()
            client.startHeartbeat()
        }.onFailure { Log.w(TAG, "attach failed: ${it.message}") }
    }

    /**
     * 发布一条实时活动内容（新建会话）。
     *
     * @param sessionId 会话 ID，更新/撤下时复用同一值
     * @param progress 进度当前值；与 progressMax 同时设置才显示进度条
     */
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
        val request = SdkPostRequest(
            sessionId = sessionId,
            title = title,
            text = text,
            capsule = capsule,
            progress = progress,
            progressMax = progressMax,
            timeoutSec = timeoutSec,
            islandTarget = SdkConstants.ISLAND_TARGET_AUTO,
        )
        lastRequests[sessionId] = request

        // 先走宿主 IPC；失败/不可达时回落到系统通知通道。
        scope.launch {
            val ok = runCatching {
                val r = NoticeFlowClient.get(app).postCustom(request)
                r.code == SdkConstants.CODE_OK
            }.getOrElse { false }

            if (!ok) {
                Log.d(TAG, "host unavailable, fallback to system channel")
                SystemChannelBridge.postLive(app, title, text)
            }
        }
    }

    /** 原地更新已有会话内容（进度/文案）。 */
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
        val base = lastRequests[sessionId] ?: SdkPostRequest(sessionId = sessionId, title = title)
        val request = base.copy(
            title = title,
            text = text,
            progress = progress ?: base.progress,
            progressMax = progressMax ?: base.progressMax,
        )
        lastRequests[sessionId] = request

        scope.launch {
            val ok = runCatching {
                val r = NoticeFlowClient.get(app).update(request)
                r.code == SdkConstants.CODE_OK
            }.getOrElse { false }
            if (!ok) {
                SystemChannelBridge.updateLive(app, title, text)
            }
        }
    }

    /** 撤下指定会话；同时停止系统通道回退通知。 */
    @JvmStatic
    fun hide(context: Context, sessionId: String) {
        val app = context.applicationContext
        lastRequests.remove(sessionId)
        scope.launch {
            runCatching { NoticeFlowClient.get(app).dismiss(sessionId) }
        }
        SystemChannelBridge.stopLive(app)
    }

    /** 唤醒：用最近一次内容重新上岛（岛被系统/通道撤掉后调用）。 */
    @JvmStatic
    fun wake(context: Context, sessionId: String) {
        val request = lastRequests[sessionId] ?: return
        val app = context.applicationContext
        scope.launch {
            runCatching { NoticeFlowClient.get(app).postCustom(request) }
                .onFailure { SystemChannelBridge.postLive(app, request.title, request.text) }
        }
    }
}
