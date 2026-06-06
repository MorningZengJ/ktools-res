package com.morningzeng.ktools.ui.view.holiday

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.enums.TagCategory
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.HolidayViewModel

/**
 * 节假日卡片内容组件
 *
 * 双行情境化布局：标题 + 日期行 + 情境行。
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@Composable
fun HolidayCardContent(
    holiday: Holiday,
    viewModel: HolidayViewModel,
    modifier: Modifier = Modifier
) {
    val holidayTagsMap by viewModel.holidayTagsMap.collectAsState()
    val tags = holidayTagsMap[holiday.id] ?: emptyList()
    val (dateLine, contextLine) = viewModel.getDescriptionPair(holiday)
    val distance = viewModel.calendarService.calculateDistance(
        holiday.year, holiday.month, holiday.day,
        holiday.calendarType, holiday.repeatType,
        holiday.repeatInterval, holiday.dayOfWeek,
        holiday.repeatCount
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 标签图标
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = getTagIcon(tags),
                contentDescription = getTagDescription(tags),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // 文字内容（双行）
        Column(
            modifier = Modifier.weight(1f)
        ) {
            // 标题
            Text(
                text = holiday.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            // 第一行：日期
            if (dateLine.isNotBlank()) {
                Text(
                    text = dateLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 第二行：情境文案
            if (contextLine.isNotBlank()) {
                Text(
                    text = contextLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 第三行：关联标签
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    tags.forEach { tag ->
                        TagDisplayChip(tag = tag)
                    }
                }
            }
        }

        // 距离天数（今日特殊显示）
        Column(
            horizontalAlignment = Alignment.End
        ) {
            if (distance == 0) {
                // 今日：红色强调
                Text(
                    text = stringResource(R.string.holiday_today_label),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "$distance",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = stringResource(R.string.label_day),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 根据标签语义分类获取图标
 */
private fun getTagIcon(tags: List<HolidayTag>): ImageVector {
    val primaryCategory = tags.firstOrNull()?.category
    return when (primaryCategory) {
        TagCategory.BIRTHDAY -> Icons.Outlined.Star
        TagCategory.DEATH_ANNIVERSARY -> Icons.Outlined.FavoriteBorder
        TagCategory.SUBSCRIPTION -> Icons.Outlined.Refresh
        TagCategory.MARKETING -> Icons.Outlined.ShoppingCart
        TagCategory.FESTIVAL -> Icons.Outlined.Star
        TagCategory.SOLAR_TERM -> Icons.Outlined.DateRange
        TagCategory.MEMORIAL -> Icons.Outlined.FavoriteBorder
        null -> Icons.Outlined.DateRange
    }
}

/**
 * 根据标签获取描述（使用语义分类 emoji，不使用名称）
 */
private fun getTagDescription(tags: List<HolidayTag>): String {
    return tags.firstOrNull()?.category?.emoji ?: "📅"
}

/**
 * 标签展示 Chip（只读，用于列表项）
 */
@Composable
internal fun TagDisplayChip(
    tag: HolidayTag,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
    ) {
        Text(
            text = tag.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
