package com.morningzeng.ktools.vm

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.AppSortConfig
import com.morningzeng.ktools.model.seal.SortDimension
import com.morningzeng.ktools.model.seal.AppTransferState
import com.morningzeng.ktools.service.AppInstallerService
import com.morningzeng.ktools.service.AppScannerService
import com.morningzeng.ktools.service.AppTransferManager
import com.morningzeng.ktools.service.AppUsageStatsService
import com.morningzeng.ktools.service.sync.bluetooth.BtHelper
import com.morningzeng.ktools.utils.UsageStatsPermissionHelper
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
    private val btHelper: BtHelper,
    private val usageStatsService: AppUsageStatsService
) : AndroidViewModel(application) {

    // ==================== 应用列表 ====================

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())

    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _hasUsagePermission = MutableStateFlow(false)
    val hasUsagePermission: StateFlow<Boolean> = _hasUsagePermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _includeSystemApps = MutableStateFlow(false)
    val includeSystemApps: StateFlow<Boolean> = _includeSystemApps.asStateFlow()

    private val _sortConfig = MutableStateFlow(AppSortConfig())
    val sortConfig: StateFlow<AppSortConfig> = _sortConfig.asStateFlow()

    /**
     * 更新搜索关键词
     */
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * 更新是否包含系统应用
     */
    fun updateIncludeSystemApps(include: Boolean) {
        _includeSystemApps.value = include
    }

    /**
     * 过滤和排序后的应用列表
     */
    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _allApps, _searchQuery, _includeSystemApps, _sortConfig
    ) { apps, query, includeSystem, sort ->
        apps.filter { app ->
            (includeSystem || !app.isSystemApp) &&
                (query.isBlank() || app.appName.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true))
        }.let { filtered ->
            when (sort.dimension) {
                SortDimension.NAME -> if (sort.ascending) {
                    filtered.sortedBy { it.appName.lowercase() }
                } else {
                    filtered.sortedByDescending { it.appName.lowercase() }
                }
                SortDimension.SIZE -> if (sort.ascending) {
                    filtered.sortedBy { it.apkSize }
                } else {
                    filtered.sortedByDescending { it.apkSize }
                }
                SortDimension.INSTALL_TIME -> if (sort.ascending) {
                    filtered.sortedBy { it.firstInstallTime }
                } else {
                    filtered.sortedByDescending { it.firstInstallTime }
                }
                SortDimension.USAGE_TODAY -> if (sort.ascending) {
                    filtered.sortedBy { it.todayUsageTime }
                } else {
                    filtered.sortedByDescending { it.todayUsageTime }
                }
                SortDimension.USAGE_WEEKLY -> if (sort.ascending) {
                    filtered.sortedBy { it.weeklyUsageTime }
                } else {
                    filtered.sortedByDescending { it.weeklyUsageTime }
                }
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
            _scanState.value = ScanState.Scanning(0)
            _hasUsagePermission.value = usageStatsService.hasPermission()
            try {
                appScannerService.scanInstalledAppsWithProgress().collect { event ->
                    when (event) {
                        is AppScannerService.ScanEvent.Progress -> {
                            _scanState.value = ScanState.Scanning(event.scannedCount)
                        }
                        is AppScannerService.ScanEvent.Complete -> {
                            _allApps.value = event.apps
                            _scanState.value = ScanState.Complete
                        }
                    }
                }
            } catch (e: Exception) {
                _scanState.value = ScanState.Error(
                    if (e.message != null) com.morningzeng.ktools.model.seal.UiMessage.Raw(e.message!!)
                    else com.morningzeng.ktools.model.seal.UiMessage.Resource(com.morningzeng.ktools.R.string.error_app_scan_failed)
                )
            }
        }
    }

    /**
     * 检查使用情况访问权限
     */
    fun checkUsagePermission() {
        _hasUsagePermission.value = usageStatsService.hasPermission()
    }

    /**
     * 创建跳转到使用情况访问设置页面的 Intent
     */
    fun createUsagePermissionIntent(): Intent {
        return UsageStatsPermissionHelper.createSettingsIntent()
    }

    /**
     * 从设置页面返回后刷新权限状态并重新扫描
     */
    fun onReturnFromSettings() {
        checkUsagePermission()
        scanApps()
    }

    // ==================== 排序操作 ====================

    /**
     * 切换排序维度或方向
     *
     * - 点击不同维度：切换到该维度，默认升序
     * - 点击同一维度：切换升序/降序
     */
    fun toggleSortDimension(dimension: SortDimension) {
        val current = _sortConfig.value
        _sortConfig.value = if (current.dimension == dimension) {
            current.copy(ascending = !current.ascending)
        } else {
            AppSortConfig(dimension = dimension, ascending = true)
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

/**
 * 扫描状态
 */
sealed class ScanState {
    /** 空闲状态 */
    data object Idle : ScanState()

    /** 扫描中 */
    data class Scanning(val scannedCount: Int) : ScanState()

    /** 扫描完成 */
    data object Complete : ScanState()

    /** 扫描失败 */
    data class Error(val message: com.morningzeng.ktools.model.seal.UiMessage) : ScanState()
}
