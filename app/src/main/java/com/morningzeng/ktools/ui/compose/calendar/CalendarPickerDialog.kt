package com.morningzeng.ktools.ui.compose.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import kotlinx.coroutines.flow.filter
import java.time.LocalDate
import java.time.YearMonth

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
    toDateString: (Int?, Int?, Int?, CalendarType) -> String,
    toSolarAndLunarString: (Int, Int, Int, CalendarType) -> String,
    onValueChange: (Holiday) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var dateText by remember {
        mutableStateOf(toDateString(holiday.year, holiday.month, holiday.day, holiday.calendarType))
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
        mutableStateOf(toSolarAndLunarString(selectedYear, selectedMonth, selectedDay, CalendarType.SOLAR))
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
            label = { Text(stringResource(calendarType.descResId)) },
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
                            val updated = if (calendarType == CalendarType.LUNAR) {
                                val lunar = ChineseCalendar(selectedYear, selectedMonth, selectedDay, CalendarType.SOLAR).lunar
                                holiday.copy(
                                    year = if (ignoreYear) null else lunar.year,
                                    month = lunar.month,
                                    day = lunar.day,
                                    calendarType = calendarType
                                )
                            } else {
                                holiday.copy(
                                    year = if (ignoreYear) null else selectedYear,
                                    month = selectedMonth,
                                    day = selectedDay,
                                    calendarType = calendarType
                                )
                            }
                            onValueChange(updated)
                            dateText = toDateString(updated.year, updated.month, updated.day, updated.calendarType)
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
