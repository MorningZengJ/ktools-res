package com.morningzeng.ktools.service.sync

import android.util.Log
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.service.DataSyncService
import com.morningzeng.ktools.service.common.ConnectionLifecycleManager
import com.morningzeng.ktools.service.sync.bluetooth.BleAdvertiser
import com.morningzeng.ktools.service.sync.bluetooth.BtTransport
import com.morningzeng.ktools.service.sync.wifi.WifiLanTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 同步管理器
 *
 * 协调设备发现、连接、数据传输和合并的完整同步流程。
 * 支持发送方/接收方单向同步模式：
 * - 发送方：发现设备 → 连接 → 展示本机数据（用户选择） → 发送勾选的数据
 * - 接收方：等待连接 → 接收远端数据 → 展示（用户选择） → 合并勾选的数据
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class SyncManager @Inject constructor(
    private val dataSyncService: DataSyncService,
    wifiLanTransport: WifiLanTransport,
    btTransport: BtTransport,
    bleAdvertiser: BleAdvertiser
) : ConnectionLifecycleManager(wifiLanTransport, btTransport, bleAdvertiser) {

    companion object {
        private const val TAG = "SyncManager"
    }

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    /** 当前活跃的连接句柄，由 establishConnection / acceptConnection 设置 */
    private var activeConnection: SyncConnection? = null

    /** 当前连接的传输类型，用于 acceptConnection 中的 BLE 广播控制 */
    private var activeTransportType: SyncTransportType? = null

    // ==================== 设备发现 ====================

    /**
     * 开始发现设备
     */
    fun startDiscovery(type: SyncTransportType) {
        stopDiscovery()
        clearDiscoveredDevices()
        _syncState.value = SyncState.Discovering

        discoveryJob = scope.launch {
            getTransport(type).startDiscovery()
                .catch { e ->
                    Log.e(TAG, "Device discovery failed", e)
                    _syncState.value = SyncState.Error(R.string.error_device_discovery_failed)
                }
                .collect { device ->
                    addDiscoveredDevice(device)
                }
        }
    }

    /**
     * 停止发现
     */
    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        if (_syncState.value is SyncState.Discovering) {
            _syncState.value = SyncState.Idle
        }
    }

    // ==================== 发送方流程 ====================

    /**
     * 发送方：连接目标设备，进入数据选择状态
     *
     * 建立连接后暂停，等待用户在 UI 上勾选数据后调用 [confirmSend]。
     */
    fun connectAsSender(device: SyncDevice) {
        stopDiscovery()
        _syncState.value = SyncState.Connecting(device.name)
        activeTransportType = device.transportType

        scope.launch {
            try {
                val transport = getTransport(device.transportType)
                val connection = transport.establishConnection(device)
                activeConnection = connection

                val localData = dataSyncService.buildSyncData()
                _syncState.value = SyncState.SelectingSend(
                    targetDevice = device,
                    localData = localData
                )
            } catch (e: Exception) {
                Log.e(TAG, "Sender connection failed", e)
                cleanupConnection()
                _syncState.value = SyncState.Error(R.string.error_connection_failed)
            }
        }
    }

    /**
     * 发送方：用户确认后，发送勾选的数据
     */
    fun confirmSend(selection: SyncSelectionResult) {
        val state = _syncState.value as? SyncState.SelectingSend ?: return
        val connection = activeConnection ?: run {
            _syncState.value = SyncState.Error(R.string.error_connection_disconnected)
            return
        }

        _syncState.value = SyncState.Sending(state.targetDevice.name)

        scope.launch {
            try {
                val filteredData = dataSyncService.buildFilteredSyncData(
                    state.localData,
                    selection.selectedHolidayIds,
                    selection.includeConfig
                )
                connection.send(filteredData)
                Log.d(TAG, "Data sent: ${filteredData.holidays.size} holidays")

                _syncState.value = SyncState.SendComplete(
                    deviceName = state.targetDevice.name,
                    sentHolidays = filteredData.holidays.size,
                    sentConfig = filteredData.justMySocksConfig != null && selection.includeConfig
                )
            } catch (e: Exception) {
                Log.e(TAG, "Send failed", e)
                _syncState.value = SyncState.Error(R.string.error_send_failed)
            } finally {
                cleanupConnection()
            }
        }
    }

    // ==================== 接收方流程 ====================

    /**
     * 接收方：进入监听模式
     *
     * 等待对端连接，连接建立后接收数据并进入选择状态。
     * 蓝牙模式下同时启动 BLE 广播。
     */
    fun startListening(type: SyncTransportType) {
        stopListening()
        _syncState.value = SyncState.Listening
        activeTransportType = type

        listenJob = scope.launch {
            try {
                val transport = getTransport(type)

                if (type == SyncTransportType.BLUETOOTH) {
                    if (!bleAdvertiser.startAdvertising()) {
                        Log.w(TAG, "BLE advertising failed, but continuing to wait for RFCOMM connection")
                    }
                    kotlinx.coroutines.delay(com.morningzeng.ktools.service.sync.bluetooth.BleConstants.ADVERTISE_READY_DELAY_MS)
                    Log.d(TAG, "BLE advertising started, RFCOMM server ready")
                }

                val (remoteDevice, connection) = transport.acceptConnection()
                activeConnection = connection

                Log.d(TAG, "Connection established, waiting to receive data...")
                val remoteData = connection.receive()
                    ?: throw IllegalStateException("No sync data received from remote")
                Log.d(TAG, "Data received: ${remoteData.holidays.size} holidays from ${remoteData.deviceName}")

                _syncState.value = SyncState.SelectingRecv(
                    sourceDevice = remoteDevice.copy(name = remoteData.deviceName),
                    remoteData = remoteData
                )
            } catch (e: Exception) {
                Log.e(TAG, "Receiver flow failed", e)
                cleanupConnection()
                _syncState.value = SyncState.Error(R.string.error_wait_connection_failed)
            } finally {
                if (type == SyncTransportType.BLUETOOTH) {
                    bleAdvertiser.stopAdvertising()
                }
            }
        }
    }

    /**
     * 接收方：用户确认后，合并勾选的数据
     */
    fun confirmReceive(selection: SyncSelectionResult) {
        val state = _syncState.value as? SyncState.SelectingRecv ?: return

        _syncState.value = SyncState.Receiving(state.sourceDevice.name)

        scope.launch {
            try {
                val filteredData = dataSyncService.buildFilteredSyncData(
                    state.remoteData,
                    selection.selectedHolidayIds,
                    selection.includeConfig
                )
                val result = dataSyncService.mergeByMode(
                    filteredData,
                    selection.mergeMode,
                    selection.includeConfig
                )
                Log.d(TAG, "Data merge completed: $result")

                _syncState.value = SyncState.RecvComplete(
                    deviceName = state.sourceDevice.name,
                    result = result
                )
            } catch (e: Exception) {
                Log.e(TAG, "Merge failed", e)
                _syncState.value = SyncState.Error(R.string.error_merge_failed)
            } finally {
                cleanupConnection()
            }
        }
    }

    /**
     * 停止监听
     */
    fun stopListening() {
        listenJob?.cancel()
        listenJob = null
        cleanupConnection()
        closeTransports()
        if (_syncState.value is SyncState.Listening) {
            _syncState.value = SyncState.Idle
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
        cleanupConnection()
        closeTransports()
        _syncState.value = SyncState.Idle
    }

    /**
     * 重置状态为 Idle
     */
    fun resetState() {
        _syncState.value = SyncState.Idle
    }

    /**
     * 清理连接句柄
     */
    private fun cleanupConnection() {
        try {
            activeConnection?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to close connection", e)
        }
        activeConnection = null
    }
}
