package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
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
import java.time.LocalDate
import javax.inject.Inject

/**
 * 节假日详情页 ViewModel
 *
 * 根据 holidayId 加载单个节假日的完整信息及关联标签。
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@HiltViewModel
class HolidayDetailViewModel @Inject constructor(
    application: Application,
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val calendarService: CalendarService,
    private val holidayUseCase: HolidayUseCase,
    private val tagUseCase: TagUseCase,
    private val savedStateHandle: SavedStateHandle,
    private val preferencesRepository: PreferencesRepository,
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HolidayDetailVM"
        const val KEY_HOLIDAY_ID = "holidayId"
    }

    private val holidayId: Long = savedStateHandle.get<Long>(KEY_HOLIDAY_ID) ?: -1L

    // ==================== 状态定义 ====================

    private val _holiday = MutableStateFlow<Holiday?>(null)
    val holiday: StateFlow<Holiday?> = _holiday.asStateFlow()

    private val _holidayTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val holidayTags: StateFlow<List<HolidayTag>> = _holidayTags.asStateFlow()

    private val _allTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val allTags: StateFlow<List<HolidayTag>> = _allTags.asStateFlow()

    private val _distance = MutableStateFlow<Int>(-1)
    val distance: StateFlow<Int> = _distance.asStateFlow()

    private val _contextLine = MutableStateFlow<String>("")
    val contextLine: StateFlow<String> = _contextLine.asStateFlow()

    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error.asSharedFlow()

    private var tagsJob: Job? = null

    // ==================== 初始化 ====================

    init {
        if (holidayId > 0) {
            loadHolidayDetail()
        }
    }

    // ==================== 数据加载 ====================

    /**
     * 加载节假日详情及关联标签
     */
    private fun loadHolidayDetail() {
        tagsJob?.cancel()
        tagsJob = viewModelScope.launch {
            try {
                val result = holidayUseCase.getHoliday(holidayId, _error)
                _holiday.value = result
                if (result != null) {
                    _holidayTags.value = holidayUseCase.getTagsForHoliday(holidayId)
                    // 预计算距离和情境文案
                    updateDistanceAndContext(result)
                } else {
                    _holidayTags.value = emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadHolidayDetail failed", e)
                _holiday.value = null
                _holidayTags.value = emptyList()
            }
        }
    }

    /**
     * 更新距离天数和情境文案
     */
    private fun updateDistanceAndContext(holiday: Holiday) {
        viewModelScope.launch {
            try {
                val tags = _holidayTags.value
                val distance = calendarService.calculateDistance(
                    holiday.year, holiday.month, holiday.day,
                    holiday.calendarType, holiday.repeatType,
                    holiday.repeatInterval, holiday.dayOfWeek, holiday.repeatCount
                )
                _distance.value = distance

                val pair = calendarService.getDescriptionPair(
                    holiday.title, holiday.year, holiday.month, holiday.day,
                    tags, holiday.calendarType, holiday.repeatType,
                    holiday.repeatInterval, holiday.dayOfWeek, holiday.repeatCount
                )
                _contextLine.value = pair.contextLine
            } catch (e: Exception) {
                Log.e(TAG, "updateDistanceAndContext failed", e)
            }
        }
    }

    /**
     * 加载虚拟节假日（id < 0，如24节气），数据来自路由 query 参数
     */
    fun loadVirtualHoliday(params: Map<String, String>) {
        val title = params["title"] ?: ""
        val calendarTypeOrdinal = params["calendarType"]?.toIntOrNull() ?: -1
        val month = params["month"]?.toIntOrNull() ?: -1
        val day = params["day"]?.toIntOrNull() ?: -1
        val repeatTypeOrdinal = params["repeatType"]?.toIntOrNull() ?: -1
        val repeatInterval = params["repeatInterval"]?.toIntOrNull()
        val dayOfWeekOrdinal = params["dayOfWeek"]?.toIntOrNull()

        if (title.isNotBlank() && calendarTypeOrdinal >= 0 && month > 0 && day > 0 && repeatTypeOrdinal >= 0) {
            val holiday = Holiday(
                id = holidayId,
                title = title,
                year = LocalDate.now().year,
                month = month,
                day = day,
                calendarType = CalendarType.values().getOrNull(calendarTypeOrdinal) ?: CalendarType.SOLAR,
                repeatType = RepeatType.values().getOrNull(repeatTypeOrdinal) ?: RepeatType.YEARLY,
                repeatInterval = repeatInterval,
                dayOfWeek = dayOfWeekOrdinal?.let { DayOfWeek.values().getOrNull(it) },
            )
            _holiday.value = holiday
            loadVirtualHolidayTags()
            updateDistanceAndContext(holiday)
        } else {
            _holiday.value = null
            _holidayTags.value = emptyList()
        }
    }

    /**
     * 为虚拟节假日加载配置的标签
     */
    private fun loadVirtualHolidayTags() {
        viewModelScope.launch {
            try {
                val tagIds = when {
                    Constants.VirtualHolidayIds.isSolarTerm(holidayId) ->
                        preferencesRepository.getSolarTermTagIds()
                    Constants.VirtualHolidayIds.isChineseFestival(holidayId) ->
                        preferencesRepository.getChineseFestivalTagIds()
                    else -> emptyList()
                }
                _holidayTags.value = tagIds.mapNotNull { tagRepository.getTag(it) }
            } catch (e: Exception) {
                Log.e(TAG, "loadVirtualHolidayTags failed", e)
                _holidayTags.value = emptyList()
            }
        }
    }

    /**
     * 刷新节假日数据
     */
    fun refresh() {
        loadHolidayDetail()
    }

    // ==================== CalendarService 包装方法 ====================

    /**
     * 日期转字符串
     */
    fun toDateString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType): String {
        return calendarService.toDateString(year, month, day, calendarType)
    }

    /**
     * 转为公历和农历字符串
     */
    fun toSolarAndLunarString(year: Int, month: Int, day: Int, calendarType: CalendarType): String {
        return calendarService.toSolarAndLunarString(year, month, day, calendarType)
    }

    // ==================== 生命周期 ====================

    override fun onCleared() {
        super.onCleared()
        tagsJob?.cancel()
    }
}
