package com.morningzeng.ktools.vm

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.entity.SyncHistory
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.service.repository.SyncHistoryRepository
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
    private val btHelper: BtHelper,
    private val historyRepository: SyncHistoryRepository
) : AndroidViewModel(application) {

    val discoveredDevices: StateFlow<List<SyncDevice>> = syncManager.discoveredDevices
    val syncState: StateFlow<SyncState> = syncManager.syncState
    val syncHistory: kotlinx.coroutines.flow.Flow<List<SyncHistory>> = historyRepository.getAllHistory()

    private val _selectedTransport = MutableStateFlow(SyncTransportType.WIFI_LAN)
    val selectedTransport: StateFlow<SyncTransportType> = _selectedTransport.asStateFlow()

    init {
        viewModelScope.launch {
            historyRepository.cleanupOldRecords()
        }
    }

    /**
     * 切换传输方式
     */
    fun setTransport(type: SyncTransportType) {
        if (_selectedTransport.value == type) return
        cancelAndReset()
        _selectedTransport.value = type
    }

    /**
     * 校验当前传输方式的前置条件
     */
    fun validateTransport(): String? {
        return when (_selectedTransport.value) {
            SyncTransportType.WIFI_LAN -> null
            SyncTransportType.BLUETOOTH -> btHelper.getBluetoothUnavailableReason()
        }
    }

    /**
     * 创建让本机蓝牙可被发现的 Intent
     */
    fun createDiscoverableIntent(): Intent? {
        return when (_selectedTransport.value) {
            SyncTransportType.WIFI_LAN -> null
            SyncTransportType.BLUETOOTH -> btHelper.createDiscoverableIntent()
        }
    }

    // ==================== 设备发现 ====================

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

    // ==================== 发送方流程 ====================

    /**
     * 发送方：连接目标设备
     */
    fun connectAsSender(device: SyncDevice) {
        syncManager.connectAsSender(device)
    }

    /**
     * 发送方：确认发送勾选的数据
     */
    fun confirmSend(selection: SyncSelectionResult) {
        syncManager.confirmSend(selection)
    }

    // ==================== 接收方流程 ====================

    /**
     * 进入监听模式（接收方）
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
     * 接收方：确认接收勾选的数据
     */
    fun confirmReceive(selection: SyncSelectionResult) {
        syncManager.confirmReceive(selection)
    }

    // ==================== 通用 ====================

    /**
     * 取消当前操作并重置
     */
    fun cancelAndReset() {
        syncManager.cancelAndReset()
    }

    /**
     * 重置状态为 Idle
     */
    fun resetState() {
        syncManager.resetState()
    }

    override fun onCleared() {
        super.onCleared()
        syncManager.cancelAndReset()
    }
}
