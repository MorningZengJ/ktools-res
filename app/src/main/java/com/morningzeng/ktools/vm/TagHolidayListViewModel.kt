package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.utils.calendar.ChineseFestival
import com.morningzeng.ktools.utils.calendar.SolarTermCalculator
import java.time.LocalDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 标签关联节假日列表 ViewModel
 *
 * 管理指定标签关联的节假日列表，支持多选和批量标签操作。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@HiltViewModel
class TagHolidayListViewModel @Inject constructor(
    application: Application,
    savedStateHandle: SavedStateHandle,
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val calendarService: CalendarService
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "TagHolidayListVM"
    }

    /** 当前标签 ID */
    val tagId: Long = savedStateHandle.get<Long>("tagId") ?: -1L

    /** 当前标签名称 */
    val tagName: String = savedStateHandle.get<String>("tagName") ?: ""

    /** 该标签关联的节假日列表 */
    private val _holidays = MutableStateFlow<List<Holiday>>(emptyList())
    val holidays: StateFlow<List<Holiday>> = _holidays.asStateFlow()

    /** 每个节假日的标签映射 */
    private val _holidayTagsMap = MutableStateFlow<Map<Long, List<HolidayTag>>>(emptyMap())
    val holidayTagsMap: StateFlow<Map<Long, List<HolidayTag>>> = _holidayTagsMap.asStateFlow()

    /** 所有标签（用于批量添加对话框） */
    private val _allTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val allTags: StateFlow<List<HolidayTag>> = _allTags.asStateFlow()

    // 多选状态
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    val isSelectionMode: StateFlow<Boolean> = _selectedIds.map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    /** 错误事件 */
    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error.asSharedFlow()

    /** 操作成功事件 */
    private val _success = MutableSharedFlow<UiMessage>()
    val success: SharedFlow<UiMessage> = _success.asSharedFlow()

    init {
        loadAllTags()
        loadHolidays()
    }

    /**
     * 加载所有标签
     */
    private fun loadAllTags() {
        viewModelScope.launch {
            try {
                tagRepository.getAllTags().collectLatest { tags ->
                    _allTags.value = tags
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadAllTags failed", e)
            }
        }
    }

    /**
     * 加载该标签关联的节假日列表
     *
     * 合并数据库中真实节假日和 DataStore 中虚拟节假日的关联。
     */
    fun loadHolidays() {
        viewModelScope.launch {
            try {
                val holidayIds = tagRepository.getHolidayIdsForTag(tagId)
                val holidayList = holidayIds.mapNotNull { holidayRepository.getHoliday(it) }.toMutableList()

                // 检查该标签是否关联了虚拟节假日
                val solarTermTagIds = preferencesRepository.getSolarTermTagIds()
                val chineseFestivalTagIds = preferencesRepository.getChineseFestivalTagIds()
                val today = LocalDate.now()

                if (tagId in solarTermTagIds) {
                    holidayList.addAll(
                        SolarTermCalculator.getAllNextOccurrences(today).map { termDate ->
                            Holiday(
                                id = -(termDate.term.ordinal.toLong() + Constants.VirtualHolidayIds.SOLAR_TERM_ID_OFFSET),
                                title = getApplication<Application>().getString(termDate.term.nameResId),
                                year = null,
                                month = termDate.date.monthValue,
                                day = termDate.date.dayOfMonth,
                                calendarType = CalendarType.SOLAR
                            )
                        }
                    )
                }

                if (tagId in chineseFestivalTagIds) {
                    holidayList.addAll(
                        ChineseFestival.getAllNextOccurrences(today).map { festivalDate ->
                            Holiday(
                                id = -(festivalDate.festival.ordinal.toLong() + Constants.VirtualHolidayIds.FESTIVAL_ID_OFFSET),
                                title = getApplication<Application>().getString(festivalDate.festival.nameResId),
                                year = null,
                                month = festivalDate.date.monthValue,
                                day = festivalDate.date.dayOfMonth,
                                calendarType = CalendarType.SOLAR
                            )
                        }
                    )
                }

                // 按距离排序
                holidayList.sortBy { holiday ->
                    calendarService.calculateDistance(
                        holiday.year, holiday.month, holiday.day, holiday.calendarType
                    )
                }

                _holidays.value = holidayList
                loadHolidayTagsMap(holidayList)
            } catch (e: Exception) {
                Log.e(TAG, "loadHolidays failed", e)
                _error.emit(UiMessage.Resource(R.string.error_holiday_load_failed))
            }
        }
    }

    /**
     * 加载节假日标签映射
     *
     * 虚拟节假日的标签从 DataStore 配置中读取。
     */
    private suspend fun loadHolidayTagsMap(holidays: List<Holiday>) {
        val tagsMap = mutableMapOf<Long, List<HolidayTag>>()

        // 预加载虚拟节假日的用户配置标签
        val solarTermTagIds = preferencesRepository.getSolarTermTagIds()
        val chineseFestivalTagIds = preferencesRepository.getChineseFestivalTagIds()
        val solarTermTags = solarTermTagIds.mapNotNull { tagRepository.getTag(it) }
        val chineseFestivalTags = chineseFestivalTagIds.mapNotNull { tagRepository.getTag(it) }

        for (holiday in holidays) {
            if (holiday.id > 0) {
                try {
                    val tags = tagRepository.getTagsForHoliday(holiday.id)
                    tagsMap[holiday.id] = tags
                } catch (e: Exception) {
                    Log.e(TAG, "loadTags for holiday ${holiday.id} failed", e)
                }
            } else {
                // 虚拟节假日：使用用户配置的标签
                val isSolarTerm = Constants.VirtualHolidayIds.isSolarTerm(holiday.id)
                tagsMap[holiday.id] = if (isSolarTerm) solarTermTags else chineseFestivalTags
            }
        }
        _holidayTagsMap.value = tagsMap
    }

    /**
     * 计算距离天数
     */
    fun calculateDistance(holiday: Holiday): Int {
        return calendarService.calculateDistance(
            holiday.year,
            holiday.month,
            holiday.day,
            holiday.calendarType,
            holiday.repeatType,
            holiday.repeatInterval,
            holiday.dayOfWeek,
            holiday.repeatCount
        )
    }

    /**
     * 获取描述（双行情境化）
     *
     * @return Triple<主日期, 副日期, 情境文案>
     */
    fun getDescriptionPair(holiday: Holiday): Triple<String, String, String> {
        val tags = _holidayTagsMap.value[holiday.id] ?: emptyList()
        return calendarService.getDescriptionPair(
            holiday.title,
            holiday.year,
            holiday.month,
            holiday.day,
            tags,
            holiday.calendarType,
            holiday.repeatType,
            holiday.repeatInterval,
            holiday.dayOfWeek,
            holiday.repeatCount
        )
    }

    // region 多选操作

    /**
     * 切换单项选中/取消选中
     */
    fun toggleSelection(id: Long) {
        _selectedIds.value = _selectedIds.value.let { ids ->
            if (ids.contains(id)) ids - id else ids + id
        }
    }

    /**
     * 全选
     */
    fun selectAll(ids: List<Long>) {
        _selectedIds.value = ids.toSet()
    }

    /**
     * 清空选择（退出选择模式）
     */
    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    // endregion

    // region 批量标签操作

    /**
     * 批量为选中的节假日添加标签
     *
     * @param addTagId 要添加的标签 ID
     * @return 操作的节假日数量
     */
    suspend fun addTagToSelected(addTagId: Long): Int {
        val ids = _selectedIds.value.filter { it > 0 }.toList()
        if (ids.isEmpty()) return 0
        return try {
            tagRepository.addTagToHolidays(ids, addTagId)
            _selectedIds.value = emptySet()
            loadHolidays()
            ids.size
        } catch (e: Exception) {
            Log.e(TAG, "addTagToSelected failed", e)
            _error.emit(UiMessage.Resource(R.string.error_tag_add_to_holiday_failed))
            0
        }
    }

    /**
     * 批量从选中的节假日移除当前标签
     *
     * @return 操作的节假日数量
     */
    suspend fun removeCurrentTagFromSelected(): Int {
        val ids = _selectedIds.value.filter { it > 0 }.toList()
        if (ids.isEmpty()) return 0
        return try {
            tagRepository.removeTagFromHolidays(ids, tagId)
            _selectedIds.value = emptySet()
            loadHolidays()
            ids.size
        } catch (e: Exception) {
            Log.e(TAG, "removeCurrentTagFromSelected failed", e)
            _error.emit(UiMessage.Resource(R.string.error_tag_remove_from_holiday_failed))
            0
        }
    }

    // endregion
}
