package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothSocket
import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.TransferProgress
import com.morningzeng.ktools.service.sync.SyncConnection
import com.morningzeng.ktools.service.sync.SyncProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

/**
 * 蓝牙同步连接句柄
 *
 * 基于 RFCOMM BluetoothSocket 实现，发送和接收各只能调用一次。
 * 支持传输进度回调。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
class BtSyncConnection(
    private val socket: BluetoothSocket
) : SyncConnection {

    companion object {
        private const val TAG = "BtSyncConnection"
    }

    private var sent = false
    private var received = false

    @SuppressLint("MissingPermission")
    override suspend fun send(data: SyncData, onProgress: (TransferProgress) -> Unit) {
        if (sent) throw IllegalStateException("Data already sent, cannot send again")
        withContext(Dispatchers.IO) {
            Log.d(TAG, "Sending data to ${socket.remoteDevice?.name ?: socket.remoteDevice?.address}")
            SyncProtocol.send(socket.outputStream, data) { bytesWritten ->
                onProgress(TransferProgress(bytesTransferred = bytesWritten, totalBytes = bytesWritten, phase = com.morningzeng.ktools.model.dto.TransferPhase.SENDING))
            }
            sent = true
        }
    }

    override suspend fun receive(onProgress: (TransferProgress) -> Unit): SyncData? {
        if (received) throw IllegalStateException("Data already received, cannot receive again")
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "Waiting to receive data...")
            val data = SyncProtocol.receive(socket.inputStream) { bytesRead, totalBytes ->
                onProgress(TransferProgress(bytesTransferred = bytesRead, totalBytes = totalBytes, phase = com.morningzeng.ktools.model.dto.TransferPhase.RECEIVING))
            }
            received = true
            data
        }
    }

    override val rawStreams: Pair<InputStream, OutputStream>
        get() = socket.inputStream to socket.outputStream

    override fun close() {
        try {
            socket.close()
        } catch (e: Exception) {
            Log.w(TAG, "Close BT connection error", e)
        }
    }
}
