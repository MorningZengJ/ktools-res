package com.morningzeng.ktools.vm

import android.app.Application
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.service.DataExportService
import com.morningzeng.ktools.service.DataImportService
import com.morningzeng.ktools.service.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 设置页面 ViewModel
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val dataStore: DataStore<Preferences>,
    private val dataExportService: DataExportService,
    private val dataImportService: DataImportService
) : AndroidViewModel(application) {

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _showSolarTerms = MutableStateFlow(false)
    val showSolarTerms: StateFlow<Boolean> = _showSolarTerms.asStateFlow()

    private val _showChineseFestivals = MutableStateFlow(false)
    val showChineseFestivals: StateFlow<Boolean> = _showChineseFestivals.asStateFlow()

    init {
        loadThemeMode()
        loadShowSolarTerms()
        loadShowChineseFestivals()
    }

    /**
     * 加载主题模式
     */
    private fun loadThemeMode() {
        viewModelScope.launch {
            try {
                val preferences = dataStore.data.first()
                val themeModeName = preferences[Constants.Settings.themeModeKey]
                    ?: ThemeMode.SYSTEM.name
                _themeMode.value = ThemeMode.valueOf(themeModeName)
            } catch (e: Exception) {
                _themeMode.value = ThemeMode.SYSTEM
            }
        }
    }

    /**
     * 设置主题模式
     */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[Constants.Settings.themeModeKey] = mode.name
            }
            _themeMode.value = mode
        }
    }

    /**
     * 加载24节气显示设置
     */
    private fun loadShowSolarTerms() {
        viewModelScope.launch {
            try {
                val preferences = dataStore.data.first()
                _showSolarTerms.value = preferences[Constants.Settings.showSolarTermsKey] ?: false
            } catch (e: Exception) {
                _showSolarTerms.value = false
            }
        }
    }

    /**
     * 设置24节气显示开关
     */
    fun setShowSolarTerms(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[Constants.Settings.showSolarTermsKey] = enabled
            }
            _showSolarTerms.value = enabled
        }
    }

    /**
     * 加载中国节日显示设置
     */
    private fun loadShowChineseFestivals() {
        viewModelScope.launch {
            try {
                val preferences = dataStore.data.first()
                _showChineseFestivals.value = preferences[Constants.Settings.showChineseFestivalsKey] ?: false
            } catch (e: Exception) {
                _showChineseFestivals.value = false
            }
        }
    }

    /**
     * 设置中国节日显示开关
     */
    fun setShowChineseFestivals(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[Constants.Settings.showChineseFestivalsKey] = enabled
            }
            _showChineseFestivals.value = enabled
        }
    }

    /**
     * 导出数据
     */
    fun exportData() {
        viewModelScope.launch {
            _exportState.value = ExportState.Loading
            val result = dataExportService.exportAllData()
            _exportState.value = result.fold(
                onSuccess = { filePath ->
                    ExportState.Success(filePath)
                },
                onFailure = { error ->
                    ExportState.Error(error.message ?: getApplication<Application>().getString(R.string.error_export_failed))
                }
            )
        }
    }

    /**
     * 导入数据
     */
    fun importData(uri: Uri) {
        viewModelScope.launch {
            _importState.value = ImportState.Loading
            val result = dataImportService.importFromUri(uri)
            _importState.value = result.fold(
                onSuccess = { importResult ->
                    ImportState.Success(importResult)
                },
                onFailure = { error ->
                    ImportState.Error(error.message ?: getApplication<Application>().getString(R.string.error_import_failed))
                }
            )
        }
    }

    /**
     * 重置导出状态
     */
    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    /**
     * 重置导入状态
     */
    fun resetImportState() {
        _importState.value = ImportState.Idle
    }
}

/**
 * 导出状态
 */
sealed class ExportState {
    object Idle : ExportState()
    object Loading : ExportState()
    data class Success(val filePath: String) : ExportState()
    data class Error(val message: String) : ExportState()
}

/**
 * 导入状态
 */
sealed class ImportState {
    object Idle : ImportState()
    object Loading : ImportState()
    data class Success(val result: ImportResult) : ImportState()
    data class Error(val message: String) : ImportState()
}
