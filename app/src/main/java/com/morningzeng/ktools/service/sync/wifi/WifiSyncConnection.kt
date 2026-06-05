package com.morningzeng.ktools.service.sync.wifi

import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.service.sync.SyncConnection
import com.morningzeng.ktools.service.sync.SyncProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.Socket

/**
 * WiFi 局域网同步连接句柄
 *
 * 基于 TCP Socket 实现，发送和接收各只能调用一次。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
class WifiSyncConnection(
    private val socket: Socket
) : SyncConnection {

    companion object {
        private const val TAG = "WifiSyncConnection"
    }

    private var sent = false
    private var received = false

    override suspend fun send(data: SyncData) {
        if (sent) throw IllegalStateException("数据已发送，不可重复发送")
        withContext(Dispatchers.IO) {
            Log.d(TAG, "发送数据到 ${socket.remoteSocketAddress}")
            SyncProtocol.send(socket.getOutputStream(), data)
            sent = true
        }
    }

    override suspend fun receive(): SyncData? {
        if (received) throw IllegalStateException("数据已接收，不可重复接收")
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "等待接收数据...")
            val data = SyncProtocol.receive(socket.getInputStream())
            received = true
            data
        }
    }

    override val rawStreams: Pair<InputStream, OutputStream>
        get() = socket.getInputStream() to socket.getOutputStream()

    override fun close() {
        try {
            socket.close()
        } catch (e: Exception) {
            Log.w(TAG, "关闭 WiFi 连接异常", e)
        }
    }
}
