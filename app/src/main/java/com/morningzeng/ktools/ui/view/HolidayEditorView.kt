package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.*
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
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.ui.compose.calendar.CalendarPickerDialog
import com.morningzeng.ktools.ui.compose.DropdownMenuT
import com.morningzeng.ktools.ui.compose.EditorCard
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
    val titleEdit = stringResource(R.string.holiday_editor_title_edit)
    val titleNew = stringResource(R.string.holiday_editor_title_new)

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(
            if (holidayId!! > 0) titleEdit else titleNew
        )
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

                // 类型选择卡片
                EditorCard(
                    title = stringResource(R.string.holiday_editor_type),
                    icon = Icons.Outlined.Star
                ) {
                    // 创建类型名称映射
                    val typeNameMap = HolidayType.entries.associateWith { stringResource(it.descResId) }

                    DropdownMenuT(
                        modifier = Modifier.fillMaxWidth(),
                        stringResource(R.string.holiday_editor_type),
                        holiday.holidayType,
                        HolidayType.entries,
                        { holiday.holidayType = it },
                        readOnly = true,
                        textConvert = { typeNameMap[it] ?: "" },
                        itemContent = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = it.painter(),
                                    contentDescription = stringResource(it.descResId),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(it.descResId),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    )
                }

                // 保存按钮
                Button(
                    onClick = {
                        if (holidayId!! > 0) {
                            viewModel.updateHoliday(
                                holiday.copy(
                                    title = title,
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        } else {
                            viewModel.insertHoliday(
                                Holiday.new(
                                    title = title,
                                    year = holiday.year,
                                    month = holiday.month,
                                    day = holiday.day,
                                    holidayType = holiday.holidayType,
                                    calendarType = holiday.calendarType
                                )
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
