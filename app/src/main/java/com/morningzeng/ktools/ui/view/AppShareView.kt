package com.morningzeng.ktools.ui.view

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.utils.formatDuration
import com.morningzeng.ktools.model.seal.AppSortConfig
import com.morningzeng.ktools.model.seal.SortDimension
import com.morningzeng.ktools.model.seal.AppTransferState
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.compose.DeviceItem
import com.morningzeng.ktools.ui.compose.TransferActionButton
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.share.AppListContent
import com.morningzeng.ktools.ui.view.share.TransferContent
import com.morningzeng.ktools.ui.view.share.TransferResultSheet
import com.morningzeng.ktools.utils.sizeHumanReadable
import com.morningzeng.ktools.model.seal.AppShareTab
import com.morningzeng.ktools.model.seal.ScanState
import com.morningzeng.ktools.vm.AppShareViewModel
import com.morningzeng.ktools.vm.MainViewModel

/**
 * 应用分享页面
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppShareView(
    appShareViewModel: AppShareViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val context = LocalContext.current

    val filteredApps by appShareViewModel.filteredApps.collectAsState()
    val selectedPackageNames by appShareViewModel.selectedPackageNames.collectAsState()
    val selectedApps by appShareViewModel.selectedApps.collectAsState()
    val transferState by appShareViewModel.transferState.collectAsState()
    val discoveredDevices by appShareViewModel.discoveredDevices.collectAsState()
    val selectedTransport by appShareViewModel.selectedTransport.collectAsState()
    val currentTab by appShareViewModel.currentTab.collectAsState()
    val searchQuery by appShareViewModel.searchQuery.collectAsState()
    val includeSystemApps by appShareViewModel.includeSystemApps.collectAsState()
    val sortConfig by appShareViewModel.sortConfig.collectAsState()
    val scanState by appShareViewModel.scanState.collectAsState()
    val hasUsagePermission by appShareViewModel.hasUsagePermission.collectAsState()
    val installPermissionRequired by appShareViewModel.installPermissionRequired.collectAsState()

    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingAction by remember { mutableStateOf<AppShareAction?>(null) }

    // 权限
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_ADVERTISE
        )
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_CANCELED) {
            appShareViewModel.startReceiving()
        } else {
            snackbarMessage = context.getString(R.string.sync_bluetooth_discoverable_denied)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            when (pendingAction) {
                AppShareAction.DISCOVER -> appShareViewModel.startDiscovery()
                AppShareAction.LISTEN -> {
                    val intent = appShareViewModel.createDiscoverableIntent()
                    if (intent != null) {
                        discoverableLauncher.launch(intent)
                    } else {
                        appShareViewModel.startReceiving()
                    }
                }
                null -> {}
            }
        } else {
            val activity = context as? Activity
            val hasPermanentDenial = results.any { (permission, granted) ->
                !granted && activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
            }
            snackbarMessage = if (hasPermanentDenial) {
                context.getString(R.string.sync_permission_permanently_denied)
            } else {
                context.getString(R.string.sync_permission_denied)
            }
        }
        pendingAction = null
    }

    // 使用情况访问权限请求 launcher
    val usagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // 从设置页面返回后刷新权限状态
        appShareViewModel.onReturnFromSettings()
    }

    val appShareTitle = stringResource(Route.AppShare.titleRes)
    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(appShareTitle)
        appShareViewModel.scanApps()
        appShareViewModel.checkAndRetryPendingInstall()
    }

    LaunchedEffect(transferState) {
        when (val state = transferState) {
            is AppTransferState.Error -> {
                snackbarMessage = context.getString(state.messageRes, *state.args.toTypedArray())
                appShareViewModel.resetTransferState()
            }
            else -> {}
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    // 安装未知应用权限引导
    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        appShareViewModel.onReturnFromInstallPermissionSettings()
    }

    LaunchedEffect(installPermissionRequired) {
        if (installPermissionRequired) {
            val intent = appShareViewModel.createInstallPermissionIntent()
            installPermissionLauncher.launch(intent)
        }
    }

    val showSheet = transferState is AppTransferState.Receiving
        || transferState is AppTransferState.Sending
        || transferState is AppTransferState.TransferComplete
        || transferState is AppTransferState.Installing

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tab 切换
            androidx.compose.material3.PrimaryTabRow(selectedTabIndex = currentTab.ordinal) {
                AppShareTab.entries.forEach { tab ->
                    Tab(
                        selected = currentTab == tab,
                        onClick = { appShareViewModel.switchTab(tab) },
                        text = {
                            Text(
                                text = when (tab) {
                                    AppShareTab.APP_LIST -> stringResource(R.string.app_share_tab_apps)
                                    AppShareTab.TRANSFER -> stringResource(R.string.app_share_tab_transfer)
                                }
                            )
                        }
                    )
                }
            }

            when (currentTab) {
                AppShareTab.APP_LIST -> AppListContent(
                    apps = filteredApps,
                    selectedPackageNames = selectedPackageNames,
                    searchQuery = searchQuery,
                    includeSystemApps = includeSystemApps,
                    sortConfig = sortConfig,
                    scanState = scanState,
                    hasUsagePermission = hasUsagePermission,
                    onSearchQueryChange = appShareViewModel::updateSearchQuery,
                    onIncludeSystemChange = {
                        appShareViewModel.updateIncludeSystemApps(it)
                        appShareViewModel.scanApps()
                    },
                    onSortDimensionToggle = { appShareViewModel.toggleSortDimension(it) },
                    onToggleSelection = { appShareViewModel.toggleSelection(it) },
                    onSelectAll = { appShareViewModel.selectAll() },
                    onClearSelection = { appShareViewModel.clearSelection() },
                    onSendClick = {
                        if (selectedApps.isEmpty()) {
                            snackbarMessage = context.getString(R.string.app_share_no_selection)
                        } else {
                            appShareViewModel.switchTab(AppShareTab.TRANSFER)
                        }
                    },
                    onRequestUsagePermission = {
                        val intent = appShareViewModel.createUsagePermissionIntent()
                        usagePermissionLauncher.launch(intent)
                    }
                )

                AppShareTab.TRANSFER -> TransferContent(
                    transferState = transferState,
                    discoveredDevices = discoveredDevices,
                    selectedTransport = selectedTransport,
                    selectedApps = selectedApps,
                    onTransportChange = { appShareViewModel.setTransport(it) },
                    onDiscoverClick = {
                        val error = appShareViewModel.validateTransport()
                        if (error != null) {
                            snackbarMessage = error
                        } else {
                            pendingAction = AppShareAction.DISCOVER
                            permissionLauncher.launch(permissions)
                        }
                    },
                    onReceiveClick = {
                        val error = appShareViewModel.validateTransport()
                        if (error != null) {
                            snackbarMessage = error
                        } else {
                            pendingAction = AppShareAction.LISTEN
                            permissionLauncher.launch(permissions)
                        }
                    },
                    onStopClick = {
                        appShareViewModel.stopDiscovery()
                        appShareViewModel.cancelAndReset()
                    },
                    onDeviceClick = { appShareViewModel.sendTo(it) },
                    onInstallAll = { appShareViewModel.installReceivedApks() },
                    onInstallSingle = { appShareViewModel.installSingleApk(it) },
                    onReset = { appShareViewModel.resetTransferState() }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(Dimens.spacingMd)
        )
    }

    if (showSheet) {
        val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { appShareViewModel.resetTransferState() },
            sheetState = sheetState,
            dragHandle = null
        ) {
            TransferResultSheet(
                transferState = transferState,
                lastReceivedFiles = appShareViewModel.lastReceivedFiles,
                onInstallAll = { appShareViewModel.installReceivedApks() },
                onInstallSingle = { appShareViewModel.installSingleApk(it) },
                onDone = { appShareViewModel.resetTransferState() }
            )
        }
    }
}

/**
 * 应用分享操作类型（用于权限回调）
 */
private enum class AppShareAction {
    DISCOVER,
    LISTEN
}
