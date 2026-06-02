package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import kotlinx.coroutines.flow.filter
import java.time.LocalDate
import java.time.YearMonth

/**
 * 日历网格单元格数据
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
private data class CalendarDay(
    val solarDay: Int,
    val lunarText: String,
    val date: LocalDate,
    val isToday: Boolean,
    val isSelected: Boolean,
    val isCurrentMonth: Boolean,
    val isWeekend: Boolean
)

/**
 * 日期选择对话框组件
 *
 * 使用自定义日历网格，每个日期格子同时显示公历日和农历日。
 * 设计风格：墨历——融合传统农历历法排版与现代极简美学。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarPickerDialog(
    holiday: Holiday,
    calendarService: CalendarService,
    onValueChange: (Holiday) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var dateText by remember {
        mutableStateOf(calendarService.toDateString(holiday.year, holiday.month, holiday.day, holiday.calendarType))
    }
    var ignoreYear by remember { mutableStateOf(holiday.year == null) }
    var calendarType by remember { mutableStateOf(holiday.calendarType) }
    val interactionSource = remember { MutableInteractionSource() }

    val now = LocalDate.now()

    // 将节假日日期转为公历用于日历网格显示
    // 如果是农历节假日，需先转为对应的公历日期
    val initialSolar = remember {
        val hYear = holiday.year ?: now.year
        val hMonth = holiday.month ?: now.monthValue
        val hDay = holiday.day ?: now.dayOfMonth
        if (holiday.calendarType == CalendarType.LUNAR && holiday.month != null && holiday.day != null) {
            try {
                ChineseCalendar(hYear, hMonth, hDay, CalendarType.LUNAR).solar
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    // 日历网格始终以公历运作
    var selectedYear by remember { mutableIntStateOf(initialSolar?.year ?: holiday.year ?: now.year) }
    var selectedMonth by remember { mutableIntStateOf(initialSolar?.month ?: holiday.month ?: now.monthValue) }
    var selectedDay by remember { mutableIntStateOf(initialSolar?.day ?: holiday.day ?: now.dayOfMonth) }

    // 当前日历网格显示的年月
    var displayYear by remember { mutableIntStateOf(selectedYear) }
    var displayMonth by remember { mutableIntStateOf(selectedMonth) }

    // 预览卡片始终以公历为基准显示双历（因为日历网格是公历网格）
    val previewDate by remember(selectedYear, selectedMonth, selectedDay) {
        mutableStateOf(calendarService.toSolarAndLunarString(selectedYear, selectedMonth, selectedDay, CalendarType.SOLAR))
    }

    val solarLabel = stringResource(R.string.holiday_editor_solar)
    val lunarLabel = stringResource(R.string.holiday_editor_lunar)
    val yearLabel = stringResource(R.string.holiday_editor_year)
    val confirmLabel = stringResource(R.string.action_confirm)
    val cancelLabel = stringResource(R.string.action_cancel)
    val saveLabel = stringResource(R.string.cd_save)
    val closeLabel = stringResource(R.string.cd_close)

    // 星期标题
    val weekdayLabels = listOf(
        stringResource(R.string.holiday_editor_weekday_sun),
        stringResource(R.string.holiday_editor_weekday_mon),
        stringResource(R.string.holiday_editor_weekday_tue),
        stringResource(R.string.holiday_editor_weekday_wed),
        stringResource(R.string.holiday_editor_weekday_thu),
        stringResource(R.string.holiday_editor_weekday_fri),
        stringResource(R.string.holiday_editor_weekday_sat),
    )

    // 墨历色彩体系
    val inkDark = MaterialTheme.colorScheme.onSurface
    val inkMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val inkFaint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val accentRed = MaterialTheme.colorScheme.primary
    val surfaceElevated = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceBase = MaterialTheme.colorScheme.surface

    LaunchedEffect(interactionSource) {
        interactionSource.interactions
            .filter { it is PressInteraction.Release }
            .collect { showDatePicker = true }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = dateText,
            onValueChange = { },
            readOnly = true,
            label = { Text(calendarType.desc) },
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.radiusMd),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentRed,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        if (showDatePicker) {
            // 打开对话框时同步显示月份到已选日期
            LaunchedEffect(Unit) {
                displayYear = selectedYear
                displayMonth = selectedMonth
            }

            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    Button(
                        onClick = {
                            showDatePicker = false
                            // 日历网格始终是公历，若选择农历需转回农历存储
                            if (calendarType == CalendarType.LUNAR) {
                                val lunar = ChineseCalendar(selectedYear, selectedMonth, selectedDay, CalendarType.SOLAR).lunar
                                holiday.year = if (ignoreYear) null else lunar.year
                                holiday.month = lunar.month
                                holiday.day = lunar.day
                            } else {
                                holiday.year = if (ignoreYear) null else selectedYear
                                holiday.month = selectedMonth
                                holiday.day = selectedDay
                            }
                            holiday.calendarType = calendarType
                            onValueChange(holiday)
                            dateText = calendarService.toDateString(holiday.year, holiday.month, holiday.day, holiday.calendarType)
                        },
                        shape = RoundedCornerShape(Dimens.radiusMd),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentRed
                        )
                    ) {
                        Icon(Icons.Filled.Done, contentDescription = saveLabel)
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Text(confirmLabel)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showDatePicker = false },
                        shape = RoundedCornerShape(Dimens.radiusMd),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = closeLabel)
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Text(cancelLabel)
                    }
                },
                shape = RoundedCornerShape(Dimens.radius2xl),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = Dimens.spacingLg, vertical = Dimens.spacingMd),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    // ── 选项栏：年份开关 + 公历/农历 ──
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 年份开关
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                        ) {
                            Text(
                                text = yearLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = inkMuted,
                                letterSpacing = 1.sp
                            )
                            Switch(
                                checked = !ignoreYear,
                                onCheckedChange = { ignoreYear = !ignoreYear },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = accentRed,
                                    checkedTrackColor = accentRed.copy(alpha = 0.15f),
                                    uncheckedThumbColor = inkMuted,
                                    uncheckedTrackColor = inkFaint.copy(alpha = 0.3f)
                                )
                            )
                        }

                        // 公历/农历选择
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarTypeChip(
                                label = solarLabel,
                                selected = calendarType == CalendarType.SOLAR,
                                accentColor = accentRed,
                                onClick = { calendarType = CalendarType.SOLAR }
                            )
                            CalendarTypeChip(
                                label = lunarLabel,
                                selected = calendarType == CalendarType.LUNAR,
                                accentColor = accentRed,
                                onClick = { calendarType = CalendarType.LUNAR }
                            )
                        }
                    }

                    // ── 日期预览卡片 ──
                    CalendarPreviewCard(
                        previewText = previewDate,
                        accentColor = accentRed,
                        surfaceColor = surfaceElevated,
                        textColor = inkDark
                    )

                    // ── 分隔线 ──
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        thickness = 0.5.dp
                    )

                    // ── 自定义日历网格 ──
                    CalendarGrid(
                        displayYear = displayYear,
                        displayMonth = displayMonth,
                        selectedYear = selectedYear,
                        selectedMonth = selectedMonth,
                        selectedDay = selectedDay,
                        weekdayLabels = weekdayLabels,
                        inkDark = inkDark,
                        inkMuted = inkMuted,
                        inkFaint = inkFaint,
                        accentRed = accentRed,
                        surfaceElevated = surfaceElevated,
                        onPreviousMonth = {
                            val prev = YearMonth.of(displayYear, displayMonth).minusMonths(1)
                            displayYear = prev.year
                            displayMonth = prev.monthValue
                        },
                        onNextMonth = {
                            val next = YearMonth.of(displayYear, displayMonth).plusMonths(1)
                            displayYear = next.year
                            displayMonth = next.monthValue
                        },
                        onDaySelected = { date ->
                            selectedYear = date.year
                            selectedMonth = date.monthValue
                            selectedDay = date.dayOfMonth
                            if (date.year != displayYear || date.monthValue != displayMonth) {
                                displayYear = date.year
                                displayMonth = date.monthValue
                            }
                        }
                    )

                    Spacer(Modifier.height(Dimens.spacingXs))
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// 日历类型选择芯片
// ═══════════════════════════════════════════════════════════════

@Composable
private fun CalendarTypeChip(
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
        modifier = Modifier.height(32.dp)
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

// ═══════════════════════════════════════════════════════════════
// 日期预览卡片
// ═══════════════════════════════════════════════════════════════

@Composable
private fun CalendarPreviewCard(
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
            verticalArrangement = Arrangement.spacedBy(2.dp)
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
                            .size(4.dp)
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

// ═══════════════════════════════════════════════════════════════
// 自定义日历网格组件
// ═══════════════════════════════════════════════════════════════

/**
 * 自定义日历网格组件
 *
 * 墨历风格：融合传统农历历法排版与现代极简美学。
 * 每个日期格子上方显示公历日，下方以小字显示对应农历日。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
private fun CalendarGrid(
    displayYear: Int,
    displayMonth: Int,
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    weekdayLabels: List<String>,
    inkDark: Color,
    inkMuted: Color,
    inkFaint: Color,
    accentRed: Color,
    surfaceElevated: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDaySelected: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val yearMonth = YearMonth.of(displayYear, displayMonth)
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfWeek = yearMonth.atDay(1).dayOfWeek.value % 7 // 0=周日

    // 预计算本月每天的农历文本（缓存，仅年月变化时重算）
    val lunarTexts = remember(displayYear, displayMonth) {
        (1..daysInMonth).map { day ->
            try {
                ChineseCalendar(displayYear, displayMonth, day, CalendarType.SOLAR).lunar.toString()
            } catch (_: Exception) {
                ""
            }
        }
    }

    // 构建网格数据
    val cells = remember(displayYear, displayMonth, selectedYear, selectedMonth, selectedDay, today) {
        buildList {
            repeat(firstDayOfWeek) { add(null) }
            for (day in 1..daysInMonth) {
                val date = LocalDate.of(displayYear, displayMonth, day)
                val dow = date.dayOfWeek.value % 7
                add(
                    CalendarDay(
                        solarDay = day,
                        lunarText = lunarTexts[day - 1],
                        date = date,
                        isToday = date == today,
                        isSelected = date.year == selectedYear
                                && date.monthValue == selectedMonth
                                && date.dayOfMonth == selectedDay,
                        isCurrentMonth = true,
                        isWeekend = dow == 0 || dow == 6
                    )
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // ── 月份导航栏 ──
        MonthNavigationBar(
            displayYear = displayYear,
            displayMonth = displayMonth,
            accentColor = accentRed,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // ── 星期标题行 ──
        WeekdayHeader(
            labels = weekdayLabels,
            accentColor = accentRed,
            inkFaint = inkFaint
        )

        Spacer(modifier = Modifier.height(Dimens.spacingSm))

        // ── 日期网格 ──
        val rows = cells.chunked(7)
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                val paddedRow = row + List(7 - row.size) { null }
                paddedRow.forEach { day ->
                    if (day != null) {
                        CalendarDayCell(
                            day = day,
                            inkDark = inkDark,
                            inkMuted = inkMuted,
                            inkFaint = inkFaint,
                            accentRed = accentRed,
                            surfaceElevated = surfaceElevated,
                            onClick = { onDaySelected(day.date) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// 月份导航栏
// ═══════════════════════════════════════════════════════════════

@Composable
private fun MonthNavigationBar(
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
                modifier = Modifier.size(20.dp)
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
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${displayMonth}月",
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
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// 星期标题行
// ═══════════════════════════════════════════════════════════════

@Composable
private fun WeekdayHeader(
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

// ═══════════════════════════════════════════════════════════════
// 日历日期格子
// ═══════════════════════════════════════════════════════════════

/**
 * 日历网格中的单个日期格子
 *
 * 墨历风格设计：
 * - 选中状态：圆角矩形背景 + 主色
 * - 今天：底部小圆点指示器
 * - 周末：公历日数字用强调色
 * - 农历日以小字显示在公历日下方，如历书批注
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
private fun CalendarDayCell(
    day: CalendarDay,
    inkDark: Color,
    inkMuted: Color,
    inkFaint: Color,
    accentRed: Color,
    surfaceElevated: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelected = day.isSelected
    val isToday = day.isToday
    val isWeekend = day.isWeekend

    // 背景色
    val backgroundColor = when {
        isSelected -> accentRed
        else -> Color.Transparent
    }

    // 公历日数字颜色
    val solarColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> accentRed
        isWeekend -> accentRed.copy(alpha = 0.8f)
        else -> inkDark
    }

    // 农历文字颜色
    val lunarColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
        isToday -> accentRed.copy(alpha = 0.7f)
        else -> inkFaint
    }

    // 农历文字粗细（初一、十五等重要日子加粗）
    val lunarWeight = when {
        day.lunarText == "初一" || day.lunarText == "十五" -> FontWeight.Medium
        else -> FontWeight.Normal
    }

    Box(
        modifier = modifier
            .aspectRatio(0.85f) // 略扁，给文字更多横向空间
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 公历日
            Text(
                text = day.solarDay.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp,
                color = solarColor,
                maxLines = 1
            )

            // 农历日（如历书批注）
            Text(
                text = day.lunarText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = lunarWeight,
                color = lunarColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = 0.sp
            )
        }

        // 今天指示器（底部小圆点，仅未选中时显示）
        if (isToday && !isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .size(4.dp)
                    .background(accentRed, CircleShape)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// 通用下拉菜单组件
// ═══════════════════════════════════════════════════════════════

/**
 * 通用下拉菜单组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownMenuT(
    modifier: Modifier = Modifier,
    title: String,
    value: T,
    values: List<T>,
    onValueChange: (T) -> Unit,
    readOnly: Boolean = false,
    textConvert: (T) -> String = { it.toString() },
    tConvert: (String) -> T = { value },
    itemContent: @Composable (T) -> Unit = { Text(it.toString()) },
) {
    var expanded by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(textConvert(value)) }
    val filters by remember(values, text) {
        mutableStateOf(
            if (readOnly) values else {
                if (text.isBlank()) {
                    values
                } else {
                    val filter = values.filter { v -> v.toString().startsWith(text) }
                    filter.ifEmpty { listOf(tConvert(text)) }
                }
            })
    }
    val itemHeight = Dimens.listItemHeight

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                if (!readOnly) {
                    text = it.toIntOrNull()?.toString() ?: ""
                }
            },
            readOnly = readOnly,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable),
            label = { Text(title) },
            shape = RoundedCornerShape(Dimens.radiusMd),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .heightIn(max = itemHeight * Dimens.dropdownMaxItems)
                .clip(RoundedCornerShape(Dimens.radiusMd))
        ) {
            values.forEach { item ->
                DropdownMenuItem(
                    modifier = Modifier.height(itemHeight),
                    text = { itemContent(item) },
                    onClick = {
                        onValueChange(item)
                        expanded = false
                        text = textConvert(item)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
