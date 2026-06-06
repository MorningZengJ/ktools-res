package com.morningzeng.ktools.ui.view

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.compose.DataActionCard
import com.morningzeng.ktools.ui.compose.TagChip
import com.morningzeng.ktools.ui.compose.TagSelectionDialog
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.buildDarkScheme
import com.morningzeng.ktools.ui.theme.buildLightScheme
import com.morningzeng.ktools.vm.ExportState
import com.morningzeng.ktools.vm.ImportState
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val themePreset by settingsViewModel.themePreset.collectAsState()
    val customColor by settingsViewModel.customColor.collectAsState()
    val glassEffect by settingsViewModel.glassEffect.collectAsState()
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

    // 瀑布入场动画控制
    var visibleSectionCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        repeat(6) { index ->
            delay(60L)
            visibleSectionCount = index + 1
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
                SettingsSection(visible = visibleSectionCount > 0, index = 0) {
                    AppCard(
                        title = stringResource(R.string.settings_theme),
                        icon = Icons.Outlined.Settings
                    ) {
                        Column(
                            modifier = Modifier.padding(Dimens.spacingMd),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                        ) {
                            // 主题模式选择
                            ThemePreviewSelector(
                                currentMode = themeMode,
                                onModeSelected = { settingsViewModel.setThemeMode(it) }
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // 主题预设选择
                            ThemePresetSelector(
                                currentPreset = themePreset,
                                customColor = customColor,
                                onPresetSelected = {
                                    settingsViewModel.setThemePreset(it)
                                    settingsViewModel.setCustomColor(null)
                                },
                                onCustomColorSelected = { settingsViewModel.setCustomColor(it) },
                                onCustomColorCleared = { settingsViewModel.setCustomColor(null) },
                                enabled = !dynamicColor
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // 动态取色
                            SettingsSwitchRow(
                                label = stringResource(R.string.settings_dynamic_color),
                                description = stringResource(R.string.settings_dynamic_color_description),
                                checked = dynamicColor,
                                onCheckedChange = { settingsViewModel.setDynamicColor(it) }
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // 毛玻璃效果
                            SettingsSwitchRow(
                                label = stringResource(R.string.settings_glass_effect),
                                description = stringResource(R.string.settings_glass_effect_description),
                                checked = glassEffect,
                                onCheckedChange = { settingsViewModel.setGlassEffect(it) }
                            )
                        }
                    }
                }

                // 节日设置卡片
                SettingsSection(visible = visibleSectionCount > 1, index = 1) {
                    AppCard(
                        title = stringResource(R.string.settings_holiday),
                        icon = Icons.Outlined.Star
                    ) {
                        Column(
                            modifier = Modifier.padding(Dimens.spacingMd),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                        ) {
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
                }

                // 通知设置卡片
                SettingsSection(visible = visibleSectionCount > 2, index = 2) {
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
                }

                // 数据管理卡片
                SettingsSection(visible = visibleSectionCount > 3, index = 3) {
                    AppCard(
                        title = stringResource(R.string.settings_data_management),
                        icon = Icons.Outlined.Share
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Dimens.spacingMd),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                        ) {
                            DataActionCard(
                                label = stringResource(R.string.settings_export_short),
                                icon = Icons.Outlined.Create,
                                isLoading = exportState is ExportState.Loading,
                                onClick = { settingsViewModel.exportData() },
                                modifier = Modifier.weight(1f)
                            )
                            DataActionCard(
                                label = stringResource(R.string.settings_import_short),
                                icon = Icons.Outlined.Add,
                                isLoading = importState is ImportState.Loading,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "application/json"
                                    }
                                    filePickerLauncher.launch(intent)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 关于卡片
                SettingsSection(visible = visibleSectionCount > 4, index = 4) {
                    AboutCard()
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
 * 设置分区入场动画包装
 */
@Composable
private fun SettingsSection(
    visible: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(durationMillis = 350, delayMillis = 0)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 350, delayMillis = 0)
        )
    ) {
        content()
    }
}

/**
 * 主题预览选择器
 *
 * 三列卡片布局，每个卡片通过色块示意该主题的配色方案。
 */
@Composable
private fun ThemePreviewSelector(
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
                ThemePreviewCard(
                    mode = mode,
                    isSelected = currentMode == mode,
                    onClick = { onModeSelected(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 主题预览卡片
 *
 * 展示主题的 primary / secondary / surface 色块预览，选中态有边框高亮和缩放。
 */
@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "themeCardScale"
    )

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    // 根据模式选择预览色板
    val previewColors = when (mode) {
        ThemeMode.SYSTEM -> listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surface
        )
        ThemeMode.LIGHT -> listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surface
        )
        ThemeMode.DARK -> listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surface
        )
    }

    Card(
        onClick = onClick,
        modifier = modifier.scale(scale),
        shape = RoundedCornerShape(Dimens.radiusMd),
        border = borderStroke,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingSm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            // 色块预览行
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
                previewColors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(Dimens.radiusXs))
                            .background(color)
                    )
                }
            }

            Text(
                text = stringResource(mode.labelResId),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 主题预设选择器
 *
 * 展示 6 个预设色块 + 自定义色入口，动态取色启用时整体禁用。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePresetSelector(
    currentPreset: ThemePreset,
    customColor: Color?,
    onPresetSelected: (ThemePreset) -> Unit,
    onCustomColorSelected: (Color) -> Unit,
    onCustomColorCleared: () -> Unit,
    enabled: Boolean
) {
    var showColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .padding(Dimens.spacingMd)
            .let { if (!enabled) it.then(Modifier.alpha(0.5f)) else it }
    ) {
        Text(
            text = stringResource(R.string.settings_theme_preset_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.spacingMd)
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            ThemePreset.entries.forEach { preset ->
                ThemePresetChip(
                    preset = preset,
                    isSelected = customColor == null && currentPreset == preset,
                    onClick = { onPresetSelected(preset) },
                    enabled = enabled
                )
            }

            // 自定义色按钮
            CustomColorChip(
                customColor = customColor,
                isSelected = customColor != null,
                onClick = { showColorPicker = true },
                onClear = onCustomColorCleared,
                enabled = enabled
            )
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            currentColor = customColor ?: currentPreset.primaryLight,
            onConfirm = { color ->
                onCustomColorSelected(color)
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

/**
 * 主题预设色块
 */
@Composable
private fun ThemePresetChip(
    preset: ThemePreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "presetScale"
    )

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .scale(scale)
            .size(width = 72.dp, height = 56.dp),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.radiusMd),
        border = borderStroke,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.spacingXs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 色块预览
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(preset.primaryLight)
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(preset.secondaryLight)
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(preset.tertiaryLight)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(preset.labelResId),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * 自定义色块按钮
 */
@Composable
private fun CustomColorChip(
    customColor: Color?,
    isSelected: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit,
    enabled: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "customScale"
    )

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .scale(scale)
            .size(width = 72.dp, height = 56.dp),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.radiusMd),
        border = borderStroke,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.spacingXs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (customColor != null) {
                // 显示自定义色
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(customColor)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.settings_custom_color),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            } else {
                // 加号图标
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.settings_custom_color),
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.settings_custom_color),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 颜色选择器对话框
 *
 * 提供一组预设颜色供选择，同时支持清除自定义色。
 */
@Composable
private fun ColorPickerDialog(
    currentColor: Color,
    onConfirm: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val presetColors = listOf(
        Color(0xFFC4704B), // 赤陶
        Color(0xFF4A7FB5), // 海洋
        Color(0xFF5E8C6A), // 森林
        Color(0xFF8B7EC8), // 薰衣草
        Color(0xFFD4726A), // 日落
        Color(0xFF6B7B8D), // 石板
        Color(0xFFE57373), // 红
        Color(0xFFFF8A65), // 橙
        Color(0xFFFFD54F), // 黄
        Color(0xFF81C784), // 绿
        Color(0xFF4FC3F7), // 天蓝
        Color(0xFF7986CB), // 靛蓝
        Color(0xFFBA68C8), // 紫
        Color(0xFFF06292), // 粉
        Color(0xFFA1887F), // 棕
        Color(0xFF90A4AE), // 灰蓝
    )

    var selectedColor by remember { mutableStateOf(currentColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_custom_color)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                Text(
                    text = stringResource(R.string.settings_custom_color_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 颜色网格
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                ) {
                    presetColors.forEach { color ->
                        val isSelected = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = color },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Done,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // 预览
                Surface(
                    shape = RoundedCornerShape(Dimens.radiusMd),
                    color = selectedColor.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.settings_custom_color),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = selectedColor,
                        modifier = Modifier.padding(Dimens.spacingMd),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedColor) }) {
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

/**
 * 关于卡片
 *
 * 居中展示 App Logo + 版本号，下方 InfoRow 列表。
 */
@Composable
private fun AboutCard() {
    AppCard(
        title = stringResource(R.string.settings_about),
        icon = Icons.Outlined.Info,
        showDivider = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Logo
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(
                        elevation = Dimens.cardElevationLow,
                        shape = RoundedCornerShape(Dimens.radiusLg),
                        ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                        spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )
                    .clip(RoundedCornerShape(Dimens.radiusLg))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            Text(
                text = stringResource(R.string.settings_version) + " " +
                        stringResource(R.string.settings_version_value),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(Dimens.spacingLg))

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            // InfoRow 列表
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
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

            Spacer(modifier = Modifier.height(Dimens.spacingLg))

            Text(
                text = stringResource(R.string.settings_about_made_with),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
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

        Surface(
            shape = RoundedCornerShape(Dimens.radiusSm),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ) {
            Text(
                text = stringResource(R.string.settings_reminder_time_value, currentHour),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingXs
                )
            )
        }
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

        Surface(
            shape = RoundedCornerShape(Dimens.radiusSm),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ) {
            Text(
                text = if (currentDays == 0) stringResource(R.string.settings_advance_days_today)
                else stringResource(R.string.settings_advance_days_value, currentDays),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingXs
                )
            )
        }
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
