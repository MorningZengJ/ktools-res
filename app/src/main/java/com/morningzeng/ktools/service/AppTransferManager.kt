package com.morningzeng.ktools.service

import android.content.Context
import android.util.Log
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.model.dto.AppTransferRequest
import com.morningzeng.ktools.model.dto.AppTransferResult
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.AppTransferState
import com.morningzeng.ktools.service.sync.SyncConnection
import com.morningzeng.ktools.service.sync.bluetooth.BleAdvertiser
import com.morningzeng.ktools.service.sync.bluetooth.BtTransport
import com.morningzeng.ktools.service.sync.wifi.WifiLanTransport
import com.morningzeng.ktools.service.transfer.AppTransferConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.ServerSocket
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 应用传输管理器
 *
 * 协调应用传输的完整流程：
 * - 发送方：发现设备 → 选择应用 → 连接 → 发送 APK 文件
 * - 接收方：等待连接 → 接收 APK 文件 → 触发安装
 *
 * 复用 [WifiLanTransport] 和 [BtTransport] 的设备发现与连接能力，
 * 通过 [SyncConnection.rawStreams] 获取底层流，使用 [AppTransferConnection] 进行 APK 文件传输。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class AppTransferManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val wifiLanTransport: WifiLanTransport,
    private val btTransport: BtTransport,
    private val bleAdvertiser: BleAdvertiser
) {
    companion object {
        private const val TAG = "AppTransferManager"
        private const val BLE_ADVERTISE_READY_DELAY_MS = 500L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _transferState = MutableStateFlow<AppTransferState>(AppTransferState.Idle)
    val transferState: StateFlow<AppTransferState> = _transferState.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<SyncDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<SyncDevice>> = _discoveredDevices.asStateFlow()

    private var discoveryJob: Job? = null
    private var listenJob: Job? = null
    private var activeSyncConnection: SyncConnection? = null
    private var activeTransferConnection: AppTransferConnection? = null

    /** 最近一次接收的请求信息 */
    private var _lastReceivedRequest: AppTransferRequest? = null
    val lastReceivedRequest: AppTransferRequest? get() = _lastReceivedRequest

    /** 最近一次接收的文件列表 */
    private var _lastReceivedFiles: List<File> = emptyList()
    val lastReceivedFiles: List<File> get() = _lastReceivedFiles

    private val deviceId: String
        get() = android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )

    private val deviceName: String
        get() = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"

    private fun getTransport(type: SyncTransportType) = when (type) {
        SyncTransportType.WIFI_LAN -> wifiLanTransport
        SyncTransportType.BLUETOOTH -> btTransport
    }

    // ==================== 设备发现 ====================

    /**
     * 开始发现设备
     */
    fun startDiscovery(type: SyncTransportType) {
        stopDiscovery()
        _discoveredDevices.value = emptyList()
        _transferState.value = AppTransferState.Discovering

        discoveryJob = scope.launch {
            getTransport(type).startDiscovery()
                .catch { e ->
                    Log.e(TAG, "设备发现异常", e)
                    _transferState.value = AppTransferState.Error(e.message ?: "设备发现失败")
                }
                .collect { device ->
                    val current = _discoveredDevices.value.toMutableList()
                    if (current.none { it.id == device.id }) {
                        current.add(device)
                        _discoveredDevices.value = current
                    }
                }
        }
    }

    /**
     * 停止发现
     */
    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        if (_transferState.value is AppTransferState.Discovering) {
            _transferState.value = AppTransferState.Idle
        }
    }

    // ==================== 发送方流程 ====================

    /**
     * 发送方：连接目标设备并发送 APK 文件
     *
     * @param targetDevice 目标设备
     * @param selectedApps 用户选择的应用列表
     */
    fun startSending(targetDevice: SyncDevice, selectedApps: List<AppInfo>) {
        stopDiscovery()
        _transferState.value = AppTransferState.Connecting(targetDevice.name)

        scope.launch {
            var syncConn: SyncConnection? = null
            var transferConn: AppTransferConnection? = null
            try {
                // 1. 通过现有传输层建立连接
                val transport = getTransport(targetDevice.transportType)
                syncConn = transport.establishConnection(targetDevice)
                activeSyncConnection = syncConn

                // 2. 获取底层流，创建传输连接
                val (input, output) = syncConn.rawStreams
                transferConn = AppTransferConnection(input, output)
                activeTransferConnection = transferConn

                // 3. 构建传输请求
                val request = AppTransferRequest(
                    senderDeviceId = deviceId,
                    senderDeviceName = deviceName,
                    apps = selectedApps,
                    transferId = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis()
                )

                // 4. 发送
                _transferState.value = AppTransferState.Sending(
                    deviceName = targetDevice.name,
                    progress = 0f,
                    currentAppName = selectedApps.firstOrNull()?.appName ?: ""
                )

                transferConn.sendTransfer(request, selectedApps) { appName, bytesSent, totalBytes ->
                    val progress = if (totalBytes > 0) bytesSent.toFloat() / totalBytes else 0f
                    _transferState.value = AppTransferState.Sending(
                        deviceName = targetDevice.name,
                        progress = progress,
                        currentAppName = appName
                    )
                }

                // 5. 完成
                _transferState.value = AppTransferState.TransferComplete(
                    deviceName = targetDevice.name,
                    result = AppTransferResult(
                        successCount = selectedApps.size,
                        failCount = 0,
                        errors = emptyList()
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "发送失败", e)
                _transferState.value = AppTransferState.Error(e.message ?: "发送失败")
            } finally {
                transferConn?.close()
                syncConn?.close()
                activeTransferConnection = null
                activeSyncConnection = null
            }
        }
    }

    // ==================== 接收方流程 ====================

    /**
     * 接收方：开始监听，等待发送方连接
     *
     * @param type 传输类型
     */
    fun startReceiving(type: SyncTransportType) {
        stopListening()
        _transferState.value = AppTransferState.Listening
        val transport = getTransport(type)

        listenJob = scope.launch {
            try {
                // 蓝牙模式下启动 BLE 广播
                if (type == SyncTransportType.BLUETOOTH) {
                    if (!bleAdvertiser.startAdvertising()) {
                        Log.w(TAG, "BLE 广播启动失败，但继续等待 RFCOMM 连接")
                    }
                    delay(BLE_ADVERTISE_READY_DELAY_MS)
                }

                // 通过现有传输层等待连接
                val (remoteDevice, syncConn) = transport.acceptConnection()
                activeSyncConnection = syncConn

                // 获取底层流，创建传输连接
                val (input, output) = syncConn.rawStreams
                val transferConn = AppTransferConnection(input, output)
                activeTransferConnection = transferConn

                // 接收数据
                _transferState.value = AppTransferState.Receiving(
                    deviceName = remoteDevice.name,
                    progress = 0f,
                    currentAppName = ""
                )

                val targetDir = File(context.cacheDir, Constants.AppTransfer.APK_TRANSFER_DIR)
                if (targetDir.exists()) {
                    targetDir.listFiles()?.forEach { it.delete() }
                }

                val senderDeviceName = remoteDevice.name
                val (request, receivedFiles) = transferConn.receiveTransfer(targetDir) { appName, bytesReceived, totalBytes ->
                    val progress = if (totalBytes > 0) bytesReceived.toFloat() / totalBytes else 0f
                    _transferState.value = AppTransferState.Receiving(
                        deviceName = senderDeviceName,
                        progress = progress,
                        currentAppName = appName
                    )
                }

                Log.d(TAG, "接收完成: ${receivedFiles.size} 个 APK, 来自 ${request.senderDeviceName}")

                _lastReceivedRequest = request
                _lastReceivedFiles = receivedFiles

                _transferState.value = AppTransferState.TransferComplete(
                    deviceName = request.senderDeviceName,
                    result = AppTransferResult(
                        successCount = receivedFiles.size,
                        failCount = request.apps.size - receivedFiles.size,
                        errors = emptyList()
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "接收失败", e)
                _transferState.value = AppTransferState.Error(e.message ?: "接收失败")
            } finally {
                if (type == SyncTransportType.BLUETOOTH) {
                    bleAdvertiser.stopAdvertising()
                }
                cleanupConnections()
            }
        }
    }

    /**
     * 停止监听
     */
    fun stopListening() {
        listenJob?.cancel()
        listenJob = null
        cleanupConnections()
        bleAdvertiser.stopAdvertising()
        wifiLanTransport.close()
        btTransport.close()
        if (_transferState.value is AppTransferState.Listening) {
            _transferState.value = AppTransferState.Idle
        }
    }

    // ==================== 通用 ====================

    /**
     * 取消当前操作并重置状态
     */
    fun cancelAndReset() {
        stopDiscovery()
        listenJob?.cancel()
        listenJob = null
        cleanupConnections()
        wifiLanTransport.close()
        btTransport.close()
        bleAdvertiser.stopAdvertising()
        _transferState.value = AppTransferState.Idle
    }

    /**
     * 重置状态为 Idle
     */
    fun resetState() {
        _transferState.value = AppTransferState.Idle
    }

    private fun cleanupConnections() {
        try {
            activeTransferConnection?.close()
        } catch (e: Exception) {
            Log.w(TAG, "关闭传输连接异常", e)
        }
        activeTransferConnection = null

        try {
            activeSyncConnection?.close()
        } catch (e: Exception) {
            Log.w(TAG, "关闭同步连接异常", e)
        }
        activeSyncConnection = null
    }
}
