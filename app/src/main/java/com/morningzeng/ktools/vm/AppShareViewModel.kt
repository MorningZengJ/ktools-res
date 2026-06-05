package com.morningzeng.ktools.vm

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.AppSortMode
import com.morningzeng.ktools.model.seal.AppTransferState
import com.morningzeng.ktools.service.AppInstallerService
import com.morningzeng.ktools.service.AppScannerService
import com.morningzeng.ktools.service.AppTransferManager
import com.morningzeng.ktools.service.sync.bluetooth.BtHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * 应用分享 ViewModel
 *
 * 管理应用扫描、选择、传输和安装的完整状态。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@HiltViewModel
class AppShareViewModel @Inject constructor(
    application: Application,
    private val appScannerService: AppScannerService,
    private val appTransferManager: AppTransferManager,
    private val appInstallerService: AppInstallerService,
    private val btHelper: BtHelper
) : AndroidViewModel(application) {

    // ==================== 应用列表 ====================

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())

    val searchQuery = MutableStateFlow("")
    val includeSystemApps = MutableStateFlow(false)
    val sortMode = MutableStateFlow(AppSortMode.NAME_ASC)

    /**
     * 过滤和排序后的应用列表
     */
    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _allApps, searchQuery, includeSystemApps, sortMode
    ) { apps, query, includeSystem, sort ->
        apps.filter { app ->
            (includeSystem || !app.isSystemApp) &&
                (query.isBlank() || app.appName.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true))
        }.let { filtered ->
            when (sort) {
                AppSortMode.NAME_ASC -> filtered.sortedBy { it.appName.lowercase() }
                AppSortMode.NAME_DESC -> filtered.sortedByDescending { it.appName.lowercase() }
                AppSortMode.SIZE_DESC -> filtered.sortedByDescending { it.apkSize }
                AppSortMode.INSTALL_TIME_DESC -> filtered.sortedByDescending { it.firstInstallTime }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== 选择状态 ====================

    private val _selectedPackageNames = MutableStateFlow<Set<String>>(emptySet())
    val selectedPackageNames: StateFlow<Set<String>> = _selectedPackageNames.asStateFlow()

    /** 选中的应用信息列表 */
    val selectedApps: StateFlow<List<AppInfo>> = combine(
        _allApps, _selectedPackageNames
    ) { apps, selected ->
        apps.filter { it.packageName in selected }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== 传输 ====================

    val transferState: StateFlow<AppTransferState> = appTransferManager.transferState
    val discoveredDevices: StateFlow<List<SyncDevice>> = appTransferManager.discoveredDevices
    val lastReceivedFiles: List<java.io.File> get() = appTransferManager.lastReceivedFiles
    val lastReceivedRequest get() = appTransferManager.lastReceivedRequest

    private val _selectedTransport = MutableStateFlow(SyncTransportType.WIFI_LAN)
    val selectedTransport: StateFlow<SyncTransportType> = _selectedTransport.asStateFlow()

    // ==================== 当前 Tab ====================

    private val _currentTab = MutableStateFlow(AppShareTab.APP_LIST)
    val currentTab: StateFlow<AppShareTab> = _currentTab.asStateFlow()

    // ==================== 应用扫描 ====================

    /**
     * 扫描本机已安装应用
     */
    fun scanApps() {
        viewModelScope.launch {
            val apps = appScannerService.scanInstalledApps(
                includeSystemApps = includeSystemApps.value
            )
            _allApps.value = apps
        }
    }

    // ==================== 选择操作 ====================

    /**
     * 切换应用选中状态
     */
    fun toggleSelection(packageName: String) {
        val current = _selectedPackageNames.value.toMutableSet()
        if (packageName in current) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        _selectedPackageNames.value = current
    }

    /**
     * 全选当前过滤结果
     */
    fun selectAll() {
        _selectedPackageNames.value = filteredApps.value.map { it.packageName }.toSet()
    }

    /**
     * 清空选择
     */
    fun clearSelection() {
        _selectedPackageNames.value = emptySet()
    }

    // ==================== 传输操作 ====================

    /**
     * 设置传输方式
     */
    fun setTransport(type: SyncTransportType) {
        if (_selectedTransport.value == type) return
        cancelAndReset()
        _selectedTransport.value = type
    }

    /**
     * 校验传输前置条件
     */
    fun validateTransport(): String? {
        return when (_selectedTransport.value) {
            SyncTransportType.WIFI_LAN -> null
            SyncTransportType.BLUETOOTH -> btHelper.getBluetoothUnavailableReason()
        }
    }

    /**
     * 创建蓝牙可发现 Intent
     */
    fun createDiscoverableIntent(): Intent? {
        return when (_selectedTransport.value) {
            SyncTransportType.WIFI_LAN -> null
            SyncTransportType.BLUETOOTH -> btHelper.createDiscoverableIntent()
        }
    }

    /**
     * 开始发现设备
     */
    fun startDiscovery() {
        appTransferManager.startDiscovery(_selectedTransport.value)
    }

    /**
     * 停止发现
     */
    fun stopDiscovery() {
        appTransferManager.stopDiscovery()
    }

    /**
     * 发送选中的应用到目标设备
     */
    fun sendTo(targetDevice: SyncDevice) {
        val apps = selectedApps.value
        if (apps.isEmpty()) return
        appTransferManager.startSending(targetDevice, apps)
    }

    /**
     * 开始接收
     */
    fun startReceiving() {
        appTransferManager.startReceiving(_selectedTransport.value)
    }

    /**
     * 停止接收
     */
    fun stopReceiving() {
        appTransferManager.stopListening()
    }

    /**
     * 安装接收到的 APK
     */
    fun installReceivedApks() {
        val files = appTransferManager.lastReceivedFiles
        if (files.isEmpty()) return

        viewModelScope.launch {
            try {
                appInstallerService.installApks(files)
            } catch (_: Exception) {
                // 安装失败由系统安装界面处理
            }
        }
    }

    /**
     * 安装单个 APK
     */
    fun installSingleApk(file: File) {
        viewModelScope.launch {
            try {
                appInstallerService.installApk(file)
            } catch (_: Exception) {
                // 安装失败由系统安装界面处理
            }
        }
    }

    // ==================== Tab 切换 ====================

    fun switchTab(tab: AppShareTab) {
        _currentTab.value = tab
    }

    // ==================== 通用 ====================

    /**
     * 取消并重置
     */
    fun cancelAndReset() {
        appTransferManager.cancelAndReset()
    }

    /**
     * 重置传输状态
     */
    fun resetTransferState() {
        appTransferManager.resetState()
    }

    override fun onCleared() {
        super.onCleared()
        appTransferManager.cancelAndReset()
    }
}

/**
 * 应用分享页面 Tab
 */
enum class AppShareTab {
    /** 本机应用列表 */
    APP_LIST,

    /** 传输面板 */
    TRANSFER
}
