package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.model.Holiday
import com.morningzeng.ktools.vm.HolidayViewModel
import kotlinx.coroutines.flow.filter
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth

/**
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun HolidayEditorView(
    navController: NavHostController,
    holidayId: Long?,
    viewModel: HolidayViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.getHoliday(holidayId!!)
    }
    val holidayN by viewModel.holiday.collectAsState()
    holidayN?.let { holiday ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            var title by remember { mutableStateOf(holiday.title) }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("名称") },
                modifier = Modifier.fillMaxWidth()
            )

            CalendarPickerDialog(holiday) { }
            DropdownMenuT(
                modifier = Modifier.fillMaxWidth(), "节日类型",
                holiday.holidayType,
                HolidayType.entries,
                { holiday.holidayType = it },
                readOnly = true,
                textConvert = { it.desc },
                itemContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = it.painter(),
                            contentDescription = it.desc,
                            tint = Color.Unspecified,
                        )
                        Text(it.desc)
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = {
                    holiday.title = title
                    if (holidayId!! > 0) {
                        viewModel.updateHoliday(holiday)
                    } else {
                        viewModel.insertHoliday(holiday)
                    }
                    viewModel.triggerRefresh()
                    navController.popBackStack()
                }) {
                    Icon(Icons.Filled.Done, contentDescription = "Save")
                    Text("保存")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarPickerDialog(holiday: Holiday, onValueChange: (Holiday) -> Unit) {
    var showDatePicker by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(holiday.dateString()) }
    var ignoreYear by remember { mutableStateOf(false) }
    var calendarType by remember { mutableStateOf(holiday.calendarType) }
    val interactionSource = remember { MutableInteractionSource() }

    val now = LocalDate.now()
    var year by remember { mutableIntStateOf(holiday.year ?: now.year) }
    var month by remember { mutableIntStateOf(holiday.month ?: now.monthValue) }
    var day by remember { mutableIntStateOf(holiday.day ?: now.dayOfMonth) }
    val date by remember(year, month, day, ignoreYear, calendarType) {
        mutableStateOf(
            holiday.copy(
                year = if (ignoreYear) null else year,
                month = month,
                day = day,
                calendarType = calendarType
            ).dateString()
        )
    }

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
            modifier = Modifier.fillMaxWidth()
        )

        if (showDatePicker) {
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    OutlinedButton(onClick = {
                        showDatePicker = false
                        holiday.year = if (ignoreYear) null else year
                        holiday.month = month
                        holiday.day = day
                        holiday.calendarType = calendarType
                        onValueChange(holiday)
                        dateText = holiday.dateString()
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("年")
                        Switch(
                            checked = !ignoreYear,
                            onCheckedChange = { ignoreYear = !ignoreYear },
                            enabled = calendarType == CalendarType.SOLAR
                        )
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("公历")
                            RadioButton(
                                selected = calendarType == CalendarType.SOLAR,
                                onClick = { calendarType = CalendarType.SOLAR },
                            )
                            Text("农历")
                            RadioButton(
                                selected = calendarType == CalendarType.LUNAR,
                                onClick = { calendarType = CalendarType.LUNAR },
                            )
                        }
                    }

                    Text(date)
                    CalendarPicker(year, month, day, ignoreYear) { y, m, d ->
                        year = y
                        month = m
                        day = d
                        val endDay = YearMonth.of(year, month).lengthOfMonth()
                        if (day > endDay) day = endDay
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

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

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!ignoreYear) {
            val years = (maxYear - 50..maxYear).toList()
            DropdownMenuT(
                modifier = Modifier.width(100.dp),
                "年",
                year,
                years,
                { onValueChange(it, month, day) },
                tConvert = { it.toIntOrNull() ?: maxYear })
        }
        DropdownMenuT(
            modifier = Modifier.width(100.dp),
            "月",
            month,
            (1..12).toList(),
            { onValueChange(year, it, day) },
            true
        )
        DropdownMenuT(
            modifier = Modifier.width(100.dp),
            "日",
            day,
            dayRange,
            { onValueChange(year, month, it) },
            true
        )
    }
}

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
    val itemHeight = 43.dp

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
                    text = { itemContent(it) },
                    onClick = {
                        onValueChange(it)
                        expanded = false
                        text = textConvert(it)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
