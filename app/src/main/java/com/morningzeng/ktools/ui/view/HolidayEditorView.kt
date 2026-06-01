package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.HolidayViewModel
import com.morningzeng.ktools.vm.MainViewModel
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
    mainViewModel: MainViewModel,
    holidayId: Long?,
    viewModel: HolidayViewModel = hiltViewModel()
) {
    val navController = mainViewModel.navController()
    val holidayN by viewModel.holiday.collectAsState()

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(if (holidayId!! > 0) "编辑节日" else "新建节日")
        viewModel.getHoliday(holidayId!!)
    }

    holidayN?.let { holiday ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            var title by remember { mutableStateOf(holiday.title) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 基本信息卡片
                EditorCard(
                    title = "基本信息",
                    icon = Icons.Outlined.Info
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("名称") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    CalendarPickerDialog(holiday) { }
                }

                // 类型选择卡片
                EditorCard(
                    title = "节日类型",
                    icon = Icons.Outlined.Star
                ) {
                    DropdownMenuT(
                        modifier = Modifier.fillMaxWidth(),
                        "节日类型",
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
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = it.desc,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    )
                }

                // 保存按钮
                Button(
                    onClick = {
                        holiday.title = title
                        if (holidayId!! > 0) {
                            viewModel.updateHoliday(holiday)
                        } else {
                            viewModel.insertHoliday(holiday)
                        }
                        viewModel.triggerRefresh()
                        navController.popBackStack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 2.dp
                    )
                ) {
                    Icon(
                        Icons.Filled.Done,
                        contentDescription = "Save",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "保存",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 底部间距
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun EditorCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // 卡片标题
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }

            // 内容
            content()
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
            holiday.solar(year, month, day, calendarType) +
                    "\n" +
                    holiday.lunar(year, month, day, calendarType)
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
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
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
                            dateText = holiday.dateString()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Done, contentDescription = "Save")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("确定")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showDatePicker = false },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = "Close")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("取消")
                    }
                },
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "年",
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = calendarType == CalendarType.SOLAR,
                                onClick = { calendarType = CalendarType.SOLAR },
                                label = { Text("公历") },
                                shape = RoundedCornerShape(8.dp)
                            )
                            FilterChip(
                                selected = calendarType == CalendarType.LUNAR,
                                onClick = { calendarType = CalendarType.LUNAR },
                                label = { Text("农历") },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    // 日期预览
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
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
                                .padding(12.dp),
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

                    Spacer(Modifier.height(8.dp))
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
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!ignoreYear) {
            val years = (maxYear - 50..maxYear).toList()
            DropdownMenuT(
                modifier = Modifier.weight(1f),
                "年",
                year,
                years,
                { onValueChange(it, month, day) },
                tConvert = { it.toIntOrNull() ?: maxYear }
            )
        }
        DropdownMenuT(
            modifier = Modifier.weight(1f),
            "月",
            month,
            (1..12).toList(),
            { onValueChange(year, it, day) },
            true
        )
        DropdownMenuT(
            modifier = Modifier.weight(1f),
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
            shape = RoundedCornerShape(12.dp),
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
                .heightIn(max = itemHeight * 5)
                .clip(RoundedCornerShape(12.dp))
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
