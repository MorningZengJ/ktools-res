package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothSocket
import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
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
    override suspend fun send(data: SyncData) {
        if (sent) throw IllegalStateException("数据已发送，不可重复发送")
        withContext(Dispatchers.IO) {
            Log.d(TAG, "发送数据到 ${socket.remoteDevice?.name ?: socket.remoteDevice?.address}")
            SyncProtocol.send(socket.outputStream, data)
            sent = true
        }
    }

    override suspend fun receive(): SyncData? {
        if (received) throw IllegalStateException("数据已接收，不可重复接收")
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "等待接收数据...")
            val data = SyncProtocol.receive(socket.inputStream)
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
            Log.w(TAG, "关闭蓝牙连接异常", e)
        }
    }
}
