package com.morningzeng.ktools.vm

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.notification.HolidayReminderWorker
import com.morningzeng.ktools.notification.NotificationConstants
import com.morningzeng.ktools.service.DataExportService
import com.morningzeng.ktools.service.DataImportService
import com.morningzeng.ktools.service.ImportResult
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    private val preferencesRepository: PreferencesRepository,
    private val tagRepository: TagRepository,
    private val dataExportService: DataExportService,
    private val dataImportService: DataImportService
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "SettingsViewModel"
    }

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dynamicColor = MutableStateFlow(false)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _themePreset = MutableStateFlow(ThemePreset.TERRACOTTA)
    val themePreset: StateFlow<ThemePreset> = _themePreset.asStateFlow()

    private val _customColor = MutableStateFlow<Color?>(null)
    val customColor: StateFlow<Color?> = _customColor.asStateFlow()

    private val _glassEffect = MutableStateFlow(true)
    val glassEffect: StateFlow<Boolean> = _glassEffect.asStateFlow()

    /**
     * 合并的主题状态，减少 MainActivity 中的重组触发点。
     * 将 5 个独立的 collectAsState() 合并为 1 个。
     */
    val themeState: StateFlow<ThemeState> = combine(
        _themeMode, _dynamicColor, _themePreset, _customColor, _glassEffect
    ) { mode, dyn, preset, color, glass ->
        ThemeState(mode, dyn, preset, color, glass)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), ThemeState())

    private val _showSolarTerms = MutableStateFlow(false)
    val showSolarTerms: StateFlow<Boolean> = _showSolarTerms.asStateFlow()

    private val _showChineseFestivals = MutableStateFlow(false)
    val showChineseFestivals: StateFlow<Boolean> = _showChineseFestivals.asStateFlow()

    private val _allTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val allTags: StateFlow<List<HolidayTag>> = _allTags.asStateFlow()

    private val _solarTermTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val solarTermTags: StateFlow<List<HolidayTag>> = _solarTermTags.asStateFlow()

    private val _chineseFestivalTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val chineseFestivalTags: StateFlow<List<HolidayTag>> = _chineseFestivalTags.asStateFlow()

    private val _reminderHour = MutableStateFlow(NotificationConstants.DEFAULT_HOUR)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _advanceDays = MutableStateFlow(NotificationConstants.DEFAULT_ADVANCE_DAYS)
    val advanceDays: StateFlow<Int> = _advanceDays.asStateFlow()

    init {
        loadSettings()
    }

    /**
     * 加载所有设置
     */
    private fun loadSettings() {
        viewModelScope.launch {
            _themeMode.value = preferencesRepository.getThemeMode()
            _dynamicColor.value = preferencesRepository.getDynamicColor()
            _themePreset.value = preferencesRepository.getThemePreset()
            _customColor.value = preferencesRepository.getCustomColor()
            _glassEffect.value = preferencesRepository.getGlassEffect()
            _showSolarTerms.value = preferencesRepository.getShowSolarTerms()
            _showChineseFestivals.value = preferencesRepository.getShowChineseFestivals()
            _reminderHour.value = preferencesRepository.getReminderHour()
            _advanceDays.value = preferencesRepository.getAdvanceDays()
        }

        viewModelScope.launch {
            tagRepository.getAllTags().collect { tags ->
                _allTags.value = tags
            }
        }

        viewModelScope.launch {
            val solarTermTagIds = preferencesRepository.getSolarTermTagIds()
            _solarTermTags.value = solarTermTagIds.mapNotNull { tagRepository.getTag(it) }
        }

        viewModelScope.launch {
            val festivalTagIds = preferencesRepository.getChineseFestivalTagIds()
            _chineseFestivalTags.value = festivalTagIds.mapNotNull { tagRepository.getTag(it) }
        }
    }

    /**
     * 设置主题模式
     */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
            _themeMode.value = mode
        }
    }

    /**
     * 设置动态取色开关
     */
    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDynamicColor(enabled)
            _dynamicColor.value = enabled
        }
    }

    /**
     * 设置主题预设
     */
    fun setThemePreset(preset: ThemePreset) {
        viewModelScope.launch {
            preferencesRepository.setThemePreset(preset)
            _themePreset.value = preset
        }
    }

    /**
     * 设置自定义主题色
     */
    fun setCustomColor(color: Color?) {
        viewModelScope.launch {
            preferencesRepository.setCustomColor(color)
            _customColor.value = color
        }
    }

    /**
     * 设置毛玻璃效果开关
     */
    fun setGlassEffect(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setGlassEffect(enabled)
            _glassEffect.value = enabled
        }
    }

    /**
     * 设置24节气显示开关
     */
    fun setShowSolarTerms(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowSolarTerms(enabled)
            _showSolarTerms.value = enabled
        }
    }

    /**
     * 设置中国节日显示开关
     */
    fun setShowChineseFestivals(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowChineseFestivals(enabled)
            _showChineseFestivals.value = enabled
        }
    }

    /**
     * 设置节气关联标签
     */
    fun setSolarTermTags(tags: List<HolidayTag>) {
        viewModelScope.launch {
            preferencesRepository.setSolarTermTagIds(tags.map { it.id })
            _solarTermTags.value = tags
        }
    }

    /**
     * 设置中国节日关联标签
     */
    fun setChineseFestivalTags(tags: List<HolidayTag>) {
        viewModelScope.launch {
            preferencesRepository.setChineseFestivalTagIds(tags.map { it.id })
            _chineseFestivalTags.value = tags
        }
    }

    /**
     * 设置提醒小时
     */
    fun setReminderHour(hour: Int) {
        viewModelScope.launch {
            preferencesRepository.setReminderHour(hour)
            _reminderHour.value = hour
            HolidayReminderWorker.schedule(getApplication(), hour)
        }
    }

    /**
     * 设置提前提醒天数
     */
    fun setAdvanceDays(days: Int) {
        viewModelScope.launch {
            preferencesRepository.setAdvanceDays(days)
            _advanceDays.value = days
        }
    }

    /**
     * 清除当天通知记录并立即重新发送
     */
    fun clearAndResendNotification() {
        viewModelScope.launch {
            HolidayReminderWorker.clearAndResend(getApplication(), preferencesRepository.dataStore)
        }
    }

    /**
     * 创建标签
     *
     * @param color 自定义颜色（ARGB Long），null 使用 TagType 默认颜色
     * @return 创建的标签，如果名称已存在则返回已有标签
     */
    suspend fun createTag(name: String, type: TagType = TagType.JOYFUL, color: Long? = null): HolidayTag? {
        return try {
            tagRepository.createTag(name, type, color)
        } catch (e: Exception) {
            Log.e(TAG, "createTag failed for '$name'", e)
            null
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
 * 合并的主题状态，减少 Compose 重组触发点
 */
@Immutable
data class ThemeState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val themePreset: ThemePreset = ThemePreset.TERRACOTTA,
    val customColor: Color? = null,
    val glassEffect: Boolean = true,
)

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
