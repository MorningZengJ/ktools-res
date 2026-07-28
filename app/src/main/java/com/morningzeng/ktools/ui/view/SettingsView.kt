package com.morningzeng.ktools.ui.view

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.ui.compose.CategorySelectorContent
import com.morningzeng.ktools.ui.compose.CategorySelectorMode
import com.morningzeng.ktools.ui.compose.categoryStateToExportOptions
import com.morningzeng.ktools.ui.compose.categoryStateToImportOptions
import com.morningzeng.ktools.ui.compose.rememberExportCategoryState
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.settings.*
import com.morningzeng.ktools.vm.AISettingsViewModel
import com.morningzeng.ktools.vm.ExportState
import com.morningzeng.ktools.vm.ImportState
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel
import com.morningzeng.ktools.vm.UpdateViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 设置页面
 *
 * 主组件，组合各个设置卡片完成设置功能。
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsView(
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    aiSettingsViewModel: AISettingsViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val updateViewModel: UpdateViewModel = hiltViewModel()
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
    val isTmdbLoggedIn by settingsViewModel.isTmdbLoggedIn.collectAsState()
    val tmdbApiKey by settingsViewModel.tmdbApiKey.collectAsState()
    val tmdbV4Token by settingsViewModel.tmdbV4Token.collectAsState()
    val navController = LocalNavController.current

    // 更新检查状态
    val updateCheckState by updateViewModel.checkState.collectAsState()
    val updateDownloadState by updateViewModel.downloadState.collectAsState()
    val updateInfo by updateViewModel.updateInfo.collectAsState()
    val updateDownloadProgress by updateViewModel.downloadProgress.collectAsState()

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

    // 高级导入文件选择器
    val advancedImportFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                settingsViewModel.setAdvancedImportUri(uri)
            }
        }
    }

    // 高级导出/导入 sheet 状态
    val showAdvancedExportSheet by settingsViewModel.showAdvancedExportSheet.collectAsState()
    val showAdvancedImportSheet by settingsViewModel.showAdvancedImportSheet.collectAsState()
    val advancedImportUri by settingsViewModel.advancedImportUri.collectAsState()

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

    // 观察 TMDB 登录结果
    val loginResult = navController.currentBackStackEntry
        ?.savedStateHandle
        ?.getStateFlow<Boolean?>(Route.TmdbLogin.LOGIN_RESULT_KEY, null)
        ?.collectAsState()

    LaunchedEffect(loginResult?.value) {
        if (loginResult?.value == true) {
            settingsViewModel.refreshTmdbLoginState()
            navController.currentBackStackEntry
                ?.savedStateHandle
                ?.set(Route.TmdbLogin.LOGIN_RESULT_KEY, null)
        }
    }

    // 瀑布入场动画控制
    var visibleSectionCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        repeat(8) { index ->
            delay(AnimationDurations.waterfallDelay.toLong())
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

            // TMDB 接口设置卡片
            SettingsSection(visible = visibleSectionCount > 4) {
                TmdbSettingsCard(
                    isLoggedIn = isTmdbLoggedIn,
                    onLoginClicked = {
                        navController.navigate(Route.TmdbLogin.pattern)
                    },
                    onClearToken = { settingsViewModel.clearTmdbToken() },
                    apiKey = tmdbApiKey,
                    onSaveApiKey = { settingsViewModel.saveTmdbApiKey(it) },
                    onClearApiKey = { settingsViewModel.clearTmdbApiKey() },
                    v4Token = tmdbV4Token,
                    onSaveV4Token = { settingsViewModel.saveTmdbV4Token(it) },
                    onClearV4Token = { settingsViewModel.clearTmdbV4Token() },
                )
            }

            // 数据管理卡片
            SettingsSection(visible = visibleSectionCount > 5) {
                DataManagementCard(
                    exportState = exportState,
                    importState = importState,
                    onExport = { settingsViewModel.exportData() },
                    onImport = {
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = Constants.MIME_TYPE_JSON
                        }
                        filePickerLauncher.launch(intent)
                    },
                    onAdvancedExport = { settingsViewModel.openAdvancedExportSheet() },
                    onAdvancedImport = { settingsViewModel.openAdvancedImportSheet() },
                )
            }

            // 更新检查卡片
            SettingsSection(visible = visibleSectionCount > 6) {
                UpdateCard(
                    checkState = updateCheckState,
                    downloadState = updateDownloadState,
                    updateInfo = updateInfo,
                    downloadProgress = updateDownloadProgress,
                    onCheckUpdate = { updateViewModel.checkForUpdate() },
                    onDownload = { updateViewModel.downloadUpdate() },
                    onInstall = { updateViewModel.installUpdate() },
                    onSkipVersion = { updateViewModel.skipCurrentVersion() },
                    onResetState = { updateViewModel.resetState() }
                )
            }

            // 关于卡片
            SettingsSection(visible = visibleSectionCount > 7) {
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

    // ──────────── 高级导出 Sheet ────────────
    if (showAdvancedExportSheet) {
        val exportCategoryState = rememberExportCategoryState()

        ModalBottomSheet(
            onDismissRequest = { settingsViewModel.closeAdvancedExportSheet() }
        ) {
            CategorySelectorContent(
                mode = CategorySelectorMode.EXPORT,
                toggleState = exportCategoryState,
                onToggle = { key -> exportCategoryState[key] = !(exportCategoryState[key] ?: true) },
                onToggleAll = { select ->
                    exportCategoryState.keys.forEach { exportCategoryState[it] = select }
                }
            )

            Button(
                onClick = {
                    settingsViewModel.exportDataWithOptions(
                        categoryStateToExportOptions(exportCategoryState)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingLg)
            ) {
                Text(stringResource(R.string.settings_confirm_export))
            }
            Spacer(modifier = Modifier.height(Dimens.spacingBottomBar))
        }
    }

    // ──────────── 高级导入 Sheet ────────────
    if (showAdvancedImportSheet) {
        val importCategoryState = rememberExportCategoryState()
        var mergeMode by remember { mutableStateOf(MergeMode.INCREMENTAL) }
        var overwriteConflicts by remember { mutableStateOf(false) }
        var fileSelected by remember { mutableStateOf(advancedImportUri != null) }

        // 当 URI 改变时同步状态
        LaunchedEffect(advancedImportUri) {
            fileSelected = advancedImportUri != null
        }

        ModalBottomSheet(
            onDismissRequest = { settingsViewModel.closeAdvancedImportSheet() }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 步骤 1：选择文件
                if (!fileSelected) {
                    CategorySelectorContent(
                        mode = CategorySelectorMode.IMPORT,
                        toggleState = importCategoryState,
                        onToggle = { key -> importCategoryState[key] = !(importCategoryState[key] ?: true) },
                        onToggleAll = { select ->
                            importCategoryState.keys.forEach { importCategoryState[it] = select }
                        },
                        showMergeOptions = true,
                        mergeMode = mergeMode,
                        onMergeModeChange = { mergeMode = it },
                        overwriteConflicts = overwriteConflicts,
                        onOverwriteConflictsChange = { overwriteConflicts = it }
                    )

                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = Constants.MIME_TYPE_JSON
                            }
                            advancedImportFilePicker.launch(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm)
                    ) {
                        Text(stringResource(R.string.settings_import_short))
                    }
                } else {
                    // 步骤 2：确认导入
                    CategorySelectorContent(
                        mode = CategorySelectorMode.IMPORT,
                        toggleState = importCategoryState,
                        onToggle = { key -> importCategoryState[key] = !(importCategoryState[key] ?: true) },
                        onToggleAll = { select ->
                            importCategoryState.keys.forEach { importCategoryState[it] = select }
                        },
                        showMergeOptions = true,
                        mergeMode = mergeMode,
                        onMergeModeChange = { mergeMode = it },
                        overwriteConflicts = overwriteConflicts,
                        onOverwriteConflictsChange = { overwriteConflicts = it }
                    )

                    Button(
                        onClick = {
                            advancedImportUri?.let { uri ->
                                settingsViewModel.importDataWithOptions(
                                    uri,
                                    categoryStateToImportOptions(
                                        importCategoryState,
                                        mergeMode,
                                        overwriteConflicts
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm)
                    ) {
                        Text(stringResource(R.string.settings_confirm_import))
                    }

                    TextButton(
                        onClick = {
                            settingsViewModel.setAdvancedImportUri(null)
                            fileSelected = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.settings_reselect_file))
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.spacingBottomBar))
            }
        }
    }
}
