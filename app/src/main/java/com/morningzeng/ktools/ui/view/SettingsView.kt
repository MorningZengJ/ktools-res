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
    val isTmdbLoggedIn by settingsViewModel.isTmdbLoggedIn.collectAsState()
    val tmdbApiKey by settingsViewModel.tmdbApiKey.collectAsState()
    val tmdbV4Token by settingsViewModel.tmdbV4Token.collectAsState()
    val navController = LocalNavController.current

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
        repeat(7) { index ->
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
                    }
                )
            }

            // 关于卡片
            SettingsSection(visible = visibleSectionCount > 6) {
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
