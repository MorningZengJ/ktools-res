package com.morningzeng.ktools.ui.view

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SyncViewModel

/**
 * 同步页面
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Composable
fun SyncView(
    mainViewModel: MainViewModel,
    syncViewModel: SyncViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val discoveredDevices by syncViewModel.discoveredDevices.collectAsState()
    val syncState by syncViewModel.syncState.collectAsState()
    val selectedTransport by syncViewModel.selectedTransport.collectAsState()

    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 权限请求：记录待执行的操作
    var pendingAction by remember { mutableStateOf<SyncAction?>(null) }

    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_ADVERTISE
        )
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    // 蓝牙可发现请求结果处理
    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_CANCELED) {
            // 用户同意让本机可被发现，启动监听
            syncViewModel.startListening()
            snackbarMessage = context.getString(R.string.sync_bluetooth_discoverable, result.resultCode)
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
                SyncAction.DISCOVER -> syncViewModel.startDiscovery()
                SyncAction.LISTEN -> {
                    // 蓝牙模式下，先让本机可被发现
                    val intent = syncViewModel.createDiscoverableIntent()
                    if (intent != null) {
                        discoverableLauncher.launch(intent)
                    } else {
                        // WiFi 模式直接启动监听
                        syncViewModel.startListening()
                    }
                }
                null -> {}
            }
        } else {
            // 检查是否有权限被永久拒绝（用户选择了"不再询问"）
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

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(DrawerNavigationEnum.Sync.title)
    }

    LaunchedEffect(syncState) {
        when (val state = syncState) {
            is SyncState.Success -> {
                snackbarMessage = state.result.getMessage(context)
                syncViewModel.resetState()
            }
            is SyncState.Error -> {
                snackbarMessage = state.message
                syncViewModel.resetState()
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
        ) {
            // 传输方式选择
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
                                onClick = { syncViewModel.setTransport(type) },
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
                }
            }

            // 操作区域
            AppCard(
                title = stringResource(R.string.sync_actions),
                icon = Icons.Outlined.PlayArrow
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    // 发现并同步按钮
                    SyncButton(
                        label = stringResource(R.string.sync_discover),
                        description = stringResource(R.string.sync_discover_description),
                        icon = Icons.Outlined.Search,
                        isLoading = syncState is SyncState.Discovering,
                        isRunning = syncState is SyncState.Discovering,
                        onClick = {
                            val error = syncViewModel.validateTransport()
                            if (error != null) {
                                snackbarMessage = error
                            } else {
                                pendingAction = SyncAction.DISCOVER
                                permissionLauncher.launch(permissions)
                            }
                        }
                    )

                    // 等待连接按钮
                    SyncButton(
                        label = stringResource(R.string.sync_listen),
                        description = stringResource(R.string.sync_listen_description),
                        icon = Icons.Outlined.Search,
                        isLoading = syncState is SyncState.Listening,
                        isRunning = syncState is SyncState.Listening,
                        onClick = {
                            val error = syncViewModel.validateTransport()
                            if (error != null) {
                                snackbarMessage = error
                            } else {
                                pendingAction = SyncAction.LISTEN
                                permissionLauncher.launch(permissions)
                            }
                        }
                    )

                    // 停止按钮
                    if (syncState is SyncState.Discovering || syncState is SyncState.Listening) {
                        OutlinedButton(
                            onClick = {
                                syncViewModel.stopDiscovery()
                                syncViewModel.stopListening()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Dimens.radiusMd)
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.sync_stop))
                        }
                    }
                }
            }

            // 同步状态
            when (val state = syncState) {
                is SyncState.Syncing -> {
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
                                text = stringResource(R.string.sync_syncing_with, state.deviceName),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                is SyncState.Listening -> {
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
                                text = stringResource(R.string.sync_waiting),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                else -> {}
            }

            // 发现的设备列表
            if (discoveredDevices.isNotEmpty()) {
                AppCard(
                    title = stringResource(R.string.sync_devices, discoveredDevices.size),
                    icon = Icons.Outlined.List
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.spacingMd),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                    ) {
                        discoveredDevices.forEach { device ->
                            DeviceItem(
                                device = device,
                                isSyncing = syncState is SyncState.Syncing,
                                onClick = { syncViewModel.syncWith(device) }
                            )
                        }
                    }
                }
            }

            // 底部间距
            Spacer(modifier = Modifier.height(80.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
private fun DeviceItem(
    device: SyncDevice,
    isSyncing: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isSyncing) { onClick() },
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
                imageVector = Icons.Outlined.ArrowForward,
                contentDescription = stringResource(R.string.sync_connect),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SyncButton(
    label: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isLoading: Boolean,
    isRunning: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeightLarge),
        enabled = !isRunning,
        shape = RoundedCornerShape(Dimens.radiusMd),
        colors = ButtonDefaults.buttonColors(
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
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 同步操作类型（用于权限回调）
 */
private enum class SyncAction {
    DISCOVER,
    LISTEN
}
