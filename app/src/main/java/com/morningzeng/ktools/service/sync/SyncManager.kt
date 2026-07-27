package com.morningzeng.ktools.service.sync

import android.util.Log
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncSelectionConfig
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.dto.TransferProgress
import com.morningzeng.ktools.model.entity.SyncHistory
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncDirection
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.service.DataSyncService
import com.morningzeng.ktools.service.common.ConnectionLifecycleManager
import com.morningzeng.ktools.service.repository.SyncHistoryRepository
import com.morningzeng.ktools.service.sync.bluetooth.BleAdvertiser
import com.morningzeng.ktools.service.sync.bluetooth.BtTransport
import com.morningzeng.ktools.service.sync.wifi.WifiLanTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 同步管理器
 *
 * 协调设备发现、连接、数据传输和合并的完整同步流程。
 * 支持发送方/接收方单向同步模式。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class SyncManager @Inject constructor(
    private val dataSyncService: DataSyncService,
    private val historyRepository: SyncHistoryRepository,
    wifiLanTransport: WifiLanTransport,
    btTransport: BtTransport,
    bleAdvertiser: BleAdvertiser
) : ConnectionLifecycleManager(wifiLanTransport, btTransport, bleAdvertiser) {

    companion object {
        private const val TAG = "SyncManager"
        private const val MAX_RETRIES = 3
        private const val RETRY_DELAY_MS = 1000L
    }

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    /** 当前活跃的连接句柄 */
    private var activeConnection: SyncConnection? = null

    /** 当前连接的传输类型 */
    private var activeTransportType: SyncTransportType? = null

    /** 缓存接收到的远程数据 */
    private var cachedRemoteData: SyncData? = null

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

        _syncState.value = SyncState.SendingProgress(state.targetDevice.name, TransferProgress())

        scope.launch {
            var lastError: Exception? = null
            for (attempt in 1..MAX_RETRIES) {
                try {
                    val filteredData = dataSyncService.buildFilteredSyncData(
                        state.localData,
                        selection.selectedHolidayIds,
                        selection.config
                    )
                    connection.send(filteredData) { progress ->
                        _syncState.value = SyncState.SendingProgress(
                            state.targetDevice.name,
                            progress
                        )
                    }
                    Log.d(TAG, "Data sent: ${filteredData.holidays.size} holidays, ${filteredData.watchlistItems.size} watchlist")

                    val sentConfigs = buildList {
                        if (selection.config.includeSocksConfig && filteredData.justMySocksConfig != null)
                            add("just_my_socks")
                        if (selection.config.includeProfile && filteredData.profile != null)
                            add("profile")
                        if (selection.config.includeSettings && filteredData.settings != null)
                            add("settings")
                        if (selection.config.includeCheckin && filteredData.checkinSites != null)
                            add("checkin")
                        if (selection.config.includeAIConfigs && filteredData.aiConfigs != null)
                            add("ai_configs")
                        if (selection.config.includeWatchlist)
                            add("watchlist")
                    }

                    _syncState.value = SyncState.SendComplete(
                        deviceName = state.targetDevice.name,
                        sentHolidays = filteredData.holidays.size,
                        sentWatchlist = filteredData.watchlistItems.size,
                        sentConfigs = sentConfigs
                    )
                    scope.launch {
                        historyRepository.save(
                            SyncHistory(
                                remoteDeviceName = state.targetDevice.name,
                                direction = SyncDirection.SENT,
                                mergeMode = MergeMode.INCREMENTAL,
                                holidaysAdded = filteredData.holidays.size,
                                configUpdated = sentConfigs.isNotEmpty()
                            )
                        )
                    }
                    return@launch  // success, exit retry loop
                } catch (e: Exception) {
                    lastError = e
                    if (attempt < MAX_RETRIES) {
                        Log.w(TAG, "Send attempt $attempt/$MAX_RETRIES failed, retrying in ${RETRY_DELAY_MS * attempt}ms", e)
                        delay(RETRY_DELAY_MS * attempt)
                    }
                }
            }
            // All retries exhausted
            Log.e(TAG, "Send failed after $MAX_RETRIES attempts", lastError)
            _syncState.value = SyncState.Error(R.string.error_send_failed)
            cleanupConnection()
        }
    }

    // ==================== 接收方流程 ====================

    /**
     * 接收方：进入监听模式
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
                _syncState.value = SyncState.ReceivingProgress(remoteDevice.name, TransferProgress())
                val remoteData = connection.receive { progress ->
                    _syncState.value = SyncState.ReceivingProgress(
                        remoteDevice.name,
                        progress
                    )
                }
                    ?: throw IllegalStateException("No sync data received from remote")
                Log.d(TAG, "Data received: ${remoteData.holidays.size} holidays from ${remoteData.deviceName}")
                cachedRemoteData = remoteData

                // 计算冲突预览
                val preview = dataSyncService.previewMerge(remoteData, MergeMode.INCREMENTAL)
                _syncState.value = SyncState.PreviewingMerge(
                    preview = preview,
                    sourceDevice = remoteDevice.copy(name = remoteData.deviceName)
                )
            } catch (e: CancellationException) {
                throw e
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
        val state = _syncState.value as? SyncState.PreviewingMerge ?: return
        val connection = activeConnection ?: run {
            _syncState.value = SyncState.Error(R.string.error_connection_disconnected)
            return
        }

        _syncState.value = SyncState.ReceivingProgress(state.sourceDevice.name, TransferProgress())

        scope.launch {
            try {
                val remoteData = cachedRemoteData
                    ?: throw IllegalStateException("No remote data cached")

                val result = dataSyncService.mergeByMode(
                    remoteData,
                    selection.mergeMode,
                    selection.config
                )
                Log.d(TAG, "Data merge completed: $result")

                _syncState.value = SyncState.RecvComplete(
                    deviceName = state.sourceDevice.name,
                    result = result
                )
                scope.launch {
                    historyRepository.save(
                        SyncHistory(
                            remoteDeviceName = state.sourceDevice.name,
                            direction = SyncDirection.RECEIVED,
                            mergeMode = result.mergeMode,
                            holidaysAdded = result.holidaysAdded,
                            holidaysUpdated = result.holidaysUpdated,
                            holidaysSkipped = result.holidaysSkipped,
                            holidaysDeleted = result.holidaysDeleted,
                            tagsCreated = result.tagsCreated,
                            tagsLinked = result.tagsLinked,
                            configUpdated = result.configUpdated
                        )
                    )
                }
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
        cachedRemoteData = null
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
