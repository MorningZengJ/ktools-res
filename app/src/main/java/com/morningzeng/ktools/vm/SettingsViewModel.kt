package com.morningzeng.ktools.vm

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.service.DataExportService
import com.morningzeng.ktools.service.DataImportService
import com.morningzeng.ktools.service.ImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val dataExportService: DataExportService,
    private val dataImportService: DataImportService
) : AndroidViewModel(application) {

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState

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
                    ExportState.Error(error.message ?: "导出失败")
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
                    ImportState.Error(error.message ?: "导入失败")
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
