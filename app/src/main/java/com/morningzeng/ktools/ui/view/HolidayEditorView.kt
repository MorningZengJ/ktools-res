package com.morningzeng.ktools.ui.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.compose.EditorCard
import com.morningzeng.ktools.ui.compose.TagSelector
import com.morningzeng.ktools.ui.compose.calendar.CalendarPickerDialog
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.HolidayViewModel
import com.morningzeng.ktools.vm.MainViewModel
import kotlinx.coroutines.launch

/**
 * 节假日编辑页面
 *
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
    val holidayTags by viewModel.holidayTags.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val titleEdit = stringResource(R.string.holiday_editor_title_edit)
    val titleNew = stringResource(R.string.holiday_editor_title_new)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(
            if (holidayId!! > 0) titleEdit else titleNew
        )
        viewModel.getHoliday(holidayId!!)
    }

    holidayN?.let { holiday ->
        var title by remember { mutableStateOf(holiday.title) }
        var selectedTags by remember { mutableStateOf(holidayTags) }
        var repeatType by remember { mutableStateOf(holiday.repeatType) }
        var repeatInterval by remember { mutableStateOf(holiday.repeatInterval?.toString() ?: "") }
        var dayOfWeek by remember { mutableStateOf(holiday.dayOfWeek) }
        var repeatCountEnabled by remember { mutableStateOf(holiday.repeatCount != null && (holiday.repeatCount ?: 0) > 0) }
        var repeatCount by remember { mutableStateOf(holiday.repeatCount?.toString() ?: "") }

        // 当 holidayTags 更新时同步
        LaunchedEffect(holidayTags) {
            selectedTags = holidayTags
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
            ) {
                // 基本信息卡片
                EditorCard(
                    title = stringResource(R.string.holiday_editor_basic_info),
                    icon = Icons.Outlined.Info
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.label_name)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }

                // 周期类型卡片
                EditorCard(
                    title = stringResource(R.string.holiday_editor_repeat_type),
                    icon = Icons.Outlined.DateRange
                ) {
                    // 周期类型选择器
                    RepeatTypeSelector(
                        selectedType = repeatType,
                        onTypeChanged = { newType ->
                            repeatType = newType
                            // 切换类型时重置相关字段
                            when (newType) {
                                RepeatType.WEEKLY -> {
                                    dayOfWeek = DayOfWeek.MONDAY
                                }
                                RepeatType.CUSTOM -> {
                                    if (repeatInterval.isBlank()) {
                                        repeatInterval = "7"
                                    }
                                }
                                else -> {}
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingMd))

                    // 重复次数配置
                    RepeatCountSelector(
                        enabled = repeatCountEnabled,
                        count = repeatCount,
                        onEnabledChanged = { enabled ->
                            repeatCountEnabled = enabled
                            if (!enabled) {
                                repeatCount = ""
                            } else if (repeatCount.isBlank()) {
                                repeatCount = "1"
                            }
                        },
                        onCountChanged = { repeatCount = it }
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingMd))

                    // 根据周期类型显示不同的表单
                    when (repeatType) {
                        RepeatType.YEARLY -> {
                            // 年周期：显示日期选择器
                            CalendarPickerDialog(
                                holiday = holiday,
                                toDateString = viewModel::toDateString,
                                toSolarAndLunarString = viewModel::toSolarAndLunarString
                            ) { }
                        }
                        RepeatType.MONTHLY -> {
                            // 月周期：显示日期选择器（只需要 day）
                            CalendarPickerDialog(
                                holiday = holiday,
                                toDateString = viewModel::toDateString,
                                toSolarAndLunarString = viewModel::toSolarAndLunarString
                            ) { }
                        }
                        RepeatType.WEEKLY -> {
                            // 周周期：显示星期选择器
                            DayOfWeekSelector(
                                selectedDay = dayOfWeek,
                                onDayChanged = { dayOfWeek = it }
                            )
                        }
                        RepeatType.DAILY -> {
                            // 日周期：不需要额外输入
                            Text(
                                text = stringResource(R.string.repeat_type_daily_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RepeatType.CUSTOM -> {
                            // 自定义周期：显示日期选择器 + 天数输入
                            CalendarPickerDialog(
                                holiday = holiday,
                                toDateString = viewModel::toDateString,
                                toSolarAndLunarString = viewModel::toSolarAndLunarString
                            ) { }

                            Spacer(modifier = Modifier.height(Dimens.spacingMd))

                            OutlinedTextField(
                                value = repeatInterval,
                                onValueChange = { newValue ->
                                    // 只允许数字输入
                                    if (newValue.all { it.isDigit() }) {
                                        repeatInterval = newValue
                                    }
                                },
                                label = { Text(stringResource(R.string.holiday_editor_repeat_interval)) },
                                suffix = { Text(stringResource(R.string.label_day)) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )
                        }
                    }
                }

                // 标签选择卡片
                EditorCard(
                    title = stringResource(R.string.holiday_editor_tags),
                    icon = Icons.Outlined.Star
                ) {
                    TagSelector(
                        selectedTags = selectedTags,
                        allTags = allTags,
                        onTagsChanged = { newTags -> selectedTags = newTags },
                        onCreateTag = { tagName ->
                            coroutineScope.launch {
                                val newTag = viewModel.createTag(tagName)
                                if (newTag != null) {
                                    selectedTags = selectedTags + newTag
                                }
                            }
                        }
                    )
                }

                // 保存按钮
                Button(
                    onClick = {
                        val tagIds = selectedTags.map { it.id }
                        val interval = if (repeatType == RepeatType.CUSTOM) {
                            repeatInterval.toIntOrNull() ?: 7
                        } else null
                        val finalRepeatCount = if (repeatCountEnabled) {
                            repeatCount.toIntOrNull()?.takeIf { it > 0 }
                        } else {
                            null
                        }

                        if (holidayId!! > 0) {
                            viewModel.updateHoliday(
                                holiday.copy(
                                    title = title,
                                    repeatType = repeatType,
                                    repeatInterval = interval,
                                    dayOfWeek = dayOfWeek,
                                    repeatCount = finalRepeatCount,
                                    updatedAt = System.currentTimeMillis()
                                ),
                                tagIds = tagIds
                            )
                        } else {
                            viewModel.insertHoliday(
                                Holiday.new(
                                    title = title,
                                    year = holiday.year,
                                    month = holiday.month,
                                    day = holiday.day,
                                    calendarType = holiday.calendarType,
                                    repeatType = repeatType,
                                    repeatInterval = interval,
                                    dayOfWeek = dayOfWeek,
                                    repeatCount = finalRepeatCount
                                ),
                                tagIds = tagIds
                            )
                        }
                        viewModel.triggerRefresh()
                        navController.popBackStack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.buttonHeight),
                    shape = RoundedCornerShape(Dimens.radiusLg),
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
                        contentDescription = stringResource(R.string.cd_save),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_save),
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

/**
 * 周期类型选择器
 */
@Composable
private fun RepeatTypeSelector(
    selectedType: RepeatType,
    onTypeChanged: (RepeatType) -> Unit
) {
    val types = listOf(
        RepeatType.YEARLY to stringResource(R.string.repeat_type_yearly),
        RepeatType.MONTHLY to stringResource(R.string.repeat_type_monthly),
        RepeatType.WEEKLY to stringResource(R.string.repeat_type_weekly),
        RepeatType.DAILY to stringResource(R.string.repeat_type_daily),
        RepeatType.CUSTOM to stringResource(R.string.repeat_type_custom)
    )

    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        types.forEachIndexed { index, (type, label) ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = types.size),
                onClick = { onTypeChanged(type) },
                selected = selectedType == type,
                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

/**
 * 星期选择器
 */
@Composable
private fun DayOfWeekSelector(
    selectedDay: DayOfWeek?,
    onDayChanged: (DayOfWeek) -> Unit
) {
    val days = listOf(
        DayOfWeek.MONDAY to stringResource(R.string.day_of_week_monday_short),
        DayOfWeek.TUESDAY to stringResource(R.string.day_of_week_tuesday_short),
        DayOfWeek.WEDNESDAY to stringResource(R.string.day_of_week_wednesday_short),
        DayOfWeek.THURSDAY to stringResource(R.string.day_of_week_thursday_short),
        DayOfWeek.FRIDAY to stringResource(R.string.day_of_week_friday_short),
        DayOfWeek.SATURDAY to stringResource(R.string.day_of_week_saturday_short),
        DayOfWeek.SUNDAY to stringResource(R.string.day_of_week_sunday_short)
    )

    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        days.forEachIndexed { index, (day, label) ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = days.size),
                onClick = { onDayChanged(day) },
                selected = selectedDay == day,
                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

/**
 * 重复次数选择器
 */
@Composable
private fun RepeatCountSelector(
    enabled: Boolean,
    count: String,
    onEnabledChanged: (Boolean) -> Unit,
    onCountChanged: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        Text(
            text = stringResource(R.string.holiday_editor_repeat_count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !enabled,
                onClick = { onEnabledChanged(false) },
                label = {
                    Text(
                        text = stringResource(R.string.holiday_editor_repeat_count_infinite),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
            FilterChip(
                selected = enabled,
                onClick = { onEnabledChanged(true) },
                label = {
                    Text(
                        text = stringResource(R.string.holiday_editor_repeat_count_finite),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }

        AnimatedVisibility(visible = enabled) {
            OutlinedTextField(
                value = count,
                onValueChange = { newValue ->
                    if (newValue.all { it.isDigit() }) {
                        onCountChanged(newValue)
                    }
                },
                label = { Text(stringResource(R.string.holiday_editor_repeat_count_hint)) },
                suffix = { Text(stringResource(R.string.holiday_editor_repeat_count_suffix)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }
    }
}
