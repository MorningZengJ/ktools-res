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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 蓝牙同步传输
 *
 * 使用 BLE 扫描发现设备，使用蓝牙经典 SPP 协议（RFCOMM）进行数据交换。
 * BLE 仅用于设备发现（广播/扫描 KTools Service UUID），数据传输仍使用 RFCOMM。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */

@Singleton
class BtTransport @Inject constructor(
    private val btHelper: BtHelper,
    private val bleScanner: BleScanner
) : SyncTransport {

    companion object {
        private const val TAG = "BtTransport"

        /** RFCOMM 连接超时时间（毫秒） */
        private const val CONNECT_TIMEOUT_MS = 15_000L

        /** 数据交换超时时间（毫秒） */
        private const val DATA_EXCHANGE_TIMEOUT_MS = 30_000L

        /** 连接重试次数 */
        private const val MAX_RETRY_COUNT = 2

        /** 重试间隔（毫秒） */
        private const val RETRY_DELAY_MS = 1_000L
    }

    override val type = SyncTransportType.BLUETOOTH

    /**
     * 启动 BLE 扫描发现设备
     *
     * 使用 BLE 扫描过滤 KTools Service UUID，只发现正在等待连接的 KTools 设备。
     */
    @SuppressLint("MissingPermission")
    override fun startDiscovery(): Flow<SyncDevice> {
        return bleScanner.startScan().map { device ->
            SyncDevice(
                id = device.address,
                name = device.name ?: device.address,
                address = device.address,
                transportType = SyncTransportType.BLUETOOTH,
                isConnectable = true  // BLE 扫描到的设备都是可连接的
            )
        }
    }

    override fun stopDiscovery() {
        bleScanner.stopScan()
    }

    /**
     * 发起同步：连接对端蓝牙设备、交换数据
     *
     * 包含重试机制，最多重试 [MAX_RETRY_COUNT] 次。
     */
    @SuppressLint("MissingPermission")
    override suspend fun initiateSync(target: SyncDevice, localData: SyncData): SyncData {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "连接蓝牙设备: ${target.name} (${target.address})")
            val device = btHelper.bluetoothAdapter?.getRemoteDevice(target.address)
                ?: throw IllegalStateException("蓝牙适配器不可用")

            btHelper.cancelDiscoverySafely()
            // 停止 BLE 扫描，避免干扰 RFCOMM 连接
            bleScanner.stopScan()

            var lastException: Exception? = null

            for (attempt in 1..MAX_RETRY_COUNT) {
                try {
                    Log.d(TAG, "尝试连接 (第 $attempt 次)")
                    val result = connectAndExchange(device, localData)
                    return@withContext result
                } catch (e: Exception) {
                    lastException = e
                    Log.w(TAG, "连接失败 (第 $attempt 次): ${e.message}")
                    if (attempt < MAX_RETRY_COUNT) {
                        delay(RETRY_DELAY_MS)
                    }
                }
            }

            throw lastException ?: IllegalStateException("连接失败")
        }
    }

    /**
     * 建立 RFCOMM 连接并交换数据
     */
    @SuppressLint("MissingPermission")
    private suspend fun connectAndExchange(device: BluetoothDevice, localData: SyncData): SyncData {
        val socket = btHelper.createClientSocket(device)
        try {
            // 设置连接超时
            socket.connect()
            Log.d(TAG, "蓝牙连接成功")

            // 设置数据传输超时
            socket.soTimeout = DATA_EXCHANGE_TIMEOUT_MS.toInt()

            // 先发送本机数据
            SyncProtocol.send(socket.outputStream, localData)
            Log.d(TAG, "本机数据已发送")

            // 再接收对端数据
            val remoteData = SyncProtocol.receive(socket.inputStream)
            if (remoteData == null) {
                Log.e(TAG, "未收到对端同步数据，可能是对端关闭了连接或协议不匹配")
                throw IllegalStateException("未收到对端同步数据")
            }
            Log.d(TAG, "对端数据已接收")
            return remoteData
        } finally {
            try {
                socket.close()
            } catch (e: Exception) {
                Log.w(TAG, "关闭蓝牙 socket 异常", e)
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
                Log.d(TAG, "等待客户端连接...")
                val socket = serverSocket.accept()
                Log.d(TAG, "蓝牙连接已建立: ${socket.remoteDevice?.address}")

                // 设置数据传输超时
                socket.soTimeout = DATA_EXCHANGE_TIMEOUT_MS.toInt()

                try {
                    // 先接收对端数据
                    Log.d(TAG, "等待接收对端数据...")
                    val remoteData = SyncProtocol.receive(socket.inputStream)
                    if (remoteData == null) {
                        Log.e(TAG, "未收到对端同步数据")
                        throw IllegalStateException("未收到对端同步数据")
                    }
                    Log.d(TAG, "对端数据已接收: ${remoteData.deviceName}")

                    // 再发送本机数据
                    Log.d(TAG, "发送本机数据...")
                    SyncProtocol.send(socket.outputStream, localData)
                    Log.d(TAG, "本机数据已发送")

                    val device = SyncDevice(
                        id = remoteData.deviceId,
                        name = remoteData.deviceName,
                        address = socket.remoteDevice?.address ?: "",
                        transportType = SyncTransportType.BLUETOOTH
                    )
                    device to remoteData
                } finally {
                    try {
                        socket.close()
                    } catch (e: Exception) {
                        Log.w(TAG, "关闭蓝牙连接异常", e)
                    }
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
        btHelper.cancelDiscoverySafely()
        bleScanner.stopScan()
    }
}
