package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.compose.EditorCard
import com.morningzeng.ktools.ui.compose.TagSelector
import com.morningzeng.ktools.ui.compose.calendar.CalendarPickerDialog
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.HolidayViewModel
import com.morningzeng.ktools.vm.MainViewModel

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

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(
            if (holidayId!! > 0) titleEdit else titleNew
        )
        viewModel.getHoliday(holidayId!!)
    }

    holidayN?.let { holiday ->
        var title by remember { mutableStateOf(holiday.title) }
        var selectedTags by remember { mutableStateOf(holidayTags) }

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

                    Spacer(modifier = Modifier.height(Dimens.spacingMd))

                    CalendarPickerDialog(
                        holiday = holiday,
                        toDateString = viewModel::toDateString,
                        toSolarAndLunarString = viewModel::toSolarAndLunarString
                    ) { }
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
                            // 创建新标签并添加到选中列表
                            // 这里需要通过 ViewModel 创建标签
                            // 暂时使用简单实现
                        }
                    )
                }

                // 保存按钮
                Button(
                    onClick = {
                        val tagIds = selectedTags.map { it.id }
                        if (holidayId!! > 0) {
                            viewModel.updateHoliday(
                                holiday.copy(
                                    title = title,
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
                                    calendarType = holiday.calendarType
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
