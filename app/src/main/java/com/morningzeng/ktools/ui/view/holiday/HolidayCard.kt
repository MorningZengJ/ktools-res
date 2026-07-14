package com.morningzeng.ktools.ui.view.holiday

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.theme.*

/**
 * 节假日卡片内容组件
 *
 * 双行情境化布局：标题 + 日期行 + 情境行。
 *
 * @param holiday 节假日实体
 * @param tags 关联标签列表
 * @param dateLine 日期行文案
 * @param contextLine 情境行文案
 * @param distance 距离天数（-1 表示已用尽）
 * @param modifier Modifier
 * @param showTagIcon 是否显示左侧标签图标（TagHolidayList 场景设为 false）
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@Composable
fun HolidayCardContent(
    holiday: Holiday,
    tags: List<HolidayTag>,
    dateLine: String,
    secondaryDateLine: String,
    contextLine: String,
    distance: Int,
    showTagIcon: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(Dimens.radiusLg),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.cardElevationLow),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
        // 标签图标（可选）
        if (showTagIcon) {
            val primaryTagColor = tags.firstOrNull()?.let { Color(it.effectiveColor) }
            Box(
                modifier = Modifier
                    .size(Dimens.avatarSize)
                    .clip(RoundedCornerShape(Dimens.radiusMd))
                    .background(primaryTagColor?.copy(alpha = 0.15f) ?: MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getTagIcon(tags),
                    contentDescription = getTagDescription(tags),
                    tint = primaryTagColor ?: MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.iconLg)
                )
            }

            Spacer(modifier = Modifier.width(Dimens.spacingMd))
        }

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

            Spacer(modifier = Modifier.height(Dimens.spacingXxs))

            // 第一行：日期（主日期 + 副日期内联显示）
            if (dateLine.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (secondaryDateLine.isNotBlank()) {
                        Spacer(modifier = Modifier.width(Dimens.spacingXxs))
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingXxs))
                        Text(
                            text = secondaryDateLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            fontWeight = FontWeight.Light,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.spacingXxs))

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
                Spacer(modifier = Modifier.height(Dimens.spacingXs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingXxs)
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
}

/**
 * 根据标签情绪类型获取图标
 */
private fun getTagIcon(tags: List<HolidayTag>): ImageVector {
    val primaryType = tags.firstOrNull()?.type
    return when (primaryType) {
        TagType.JOYFUL, TagType.WARM, TagType.GRATEFUL -> Icons.Outlined.Star
        TagType.SOLEMN, TagType.SORROWFUL -> Icons.Outlined.FavoriteBorder
        TagType.ROMANTIC -> Icons.Outlined.FavoriteBorder
        TagType.DIGNIFIED, TagType.NOSTALGIC -> Icons.Outlined.DateRange
        TagType.RELAXED -> Icons.Outlined.Refresh
        TagType.ANTICIPATING -> Icons.Outlined.Star
        null -> Icons.Outlined.DateRange
    }
}

/**
 * 根据标签获取描述（使用情绪类型 emoji，不使用名称）
 */
private fun getTagDescription(tags: List<HolidayTag>): String {
    return tags.firstOrNull()?.type?.emoji ?: "📅"
}

/**
 * 标签展示 Chip（只读，用于列表项）
 *
 * 背景色和文字色取自标签的 [HolidayTag.effectiveColor]。
 */
@Composable
internal fun TagDisplayChip(
    tag: HolidayTag,
    modifier: Modifier = Modifier
) {
    val tagColor = Color(tag.effectiveColor)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.radiusXs),
        color = tagColor.copy(alpha = 0.15f)
    ) {
        Text(
            text = tag.name,
            style = MaterialTheme.typography.labelSmall,
            color = tagColor,
            modifier = Modifier.padding(horizontal = Dimens.spacingSm, vertical = Dimens.spacingXxs)
        )
    }
}
