package com.morningzeng.ktools.ui.view.share

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.model.seal.AppSortConfig
import com.morningzeng.ktools.model.seal.SortDimension
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.formatDuration
import com.morningzeng.ktools.utils.sizeHumanReadable
import com.morningzeng.ktools.vm.ScanState

/**
 * 应用列表 Tab 内容
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppListContent(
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
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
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
                modifier = Modifier.size(40.dp),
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
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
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
