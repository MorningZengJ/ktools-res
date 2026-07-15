package com.morningzeng.ktools.ui.compose.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onNextMonth: () -> Unit,
    onYearClick: (() -> Unit)? = null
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
            // 年份 — 可点击打开年份选择器
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(Dimens.radiusXs))
                    .then(
                        if (onYearClick != null) {
                            Modifier.clickable { onYearClick.invoke() }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = Dimens.spacingXs, vertical = Dimens.spacingXxs)
            ) {
                Text(
                    text = "${displayYear}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (onYearClick != null)
                        accentColor.copy(alpha = 0.8f)
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    letterSpacing = 2.sp
                )
                if (onYearClick != null) {
                    Spacer(modifier = Modifier.width(Dimens.spacingXxxs))
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = stringResource(R.string.cd_select_year),
                        modifier = Modifier.size(Dimens.iconTiny),
                        tint = accentColor.copy(alpha = 0.6f)
                    )
                }
            }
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

/**
 * 年份选择弹出面板
 *
 * 以当前显示年份所在十年为基准，展示 4 列年份网格。
 * 支持十年间导航、当前年/已选年高亮。
 * 年份范围受农历库限制：1900-2100。
 *
 * @author Morning Zeng
 * @since 2026-07-15
 */
@Composable
fun YearPickerPopup(
    visible: Boolean,
    currentYear: Int,
    displayYear: Int,
    minYear: Int = 1900,
    maxYear: Int = 2100,
    accentColor: Color,
    onYearSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    // 十年起始年份，以 displayYear 所在十年为基准
    var decadeStart by remember { mutableIntStateOf((displayYear / 10) * 10) }

    // 打开时自动对齐到 displayYear 所在的十年
    LaunchedEffect(visible) {
        decadeStart = (displayYear / 10) * 10
    }

    val decadeEnd = (decadeStart + 9).coerceAtMost(maxYear)
    val canGoPrevious = decadeStart > minYear
    val canGoNext = decadeEnd < maxYear

    // 半透明遮罩 + 居中卡片
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(260.dp)
                .clickable(enabled = false) { }, // 阻止点击穿透
            shape = RoundedCornerShape(Dimens.radiusLg),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = Dimens.cardElevationDialog)
        ) {
            Column(
                modifier = Modifier.padding(Dimens.spacingMd),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── 十年导航栏 ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (canGoPrevious) decadeStart -= 10 },
                        enabled = canGoPrevious,
                        modifier = Modifier.size(Dimens.iconLg)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_previous_decade),
                            modifier = Modifier.size(Dimens.iconSm)
                        )
                    }

                    Text(
                        text = "$decadeStart - $decadeEnd",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    IconButton(
                        onClick = { if (canGoNext) decadeStart += 10 },
                        enabled = canGoNext,
                        modifier = Modifier.size(Dimens.iconLg)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_decade),
                            modifier = Modifier.size(Dimens.iconSm)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    thickness = 0.5.dp
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                // ── 年份网格（4 列） ──
                val yearsInDecade = (decadeStart..decadeEnd).toList()
                val rows = yearsInDecade.chunked(4)

                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                    ) {
                        val padded = row + List(4 - row.size) { null }
                        padded.forEach { year ->
                            if (year != null) {
                                YearCell(
                                    year = year,
                                    isCurrentYear = year == currentYear,
                                    isDisplayYear = year == displayYear,
                                    isInRange = year in minYear..maxYear,
                                    accentColor = accentColor,
                                    onClick = { onYearSelected(year) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(Dimens.spacingXs))
                }
            }
        }
    }
}

/**
 * 年份网格中的单个年份格子
 *
 * 三种状态：
 * - 当前年（今天）：底部圆点指示器
 * - 当前展示年（displayYear）：填充主色背景 + 白色文字
 * - 默认：纯文本
 * - 超出范围(outside 1900-2100)：灰色禁用
 *
 * @author Morning Zeng
 * @since 2026-07-15
 */
@Composable
private fun YearCell(
    year: Int,
    isCurrentYear: Boolean,
    isDisplayYear: Boolean,
    isInRange: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when {
        isDisplayYear -> accentColor
        else -> Color.Transparent
    }

    val textColor = when {
        !isInRange -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        isDisplayYear -> MaterialTheme.colorScheme.onPrimary
        isCurrentYear -> accentColor
        else -> MaterialTheme.colorScheme.onSurface
    }

    val fontWeight = when {
        isDisplayYear || isCurrentYear -> FontWeight.Bold
        else -> FontWeight.Normal
    }

    Box(
        modifier = modifier
            .aspectRatio(1.2f)
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .background(backgroundColor)
            .then(
                if (isInRange) Modifier.clickable(onClick = onClick)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = fontWeight,
            color = textColor
        )

        // 今天指示器（底部小圆点，复用 CalendarDayCell 的 today 点模式）
        if (isCurrentYear && !isDisplayYear) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .size(4.dp)
                    .background(accentColor, CircleShape)
            )
        }
    }
}
