package com.morningzeng.ktools.service.sync

import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.service.DataSyncService
import com.morningzeng.ktools.service.sync.bluetooth.BleAdvertiser
import com.morningzeng.ktools.service.sync.bluetooth.BtTransport
import com.morningzeng.ktools.service.sync.wifi.WifiLanTransport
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
    private val wifiLanTransport: WifiLanTransport,
    private val btTransport: BtTransport,
    private val bleAdvertiser: BleAdvertiser
) {
    companion object {
        private const val TAG = "SyncManager"
        private const val BLE_ADVERTISE_READY_DELAY_MS = 500L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _discoveredDevices = MutableStateFlow<List<SyncDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<SyncDevice>> = _discoveredDevices.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private var discoveryJob: Job? = null
    private var listenJob: Job? = null

    /** 当前活跃的连接句柄，由 establishConnection / acceptConnection 设置 */
    private var activeConnection: SyncConnection? = null

    /** 当前连接的传输类型，用于 acceptConnection 中的 BLE 广播控制 */
    private var activeTransportType: SyncTransportType? = null

    private fun getTransport(type: SyncTransportType): SyncTransport {
        return when (type) {
            SyncTransportType.WIFI_LAN -> wifiLanTransport
            SyncTransportType.BLUETOOTH -> btTransport
        }
    }

    // ==================== 设备发现 ====================

    /**
     * 开始发现设备
     */
    fun startDiscovery(type: SyncTransportType) {
        stopDiscovery()
        _discoveredDevices.value = emptyList()
        _syncState.value = SyncState.Discovering

        discoveryJob = scope.launch {
            val transport = getTransport(type)
            transport.startDiscovery()
                .catch { e ->
                    Log.e(TAG, "设备发现异常", e)
                    _syncState.value = SyncState.Error(e.message ?: "设备发现失败")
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
                Log.e(TAG, "发送方连接失败", e)
                cleanupConnection()
                _syncState.value = SyncState.Error(e.message ?: "连接失败")
            }
        }
    }

    /**
     * 发送方：用户确认后，发送勾选的数据
     */
    fun confirmSend(selection: SyncSelectionResult) {
        val state = _syncState.value as? SyncState.SelectingSend ?: return
        val connection = activeConnection ?: run {
            _syncState.value = SyncState.Error("连接已断开")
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
                Log.d(TAG, "数据已发送: ${filteredData.holidays.size} 条节假日")

                _syncState.value = SyncState.SendComplete(
                    deviceName = state.targetDevice.name,
                    sentHolidays = filteredData.holidays.size,
                    sentConfig = filteredData.justMySocksConfig != null && selection.includeConfig
                )
            } catch (e: Exception) {
                Log.e(TAG, "发送失败", e)
                _syncState.value = SyncState.Error(e.message ?: "发送失败")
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
                        Log.w(TAG, "BLE 广播启动失败，但继续等待 RFCOMM 连接")
                    }
                    delay(BLE_ADVERTISE_READY_DELAY_MS)
                    Log.d(TAG, "BLE 广播已启动，RFCOMM 服务端已就绪")
                }

                val (remoteDevice, connection) = transport.acceptConnection()
                activeConnection = connection

                Log.d(TAG, "连接已建立，等待接收数据...")
                val remoteData = connection.receive()
                    ?: throw IllegalStateException("未收到对端同步数据")
                Log.d(TAG, "数据已接收: ${remoteData.holidays.size} 条节假日, 来自 ${remoteData.deviceName}")

                _syncState.value = SyncState.SelectingRecv(
                    sourceDevice = remoteDevice.copy(name = remoteData.deviceName),
                    remoteData = remoteData
                )
            } catch (e: Exception) {
                Log.e(TAG, "接收方流程失败", e)
                cleanupConnection()
                _syncState.value = SyncState.Error(e.message ?: "等待连接失败")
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
                Log.d(TAG, "数据合并完成: $result")

                _syncState.value = SyncState.RecvComplete(
                    deviceName = state.sourceDevice.name,
                    result = result
                )
            } catch (e: Exception) {
                Log.e(TAG, "合并失败", e)
                _syncState.value = SyncState.Error(e.message ?: "数据合并失败")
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
        wifiLanTransport.close()
        btTransport.close()
        bleAdvertiser.stopAdvertising()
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
        wifiLanTransport.close()
        btTransport.close()
        bleAdvertiser.stopAdvertising()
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
            Log.w(TAG, "关闭连接异常", e)
        }
        activeConnection = null
    }
}
