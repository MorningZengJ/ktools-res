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
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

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
     * 从广播的 manufacturer data 中提取经典蓝牙地址用于后续连接。
     */
    @SuppressLint("MissingPermission")
    override fun startDiscovery(): Flow<SyncDevice> {
        return bleScanner.startScan().map { scanResult ->
            val classicAddress = scanResult.classicAddress
            val deviceName = scanResult.deviceName
                ?: scanResult.device.name
                ?: classicAddress
                ?: scanResult.device.address

            Log.d(TAG, "发现设备: $deviceName, " +
                    "BLE=${scanResult.device.address}, " +
                    "经典=${classicAddress ?: "待解析"}")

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
     * 发起同步：连接对端蓝牙设备、交换数据
     *
     * 包含地址解析、配对检查和重试机制，最多重试 [MAX_RETRY_COUNT] 次。
     */
    @SuppressLint("MissingPermission")
    override suspend fun initiateSync(target: SyncDevice, localData: SyncData): SyncData {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "连接蓝牙设备: ${target.name} (${target.address})")

            // 停止扫描，避免干扰
            btHelper.cancelDiscoverySafely()
            bleScanner.stopScan()

            // 解析经典蓝牙地址
            val classicAddress = resolveClassicAddress(target)
            Log.d(TAG, "使用经典地址: $classicAddress (原始: ${target.address})")

            val device = btHelper.bluetoothAdapter?.getRemoteDevice(classicAddress)
                ?: throw IllegalStateException("蓝牙适配器不可用")

            // 确保设备已配对
            Log.d(TAG, "检查设备配对状态...")
            val pairedDevice = btHelper.ensureBonded(device)
                ?: throw IOException("设备配对失败或被拒绝，请在系统蓝牙设置中手动配对后重试")
            Log.d(TAG, "配对成功，设备地址: ${pairedDevice.address}")

            var lastException: Exception? = null

            for (attempt in 1..MAX_RETRY_COUNT) {
                try {
                    Log.d(TAG, "尝试连接 (第 $attempt 次)")
                    val result = connectAndExchange(pairedDevice, localData)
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
     * 解析经典蓝牙地址
     *
     * 如果 target.address 已经是经典地址，直接使用。
     * 否则通过 [BleAddressResolver] 解析。
     */
    private suspend fun resolveClassicAddress(target: SyncDevice): String {
        // 如果地址不是随机地址格式，直接使用
        if (!isRandomBleAddress(target.address)) {
            return target.address
        }

        // 通过 resolver 解析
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

    /**
     * 判断是否为 BLE 随机地址
     *
     * BLE 随机地址的最高两位为 11（二进制），即第一字节的高两位为 11。
     * 或者第一字节高两位为 01（静态随机地址）。
     */
    private fun isRandomBleAddress(address: String): Boolean {
        val firstByte = address.split(":").firstOrNull()?.toIntOrNull(16) ?: return false
        // 高两位为 11 或 01 表示随机地址
        return (firstByte and 0xC0) == 0xC0 || (firstByte and 0xC0) == 0x40
    }

    /**
     * 建立 RFCOMM 连接并交换数据
     *
     * 使用 [CONNECT_TIMEOUT_MS] 控制连接超时，[DATA_EXCHANGE_TIMEOUT_MS] 控制数据交换超时。
     */
    @SuppressLint("MissingPermission")
    private suspend fun connectAndExchange(device: BluetoothDevice, localData: SyncData): SyncData {
        Log.d(TAG, "准备连接设备: ${device.name ?: device.address}, " +
                "bondState=${device.bondState}, " +
                "type=${device.type}, " +
                "address=${device.address}")

        val socket = btHelper.createClientSocket(device)
        try {
            Log.d(TAG, "开始 RFCOMM 连接...")
            val connected = withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    socket.connect()
                    true
                }
            }
            if (connected != true) {
                throw IOException("蓝牙连接超时: ${CONNECT_TIMEOUT_MS / 1000}秒内未能建立连接")
            }
            Log.d(TAG, "蓝牙连接成功")

            val result = withTimeoutOrNull(DATA_EXCHANGE_TIMEOUT_MS) {
                // 先发送本机数据
                SyncProtocol.send(socket.outputStream, localData)
                Log.d(TAG, "本机数据已发送")

                // 再接收对端数据
                val remoteData = SyncProtocol.receive(socket.inputStream)
                    ?: throw IllegalStateException("未收到对端同步数据")
                Log.d(TAG, "对端数据已接收")
                remoteData
            }
            return result ?: throw IOException("数据交换超时: ${DATA_EXCHANGE_TIMEOUT_MS / 1000}秒内未完成数据传输")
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
     *
     * 使用 [CONNECT_TIMEOUT_MS] 控制 accept 超时，[DATA_EXCHANGE_TIMEOUT_MS] 控制数据交换超时。
     */
    @SuppressLint("MissingPermission")
    override suspend fun respondSync(localData: SyncData): Pair<SyncDevice, SyncData> {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "启动蓝牙监听，创建 RFCOMM 服务端 socket...")
            val serverSocket = btHelper.createServerSocket()
            Log.d(TAG, "RFCOMM 服务端 socket 已创建，等待连接...")

            try {
                val socket = withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                    Log.d(TAG, "阻塞等待 accept()...")
                    serverSocket.accept()
                } ?: throw IOException("等待客户端连接超时: ${CONNECT_TIMEOUT_MS / 1000}秒内无设备连接")
                Log.d(TAG, "蓝牙连接已建立: ${socket.remoteDevice?.address}, " +
                        "bondState=${socket.remoteDevice?.bondState}")

                try {
                    val result = withTimeoutOrNull(DATA_EXCHANGE_TIMEOUT_MS) {
                        // 先接收对端数据
                        Log.d(TAG, "等待接收对端数据...")
                        val remoteData = SyncProtocol.receive(socket.inputStream)
                            ?: throw IllegalStateException("未收到对端同步数据")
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
                    }
                    result ?: throw IOException("数据交换超时: ${DATA_EXCHANGE_TIMEOUT_MS / 1000}秒内未完成数据传输")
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
