package com.morningzeng.ktools.service.sync.wifi

import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.TransferProgress
import com.morningzeng.ktools.model.dto.TransferPhase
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
 * 支持传输进度回调。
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

    override suspend fun send(data: SyncData, onProgress: (TransferProgress) -> Unit) {
        if (sent) throw IllegalStateException("Data already sent, cannot send again")
        withContext(Dispatchers.IO) {
            Log.d(TAG, "Sending data to ${socket.remoteSocketAddress}")
            SyncProtocol.send(socket.getOutputStream(), data) { bytesWritten ->
                onProgress(TransferProgress(bytesTransferred = bytesWritten, totalBytes = bytesWritten, phase = TransferPhase.SENDING))
            }
            sent = true
        }
    }

    override suspend fun receive(onProgress: (TransferProgress) -> Unit): SyncData? {
        if (received) throw IllegalStateException("Data already received, cannot receive again")
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "Waiting to receive data...")
            val data = SyncProtocol.receive(socket.getInputStream()) { bytesRead, totalBytes ->
                onProgress(TransferProgress(bytesTransferred = bytesRead, totalBytes = totalBytes, phase = TransferPhase.RECEIVING))
            }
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
            Log.w(TAG, "Close WiFi connection error", e)
        }
    }
}
