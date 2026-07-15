package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.usecase.HolidayUseCase
import com.morningzeng.ktools.service.usecase.TagUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 节假日编辑器 ViewModel
 *
 * 仅负责单个节假日的编辑操作，不加载全量节假日列表。
 * 数据加载按需触发：新建时创建空 Holiday，编辑时按 ID 查询。
 *
 * @author Morning Zeng
 * @since 2026-07-09
 */
@HiltViewModel
class HolidayEditorViewModel @Inject constructor(
    application: Application,
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val calendarService: CalendarService,
    private val holidayUseCase: HolidayUseCase,
    private val tagUseCase: TagUseCase,
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HolidayEditorVM"
    }

    // ==================== 状态定义 ====================

    private val _holiday = MutableStateFlow<Holiday?>(null)
    val holiday: StateFlow<Holiday?> = _holiday.asStateFlow()

    private val _holidayTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val holidayTags: StateFlow<List<HolidayTag>> = _holidayTags.asStateFlow()

    private val _allTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val allTags: StateFlow<List<HolidayTag>> = _allTags.asStateFlow()

    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error.asSharedFlow()

    private var tagsJob: Job? = null

    init {
        // 编辑器仅加载标签列表，不加载全量节假日
        loadAllTags()
    }

    // ==================== 数据加载 ====================

    /**
     * 加载所有标签（供标签选择器使用）
     */
    private fun loadAllTags() {
        tagsJob?.cancel()
        tagsJob = viewModelScope.launch {
            try {
                tagUseCase.getAllTags().collect { tags ->
                    _allTags.value = tags
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadTags failed", e)
            }
        }
    }

    // ==================== 公开方法 ====================

    /**
     * 设置新建节假日（跳过数据库查询）
     */
    fun setNewHoliday() {
        _holiday.value = Holiday()
        _holidayTags.value = emptyList()
    }

    /**
     * 获取单个节假日及其标签
     */
    fun getHoliday(id: Long) {
        viewModelScope.launch {
            try {
                val result = holidayUseCase.getHoliday(id, _error)
                _holiday.value = result ?: Holiday()
                if (result != null) {
                    _holidayTags.value = holidayUseCase.getTagsForHoliday(id)
                } else {
                    _holidayTags.value = emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "getHoliday failed", e)
                _holiday.value = Holiday()
                _holidayTags.value = emptyList()
            }
        }
    }

    /**
     * 插入节假日
     */
    suspend fun insertHoliday(holiday: Holiday, tagIds: List<Long> = emptyList()) {
        holidayUseCase.insertHoliday(holiday, tagIds, _error)
    }

    /**
     * 更新节假日
     */
    suspend fun updateHoliday(holiday: Holiday, tagIds: List<Long>? = null) {
        holidayUseCase.updateHoliday(holiday, tagIds, _error)
    }

    /**
     * 删除节假日
     */
    fun deleteHoliday(holiday: Holiday) {
        viewModelScope.launch {
            holidayUseCase.deleteHoliday(holiday, _error)
        }
    }

    /**
     * 创建标签
     */
    suspend fun createTag(name: String, type: com.morningzeng.ktools.enums.TagType, color: Long? = null): com.morningzeng.ktools.model.entity.HolidayTag? {
        return tagUseCase.createTag(name, type, color, _error)
    }

    /**
     * 触发列表刷新（通过 RefreshBus 通知 HolidayViewModel）
     */
    suspend fun triggerRefresh() {
        RefreshBus.emitRefreshHolidayList()
    }

    // ==================== CalendarService 包装方法 ====================

    /**
     * 日期转字符串
     */
    fun toDateString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType, showYear: Boolean): String {
        return calendarService.toDateString(year, month, day, calendarType, showYear)
    }

    /**
     * 转为公历和农历字符串
     */
    fun toSolarAndLunarString(year: Int, month: Int, day: Int, calendarType: CalendarType, showYear: Boolean): String {
        return calendarService.toSolarAndLunarString(year, month, day, calendarType, showYear)
    }

    // ==================== 生命周期 ====================

    override fun onCleared() {
        super.onCleared()
        tagsJob?.cancel()
    }
}
