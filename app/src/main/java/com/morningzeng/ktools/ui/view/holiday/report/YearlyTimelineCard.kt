package com.morningzeng.ktools.ui.view.holiday.report

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.HolidayDistance
import com.morningzeng.ktools.ui.theme.AlphaValues
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 全年时间线卡片
 *
 * 纵向时间轴展示所有节假日，节点颜色区分已过/即将到来/今天。
 *
 * @param timeline 全年节假日时间线（按距离排序）
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun YearlyTimelineCard(
    timeline: List<HolidayDistance>,
    modifier: Modifier = Modifier
) {
    ReportCard(
        title = stringResource(R.string.report_yearly_timeline_title),
        emoji = "⏰",
        modifier = modifier
    ) {
        if (timeline.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                timeline.forEachIndexed { index, item ->
                    TimelineNode(
                        holiday = item,
                        isFirst = index == 0,
                        isLast = index == timeline.lastIndex,
                        index = index
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineNode(
    holiday: HolidayDistance,
    isFirst: Boolean,
    isLast: Boolean,
    index: Int,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val errorColor = MaterialTheme.colorScheme.error

    // 动画
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = AnimationDurations.listItemDuration,
                delayMillis = index * AnimationDurations.listItemDelay
            )
        )
    }

    val nodeColor = when {
        holiday.distance == 0 -> errorColor
        holiday.distance > 0 -> primaryColor
        else -> onSurfaceVariantColor.copy(alpha = AlphaValues.medium)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Dimens.spacingSm),
        verticalAlignment = Alignment.Top
    ) {
        // 时间轴节点 + 连线
        Canvas(
            modifier = Modifier
                .width(Dimens.spacingLg)
                .height(Dimens.spacing3xl)
        ) {
            val centerX = size.width / 2
            val nodeRadius = 5.dp.toPx()
            val centerY = size.height / 2

            // 上方连线
            if (!isFirst) {
                drawLine(
                    color = surfaceVariantColor,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, centerY - nodeRadius),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 节点
            drawCircle(
                color = nodeColor,
                radius = nodeRadius,
                center = Offset(centerX, centerY)
            )

            // 下方连线
            if (!isLast) {
                drawLine(
                    color = surfaceVariantColor,
                    start = Offset(centerX, centerY + nodeRadius),
                    end = Offset(centerX, size.height),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Spacer(modifier = Modifier.width(Dimens.spacingSm))

        // 内容
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = Dimens.spacingXs)
        ) {
            // 标题 + 距离
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = holiday.holiday.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceColor,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // 距离标签
                val distanceText = when {
                    holiday.distance == 0 -> stringResource(R.string.holiday_today_label)
                    holiday.distance > 0 -> stringResource(R.string.report_days_later, holiday.distance)
                    else -> stringResource(R.string.report_days_ago, -holiday.distance)
                }
                Text(
                    text = distanceText,
                    style = MaterialTheme.typography.labelSmall,
                    color = nodeColor,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingXxs))

            // 日期行
            Text(
                text = holiday.dateLine,
                style = MaterialTheme.typography.bodySmall,
                color = onSurfaceVariantColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // 标签
            if (holiday.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(Dimens.spacingXxs))
                Text(
                    text = holiday.tags.joinToString(" ") { it.type.emoji },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
