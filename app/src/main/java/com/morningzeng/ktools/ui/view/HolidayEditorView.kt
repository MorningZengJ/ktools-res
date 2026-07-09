package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.ui.compose.AppTextField
import com.morningzeng.ktools.ui.compose.EditorCard
import com.morningzeng.ktools.ui.compose.EditorSaveButton
import com.morningzeng.ktools.ui.compose.TagSelector
import com.morningzeng.ktools.ui.compose.calendar.CalendarPickerDialog
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.holiday.editor.DayOfWeekSelector
import com.morningzeng.ktools.ui.view.holiday.editor.RepeatCountSelector
import com.morningzeng.ktools.ui.view.holiday.editor.RepeatTypeSelector
import com.morningzeng.ktools.vm.HolidayEditorViewModel
import com.morningzeng.ktools.vm.MainViewModel
import kotlinx.coroutines.launch

/**
 * 节假日编辑页面
 *
 * 主组件，组合各个子组件完成节假日编辑功能。
 *
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Suppress("UNNECESSARY_NOT_NULL_ASSERTION")
@Composable
fun HolidayEditorView(
    holidayId: Long?,
    viewModel: HolidayEditorViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val navController = LocalNavController.current
    val holidayN by viewModel.holiday.collectAsState()
    val holidayTags by viewModel.holidayTags.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val titleEdit = stringResource(R.string.holiday_editor_title_edit)
    val titleNew = stringResource(R.string.holiday_editor_title_new)
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // 监听错误事件
    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            val text = when (message) {
                is UiMessage.Resource -> context.getString(message.resId, *message.args.toTypedArray())
                is UiMessage.Raw -> message.text
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    LaunchedEffect(holidayId) {
        mainViewModel.modifyTopBarTitle(
            if (holidayId != null && holidayId > 0) titleEdit else titleNew
        )
        if (holidayId != null && holidayId > 0) {
            viewModel.getHoliday(holidayId)
        } else {
            viewModel.setNewHoliday()
        }
    }

    holidayN?.let { holiday ->
        var title by remember { mutableStateOf(holiday.title) }
        var selectedTags by remember { mutableStateOf(holidayTags) }
        var repeatType by remember { mutableStateOf(holiday.repeatType) }
        var repeatInterval by remember { mutableStateOf(holiday.repeatInterval?.toString() ?: "") }
        var dayOfWeek by remember { mutableStateOf(holiday.dayOfWeek) }
        var repeatCountEnabled by remember { mutableStateOf(holiday.repeatCount != null && holiday.repeatCount > 0) }
        var repeatCount by remember { mutableStateOf(holiday.repeatCount?.toString() ?: "") }
        var pendingTagName by remember { mutableStateOf<String?>(null) }

        // 当 holidayTags 更新时同步
        LaunchedEffect(holidayTags) {
            selectedTags = holidayTags
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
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
                    AppTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.label_name)) }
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

                            AppTextField(
                                value = repeatInterval,
                                onValueChange = { newValue ->
                                    // 只允许数字输入
                                    if (newValue.all { it.isDigit() }) {
                                        repeatInterval = newValue
                                    }
                                },
                                label = { Text(stringResource(R.string.holiday_editor_repeat_interval)) },
                                suffix = { Text(stringResource(R.string.label_day)) }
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
                        onCreateTag = { tagName -> pendingTagName = tagName }
                    )
                }

                // 内联创建标签对话框
                pendingTagName?.let { tagName ->
                    var selectedType by remember { mutableStateOf<com.morningzeng.ktools.enums.TagType?>(null) }

                    AlertDialog(
                        onDismissRequest = { pendingTagName = null },
                        title = { Text(stringResource(R.string.tag_create_title)) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmMd)) {
                                Text(
                                    text = stringResource(R.string.tag_create_hint) + ": $tagName",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.tag_type_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.spacingXs))
                                    com.morningzeng.ktools.ui.compose.TagTypeSelector(
                                        selectedType = selectedType,
                                        onTypeSelected = { selectedType = it }
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val type = selectedType
                                    if (type != null) {
                                        coroutineScope.launch {
                                            val newTag = viewModel.createTag(tagName, type)
                                            if (newTag != null) {
                                                selectedTags = selectedTags + newTag
                                                pendingTagName = null
                                            }
                                        }
                                    }
                                },
                                enabled = selectedType != null
                            ) {
                                Text(stringResource(R.string.action_confirm))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingTagName = null }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }

                // 保存按钮
                EditorSaveButton(
                    onClick = {
                        coroutineScope.launch {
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
                        }
                    },
                    label = stringResource(R.string.action_save)
                )

                // 底部间距
                Spacer(modifier = Modifier.height(Dimens.spacingXl))
            }
        }
        }
    }
}
