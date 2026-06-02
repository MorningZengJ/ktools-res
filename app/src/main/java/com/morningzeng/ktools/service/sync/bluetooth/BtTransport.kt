package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.service.sync.SyncProtocol
import com.morningzeng.ktools.service.sync.SyncTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 蓝牙同步传输
 *
 * 使用蓝牙经典 SPP 协议（RFCOMM）进行设备间数据交换。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class BtTransport @Inject constructor(
    private val btHelper: BtHelper
) : SyncTransport {

    companion object {
        private const val TAG = "BtTransport"
    }

    override val type = SyncTransportType.BLUETOOTH

    @SuppressLint("MissingPermission")
    override fun startDiscovery(): Flow<SyncDevice> {
        return btHelper.discoverDevices().map { device ->
            SyncDevice(
                id = device.address,
                name = device.name ?: device.address,
                address = device.address,
                transportType = SyncTransportType.BLUETOOTH,
                isConnectable = device.bondState != BluetoothDevice.BOND_NONE
            )
        }
    }

    override fun stopDiscovery() {
        btHelper.bluetoothAdapter?.cancelDiscovery()
    }

    /**
     * 发起同步：连接对端蓝牙设备、交换数据
     */
    @SuppressLint("MissingPermission")
    override suspend fun initiateSync(target: SyncDevice, localData: SyncData): SyncData {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "连接蓝牙设备: ${target.name} (${target.address})")
            val device = btHelper.bluetoothAdapter?.getRemoteDevice(target.address)
                ?: throw IllegalStateException("蓝牙适配器不可用")

            btHelper.bluetoothAdapter?.cancelDiscovery()

            val socket = btHelper.createClientSocket(device)
            try {
                socket.connect()
                Log.d(TAG, "蓝牙连接成功")

                // 先发送本机数据
                SyncProtocol.send(socket.outputStream, localData)
                // 再接收对端数据
                SyncProtocol.receive(socket.inputStream)
                    ?: throw IllegalStateException("未收到对端同步数据")
            } finally {
                try {
                    socket.close()
                } catch (e: Exception) {
                    Log.w(TAG, "关闭蓝牙 socket 异常", e)
                }
            }
        }
    }

    /**
     * 响应同步：启动蓝牙服务端等待连接、交换数据
     */
    @SuppressLint("MissingPermission")
    override suspend fun respondSync(localData: SyncData): Pair<SyncDevice, SyncData> {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "启动蓝牙监听")
            val serverSocket = btHelper.createServerSocket()

            try {
                val socket = serverSocket.accept()
                Log.d(TAG, "蓝牙连接已建立")

                socket.use {
                    // 先接收对端数据
                    val remoteData = SyncProtocol.receive(it.inputStream)
                        ?: throw IllegalStateException("未收到对端同步数据")
                    // 再发送本机数据
                    SyncProtocol.send(it.outputStream, localData)

                    val device = SyncDevice(
                        id = remoteData.deviceId,
                        name = remoteData.deviceName,
                        address = it.remoteDevice?.address ?: "",
                        transportType = SyncTransportType.BLUETOOTH
                    )
                    device to remoteData
                }
            } finally {
                try {
                    serverSocket.close()
                } catch (e: Exception) {
                    Log.w(TAG, "关闭蓝牙服务端异常", e)
                }
            }
        }
    }

    override fun close() {
        btHelper.bluetoothAdapter?.cancelDiscovery()
    }
}
