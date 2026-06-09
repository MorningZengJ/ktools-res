package com.morningzeng.ktools.ui.view.share

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.model.seal.AppTransferState
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.sizeHumanReadable

/**
 * 传输 Tab 内容
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun TransferContent(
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
                            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(20.dp))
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
