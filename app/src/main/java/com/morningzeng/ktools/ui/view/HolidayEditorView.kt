package com.morningzeng.ktools.ui.view

import android.icu.text.SimpleDateFormat
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.setYear
import com.morningzeng.ktools.model.HolidayDTO
import kotlinx.coroutines.flow.filter
import java.time.MonthDay
import java.time.Year
import java.time.YearMonth
import java.util.Locale

/**
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun HolidayEditorView(holidayId: Long?) {
    val holiday = remember {
        if (holidayId!! > 0) HolidayDTO(
            id = holidayId,
            title = "元旦",
            month = 1,
            day = 1
        ) else HolidayDTO(id = 12)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = holiday.title,
            onValueChange = { holiday.title = it },
            label = { Text("名称") },
            modifier = Modifier.fillMaxWidth()
        )

        Row {
            CalendarPicker(holiday)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {

            OutlinedButton(onClick = {

            }) {
                Icon(Icons.Filled.Done, contentDescription = "Save")
                Text("保存")
            }
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarPicker(holiday: HolidayDTO) {
    var showDatePicker by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(holiday.dateString()) }
    var ignoreYear by remember { mutableStateOf(false) }
    var calendarType by remember { mutableStateOf(holiday.calendarType) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = holiday.dateMillis())
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions
            .filter { it is PressInteraction.Release }
            .collect { showDatePicker = true }
    }
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = dateText,
            onValueChange = { },
            readOnly = true,
            label = { Text(calendarType.desc) },
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
        )

        if (showDatePicker) {
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    OutlinedButton(onClick = {
                        showDatePicker = false
                        val selectedDateMillis = datePickerState.selectedDateMillis
                        if (selectedDateMillis != null) {
                            val calendar = calendarType.calendarInstance()
                            calendar.timeInMillis = selectedDateMillis
                            if (ignoreYear) {
                                calendar.setYear(calendarType, 1900)
                            }

                            val date = calendar.time
                            val dateFormat = if (!ignoreYear) {
                                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            } else {
                                SimpleDateFormat("MM-dd", Locale.getDefault())
                            }
                            dateText = dateFormat.format(date)
                        }
                    }) {
                        Icon(Icons.Filled.Done, contentDescription = "Save")
                        Text("确定")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showDatePicker = false }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Close")
                        Text("取消")
                    }
                }
            ) {
                Column(
                    modifier = Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("年")
                        Switch(
                            checked = !ignoreYear,
                            onCheckedChange = { ignoreYear = !ignoreYear }
                        )
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("公历")
                            RadioButton(
                                selected = calendarType == CalendarType.SOLAR,
                                onClick = { calendarType = CalendarType.SOLAR }
                            )
                            Text("农历")
                            RadioButton(
                                selected = calendarType == CalendarType.LUNAR,
                                onClick = { calendarType = CalendarType.LUNAR }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (!ignoreYear) {
                            YearDropdownMenu(holiday)
                        }
                        MonthDropdownMenu(holiday)
                        DayDropdownMenu(holiday)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearDropdownMenu(holiday: HolidayDTO) {
    val years = (1900..Year.now().value).toList()
    var expanded by remember { mutableStateOf(false) }
    var filters by remember { mutableStateOf(years) }
    var year by remember { mutableIntStateOf(holiday.year ?: Year.now().value) }
    var text by remember { mutableStateOf(year.toString()) }
    val itemHeight = 35.dp

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it.toIntOrNull()?.toString() ?: ""
                filters = if (it.isBlank()) {
                    years
                } else {
                    years.filter { year -> year.toString().startsWith(it) }
                }
            },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable),
            label = { Text("年") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = itemHeight * 5)
        ) {
            filters.forEach {
                DropdownMenuItem(
                    modifier = Modifier.height(itemHeight),
                    text = { Text(it.toString()) },
                    onClick = {
                        year = it
                        expanded = false
                        text = it.toString()
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
fun MonthDropdownMenu(holiday: HolidayDTO) {
    var expanded by remember { mutableStateOf(false) }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false }
    ) {
        (1..12).forEach {
            DropdownMenuItem(
                text = { Text((holiday.month ?: MonthDay.now().month).toString()) },
                onClick = {
                    holiday.month = it
                    expanded = false
                },
            )
        }
    }
}

@Composable
fun DayDropdownMenu(holiday: HolidayDTO) {
    val monthDay = MonthDay.now()
    val endDay = holiday.year?.let {
        holiday.month?.let { it1 -> YearMonth.of(it, it1) }
            ?: YearMonth.of(it, monthDay.month)
    }?.lengthOfMonth() ?: monthDay.month.length(false)
    var expanded by remember { mutableStateOf(false) }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false }
    ) {
        (1..endDay).forEach {
            DropdownMenuItem(
                text = { Text((holiday.day ?: monthDay.dayOfMonth).toString()) },
                onClick = {
                    holiday.day = it
                    expanded = false
                }
            )
        }
    }
}
