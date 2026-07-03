package com.morningzeng.ktools.ui.view.tag

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.holiday.TagDisplayChip

/**
 * 节假日卡片内容（独立版本，不依赖 HolidayViewModel）
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun TagHolidayCardContent(
    holiday: Holiday,
    tags: List<HolidayTag>,
    distance: Int,
    dateLine: String,
    secondaryDateLine: String,
    contextLine: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = Dimens.cardElevationLow,
                shape = RoundedCornerShape(Dimens.radiusLg),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            )
            .clip(RoundedCornerShape(Dimens.radiusLg))
            .background(MaterialTheme.colorScheme.surface)
            .padding(Dimens.spacingMd),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 文字内容
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = holiday.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(Dimens.spacingXxs))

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

            if (contextLine.isNotBlank()) {
                Text(
                    text = contextLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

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

        // 距离天数
        Column(
            horizontalAlignment = Alignment.End
        ) {
            if (distance == 0) {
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
