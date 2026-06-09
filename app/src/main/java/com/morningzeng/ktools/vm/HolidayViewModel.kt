package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.seal.BatchTagState
import com.morningzeng.ktools.model.seal.BatchTagItem
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.TopBarTitleData
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 节假日 ViewModel
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
@HiltViewModel
class HolidayViewModel @Inject constructor(
    application: Application,
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val calendarService: CalendarService
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HolidayVM"
        /** 未关联标签筛选的特殊 ID */
        const val UNTAGGED_FILTER_ID = -1L
    }

    private val _allHolidays = MutableStateFlow<List<Holiday>>(emptyList())
    val allHoliday: StateFlow<List<Holiday>> = _allHolidays

    private val _holiday = MutableStateFlow<Holiday?>(null)
    val holiday: StateFlow<Holiday?> = _holiday

    private val _holidayTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val holidayTags: StateFlow<List<HolidayTag>> = _holidayTags.asStateFlow()

    private val _allTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val allTags: StateFlow<List<HolidayTag>> = _allTags.asStateFlow()

    private val _holidayTagsMap = MutableStateFlow<Map<Long, List<HolidayTag>>>(emptyMap())
    val holidayTagsMap: StateFlow<Map<Long, List<HolidayTag>>> = _holidayTagsMap.asStateFlow()

    /** 只包含被节假日关联的标签（用于过滤栏） */
    val associatedTags: StateFlow<List<HolidayTag>> = combine(
        _allTags,
        _holidayTagsMap
    ) { allTags, tagsMap ->
        val associatedIds = tagsMap.values
            .flatMap { tags -> tags.map { it.id } }
            .toSet()
        allTags.filter { it.id in associatedIds }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = emptyList()
        )

    /** 是否存在未关联标签的节假日（仅统计真实节假日） */
    val hasUntaggedHolidays: StateFlow<Boolean> = combine(
        _allHolidays,
        _holidayTagsMap
    ) { holidays, tagsMap ->
        holidays.any { holiday ->
            holiday.id > 0 && (tagsMap[holiday.id]?.isEmpty() != false)
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = false
        )

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    private val _loadState = MutableStateFlow(LoadState.LOADING)
    val loadState: StateFlow<LoadState> = _loadState.asStateFlow()

    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error.asSharedFlow()

    private val _refreshTrigger = MutableSharedFlow<Unit>()
    val refreshTrigger: SharedFlow<Unit> = _refreshTrigger.asSharedFlow()

    private var tagsJob: Job? = null
    private var holidaysJob: Job? = null

    // 搜索相关状态
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // 标签筛选状态
    private val _selectedTagIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTagIds: StateFlow<Set<Long>> = _selectedTagIds.asStateFlow()

    // 多选删除状态
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    val isSelectionMode: StateFlow<Boolean> = _selectedIds.map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    // 批量标签关联状态
    private val _batchTagItems = MutableStateFlow<List<BatchTagItem>>(emptyList())
    val batchTagItems: StateFlow<List<BatchTagItem>> = _batchTagItems.asStateFlow()

    val displayHolidays: StateFlow<List<Holiday>> = combine(
        _searchQuery,
        _selectedTagIds,
        _allHolidays,
        _holidayTagsMap
    ) { query, selectedTagIds, holidays, tagsMap ->
        holidays.filter { holiday ->
            val matchesQuery = query.isBlank() || holiday.title.contains(query, ignoreCase = true)
            val matchesTags = selectedTagIds.isEmpty() || run {
                val holidayTags = tagsMap[holiday.id] ?: emptyList()
                val holidayTagIds = holidayTags.map { it.id }.toSet()
                if (UNTAGGED_FILTER_ID in selectedTagIds) {
                    // 选择"未关联标签"时，筛选没有任何标签的节假日
                    holidayTagIds.isEmpty()
                } else {
                    selectedTagIds.any { it in holidayTagIds }
                }
            }
            // 过滤掉循环已用尽的节假日（距离为 -1）
            val isNotExhausted = if (holiday.id > 0) {
                calendarService.calculateDistance(
                    holiday.year, holiday.month, holiday.day,
                    holiday.calendarType, holiday.repeatType,
                    holiday.repeatInterval, holiday.dayOfWeek,
                    holiday.repeatCount
                ) >= 0
            } else true
            matchesQuery && matchesTags && isNotExhausted
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = emptyList()
        )

    val isSearching: StateFlow<Boolean> = _searchQuery
        .map { it.isNotBlank() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = false
        )

    val isFiltering: StateFlow<Boolean> = _selectedTagIds
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = false
        )

    init {
        refresh()
    }

    /**
     * 获取所有节假日
     */
    private fun getHolidays() {
        _loadState.value = LoadState.LOADING

        // 取消上一次的加载任务，避免重复订阅
        tagsJob?.cancel()
        holidaysJob?.cancel()

        // 并行加载标签和节假日数据
        tagsJob = viewModelScope.launch {
            try {
                tagRepository.getAllTags().collectLatest { tags ->
                    _allTags.value = tags
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "loadTags failed", e)
            }
        }

        holidaysJob = viewModelScope.launch {
            try {
                holidayRepository.getHolidaysWithVirtual().collect { sortedHolidays ->
                    _allHolidays.value = sortedHolidays
                    _loadState.value = LoadState.FINISH
                    _refreshing.value = false

                    // 加载每个节假日的标签
                    loadHolidayTagsMap(sortedHolidays)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "getHolidays failed", e)
                _loadState.value = LoadState.FAILED
                _refreshing.value = false
                _error.emit(UiMessage.Resource(R.string.error_holiday_load_failed))
            }
        }
    }

    /**
     * 加载节假日标签映射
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
                // 数据库中的节假日：从关联表加载标签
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
     * 刷新数据
     */
    fun refresh() {
        _refreshing.value = true
        getHolidays()
    }

    /**
     * 触发刷新（供编辑页面使用）
     */
    fun triggerRefresh() {
        viewModelScope.launch {
            _refreshTrigger.emit(Unit)
        }
    }

    /**
     * 更新搜索关键词
     */
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * 清空搜索
     */
    fun clearSearch() {
        _searchQuery.value = ""
    }

    /**
     * 切换标签筛选
     *
     * "未关联标签"与普通标签互斥：选择"未关联标签"时清除其他标签，选择普通标签时清除"未关联标签"。
     */
    fun toggleTag(tagId: Long) {
        _selectedTagIds.value = _selectedTagIds.value.let { tagIds ->
            if (tagIds.contains(tagId)) {
                tagIds - tagId
            } else if (tagId == UNTAGGED_FILTER_ID) {
                // 选择"未关联标签"时，清除其他标签
                setOf(UNTAGGED_FILTER_ID)
            } else {
                // 选择普通标签时，移除"未关联标签"
                (tagIds - UNTAGGED_FILTER_ID) + tagId
            }
        }
    }

    /**
     * 清空标签筛选
     */
    fun clearTagFilter() {
        _selectedTagIds.value = emptySet()
    }

    /**
     * 插入节假日
     */
    suspend fun insertHoliday(holiday: Holiday, tagIds: List<Long> = emptyList()) {
        try {
            holidayRepository.insertHoliday(holiday)
            // 如果有标签，需要获取新插入的节假日 ID 并设置标签
            if (tagIds.isNotEmpty()) {
                // 通过 syncId 查找刚插入的节假日
                val inserted = holiday.syncId.takeIf { it.isNotBlank() }?.let {
                    holidayRepository.getAllHolidays().first().find { h -> h.syncId == it }
                }
                inserted?.let {
                    holidayRepository.setTagsForHoliday(it.id, tagIds)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "insertHoliday failed", e)
            _error.emit(UiMessage.Resource(R.string.error_holiday_insert_failed))
        }
    }

    /**
     * 更新节假日
     */
    suspend fun updateHoliday(holiday: Holiday, tagIds: List<Long>? = null) {
        try {
            holidayRepository.updateHoliday(holiday)
            if (tagIds != null) {
                holidayRepository.setTagsForHoliday(holiday.id, tagIds)
            }
        } catch (e: Exception) {
            Log.e(TAG, "updateHoliday failed", e)
            _error.emit(UiMessage.Resource(R.string.error_holiday_update_failed))
        }
    }

    /**
     * 删除节假日
     */
    fun deleteHoliday(holiday: Holiday) {
        viewModelScope.launch {
            try {
                holidayRepository.deleteHoliday(holiday)
            } catch (e: Exception) {
                Log.e(TAG, "deleteHoliday failed", e)
                _error.emit(UiMessage.Resource(R.string.error_holiday_delete_failed))
            }
        }
    }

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

    /**
     * 批量删除选中的节假日
     *
     * @return 删除的数量
     */
    suspend fun deleteSelected(): Int {
        val ids = _selectedIds.value.filter { it > 0 } // 排除虚拟节假日
        if (ids.isEmpty()) return 0
        return try {
            holidayRepository.deleteHolidaysByIds(ids)
            _selectedIds.value = emptySet()
            ids.size
        } catch (e: Exception) {
            Log.e(TAG, "deleteSelected failed", e)
            _error.emit(UiMessage.Resource(R.string.error_holiday_delete_failed))
            0
        }
    }

    /**
     * 加载批量标签关联状态
     *
     * 计算当前选中节假日的标签关联状态，用于批量标签面板展示。
     * 从数据库同步读取最新标签列表，确保创建标签后立即可见。
     */
    suspend fun loadBatchTagItems() {
        val ids = _selectedIds.value.filter { it > 0 } // 排除虚拟节假日
        if (ids.isEmpty()) {
            _batchTagItems.value = emptyList()
            return
        }
        try {
            // 从数据库同步读取最新标签列表，避免依赖 Flow 延迟
            val allTagsList = tagRepository.getAllTagsSync()
            _allTags.value = allTagsList
            // 获取每个选中节假日的标签 ID 集合
            val holidayTagIdSets = ids.map { holidayId ->
                tagRepository.getTagIdsForHoliday(holidayId).toSet()
            }
            val totalCount = ids.size
            _batchTagItems.value = allTagsList.map { tag ->
                val matchCount = holidayTagIdSets.count { tag.id in it }
                val state = when (matchCount) {
                    0 -> BatchTagState.None
                    totalCount -> BatchTagState.All
                    else -> BatchTagState.Partial
                }
                BatchTagItem(tag = tag, state = state)
            }
        } catch (e: Exception) {
            Log.e(TAG, "loadBatchTagItems failed", e)
            _error.emit(UiMessage.Resource(R.string.error_holiday_load_failed))
        }
    }

    /**
     * 应用批量标签变更
     *
     * 根据目标状态，批量关联或取消关联标签到选中的节假日。
     *
     * @param tagId 标签 ID
     * @param newState 目标状态
     */
    suspend fun applyBatchTagChange(tagId: Long, newState: BatchTagState) {
        val ids = _selectedIds.value.filter { it > 0 } // 排除虚拟节假日
        if (ids.isEmpty()) return
        try {
            when (newState) {
                BatchTagState.All, BatchTagState.Partial -> {
                    tagRepository.addTagToHolidays(ids, tagId)
                    _error.emit(UiMessage.Resource(R.string.batch_tag_associate_success))
                }
                BatchTagState.None -> {
                    tagRepository.removeTagFromHolidays(ids, tagId)
                    _error.emit(UiMessage.Resource(R.string.batch_tag_dissociate_success))
                }
            }
            // 从数据库重新加载节假日列表，确保 displayHolidays 刷新
            val holidays = holidayRepository.getHolidaysWithVirtual().first()
            _allHolidays.value = holidays
            loadHolidayTagsMap(holidays)
            loadBatchTagItems()
        } catch (e: Exception) {
            Log.e(TAG, "applyBatchTagChange failed", e)
            _error.emit(UiMessage.Resource(R.string.error_holiday_update_failed))
        }
    }

    /**
     * 获取单个节假日
     */
    fun getHoliday(id: Long) {
        viewModelScope.launch {
            try {
                val result = holidayRepository.getHoliday(id)
                _holiday.value = result ?: Holiday()
                // 加载该节假日的标签
                if (result != null) {
                    _holidayTags.value = tagRepository.getTagsForHoliday(id)
                } else {
                    _holidayTags.value = emptyList()
                }
            } catch (e: Exception) {
                Log.e(TAG, "getHoliday failed", e)
                _holiday.value = Holiday()
                _holidayTags.value = emptyList()
                _error.emit(UiMessage.Resource(R.string.error_holiday_fetch_failed))
            }
        }
    }

    /**
     * 获取描述（双行情境化）
     *
     * @return Pair<第一行日期, 第二行情境文案>
     */
    fun getDescriptionPair(holiday: Holiday): Pair<String, String> {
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

    /**
     * 获取通知用的节日表情
     */
    fun getNotificationEmoji(holidayId: Long): String {
        val tags = _holidayTagsMap.value[holidayId] ?: emptyList()
        return calendarService.getNotificationEmoji(tags)
    }

    /**
     * 获取 TopBar 标题数据
     */
    fun getTopBarTitleData(): TopBarTitleData {
        return calendarService.getTopBarTitleData(_allHolidays.value, _holidayTagsMap.value)
    }

    /**
     * 获取节假日的标签列表
     */
    fun getTagsForHoliday(holidayId: Long): List<HolidayTag> {
        return _holidayTagsMap.value[holidayId] ?: emptyList()
    }

    /**
     * 创建标签
     *
     * @return 创建的标签，如果名称已存在或为空则返回 null
     */
    suspend fun createTag(name: String, type: TagType): HolidayTag? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            _error.emit(UiMessage.Resource(R.string.error_tag_empty_name))
            return null
        }
        if (tagRepository.isTagNameExists(trimmedName)) {
            _error.emit(UiMessage.Resource(R.string.error_tag_name_exists))
            return null
        }
        return try {
            tagRepository.createTag(trimmedName, type)
        } catch (e: Exception) {
            Log.e(TAG, "createTag failed", e)
            _error.emit(UiMessage.Resource(R.string.error_tag_create_failed))
            null
        }
    }

    // ==================== CalendarService 包装方法 ====================

    /**
     * 计算距离节假日的天数
     */
    fun calculateDistance(
        year: Int?, month: Int?, day: Int?,
        calendarType: com.morningzeng.ktools.enums.CalendarType,
        repeatType: com.morningzeng.ktools.enums.RepeatType = com.morningzeng.ktools.enums.RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: com.morningzeng.ktools.enums.DayOfWeek? = null,
        repeatCount: Int? = null
    ): Int {
        return calendarService.calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)
    }

    /**
     * 日期转字符串
     */
    fun toDateString(year: Int?, month: Int?, day: Int?, calendarType: com.morningzeng.ktools.enums.CalendarType): String {
        return calendarService.toDateString(year, month, day, calendarType)
    }

    /**
     * 转为公历和农历字符串
     */
    fun toSolarAndLunarString(year: Int, month: Int, day: Int, calendarType: com.morningzeng.ktools.enums.CalendarType): String {
        return calendarService.toSolarAndLunarString(year, month, day, calendarType)
    }
}
