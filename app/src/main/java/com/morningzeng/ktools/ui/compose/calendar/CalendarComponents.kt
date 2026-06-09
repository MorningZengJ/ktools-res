package com.morningzeng.ktools.ui.compose.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens
import java.time.LocalDate

/**
 * 日历网格单元格数据
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
data class CalendarDay(
    val solarDay: Int,
    val lunarText: String,
    val date: LocalDate,
    val isToday: Boolean,
    val isSelected: Boolean,
    val isCurrentMonth: Boolean,
    val isWeekend: Boolean
)

/**
 * 日历类型选择芯片
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun CalendarTypeChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val backgroundColor = if (selected) accentColor else Color.Transparent
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val borderStroke = if (!selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        BorderStroke(0.dp, Color.Transparent)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Dimens.radiusSm),
        color = backgroundColor,
        border = borderStroke,
        modifier = Modifier.height(Dimens.spacingXl)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                letterSpacing = 0.5.sp
            )
        }
    }
}

/**
 * 日期预览卡片
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun CalendarPreviewCard(
    previewText: String,
    accentColor: Color,
    surfaceColor: Color,
    textColor: Color
) {
    // 解析预览文本为两行
    val lines = previewText.split("\n")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusMd),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingXxs)
        ) {
            // 左侧装饰竖线 + 文本
            lines.forEachIndexed { index, line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // 装饰点
                    Box(
                        modifier = Modifier
                            .size(Dimens.spacingXs)
                            .background(
                                if (index == 0) accentColor else accentColor.copy(alpha = 0.4f),
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    Text(
                        text = line,
                        style = if (index == 0) {
                            MaterialTheme.typography.bodyMedium
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = if (index == 0) textColor else textColor.copy(alpha = 0.7f),
                        fontWeight = if (index == 0) FontWeight.Medium else FontWeight.Normal,
                        letterSpacing = 0.3.sp
                    )
                }
            }
        }
    }
}

/**
 * 月份导航栏
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun MonthNavigationBar(
    displayYear: Int,
    displayMonth: Int,
    accentColor: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左箭头
        FilledIconButton(
            onClick = onPreviousMonth,
            modifier = Modifier.size(36.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = CircleShape
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm)
            )
        }

        Spacer(modifier = Modifier.width(Dimens.spacingLg))

        // 年月标题
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${displayYear}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(Dimens.spacingXxs))
            Text(
                text = stringResource(R.string.calendar_month_format, displayMonth),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.width(Dimens.spacingLg))

        // 右箭头
        FilledIconButton(
            onClick = onNextMonth,
            modifier = Modifier.size(36.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = CircleShape
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm)
            )
        }
    }
}

/**
 * 星期标题行
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun WeekdayHeader(
    labels: List<String>,
    accentColor: Color,
    inkFaint: Color
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            val isWeekend = index == 0 || index == 6
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isWeekend) accentColor.copy(alpha = 0.6f) else inkFaint,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
        }
    }
}
