package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.SyncConflictPreview
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncSelectionConfig
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.dto.TransferProgress
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.ui.compose.sync.DataSelectionContent
import com.morningzeng.ktools.ui.theme.Dimens

// ==================== 公开入口 ====================

/**
 * 同步数据 BottomSheet 内容
 *
 * 根据当前 [SyncState] 展示不同的内容：
 * - SelectingSend / SelectingRecv → 数据选择列表
 * - Sending / Receiving → 传输进度
 * - SendComplete / RecvComplete → 结果展示
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun SyncDataSheet(
    syncState: SyncState,
    onConfirmSend: (SyncSelectionResult) -> Unit,
    onConfirmReceive: (SyncSelectionResult) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = syncState,
        label = "SyncDataSheetContent",
        modifier = modifier
    ) { state ->
        when (state) {
            is SyncState.PreviewingMerge -> {
                ConflictPreviewContent(
                    preview = state.preview,
                    sourceDevice = state.sourceDevice,
                    onConfirm = { onConfirmReceive(it) }
                )
            }
            is SyncState.SelectingSend -> {
                DataSelectionContent(
                    title = stringResource(R.string.sync_send_to, state.targetDevice.name),
                    isReceiver = false,
                    data = state.localData,
                    confirmLabel = stringResource(R.string.sync_confirm_send),
                    onConfirm = onConfirmSend
                )
            }
            is SyncState.SendingProgress -> {
                ProgressContent(
                    icon = Icons.Outlined.Share,
                    message = stringResource(R.string.sync_sending_to, state.deviceName),
                    progress = state.progress
                )
            }
            is SyncState.ReceivingProgress -> {
                ProgressContent(
                    icon = Icons.Outlined.Search,
                    message = stringResource(R.string.sync_receiving_from, state.deviceName),
                    progress = state.progress
                )
            }
            is SyncState.SendComplete -> {
                SendResultContent(state = state, onDone = onDone)
            }
            is SyncState.RecvComplete -> {
                RecvResultContent(state = state, onDone = onDone)
            }
            else -> { Spacer(modifier = Modifier.height(1.dp)) }
        }
    }
}

// ==================== 冲突预览 ====================

@Composable
private fun ConflictPreviewContent(
    preview: SyncConflictPreview,
    sourceDevice: SyncDevice,
    onConfirm: (SyncSelectionResult) -> Unit,
    modifier: Modifier = Modifier
) {
    var mergeMode by remember { mutableStateOf(MergeMode.INCREMENTAL) }
    var confirmed by remember { mutableStateOf(false) }

    if (confirmed) {
        onConfirm(
            SyncSelectionResult(
                selectedHolidayIds = preview.holidaysToAdd.map { it.syncId }.toSet() +
                        preview.holidaysToUpdate.map { it.syncId }.toSet(),
                config = SyncSelectionConfig(),
                mergeMode = mergeMode
            )
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd)
            .padding(bottom = Dimens.spacingXl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Text(
            text = stringResource(R.string.sync_recv_from, sourceDevice.name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSm))
        Text(
            text = stringResource(R.string.sync_preview_title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(Dimens.radiusMd)
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                if (preview.holidaysToAdd.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Add,
                        label = stringResource(R.string.sync_preview_add_label),
                        value = stringResource(R.string.sync_result_added_count, preview.holidaysToAdd.size)
                    )
                }
                if (preview.holidaysToUpdate.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Refresh,
                        label = stringResource(R.string.sync_preview_update_label),
                        value = stringResource(R.string.sync_result_updated_count, preview.holidaysToUpdate.size)
                    )
                }
                if (preview.holidaysToDelete.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Delete,
                        label = stringResource(R.string.sync_preview_delete_label),
                        value = stringResource(R.string.sync_result_deleted_count, preview.holidaysToDelete.size),
                        valueColor = MaterialTheme.colorScheme.error
                    )
                }
                if (preview.tagsToCreate.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Star,
                        label = stringResource(R.string.sync_preview_tags_label),
                        value = stringResource(R.string.sync_result_tags_created_short, preview.tagsToCreate.size)
                    )
                }
                if (preview.configChanges.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Settings,
                        label = stringResource(R.string.sync_group_config),
                        value = stringResource(R.string.sync_result_config_overwritten)
                    )
                }
                if (preview.watchlistToAdd.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Star,
                        label = stringResource(R.string.sync_preview_watchlist_add_label),
                        value = stringResource(R.string.sync_result_added_count, preview.watchlistToAdd.size)
                    )
                }
                if (preview.watchlistToUpdate.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Refresh,
                        label = stringResource(R.string.sync_preview_watchlist_update_label),
                        value = stringResource(R.string.sync_result_updated_count, preview.watchlistToUpdate.size)
                    )
                }
                if (preview.profileChanges.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Person,
                        label = stringResource(R.string.sync_preview_profile_label),
                        value = stringResource(R.string.sync_result_config_overwritten)
                    )
                }
                if (preview.settingsChanges.isNotEmpty()) {
                    ResultRow(
                        icon = Icons.Outlined.Settings,
                        label = stringResource(R.string.sync_preview_settings_label),
                        value = stringResource(R.string.sync_result_config_overwritten)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        // 合并模式选择
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            MergeMode.entries.forEach { mode ->
                FilterChip(
                    selected = mergeMode == mode,
                    onClick = { mergeMode = mode },
                    label = {
                        Text(
                            text = when (mode) {
                                MergeMode.INCREMENTAL -> stringResource(R.string.sync_merge_incremental)
                                MergeMode.OVERWRITE -> stringResource(R.string.sync_merge_overwrite)
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(Dimens.radiusMd)
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Button(
            onClick = { confirmed = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.radiusMd)
        ) {
            Text(stringResource(R.string.sync_confirm_recv))
        }
    }
}

// ==================== 进度展示 ====================

@Composable
private fun ProgressContent(
    icon: ImageVector,
    message: String,
    progress: TransferProgress? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimens.spacing2xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
    ) {
        if (progress != null && progress.totalBytes > 0) {
            LinearProgressIndicator(
                progress = { progress.progress },
                modifier = Modifier.fillMaxWidth(),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            val mbTransferred = String.format("%.1f", progress.bytesTransferred / 1024.0 / 1024.0)
            val mbTotal = String.format("%.1f", progress.totalBytes / 1024.0 / 1024.0)
            Text(
                text = "$mbTransferred MB / $mbTotal MB",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                strokeWidth = 3.dp
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ==================== 结果展示 ====================

@Composable
private fun SendResultContent(
    state: SyncState.SendComplete,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd)
            .padding(bottom = Dimens.spacingXl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(Dimens.spacingMd))
        Text(
            text = stringResource(R.string.sync_send_complete),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(Dimens.radiusMd)
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                ResultRow(
                    icon = Icons.Outlined.DateRange,
                    label = stringResource(R.string.sync_group_holidays, state.sentHolidays),
                    value = stringResource(R.string.sync_result_sent, state.sentHolidays)
                )
                if (state.sentWatchlist > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Star,
                        label = stringResource(R.string.category_watchlist),
                        value = stringResource(R.string.sync_result_sent, state.sentWatchlist)
                    )
                }
                for (config in state.sentConfigs) {
                    val labelRes = when (config) {
                        "just_my_socks" -> R.string.category_jms_config
                        "profile" -> R.string.category_profile
                        "settings" -> R.string.category_settings
                        "checkin" -> R.string.category_checkin
                        "ai_configs" -> R.string.category_ai_configs
                        else -> null
                    }
                    if (labelRes != null) {
                        ResultRow(
                            icon = Icons.Outlined.Settings,
                            label = stringResource(labelRes),
                            value = stringResource(R.string.sync_result_sent_config)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.radiusMd)
        ) {
            Text(stringResource(R.string.sync_done))
        }
    }
}

@Composable
private fun RecvResultContent(
    state: SyncState.RecvComplete,
    onDone: () -> Unit
) {
    val result = state.result

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd)
            .padding(bottom = Dimens.spacingXl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(Dimens.spacingMd))
        Text(
            text = stringResource(R.string.sync_recv_complete),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(Dimens.radiusMd)
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                if (result.holidaysDeleted > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Delete,
                        label = stringResource(R.string.sync_result_deleted_label),
                        value = stringResource(R.string.sync_result_deleted_count, result.holidaysDeleted),
                        valueColor = MaterialTheme.colorScheme.error
                    )
                }
                if (result.holidaysAdded > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Add,
                        label = stringResource(R.string.sync_result_added_label),
                        value = stringResource(R.string.sync_result_added_count, result.holidaysAdded)
                    )
                }
                if (result.holidaysUpdated > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Refresh,
                        label = stringResource(R.string.sync_result_updated_label),
                        value = stringResource(R.string.sync_result_updated_count, result.holidaysUpdated)
                    )
                }
                if (result.holidaysSkipped > 0) {
                    ResultRow(
                        icon = Icons.AutoMirrored.Outlined.ArrowForward,
                        label = stringResource(R.string.sync_result_skipped_label),
                        value = stringResource(R.string.sync_result_skipped_count, result.holidaysSkipped)
                    )
                }
                if (result.tagsCreated > 0 || result.tagsLinked > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Star,
                        label = stringResource(R.string.sync_group_tags),
                        value = buildString {
                            if (result.tagsCreated > 0) append(stringResource(R.string.sync_result_tags_created_short, result.tagsCreated))
                            if (result.tagsCreated > 0 && result.tagsLinked > 0) append(" · ")
                            if (result.tagsLinked > 0) append(stringResource(R.string.sync_result_tags_linked_short, result.tagsLinked))
                        }
                    )
                }
                if (result.configUpdated) {
                    ResultRow(
                        icon = Icons.Outlined.Settings,
                        label = stringResource(R.string.sync_group_config),
                        value = stringResource(R.string.sync_result_config_overwritten)
                    )
                }
                if (result.watchlistAdded > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Star,
                        label = stringResource(R.string.sync_result_watchlist_added_label),
                        value = stringResource(R.string.sync_result_added_count, result.watchlistAdded)
                    )
                }
                if (result.watchlistUpdated > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Refresh,
                        label = stringResource(R.string.sync_result_watchlist_updated_label),
                        value = stringResource(R.string.sync_result_updated_count, result.watchlistUpdated)
                    )
                }
                if (result.watchlistDeleted > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Delete,
                        label = stringResource(R.string.sync_result_deleted_label),
                        value = stringResource(R.string.sync_result_deleted_count, result.watchlistDeleted),
                        valueColor = MaterialTheme.colorScheme.error
                    )
                }
                if (result.profileUpdated) {
                    ResultRow(
                        icon = Icons.Outlined.Person,
                        label = stringResource(R.string.category_profile),
                        value = stringResource(R.string.sync_result_config_overwritten)
                    )
                }
                if (result.settingsUpdated) {
                    ResultRow(
                        icon = Icons.Outlined.Settings,
                        label = stringResource(R.string.category_settings),
                        value = stringResource(R.string.sync_result_config_overwritten)
                    )
                }
                if (result.checkinSitesImported > 0) {
                    ResultRow(
                        icon = Icons.Outlined.HowToReg,
                        label = stringResource(R.string.category_checkin),
                        value = stringResource(R.string.sync_result_checkin_imported, result.checkinSitesImported)
                    )
                }
                if (result.aiConfigsImported > 0) {
                    ResultRow(
                        icon = Icons.Outlined.Psychology,
                        label = stringResource(R.string.category_ai_configs),
                        value = stringResource(R.string.sync_result_ai_imported, result.aiConfigsImported)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.radiusMd)
        ) {
            Text(stringResource(R.string.sync_done))
        }
    }
}

@Composable
private fun ResultRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconSm),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(Dimens.spacingSm))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}

