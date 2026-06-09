package com.morningzeng.ktools.ui.view

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.compose.DataActionCard
import com.morningzeng.ktools.ui.compose.TagChip
import com.morningzeng.ktools.ui.compose.TagSelectionDialog
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.settings.AboutCard
import com.morningzeng.ktools.ui.view.settings.AISettingsCard
import com.morningzeng.ktools.ui.view.settings.AIServiceEditDialog
import com.morningzeng.ktools.ui.view.settings.NotificationSettingsCard
import com.morningzeng.ktools.ui.view.settings.SettingsSwitchRow
import com.morningzeng.ktools.ui.view.settings.ThemeSettingsCard
import com.morningzeng.ktools.vm.AISettingsViewModel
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
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    aiSettingsViewModel: AISettingsViewModel = hiltViewModel()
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

    // AI 设置状态
    val aiIsEnabled by aiSettingsViewModel.isEnabled.collectAsState()
    val aiConfigs by aiSettingsViewModel.configs.collectAsState()
    val aiTestStates by aiSettingsViewModel.testStates.collectAsState()
    val aiAutoSelect by aiSettingsViewModel.autoSelect.collectAsState()
    val aiShowEditDialog by aiSettingsViewModel.showEditDialog.collectAsState()
    val aiIsNewService by aiSettingsViewModel.isNewService.collectAsState()
    val aiEditingProvider by aiSettingsViewModel.editingProvider.collectAsState()
    val aiEditingKey by aiSettingsViewModel.editingKey.collectAsState()
    val aiEditingBaseUrl by aiSettingsViewModel.editingBaseUrl.collectAsState()
    val aiEditingModel by aiSettingsViewModel.editingModel.collectAsState()
    val aiEditingTestState by aiSettingsViewModel.editingTestState.collectAsState()
    val aiModelLoadState by aiSettingsViewModel.modelLoadState.collectAsState()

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

    val exportSuccessTemplate = stringResource(R.string.settings_export_success)
    val exportFailedTemplate = stringResource(R.string.settings_export_failed)
    val importFailedTemplate = stringResource(R.string.settings_import_failed)

    val settingsTitle = stringResource(Route.Settings.titleRes)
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
            SettingsSection(visible = visibleSectionCount > 0) {
                ThemeSettingsCard(
                    themeMode = themeMode,
                    onThemeModeSelected = { settingsViewModel.setThemeMode(it) },
                    themePreset = themePreset,
                    customColor = customColor,
                    onPresetSelected = {
                        settingsViewModel.setThemePreset(it)
                        settingsViewModel.setCustomColor(null)
                    },
                    onCustomColorSelected = { settingsViewModel.setCustomColor(it) },
                    onCustomColorCleared = { settingsViewModel.setCustomColor(null) },
                    dynamicColor = dynamicColor,
                    onDynamicColorChanged = { settingsViewModel.setDynamicColor(it) },
                    glassEffect = glassEffect,
                    onGlassEffectChanged = { settingsViewModel.setGlassEffect(it) }
                )
            }

            // 节日设置卡片
            SettingsSection(visible = visibleSectionCount > 1) {
                HolidaySettingsCard(
                    showSolarTerms = showSolarTerms,
                    onShowSolarTermsChanged = { settingsViewModel.setShowSolarTerms(it) },
                    solarTermTags = solarTermTags,
                    onSolarTermTagsChanged = { settingsViewModel.setSolarTermTags(it) },
                    showChineseFestivals = showChineseFestivals,
                    onShowChineseFestivalsChanged = { settingsViewModel.setShowChineseFestivals(it) },
                    chineseFestivalTags = chineseFestivalTags,
                    onChineseFestivalTagsChanged = { settingsViewModel.setChineseFestivalTags(it) },
                    allTags = allTags,
                    onCreateTag = { name ->
                        coroutineScope.launch {
                            settingsViewModel.createTag(name)
                        }
                    }
                )
            }

            // 通知设置卡片
            SettingsSection(visible = visibleSectionCount > 2) {
                NotificationSettingsCard(
                    reminderHour = reminderHour,
                    onReminderHourChanged = { settingsViewModel.setReminderHour(it) },
                    advanceDays = advanceDays,
                    onAdvanceDaysChanged = { settingsViewModel.setAdvanceDays(it) },
                    onClearAndResend = { settingsViewModel.clearAndResendNotification() }
                )
            }

            // AI 设置卡片
            SettingsSection(visible = visibleSectionCount > 3) {
                AISettingsCard(
                    isEnabled = aiIsEnabled,
                    onEnabledChanged = { aiSettingsViewModel.setEnabled(it) },
                    configs = aiConfigs,
                    testStates = aiTestStates,
                    onReorder = { aiSettingsViewModel.reorderConfigs(it) },
                    onAddService = { aiSettingsViewModel.addService(it) },
                    onRemoveService = { aiSettingsViewModel.removeService(it) },
                    onEditService = { aiSettingsViewModel.startEditService(it) },
                    onTestService = { aiSettingsViewModel.testConnection(it) },
                    onTestAll = { aiSettingsViewModel.testAllConnections() },
                    autoSelect = aiAutoSelect,
                    onAutoSelectChanged = { aiSettingsViewModel.setAutoSelect(it) }
                )
            }

            // 数据管理卡片
            SettingsSection(visible = visibleSectionCount > 4) {
                DataManagementCard(
                    exportState = exportState,
                    importState = importState,
                    onExport = { settingsViewModel.exportData() },
                    onImport = {
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "application/json"
                        }
                        filePickerLauncher.launch(intent)
                    }
                )
            }

            // 关于卡片
            SettingsSection(visible = visibleSectionCount > 5) {
                AboutCard()
            }

            // 底部间距
            Spacer(modifier = Modifier.height(Dimens.spacingBottomBar))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(Dimens.spacingMd)
        )
    }

    // AI 服务编辑对话框
    if (aiShowEditDialog) {
        val availableProviders = AIProvider.entries.filter { provider ->
            aiConfigs.none { it.provider == provider }
        }
        AIServiceEditDialog(
            isNewService = aiIsNewService,
            availableProviders = availableProviders,
            selectedProvider = aiEditingProvider,
            onProviderSelected = { aiSettingsViewModel.updateEditingProvider(it) },
            apiKey = aiEditingKey,
            onApiKeyChanged = { aiSettingsViewModel.updateEditingKey(it) },
            baseUrl = aiEditingBaseUrl,
            onBaseUrlChanged = { aiSettingsViewModel.updateEditingBaseUrl(it) },
            model = aiEditingModel,
            onModelChanged = { aiSettingsViewModel.updateEditingModel(it) },
            modelLoadState = aiModelLoadState,
            onFetchModels = { aiSettingsViewModel.fetchModels() },
            testState = aiEditingTestState,
            onTestConnection = { aiSettingsViewModel.testEditingConnection() },
            onSave = { aiSettingsViewModel.saveEditingConfig() },
            onDismiss = { aiSettingsViewModel.dismissEditDialog() }
        )
    }
}

/**
 * 设置分区入场动画包装
 */
@Composable
private fun SettingsSection(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(durationMillis = 350)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 350)
        )
    ) {
        content()
    }
}

/**
 * 节日设置卡片
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HolidaySettingsCard(
    showSolarTerms: Boolean,
    onShowSolarTermsChanged: (Boolean) -> Unit,
    solarTermTags: List<HolidayTag>,
    onSolarTermTagsChanged: (List<HolidayTag>) -> Unit,
    showChineseFestivals: Boolean,
    onShowChineseFestivalsChanged: (Boolean) -> Unit,
    chineseFestivalTags: List<HolidayTag>,
    onChineseFestivalTagsChanged: (List<HolidayTag>) -> Unit,
    allTags: List<HolidayTag>,
    onCreateTag: suspend (String) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()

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
                    onCheckedChange = onShowSolarTermsChanged
                )
                AnimatedVisibility(visible = showSolarTerms) {
                    VirtualHolidayTagSelector(
                        selectedTags = solarTermTags,
                        allTags = allTags,
                        onTagsChanged = onSolarTermTagsChanged,
                        onCreateTag = { name -> coroutineScope.launch { onCreateTag(name) } },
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
                    onCheckedChange = onShowChineseFestivalsChanged
                )
                AnimatedVisibility(visible = showChineseFestivals) {
                    VirtualHolidayTagSelector(
                        selectedTags = chineseFestivalTags,
                        allTags = allTags,
                        onTagsChanged = onChineseFestivalTagsChanged,
                        onCreateTag = { name -> coroutineScope.launch { onCreateTag(name) } },
                        dialogTitle = stringResource(R.string.settings_tag_dialog_title_chinese_festival),
                        modifier = Modifier.padding(top = Dimens.spacingSm)
                    )
                }
            }
        }
    }
}

/**
 * 数据管理卡片
 */
@Composable
private fun DataManagementCard(
    exportState: ExportState,
    importState: ImportState,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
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
                icon = Icons.Outlined.Add,
                isLoading = exportState is ExportState.Loading,
                onClick = onExport,
                modifier = Modifier.weight(1f)
            )
            DataActionCard(
                label = stringResource(R.string.settings_import_short),
                icon = Icons.Outlined.Add,
                isLoading = importState is ImportState.Loading,
                onClick = onImport,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * 虚拟节假日标签选择器
 */
@OptIn(ExperimentalLayoutApi::class)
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
