package com.morningzeng.ktools.ui.compose.sync

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncHolidayTag
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.ui.compose.MergeModeSelector
import com.morningzeng.ktools.ui.compose.OverwriteConfirmDialog
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 数据选择内容
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun DataSelectionContent(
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

/**
 * 表头组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun SheetHeader(title: String) {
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

/**
 * 全选行组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun SelectAllRow(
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

/**
 * 节假日分组组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun HolidayGroupSection(
    holidays: List<Holiday>,
    holidayTags: List<SyncHolidayTag>,
    selectedMap: MutableMap<String, Boolean>,
    onToggleGroup: (Boolean) -> Unit,
    onToggleItem: (String, Boolean) -> Unit
) {
    val allSelected = holidays.all { selectedMap[it.syncId] == true }
    val noneSelected = holidays.none { selectedMap[it.syncId] == true }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
    ) {
        // 分组头
        GroupHeader(
            icon = Icons.Outlined.DateRange,
            title = stringResource(R.string.sync_group_holidays, holidays.size),
            selected = allSelected,
            onToggle = { onToggleGroup(!allSelected) }
        )

        // 节假日列表
        holidays.forEach { holiday ->
            val tagNames = holidayTags
                .filter { it.holidaySyncId == holiday.syncId }
                .flatMap { it.tagNames }
            val isSelected = selectedMap[holiday.syncId] ?: false

            SyncDataItem(
                title = holiday.title,
                subtitle = formatHolidaySubtitle(holiday, tagNames),
                selected = isSelected,
                onToggle = { onToggleItem(holiday.syncId, !isSelected) }
            )
        }
    }
}

/**
 * 分组头组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun GroupHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable { onToggle() },
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        shape = RoundedCornerShape(Dimens.radiusMd)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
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
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

/**
 * 同步数据项组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun SyncDataItem(
    title: String,
    subtitle: String,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable { onToggle() },
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        },
        shape = RoundedCornerShape(Dimens.radiusMd)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(Dimens.spacingSm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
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
}

/**
 * 配置区域组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun ConfigSection(
    config: JustMySocksConfigDTO,
    selected: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable { onToggle(!selected) },
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        },
        shape = RoundedCornerShape(Dimens.radiusMd)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(Dimens.spacingSm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sync_group_config),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.sync_config_host, config.host),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle(it) }
            )
        }
    }
}

/**
 * 确认按钮组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun SyncConfirmButton(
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

/**
 * 格式化节假日副标题
 */
@Composable
private fun formatHolidaySubtitle(holiday: Holiday, tagNames: List<String>): String {
    val dateStr = buildString {
        if (holiday.calendarType == com.morningzeng.ktools.enums.CalendarType.LUNAR) {
            append(stringResource(R.string.sync_lunar_prefix_short))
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
