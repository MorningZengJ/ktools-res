package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.ui.theme.Dimens
import kotlinx.coroutines.flow.filter
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth

/**
 * 年份选择范围常量
 */
private const val YEAR_RANGE = 50

/**
 * 日期选择对话框组件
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
    var ignoreYear by remember { mutableStateOf(false) }
    var calendarType by remember { mutableStateOf(holiday.calendarType) }
    val interactionSource = remember { MutableInteractionSource() }

    val now = LocalDate.now()
    var year by remember { mutableIntStateOf(holiday.year ?: now.year) }
    var month by remember { mutableIntStateOf(holiday.month ?: now.monthValue) }
    var day by remember { mutableIntStateOf(holiday.day ?: now.dayOfMonth) }
    val date by remember(year, month, day, ignoreYear, calendarType) {
        mutableStateOf(
            calendarService.toSolarAndLunarString(year, month, day, calendarType)
        )
    }

    // 预加载字符串资源
    val yearLabel = stringResource(R.string.holiday_editor_year)
    val monthLabel = stringResource(R.string.holiday_editor_month)
    val dayLabel = stringResource(R.string.holiday_editor_day)
    val solarLabel = stringResource(R.string.holiday_editor_solar)
    val lunarLabel = stringResource(R.string.holiday_editor_lunar)
    val confirmLabel = stringResource(R.string.action_confirm)
    val cancelLabel = stringResource(R.string.action_cancel)
    val saveLabel = stringResource(R.string.cd_save)
    val closeLabel = stringResource(R.string.cd_close)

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
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        if (showDatePicker) {
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    Button(
                        onClick = {
                            showDatePicker = false
                            holiday.year = if (ignoreYear) null else year
                            holiday.month = month
                            holiday.day = day
                            holiday.calendarType = calendarType
                            onValueChange(holiday)
                            dateText = calendarService.toDateString(holiday.year, holiday.month, holiday.day, holiday.calendarType)
                        },
                        shape = RoundedCornerShape(Dimens.radiusMd)
                    ) {
                        Icon(Icons.Filled.Done, contentDescription = saveLabel)
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Text(confirmLabel)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showDatePicker = false },
                        shape = RoundedCornerShape(Dimens.radiusMd)
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = closeLabel)
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Text(cancelLabel)
                    }
                },
                shape = RoundedCornerShape(Dimens.radius2xl),
                tonalElevation = Dimens.spacingSm
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    // 日历类型选择
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 年份开关
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                        ) {
                            Text(
                                text = yearLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = !ignoreYear,
                                onCheckedChange = { ignoreYear = !ignoreYear },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }

                        // 公历/农历选择
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = calendarType == CalendarType.SOLAR,
                                onClick = { calendarType = CalendarType.SOLAR },
                                label = { Text(solarLabel) },
                                shape = RoundedCornerShape(Dimens.radiusSm)
                            )
                            FilterChip(
                                selected = calendarType == CalendarType.LUNAR,
                                onClick = { calendarType = CalendarType.LUNAR },
                                label = { Text(lunarLabel) },
                                shape = RoundedCornerShape(Dimens.radiusSm)
                            )
                        }
                    }

                    // 日期预览
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.radiusMd),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = date,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Dimens.spacingMd),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }

                    // 日期选择器
                    CalendarPicker(year, month, day, ignoreYear) { y, m, d ->
                        year = y
                        month = m
                        day = d
                        val endDay = YearMonth.of(year, month).lengthOfMonth()
                        if (day > endDay) day = endDay
                    }

                    Spacer(Modifier.height(Dimens.spacingSm))
                }
            }
        }
    }
}

/**
 * 日期选择器组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun CalendarPicker(
    year: Int,
    month: Int,
    day: Int,
    ignoreYear: Boolean,
    onValueChange: (Int, Int, Int) -> Unit
) {
    val maxYear = Year.now().value
    val dayRange by remember(year, month) {
        val lengthOfMonth = YearMonth.of(year, month).lengthOfMonth()
        mutableStateOf((1..lengthOfMonth).toList())
    }

    // 预加载字符串资源
    val yearLabel = stringResource(R.string.holiday_editor_year)
    val monthLabel = stringResource(R.string.holiday_editor_month)
    val dayLabel = stringResource(R.string.holiday_editor_day)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!ignoreYear) {
            val years = (maxYear - YEAR_RANGE..maxYear).toList()
            DropdownMenuT(
                modifier = Modifier.weight(1f),
                yearLabel,
                year,
                years,
                { onValueChange(it, month, day) },
                tConvert = { it.toIntOrNull() ?: maxYear }
            )
        }
        DropdownMenuT(
            modifier = Modifier.weight(1f),
            monthLabel,
            month,
            (1..12).toList(),
            { onValueChange(year, it, day) },
            true
        )
        DropdownMenuT(
            modifier = Modifier.weight(1f),
            dayLabel,
            day,
            dayRange,
            { onValueChange(year, month, it) },
            true
        )
    }
}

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
