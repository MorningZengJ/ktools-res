package com.morningzeng.ktools.service.common

import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.service.sync.bluetooth.BleAdvertiser
import com.morningzeng.ktools.service.sync.bluetooth.BleConstants
import com.morningzeng.ktools.service.sync.bluetooth.BtTransport
import com.morningzeng.ktools.service.sync.SyncTransport
import com.morningzeng.ktools.service.sync.wifi.WifiLanTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 连接生命周期管理器基类
 *
 * 提供 SyncManager 和 AppTransferManager 共享的基础设施：
 * - CoroutineScope 管理
 * - 设备发现状态（discoveredDevices）
 * - Job 生命周期（discoveryJob / listenJob）
 * - 传输层获取（getTransport）
 * - BLE 广播控制
 * - 资源清理（stopListening / cancelAndReset / destroy）
 *
 * 子类负责：
 * - 各自的状态管理（SyncState / AppTransferState）
 * - 具体的发送/接收/合并业务逻辑
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
abstract class ConnectionLifecycleManager(
    protected val wifiLanTransport: WifiLanTransport,
    protected val btTransport: BtTransport,
    protected val bleAdvertiser: BleAdvertiser
) {
    protected val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _discoveredDevices = MutableStateFlow<List<SyncDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<SyncDevice>> = _discoveredDevices.asStateFlow()

    protected var discoveryJob: Job? = null
    protected var listenJob: Job? = null

    /**
     * 获取指定类型的传输实现
     */
    protected fun getTransport(type: SyncTransportType): SyncTransport = when (type) {
        SyncTransportType.WIFI_LAN -> wifiLanTransport
        SyncTransportType.BLUETOOTH -> btTransport
    }

    /**
     * 将新发现的设备添加到列表（去重）
     */
    protected fun addDiscoveredDevice(device: SyncDevice) {
        val current = _discoveredDevices.value.toMutableList()
        if (current.none { it.id == device.id }) {
            current.add(device)
            _discoveredDevices.value = current
        }
    }

    /**
     * 清空已发现设备列表
     */
    protected fun clearDiscoveredDevices() {
        _discoveredDevices.value = emptyList()
    }

    /**
     * 启动 BLE 广播（仅蓝牙模式）
     *
     * @return true 如果广播启动成功
     */
    protected suspend fun startBleAdvertisingIfBluetooth(type: SyncTransportType): Boolean {
        if (type == SyncTransportType.BLUETOOTH) {
            if (!bleAdvertiser.startAdvertising()) {
                android.util.Log.w(TAG, "BLE advertising failed, but continuing to wait for RFCOMM connection")
            }
            kotlinx.coroutines.delay(BleConstants.ADVERTISE_READY_DELAY_MS)
            return true
        }
        return false
    }

    /**
     * 停止 BLE 广播（仅蓝牙模式）
     */
    protected fun stopBleAdvertising(type: SyncTransportType) {
        if (type == SyncTransportType.BLUETOOTH) {
            bleAdvertiser.stopAdvertising()
        }
    }

    /**
     * 关闭所有传输层连接
     */
    protected fun closeTransports() {
        bleAdvertiser.stopAdvertising()
        wifiLanTransport.close()
        btTransport.close()
    }

    /**
     * 清理资源
     *
     * 子类应在适当的生命周期中调用此方法。
     */
    protected fun destroy() {
        scope.coroutineContext[Job]?.cancel()
        discoveryJob?.cancel()
        listenJob?.cancel()
        closeTransports()
    }

    companion object {
        private const val TAG = "ConnectionLifecycleMgr"
    }
}
