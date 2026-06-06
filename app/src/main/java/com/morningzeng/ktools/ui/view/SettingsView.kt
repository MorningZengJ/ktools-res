package com.morningzeng.ktools.ui.view

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.compose.TagChip
import com.morningzeng.ktools.ui.compose.TagSelectionDialog
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.ExportState
import com.morningzeng.ktools.vm.ImportState
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel

/**
 * 设置页面
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@Composable
fun SettingsView(
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val exportState by settingsViewModel.exportState.collectAsState()
    val importState by settingsViewModel.importState.collectAsState()
    val themeMode by settingsViewModel.themeMode.collectAsState()
    val dynamicColor by settingsViewModel.dynamicColor.collectAsState()
    val showSolarTerms by settingsViewModel.showSolarTerms.collectAsState()
    val showChineseFestivals by settingsViewModel.showChineseFestivals.collectAsState()
    val allTags by settingsViewModel.allTags.collectAsState()
    val solarTermTags by settingsViewModel.solarTermTags.collectAsState()
    val chineseFestivalTags by settingsViewModel.chineseFestivalTags.collectAsState()
    val reminderHour by settingsViewModel.reminderHour.collectAsState()
    val advanceDays by settingsViewModel.advanceDays.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                settingsViewModel.importData(uri)
            }
        }
    }

    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 预加载字符串资源
    val exportSuccessTemplate = stringResource(R.string.settings_export_success)
    val exportFailedTemplate = stringResource(R.string.settings_export_failed)
    val importFailedTemplate = stringResource(R.string.settings_import_failed)

    val settingsTitle = stringResource(DrawerNavigationEnum.Settings.titleRes)
    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(settingsTitle)
    }

    LaunchedEffect(exportState) {
        when (val state = exportState) {
            is ExportState.Success -> {
                snackbarMessage = exportSuccessTemplate.format(state.filePath)
                settingsViewModel.resetExportState()
            }
            is ExportState.Error -> {
                snackbarMessage = exportFailedTemplate.format(state.message)
                settingsViewModel.resetExportState()
            }
            else -> {}
        }
    }

    LaunchedEffect(importState) {
        when (val state = importState) {
            is ImportState.Success -> {
                snackbarMessage = state.result.getMessage(context)
                settingsViewModel.resetImportState()
            }
            is ImportState.Error -> {
                snackbarMessage = importFailedTemplate.format(state.message)
                settingsViewModel.resetImportState()
            }
            else -> {}
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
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
            // 外观设置卡片
            AppCard(
                title = stringResource(R.string.settings_theme),
                icon = Icons.Outlined.Settings
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    ThemeSelector(
                        currentMode = themeMode,
                        onModeSelected = { settingsViewModel.setThemeMode(it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        label = stringResource(R.string.settings_dynamic_color),
                        description = stringResource(R.string.settings_dynamic_color_description),
                        checked = dynamicColor,
                        onCheckedChange = { settingsViewModel.setDynamicColor(it) }
                    )
                }
            }

            // 节日设置卡片
            AppCard(
                title = stringResource(R.string.settings_holiday),
                icon = Icons.Outlined.Star
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    // 24节气开关
                    Column {
                        SettingsSwitchRow(
                            label = stringResource(R.string.settings_show_solar_terms),
                            description = stringResource(R.string.settings_show_solar_terms_description),
                            checked = showSolarTerms,
                            onCheckedChange = { settingsViewModel.setShowSolarTerms(it) }
                        )
                        AnimatedVisibility(visible = showSolarTerms) {
                            VirtualHolidayTagSelector(
                                selectedTags = solarTermTags,
                                allTags = allTags,
                                onTagsChanged = { settingsViewModel.setSolarTermTags(it) },
                                onCreateTag = { name ->
                                    coroutineScope.launch {
                                        settingsViewModel.createTag(name)
                                    }
                                },
                                dialogTitle = stringResource(R.string.settings_tag_dialog_title_solar_term),
                                modifier = Modifier.padding(top = Dimens.spacingSm)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 中国节日开关
                    Column {
                        SettingsSwitchRow(
                            label = stringResource(R.string.settings_show_chinese_festivals),
                            description = stringResource(R.string.settings_show_chinese_festivals_description),
                            checked = showChineseFestivals,
                            onCheckedChange = { settingsViewModel.setShowChineseFestivals(it) }
                        )
                        AnimatedVisibility(visible = showChineseFestivals) {
                            VirtualHolidayTagSelector(
                                selectedTags = chineseFestivalTags,
                                allTags = allTags,
                                onTagsChanged = { settingsViewModel.setChineseFestivalTags(it) },
                                onCreateTag = { name ->
                                    coroutineScope.launch {
                                        settingsViewModel.createTag(name)
                                    }
                                },
                                dialogTitle = stringResource(R.string.settings_tag_dialog_title_chinese_festival),
                                modifier = Modifier.padding(top = Dimens.spacingSm)
                            )
                        }
                    }
                }
            }

            // 通知设置卡片
            AppCard(
                title = stringResource(R.string.settings_notification),
                icon = Icons.Outlined.Notifications
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    ReminderTimeSelector(
                        currentHour = reminderHour,
                        onHourSelected = { settingsViewModel.setReminderHour(it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    AdvanceDaysSelector(
                        currentDays = advanceDays,
                        onDaysChanged = { settingsViewModel.setAdvanceDays(it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsButton(
                        label = stringResource(R.string.settings_clear_notification),
                        description = stringResource(R.string.settings_clear_notification_description),
                        icon = Icons.Outlined.Refresh,
                        isLoading = false,
                        onClick = { settingsViewModel.clearAndResendNotification() }
                    )
                }
            }

            // 数据管理卡片
            AppCard(
                title = stringResource(R.string.settings_data_management),
                icon = Icons.Outlined.Share
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    // 导出按钮
                    SettingsButton(
                        label = stringResource(R.string.settings_export_data),
                        description = stringResource(R.string.settings_export_description),
                        icon = Icons.Outlined.Create,
                        isLoading = exportState is ExportState.Loading,
                        onClick = { settingsViewModel.exportData() }
                    )

                    // 导入按钮
                    SettingsButton(
                        label = stringResource(R.string.settings_import_data),
                        description = stringResource(R.string.settings_import_description),
                        icon = Icons.Outlined.Add,
                        isLoading = importState is ImportState.Loading,
                        onClick = {
                            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "application/json"
                            }
                            filePickerLauncher.launch(intent)
                        }
                    )
                }
            }

            // 关于卡片
            AppCard(
                title = stringResource(R.string.settings_about),
                icon = Icons.Outlined.Info
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    InfoRow(
                        label = stringResource(R.string.settings_version),
                        value = stringResource(R.string.settings_version_value),
                        icon = Icons.Outlined.Star
                    )
                    InfoRow(
                        label = stringResource(R.string.settings_developer),
                        value = stringResource(R.string.settings_developer_name),
                        icon = Icons.Outlined.Person
                    )
                    InfoRow(
                        label = stringResource(R.string.settings_tech_stack),
                        value = stringResource(R.string.settings_tech_stack_value),
                        icon = Icons.Outlined.Star
                    )
                }
            }

            // 底部间距
            Spacer(modifier = Modifier.height(80.dp))
        }

        // Snackbar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

/**
 * 主题选择器组件
 */
@Composable
private fun ThemeSelector(
    currentMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit
) {
    Column(
        modifier = Modifier.padding(Dimens.spacingMd)
    ) {
        Text(
            text = stringResource(R.string.settings_theme_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.spacingMd)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = currentMode == mode,
                    onClick = { onModeSelected(mode) },
                    label = {
                        Text(
                            text = stringResource(mode.labelResId),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(Dimens.radiusMd)
                )
            }
        }
    }
}

@Composable
private fun SettingsButton(
    label: String,
    description: String,
    icon: ImageVector,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeightLarge),
        enabled = !isLoading,
        shape = RoundedCornerShape(Dimens.radiusMd),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 虚拟节假日标签选择器
 *
 * 在设置页面中用于选择虚拟节假日关联的标签。
 * 展示已选标签的 Chip 列表和添加按钮，点击添加按钮打开标签选择弹窗。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
private fun VirtualHolidayTagSelector(
    selectedTags: List<HolidayTag>,
    allTags: List<HolidayTag>,
    onTagsChanged: (List<HolidayTag>) -> Unit,
    onCreateTag: (String) -> Unit,
    dialogTitle: String,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.padding(start = Dimens.spacingMd)) {
        Text(
            text = stringResource(R.string.settings_associated_tags),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(Dimens.spacingXs))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
        ) {
            selectedTags.forEach { tag ->
                TagChip(
                    tag = tag,
                    isSelected = true,
                    onRemove = { onTagsChanged(selectedTags - tag) }
                )
            }

            AssistChip(
                onClick = { showDialog = true },
                label = {
                    Text(
                        text = stringResource(R.string.tag_selector_add),
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconXs)
                    )
                },
                shape = MaterialTheme.shapes.small,
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }

    if (showDialog) {
        TagSelectionDialog(
            selectedTags = selectedTags,
            allTags = allTags,
            onConfirm = { newSelection ->
                onTagsChanged(newSelection)
                showDialog = false
            },
            onCreateTag = onCreateTag,
            onDismiss = { showDialog = false },
            title = dialogTitle
        )
    }
}

/**
 * 提醒时间选择器
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
private fun ReminderTimeSelector(
    currentHour: Int,
    onHourSelected: (Int) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_reminder_time),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_reminder_time_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.settings_reminder_time_value, currentHour),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary
        )
    }

    if (showDialog) {
        TimePickerDialog(
            currentHour = currentHour,
            onConfirm = { hour ->
                onHourSelected(hour)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

/**
 * 时间选择弹窗
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
private fun TimePickerDialog(
    currentHour: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(currentHour) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time_dialog_title)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_reminder_time_dialog_description))
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
                Slider(
                    value = selectedHour.toFloat(),
                    onValueChange = { selectedHour = it.toInt() },
                    valueRange = 0f..23f,
                    steps = 22
                )
                Text(
                    text = stringResource(R.string.settings_reminder_time_value, selectedHour),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedHour) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * 提前天数选择器
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
private fun AdvanceDaysSelector(
    currentDays: Int,
    onDaysChanged: (Int) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_advance_days),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_advance_days_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = if (currentDays == 0) stringResource(R.string.settings_advance_days_today)
            else stringResource(R.string.settings_advance_days_value, currentDays),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary
        )
    }

    if (showDialog) {
        AdvanceDaysDialog(
            currentDays = currentDays,
            onConfirm = { days ->
                onDaysChanged(days)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

/**
 * 提前天数选择弹窗
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
private fun AdvanceDaysDialog(
    currentDays: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDays by remember { mutableIntStateOf(currentDays) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_advance_days_dialog_title)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_advance_days_dialog_description))
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
                Slider(
                    value = selectedDays.toFloat(),
                    onValueChange = { selectedDays = it.toInt() },
                    valueRange = 0f..30f,
                    steps = 29
                )
                Text(
                    text = if (selectedDays == 0) stringResource(R.string.settings_advance_days_today)
                    else stringResource(R.string.settings_advance_days_value, selectedDays),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedDays) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
