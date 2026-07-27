package com.morningzeng.ktools.ui.compose.sync

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.SyncHolidayTag
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.ui.theme.Dimens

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
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
    ) {
        // 分组头（支持折叠）
        GroupHeader(
            icon = Icons.Outlined.DateRange,
            title = stringResource(R.string.sync_group_holidays, holidays.size),
            selected = allSelected,
            expanded = expanded,
            onToggle = { onToggleGroup(!allSelected) },
            onExpandToggle = { expanded = !expanded }
        )

        // 节假日列表（可折叠）
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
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

/**
 * 同步分类选择组件
 *
 * 用于 watchlist、profile、settings、checkin、aiConfigs 等分类的选择。
 *
 * @author Morning Zeng
 * @since 2026-07-27
 */
@Composable
fun SyncCategorySection(
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    selected: Boolean,
    onToggle: (Boolean) -> Unit
) {
    GroupHeader(
        icon = icon,
        title = if (subtitle.isNotEmpty()) "$title ($subtitle)" else title,
        selected = selected,
        onToggle = { onToggle(!selected) }
    )
}
