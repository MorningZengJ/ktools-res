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
import androidx.hilt.navigation.compose.hiltViewModel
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
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.sizeHumanReadable
import com.morningzeng.ktools.vm.AppShareTab
import com.morningzeng.ktools.vm.AppShareViewModel
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.ScanState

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
    }

    LaunchedEffect(transferState) {
        when (val state = transferState) {
            is AppTransferState.Error -> {
                snackbarMessage = state.message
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
                    onSearchQueryChange = { appShareViewModel.searchQuery.value = it },
                    onIncludeSystemChange = {
                        appShareViewModel.includeSystemApps.value = it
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

// ==================== 应用列表 Tab ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppListContent(
    apps: List<AppInfo>,
    selectedPackageNames: Set<String>,
    searchQuery: String,
    includeSystemApps: Boolean,
    sortConfig: AppSortConfig,
    scanState: ScanState,
    hasUsagePermission: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onIncludeSystemChange: (Boolean) -> Unit,
    onSortDimensionToggle: (SortDimension) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onSendClick: () -> Unit,
    onRequestUsagePermission: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 搜索和过滤栏
        AppCard(
            title = stringResource(R.string.app_share_tab_apps),
            icon = Icons.Outlined.Search
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.app_share_search_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(Dimens.radiusMd)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = includeSystemApps,
                            onCheckedChange = onIncludeSystemChange
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSm))
                        Text(
                            text = stringResource(R.string.app_share_include_system),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // 排序选择
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                ) {
                    SortDimension.entries.forEach { dimension ->
                        // 使用时长排序需要权限，未授权时显示为禁用
                        val isEnabled = when (dimension) {
                            SortDimension.USAGE_TODAY, SortDimension.USAGE_WEEKLY -> hasUsagePermission
                            else -> true
                        }
                        val isSelected = sortConfig.dimension == dimension
                        FilterChip(
                            selected = isSelected,
                            onClick = { if (isEnabled) onSortDimensionToggle(dimension) },
                            label = {
                                val dimensionLabel = stringResource(dimension.labelRes)
                                Text(
                                    text = if (isSelected) {
                                        sortConfig.displayText(dimensionLabel)
                                    } else {
                                        dimensionLabel
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEnabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    }
                                )
                            },
                            shape = RoundedCornerShape(Dimens.radiusSm),
                            enabled = isEnabled
                        )
                    }
                }
            }
        }

        // 使用时长权限提示
        if (!hasUsagePermission) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.spacingMd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_share_usage_permission_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.app_share_usage_permission_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onRequestUsagePermission) {
                        Text(stringResource(R.string.app_share_usage_permission_button))
                    }
                }
            }
        }

        // 扫描进度状态
        if (scanState is ScanState.Scanning) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Dimens.iconSm),
                            strokeWidth = Dimens.progressIndicatorStrokeWidthSmall
                        )
                        Text(
                            text = stringResource(R.string.app_share_scanning_count, scanState.scannedCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        // 选择操作栏
        AnimatedVisibility(visible = selectedPackageNames.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.app_share_selected_count, selectedPackageNames.size),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Row {
                        TextButton(onClick = onSelectAll) {
                            Text(stringResource(R.string.app_share_select_all))
                        }
                        TextButton(onClick = onClearSelection) {
                            Text(stringResource(R.string.app_share_clear_selection))
                        }
                    }
                }
            }
        }

        // 应用列表
        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.app_share_no_apps),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    AppItem(
                        app = app,
                        isSelected = app.packageName in selectedPackageNames,
                        onClick = { onToggleSelection(app.packageName) }
                    )
                }
            }
        }

        // 底部发送按钮
        if (selectedPackageNames.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp
            ) {
                androidx.compose.material3.Button(
                    onClick = onSendClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.spacingMd)
                        .height(Dimens.buttonHeight),
                    shape = RoundedCornerShape(Dimens.radiusMd)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    Text(stringResource(R.string.app_share_send))
                }
            }
        }
    }
}

@Composable
private fun AppItem(
    app: AppInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable { onClick() },
        shape = RoundedCornerShape(Dimens.radiusMd),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 应用图标（使用首字母代替）
            Surface(
                modifier = Modifier.size(Dimens.cardIconContainerSize),
                shape = RoundedCornerShape(Dimens.radiusSm),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = app.appName.firstOrNull()?.toString() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Dimens.spacingMd)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isSystemApp) {
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Surface(
                            shape = RoundedCornerShape(Dimens.radiusXs),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = stringResource(R.string.app_share_system_app),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = Dimens.spacingXs, vertical = 1.dp),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row {
                    Text(
                        text = stringResource(R.string.app_share_version, app.versionName),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    Text(
                        text = app.apkSize.sizeHumanReadable(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // 显示使用时长
                if (app.todayUsageTime > 0 || app.weeklyUsageTime > 0) {
                    Row {
                        if (app.todayUsageTime > 0) {
                            Text(
                                text = stringResource(R.string.app_share_usage_today, app.todayUsageTime.formatDuration()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (app.todayUsageTime > 0 && app.weeklyUsageTime > 0) {
                            Spacer(modifier = Modifier.width(Dimens.spacingSm))
                        }
                        if (app.weeklyUsageTime > 0) {
                            Text(
                                text = stringResource(R.string.app_share_usage_weekly, app.weeklyUsageTime.formatDuration()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// ==================== 传输 Tab ====================

@Composable
private fun TransferContent(
    transferState: AppTransferState,
    discoveredDevices: List<SyncDevice>,
    selectedTransport: SyncTransportType,
    selectedApps: List<AppInfo>,
    onTransportChange: (SyncTransportType) -> Unit,
    onDiscoverClick: () -> Unit,
    onReceiveClick: () -> Unit,
    onStopClick: () -> Unit,
    onDeviceClick: (SyncDevice) -> Unit,
    onInstallAll: () -> Unit,
    onInstallSingle: (java.io.File) -> Unit,
    onReset: () -> Unit
) {
    val isIdle = transferState is AppTransferState.Idle || transferState is AppTransferState.Error
    val isDiscovering = transferState is AppTransferState.Discovering
    val isListening = transferState is AppTransferState.Listening

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
    ) {
        // 已选应用摘要
        if (selectedApps.isNotEmpty()) {
            item {
                AppCard(
                    title = stringResource(R.string.app_share_selected_count, selectedApps.size),
                    icon = Icons.Outlined.Info
                ) {
                    Column(modifier = Modifier.padding(Dimens.spacingMd)) {
                        val totalSize = selectedApps.sumOf { it.apkSize }
                        Text(
                            text = stringResource(R.string.app_share_selected_size, totalSize.sizeHumanReadable()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingXs))
                        selectedApps.take(5).forEach { app ->
                            Text(
                                text = "• ${app.appName} (${app.apkSize.sizeHumanReadable()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedApps.size > 5) {
                            Text(
                                text = stringResource(R.string.app_share_more_items, selectedApps.size - 5),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 传输方式选择
        item {
            AppCard(
                title = stringResource(R.string.sync_transport),
                icon = Icons.Outlined.Settings
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    Text(
                        text = stringResource(R.string.sync_transport_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                    ) {
                        SyncTransportType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedTransport == type,
                                onClick = { onTransportChange(type) },
                                label = {
                                    Text(
                                        text = when (type) {
                                            SyncTransportType.WIFI_LAN -> stringResource(R.string.sync_wifi_lan)
                                            SyncTransportType.BLUETOOTH -> stringResource(R.string.sync_bluetooth)
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(Dimens.radiusMd)
                            )
                        }
                    }
                    // 蓝牙提示
                    if (selectedTransport == SyncTransportType.BLUETOOTH) {
                        Text(
                            text = stringResource(R.string.app_share_bluetooth_slow_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        // 操作按钮
        item {
            AppCard(
                title = stringResource(R.string.sync_actions),
                icon = Icons.Outlined.PlayArrow
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    // 发送按钮
                    TransferActionButton(
                        label = stringResource(R.string.app_share_send_action),
                        description = stringResource(R.string.app_share_send_description),
                        icon = Icons.AutoMirrored.Outlined.Send,
                        isLoading = isDiscovering || transferState is AppTransferState.Connecting,
                        isRunning = isDiscovering || transferState is AppTransferState.Connecting,
                        onClick = onDiscoverClick
                    )

                    // 接收按钮
                    TransferActionButton(
                        label = stringResource(R.string.app_share_receive_action),
                        description = stringResource(R.string.app_share_receive_description),
                        icon = Icons.Outlined.Search,
                        isLoading = isListening,
                        isRunning = isListening,
                        onClick = onReceiveClick
                    )

                    // 停止按钮
                    if (isDiscovering || isListening || transferState is AppTransferState.Connecting) {
                        OutlinedButton(
                            onClick = onStopClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Dimens.radiusMd)
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(Dimens.iconSm))
                            Spacer(modifier = Modifier.width(Dimens.spacingSm))
                            Text(stringResource(R.string.sync_stop))
                        }
                    }
                }
            }
        }

        // 连接中状态
        if (transferState is AppTransferState.Connecting) {
            item {
                AppCard(
                    title = stringResource(R.string.sync_status),
                    icon = Icons.Outlined.Refresh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.spacingMd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(
                            text = stringResource(R.string.app_share_connecting, transferState.deviceName),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // 监听中状态
        if (isListening) {
            item {
                AppCard(
                    title = stringResource(R.string.sync_status),
                    icon = Icons.Outlined.Refresh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.spacingMd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(
                            text = stringResource(R.string.app_share_listening),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // 发现的设备列表
        if (isDiscovering && discoveredDevices.isNotEmpty()) {
            item {
                AppCard(
                    title = stringResource(R.string.app_share_device_count, discoveredDevices.size),
                    icon = Icons.AutoMirrored.Outlined.List
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.spacingMd),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                    ) {
                        discoveredDevices.forEach { device ->
                            DeviceItem(
                                device = device,
                                onClick = { onDeviceClick(device) }
                            )
                        }
                    }
                }
            }
        }

        // 底部间距
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun TransferActionButton(
    label: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isLoading: Boolean,
    isRunning: Boolean,
    onClick: () -> Unit
) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeightLarge),
        enabled = !isRunning,
        shape = RoundedCornerShape(Dimens.radiusMd),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = if (isRunning) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (isRunning) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            disabledContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        ),
        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = Dimens.progressIndicatorStrokeWidthSmall
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(Dimens.spacingXxs))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DeviceItem(
    device: SyncDevice,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(Dimens.radiusMd),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            Icon(
                imageVector = when (device.transportType) {
                    SyncTransportType.WIFI_LAN -> Icons.Outlined.Home
                    SyncTransportType.BLUETOOTH -> Icons.Outlined.Share
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = stringResource(R.string.app_share_connect),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ==================== 传输结果 BottomSheet ====================

@Composable
private fun TransferResultSheet(
    transferState: AppTransferState,
    lastReceivedFiles: List<java.io.File>,
    onInstallAll: () -> Unit,
    onInstallSingle: (java.io.File) -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimens.spacingLg),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        when (transferState) {
            is AppTransferState.Sending -> {
                Text(
                    text = stringResource(R.string.app_share_sending, transferState.deviceName),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.app_share_sending_app, transferState.currentAppName),
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { transferState.progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.app_share_progress, transferState.progress * 100),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is AppTransferState.Receiving -> {
                Text(
                    text = stringResource(R.string.app_share_receiving, transferState.deviceName),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.app_share_receiving_app, transferState.currentAppName),
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { transferState.progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.app_share_progress, transferState.progress * 100),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is AppTransferState.TransferComplete -> {
                Text(
                    text = stringResource(R.string.app_share_complete_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.app_share_complete_received,
                        transferState.deviceName,
                        transferState.result.successCount
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )

                if (lastReceivedFiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(Dimens.spacingSm))
                    lastReceivedFiles.forEach { file ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onInstallSingle(file) }) {
                                Text(stringResource(R.string.app_share_install))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.spacingSm))
                    androidx.compose.material3.Button(
                        onClick = onInstallAll,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.radiusMd)
                    ) {
                        Text(stringResource(R.string.app_share_install_all))
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.spacingSm))
                TextButton(
                    onClick = onDone,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.sync_done))
                }
            }

            is AppTransferState.Installing -> {
                Text(
                    text = stringResource(R.string.app_share_install_description),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            else -> {}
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
