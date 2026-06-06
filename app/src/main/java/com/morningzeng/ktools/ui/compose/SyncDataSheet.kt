package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncResult
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncState
import com.morningzeng.ktools.ui.theme.Dimens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
            is SyncState.SelectingSend -> {
                DataSelectionContent(
                    title = stringResource(R.string.sync_send_to, state.targetDevice.name),
                    isReceiver = false,
                    data = state.localData,
                    confirmLabel = stringResource(R.string.sync_confirm_send),
                    onConfirm = onConfirmSend
                )
            }
            is SyncState.SelectingRecv -> {
                DataSelectionContent(
                    title = stringResource(R.string.sync_recv_from, state.sourceDevice.name),
                    isReceiver = true,
                    data = state.remoteData,
                    confirmLabel = stringResource(R.string.sync_confirm_recv),
                    onConfirm = onConfirmReceive
                )
            }
            is SyncState.Sending -> {
                ProgressContent(
                    icon = Icons.Outlined.Share,
                    message = stringResource(R.string.sync_sending_to, state.deviceName)
                )
            }
            is SyncState.Receiving -> {
                ProgressContent(
                    icon = Icons.Outlined.Search,
                    message = stringResource(R.string.sync_receiving_from, state.deviceName)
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

// ==================== 数据选择 ====================

@Composable
private fun DataSelectionContent(
    title: String,
    isReceiver: Boolean,
    data: SyncData,
    confirmLabel: String,
    onConfirm: (SyncSelectionResult) -> Unit
) {
    val holidays = data.holidays
    val holidayTags = data.holidayTags
    val hasConfig = data.justMySocksConfig != null

    // 各项选中状态
    val selectedHolidays = remember {
        mutableStateMapOf<String, Boolean>().apply {
            holidays.forEach { put(it.syncId, true) }
        }
    }
    val configSelected = remember { mutableStateOf(true) }

    // 合并模式（仅接收方）
    val mergeMode = remember { mutableStateOf(MergeMode.INCREMENTAL) }
    var showOverwriteConfirm by remember { mutableStateOf(false) }

    // 计数
    val selectedCount = selectedHolidays.values.count { it } +
            if (hasConfig && configSelected.value) 1 else 0
    val totalCount = holidays.size + if (hasConfig) 1 else 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd)
            .padding(bottom = Dimens.spacingXl)
    ) {
        // 标题
        SheetHeader(title = title)

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .animateContentSize()
        ) {
            // 合并模式选择（仅接收方）
            if (isReceiver) {
                MergeModeSelector(
                    selectedMode = mergeMode.value,
                    onModeChange = { newMode ->
                        if (newMode == MergeMode.OVERWRITE) {
                            showOverwriteConfirm = true
                        } else {
                            mergeMode.value = newMode
                        }
                    }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
            }

            // 全选行
            SelectAllRow(
                selectedCount = selectedCount,
                totalCount = totalCount,
                onToggle = { selectAll ->
                    selectedHolidays.keys.forEach { selectedHolidays[it] = selectAll }
                    configSelected.value = selectAll
                }
            )

            Spacer(modifier = Modifier.height(Dimens.spacingSm))

            // 节假日分组
            if (holidays.isNotEmpty()) {
                HolidayGroupSection(
                    holidays = holidays,
                    holidayTags = holidayTags,
                    selectedMap = selectedHolidays,
                    onToggleGroup = { selectAll ->
                        holidays.forEach { selectedHolidays[it.syncId] = selectAll }
                    },
                    onToggleItem = { syncId, selected ->
                        selectedHolidays[syncId] = selected
                    }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
            }

            // JustMySocks 配置
            if (hasConfig) {
                ConfigSection(
                    config = data.justMySocksConfig!!,
                    selected = configSelected.value,
                    onToggle = { configSelected.value = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // 确认按钮
        SyncConfirmButton(
            label = confirmLabel,
            selectedCount = selectedCount,
            totalCount = totalCount,
            enabled = selectedCount > 0,
            onClick = {
                onConfirm(
                    SyncSelectionResult(
                        selectedHolidayIds = selectedHolidays.filter { it.value }.keys.toSet(),
                        includeConfig = hasConfig && configSelected.value,
                        mergeMode = mergeMode.value
                    )
                )
            }
        )
    }

    // 覆盖确认弹窗
    if (showOverwriteConfirm) {
        OverwriteConfirmDialog(
            localHolidayCount = holidays.size,
            onConfirm = {
                mergeMode.value = MergeMode.OVERWRITE
                showOverwriteConfirm = false
            },
            onDismiss = { showOverwriteConfirm = false }
        )
    }
}

// ==================== 子组件 ====================

@Composable
private fun SheetHeader(title: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .padding(vertical = Dimens.spacingSm)
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .padding(bottom = Dimens.spacingSm)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(2.dp))
            )
        }
        Surface(
            modifier = Modifier
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        ) {}
        Spacer(modifier = Modifier.height(Dimens.spacingMd))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(Dimens.spacingXs))
    }
}

@Composable
private fun SelectAllRow(
    selectedCount: Int,
    totalCount: Int,
    onToggle: (Boolean) -> Unit
) {
    val allSelected = selectedCount == totalCount && totalCount > 0
    val noneSelected = selectedCount == 0

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable { onToggle(!allSelected) },
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(Dimens.radiusMd)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = allSelected,
                onCheckedChange = { onToggle(it) }
            )
            Spacer(modifier = Modifier.width(Dimens.spacingSm))
            Text(
                text = stringResource(R.string.sync_select_all, totalCount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.sync_selected_count, selectedCount, totalCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HolidayGroupSection(
    holidays: List<Holiday>,
    holidayTags: List<com.morningzeng.ktools.model.dto.SyncHolidayTag>,
    selectedMap: MutableMap<String, Boolean>,
    onToggleGroup: (Boolean) -> Unit,
    onToggleItem: (String, Boolean) -> Unit
) {
    val selectedInGroup = holidays.count { selectedMap[it.syncId] == true }
    val groupChecked = selectedInGroup == holidays.size
    val context = androidx.compose.ui.platform.LocalContext.current

    Column {
        // 分组标题
        GroupHeader(
            title = stringResource(R.string.sync_group_holidays, holidays.size),
            icon = Icons.Outlined.DateRange,
            checked = groupChecked,
            onToggle = { onToggleGroup(!groupChecked) }
        )

        // 各节假日项
        holidays.forEach { holiday ->
            val tagNames = holidayTags
                .firstOrNull { it.holidaySyncId == holiday.syncId }
                ?.tagNames ?: emptyList()

            SyncDataItem(
                title = holiday.title,
                subtitle = formatHolidaySubtitle(context, holiday, tagNames),
                checked = selectedMap[holiday.syncId] == true,
                onCheckedChange = { onToggleItem(holiday.syncId, it) }
            )
        }
    }
}

@Composable
private fun GroupHeader(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.spacingXs)
            .clickable { onToggle() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() }
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconSm),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(Dimens.spacingSm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SyncDataItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .clickable { onCheckedChange(!checked) }
            .padding(start = Dimens.spacingLg, end = Dimens.spacingSm, top = Dimens.spacingXs, bottom = Dimens.spacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.width(Dimens.spacingSm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ConfigSection(
    config: JustMySocksConfigDTO,
    selected: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Column {
        GroupHeader(
            title = stringResource(R.string.sync_group_config),
            icon = Icons.Outlined.Settings,
            checked = selected,
            onToggle = { onToggle(!selected) }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Dimens.radiusSm))
                .clickable { onToggle(!selected) }
                .padding(start = Dimens.spacingLg, end = Dimens.spacingSm, top = Dimens.spacingXs, bottom = Dimens.spacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = onToggle,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(Dimens.spacingSm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.host,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (config.serviceId.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.sync_config_service, config.serviceId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncConfirmButton(
    label: String,
    selectedCount: Int,
    totalCount: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.radiusMd)
    ) {
        Text(
            text = stringResource(R.string.sync_confirm_with_count, label, selectedCount, totalCount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

// ==================== 进度展示 ====================

@Composable
private fun ProgressContent(
    icon: ImageVector,
    message: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimens.spacing2xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            strokeWidth = 3.dp
        )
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
                if (state.sentConfig) {
                    ResultRow(
                        icon = Icons.Outlined.Settings,
                        label = stringResource(R.string.sync_group_config),
                        value = stringResource(R.string.sync_result_sent_config)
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

// ==================== 工具函数 ====================

private fun formatHolidaySubtitle(context: android.content.Context, holiday: Holiday, tagNames: List<String>): String {
    val dateStr = buildString {
        if (holiday.calendarType == com.morningzeng.ktools.enums.CalendarType.LUNAR) {
            append(context.getString(com.morningzeng.ktools.R.string.sync_lunar_prefix_short))
        }
        val parts = mutableListOf<String>()
        holiday.year?.let { parts.add("%04d".format(it)) }
        holiday.month?.let { parts.add("%02d".format(it)) }
        holiday.day?.let { parts.add("%02d".format(it)) }
        append(parts.joinToString("-"))
    }
    return if (tagNames.isNotEmpty()) {
        "$dateStr  ${tagNames.joinToString(", ")}"
    } else {
        dateStr
    }
}
