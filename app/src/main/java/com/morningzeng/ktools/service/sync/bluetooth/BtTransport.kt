package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.util.Log
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.service.sync.SyncConnection
import com.morningzeng.ktools.service.sync.SyncTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * 蓝牙同步传输
 *
 * 使用 BLE 扫描发现设备，使用蓝牙经典 SPP 协议（RFCOMM）进行数据交换。
 * BLE 仅用于设备发现（广播/扫描 KTools Service UUID），数据传输仍使用 RFCOMM。
 *
 * 通过 [BleAddressResolver] 将 BLE 随机地址解析为经典蓝牙地址，
 * 确保配对和 RFCOMM 连接使用正确的公共地址。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class BtTransport @Inject constructor(
    private val btHelper: BtHelper,
    private val bleScanner: BleScanner,
    private val addressResolver: BleAddressResolver
) : SyncTransport {

    companion object {
        private const val TAG = "BtTransport"

        /** RFCOMM 连接超时时间（毫秒） */
        private const val CONNECT_TIMEOUT_MS = 15_000L

        /** 连接重试次数 */
        private const val MAX_RETRY_COUNT = 2

        /** 重试间隔（毫秒） */
        private const val RETRY_DELAY_MS = 1_000L
    }

    override val type = SyncTransportType.BLUETOOTH

    /**
     * 启动 BLE 扫描发现设备
     */
    @SuppressLint("MissingPermission")
    override fun startDiscovery(): Flow<SyncDevice> {
        return bleScanner.startScan().map { scanResult ->
            val classicAddress = scanResult.classicAddress
            val deviceName = scanResult.deviceName
                ?: scanResult.device.name
                ?: classicAddress
                ?: scanResult.device.address

            Log.d(
                TAG, "发现设备: $deviceName, " +
                        "BLE=${scanResult.device.address}, " +
                        "经典=${classicAddress ?: "待解析"}"
            )

            SyncDevice(
                id = classicAddress ?: scanResult.device.address,
                name = deviceName,
                address = classicAddress ?: scanResult.device.address,
                transportType = SyncTransportType.BLUETOOTH,
                isConnectable = true
            )
        }
    }

    override fun stopDiscovery() {
        bleScanner.stopScan()
    }

    /**
     * 建立连接（发起方）
     *
     * 连接对端蓝牙设备，返回 [SyncConnection] 句柄。
     * 包含地址解析、配对检查和重试机制。
     */
    @SuppressLint("MissingPermission")
    override suspend fun establishConnection(target: SyncDevice): SyncConnection {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "连接蓝牙设备: ${target.name} (${target.address})")

            btHelper.cancelDiscoverySafely()
            bleScanner.stopScan()

            val classicAddress = resolveClassicAddress(target)
            Log.d(TAG, "使用经典地址: $classicAddress (原始: ${target.address})")

            val device = btHelper.bluetoothAdapter?.getRemoteDevice(classicAddress)
                ?: throw IllegalStateException("蓝牙适配器不可用")

            Log.d(TAG, "检查设备配对状态...")
            val pairedDevice = btHelper.ensureBonded(device)
                ?: throw IOException("设备配对失败或被拒绝，请在系统蓝牙设置中手动配对后重试")
            Log.d(TAG, "配对成功，设备地址: ${pairedDevice.address}")

            var lastException: Exception? = null

            for (attempt in 1..MAX_RETRY_COUNT) {
                try {
                    Log.d(TAG, "尝试连接 (第 $attempt 次)")
                    val socket = connectSocket(pairedDevice)
                    return@withContext BtSyncConnection(socket)
                } catch (e: Exception) {
                    lastException = e
                    Log.w(TAG, "连接失败 (第 $attempt 次): ${e.message}")
                    if (attempt < MAX_RETRY_COUNT) {
                        delay(RETRY_DELAY_MS.milliseconds)
                    }
                }
            }

            throw lastException ?: IllegalStateException("连接失败")
        }
    }

    /**
     * 等待连接（监听方）
     *
     * 启动 RFCOMM 服务端等待连接，返回连接句柄和对端设备信息。
     */
    @SuppressLint("MissingPermission")
    override suspend fun acceptConnection(): Pair<SyncDevice, SyncConnection> {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "启动蓝牙监听，创建 RFCOMM 服务端 socket...")
            val serverSocket = btHelper.createServerSocket()
            Log.d(TAG, "RFCOMM 服务端 socket 已创建，等待连接...")

            try {
                val socket = withTimeoutOrNull(CONNECT_TIMEOUT_MS.milliseconds) {
                    Log.d(TAG, "阻塞等待 accept()...")
                    serverSocket.accept()
                }
                    ?: throw IOException("等待客户端连接超时: ${CONNECT_TIMEOUT_MS / 1000}秒内无设备连接")
                Log.d(TAG, "蓝牙连接已建立: ${socket.remoteDevice?.address}")

                val device = SyncDevice(
                    id = socket.remoteDevice?.address ?: "",
                    name = socket.remoteDevice?.name ?: socket.remoteDevice?.address ?: "",
                    address = socket.remoteDevice?.address ?: "",
                    transportType = SyncTransportType.BLUETOOTH
                )

                // 关闭 server socket，不再接受新连接
                serverSocket.close()

                device to BtSyncConnection(socket) as SyncConnection
            } catch (e: Exception) {
                try {
                    serverSocket.close()
                } catch (_: Exception) {
                }
                throw e
            }
        }
    }

    private suspend fun resolveClassicAddress(target: SyncDevice): String {
        if (!isRandomBleAddress(target.address)) {
            return target.address
        }

        val scanResult = BleScanResult(
            device = btHelper.bluetoothAdapter!!.getRemoteDevice(target.address),
            classicAddress = null,
            deviceName = target.name
        )
        return addressResolver.resolve(scanResult)
            ?: throw IOException(
                "无法解析设备经典蓝牙地址。\n" +
                        "请先在系统蓝牙设置中手动配对「${target.name}」，然后重试。"
            )
    }

    private fun isRandomBleAddress(address: String): Boolean {
        val firstByte = address.split(":").firstOrNull()?.toIntOrNull(16) ?: return false
        return (firstByte and 0xC0) == 0xC0 || (firstByte and 0xC0) == 0x40
    }

    /**
     * 建立 RFCOMM 连接并返回 socket
     */
    @SuppressLint("MissingPermission")
    private suspend fun connectSocket(device: BluetoothDevice): android.bluetooth.BluetoothSocket {
        val socket = btHelper.createClientSocket(device)
        try {
            Log.d(TAG, "开始 RFCOMM 连接...")
            val connected = withTimeoutOrNull(CONNECT_TIMEOUT_MS.milliseconds) {
                withContext(Dispatchers.IO) {
                    socket.connect()
                    true
                }
            }
            if (connected != true) {
                socket.close()
                throw IOException("蓝牙连接超时: ${CONNECT_TIMEOUT_MS / 1000}秒内未能建立连接")
            }
            Log.d(TAG, "蓝牙连接成功")
            return socket
        } catch (e: Exception) {
            try {
                socket.close()
            } catch (_: Exception) {
            }
            throw e
        }
    }

    override fun close() {
        btHelper.cancelDiscoverySafely()
        bleScanner.stopScan()
    }
}
