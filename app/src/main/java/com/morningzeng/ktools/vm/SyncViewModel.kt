package com.morningzeng.ktools.vm

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.service.sync.SyncManager
import com.morningzeng.ktools.service.sync.bluetooth.BtHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 同步 ViewModel
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@HiltViewModel
class SyncViewModel @Inject constructor(
    application: Application,
    private val syncManager: SyncManager,
    private val btHelper: BtHelper
) : AndroidViewModel(application) {

    val discoveredDevices: StateFlow<List<SyncDevice>> = syncManager.discoveredDevices
    val syncState: StateFlow<SyncState> = syncManager.syncState

    private val _selectedTransport = MutableStateFlow(SyncTransportType.WIFI_LAN)
    val selectedTransport: StateFlow<SyncTransportType> = _selectedTransport.asStateFlow()

    /**
     * 切换传输方式
     */
    fun setTransport(type: SyncTransportType) {
        if (_selectedTransport.value == type) return
        stopAll()
        _selectedTransport.value = type
    }

    /**
     * 校验当前传输方式的前置条件
     *
     * @return null 表示校验通过，否则返回错误信息
     */
    fun validateTransport(): String? {
        return when (_selectedTransport.value) {
            SyncTransportType.WIFI_LAN -> null // WiFi 无需额外校验
            SyncTransportType.BLUETOOTH -> {
                btHelper.getBluetoothUnavailableReason()
            }
        }
    }

    /**
     * 创建让本机蓝牙可被发现的 Intent
     *
     * 仅蓝牙模式有效，其他模式返回 null。
     *
     * @return Intent 或 null（蓝牙不可用时）
     */
    fun createDiscoverableIntent(): Intent? {
        return when (_selectedTransport.value) {
            SyncTransportType.WIFI_LAN -> null
            SyncTransportType.BLUETOOTH -> btHelper.createDiscoverableIntent()
        }
    }

    /**
     * 开始发现设备（调用前应先调用 validateTransport）
     */
    fun startDiscovery() {
        syncManager.startDiscovery(_selectedTransport.value)
    }

    /**
     * 停止发现
     */
    fun stopDiscovery() {
        syncManager.stopDiscovery()
    }

    /**
     * 发起同步
     */
    fun syncWith(device: SyncDevice) {
        viewModelScope.launch {
            try {
                syncManager.syncWith(device)
            } catch (_: Exception) {
                // Error state is set in SyncManager
            }
        }
    }

    /**
     * 进入监听模式（调用前应先调用 validateTransport）
     */
    fun startListening() {
        syncManager.startListening(_selectedTransport.value)
    }

    /**
     * 停止监听
     */
    fun stopListening() {
        syncManager.stopListening()
    }

    /**
     * 重置状态
     */
    fun resetState() {
        syncManager.resetState()
    }

    /**
     * 停止所有操作
     */
    private fun stopAll() {
        syncManager.stopDiscovery()
        syncManager.stopListening()
        syncManager.resetState()
    }

    override fun onCleared() {
        super.onCleared()
        stopAll()
    }
}
