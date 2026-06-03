package com.morningzeng.ktools.vm

import android.app.Application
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
                when {
                    btHelper.bluetoothAdapter == null -> "设备不支持蓝牙"
                    !btHelper.bluetoothAdapter!!.isEnabled -> "蓝牙未开启，请先开启蓝牙"
                    else -> null
                }
            }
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
