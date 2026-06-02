package com.morningzeng.ktools.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncResult
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.service.sync.SyncManager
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
    private val syncManager: SyncManager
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
     * 开始发现设备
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
     * 进入监听模式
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
