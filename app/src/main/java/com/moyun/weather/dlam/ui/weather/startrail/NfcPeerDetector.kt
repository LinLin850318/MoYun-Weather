package com.moyun.weather.dlam.ui.weather.startrail

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Handler
import android.os.Looper
import kotlin.math.min

/**
 * NFC 邻近设备 / 标签探测（读卡模式）。
 *
 *  - isAvailable(): 无 NFC 硬件或关闭时返回 false（null 安全）；
 *  - start(): 仅在 context 是 Activity 且 isAvailable() 时进入读卡模式；
 *  - 探测到 tag 时，在滚动时间窗内去重累加计数（上限 4）并通过 onPeers 回调；
 *  - setManualPeerCount(): 无 NFC / 探测失败时的兜底，覆盖计数并回调；
 *  所有 NFC 调用均包在 null / isAvailable 判断内，无 NFC 设备绝不崩溃。
 *  回调统一切回主线程派发，避免读卡线程直接触达 UI。
 */
class NfcPeerDetector(
    private val context: Context,
    private val onPeers: (Int) -> Unit
) {
    private val adapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(context)
    private val maxPeers = 4
    private val windowMs = 4000L   // 滚动去重时间窗

    // 时间窗内的去重探测记录（时间戳 + tag id）
    private val detections = mutableListOf<Pair<Long, String>>()

    // 读卡回调统一切回主线程
    private val mainHandler = Handler(Looper.getMainLooper())

    private val readerCallback = NfcAdapter.ReaderCallback { tag ->
        onTagDiscovered(tag)
    }

    /** NFC 是否可用（硬件存在且已开启）。无 NFC 时返回 false。 */
    fun isAvailable(): Boolean {
        return adapter != null && adapter.isEnabled
    }

    /** 进入读卡模式；非 Activity 或不可用时不做任何事（全部 guard）。 */
    fun start() {
        if (context !is Activity) return
        if (!isAvailable()) return
        adapter?.enableReaderMode(
            context,
            readerCallback,
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            null
        )
    }

    /** 退出读卡模式；null 安全。 */
    fun stop() {
        if (context !is Activity) return
        adapter?.disableReaderMode(context)
        detections.clear()
    }

    /**
     * 手动覆盖 peer 计数的兜底路径（无 NFC / 探测失败时使用）。
     * 计数被约束在 0..4 并立即通过 onPeers 回传。
     */
    fun setManualPeerCount(n: Int) {
        emit(n.coerceIn(0, maxPeers))
    }

    private fun onTagDiscovered(tag: Tag) {
        val id = tag.id?.let { bytesToHex(it) } ?: return
        val now = System.currentTimeMillis()
        // 丢弃超出时间窗的旧记录
        detections.removeAll { now - it.first > windowMs }
        // 同一窗口内相同 tag 去重
        if (detections.any { it.second == id }) return
        detections.add(now to id)
        emit(min(detections.size, maxPeers))
    }

    /** 统一在主线程派发计数回调。 */
    private fun emit(count: Int) {
        mainHandler.post { onPeers(count) }
    }

    /** 将 tag id 字节数组转为十六进制串，用于去重。 */
    private fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(((b.toInt() and 0xFF) + 0x100).toString(16).substring(1))
        }
        return sb.toString()
    }
}
