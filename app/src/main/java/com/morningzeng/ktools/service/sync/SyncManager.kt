package com.morningzeng.ktools.service.sync

import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncResult
import com.morningzeng.ktools.model.dto.SyncTransportType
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
 * 是 UI 层与底层传输/引擎之间的统一入口。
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

        /** BLE 广播启动后的延迟时间，确保 RFCOMM 服务端就绪 */
        private const val BLE_ADVERTISE_READY_DELAY_MS = 500L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _discoveredDevices = MutableStateFlow<List<SyncDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<SyncDevice>> = _discoveredDevices.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private var discoveryJob: Job? = null
    private var listenJob: Job? = null

    /**
     * 获取指定类型的传输层
     */
    private fun getTransport(type: SyncTransportType): SyncTransport {
        return when (type) {
            SyncTransportType.WIFI_LAN -> wifiLanTransport
            SyncTransportType.BLUETOOTH -> btTransport
        }
    }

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

    /**
     * 发起同步（主动连接对端）
     */
    suspend fun syncWith(device: SyncDevice): SyncResult {
        _syncState.value = SyncState.Syncing(device.name)

        return try {
            val transport = getTransport(device.transportType)
            val localData = dataSyncService.buildSyncData()
            val remoteData = transport.initiateSync(device, localData)
            val result = dataSyncService.mergeSyncData(remoteData)
            _syncState.value = SyncState.Success(result)
            result
        } catch (e: Exception) {
            Log.e(TAG, "同步失败", e)
            _syncState.value = SyncState.Error(e.message ?: "同步失败")
            throw e
        }
    }

    /**
     * 进入监听模式（等待其他设备连接）
     *
     * 蓝牙模式下会同时启动 BLE 广播，让本机可被其他 KTools 设备发现。
     * BLE 广播启动后会等待一小段时间，确保 RFCOMM 服务端已就绪。
     */
    fun startListening(type: SyncTransportType) {
        stopListening()
        _syncState.value = SyncState.Listening

        listenJob = scope.launch {
            try {
                val transport = getTransport(type)

                // 蓝牙模式：启动 BLE 广播，让本机可被发现
                if (type == SyncTransportType.BLUETOOTH) {
                    if (!bleAdvertiser.startAdvertising()) {
                        Log.w(TAG, "BLE 广播启动失败，但继续等待 RFCOMM 连接")
                    }
                    // 等待一小段时间，确保 RFCOMM 服务端已就绪
                    // 避免客户端扫描到 BLE 广播后立即连接，但服务端还未准备好
                    delay(BLE_ADVERTISE_READY_DELAY_MS)
                    Log.d(TAG, "BLE 广播已启动，RFCOMM 服务端已就绪")
                }

                val localData = dataSyncService.buildSyncData()
                val (remoteDevice, remoteData) = transport.respondSync(localData)
                val result = dataSyncService.mergeSyncData(remoteData)
                _syncState.value = SyncState.Success(result)
            } catch (e: Exception) {
                Log.e(TAG, "监听同步失败", e)
                _syncState.value = SyncState.Error(e.message ?: "等待连接失败")
            } finally {
                // 蓝牙模式：停止 BLE 广播
                if (type == SyncTransportType.BLUETOOTH) {
                    bleAdvertiser.stopAdvertising()
                }
            }
        }
    }

    /**
     * 停止监听
     */
    fun stopListening() {
        listenJob?.cancel()
        listenJob = null
        wifiLanTransport.close()
        btTransport.close()
        bleAdvertiser.stopAdvertising()  // 确保停止 BLE 广播
        if (_syncState.value is SyncState.Listening) {
            _syncState.value = SyncState.Idle
        }
    }

    /**
     * 重置状态为 Idle
     */
    fun resetState() {
        _syncState.value = SyncState.Idle
    }
}
