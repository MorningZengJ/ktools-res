package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.seal.BatchTagState
import com.morningzeng.ktools.model.seal.BatchTagItem
import com.morningzeng.ktools.model.seal.DescriptionResult
import com.morningzeng.ktools.model.seal.HolidayDistanceCache
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.TopBarTitleData
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.usecase.HolidayFilterUseCase
import com.morningzeng.ktools.service.usecase.HolidayUseCase
import com.morningzeng.ktools.service.usecase.TagUseCase
import com.morningzeng.ktools.vm.helper.HolidaySelectionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 节假日 ViewModel
 *
 * 负责节假日列表的状态管理和 UI 交互逻辑。
 * 业务逻辑委托给 UseCase 类处理。
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
@HiltViewModel
class HolidayViewModel @Inject constructor(
    application: Application,
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val calendarService: CalendarService,
    private val holidayUseCase: HolidayUseCase,
    private val tagUseCase: TagUseCase,
    private val holidayFilterUseCase: HolidayFilterUseCase
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HolidayVM"
    }

    // ==================== 状态定义 ====================

    private val _allHolidays = MutableStateFlow<HolidayDistanceCache>(HolidayDistanceCache(emptyList(), emptyMap()))
    val allHoliday: StateFlow<HolidayDistanceCache> = _allHolidays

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
        holidayFilterUseCase.getAssociatedTags(allTags, tagsMap)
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
    ) { cache, tagsMap ->
        holidayFilterUseCase.hasUntaggedHolidays(cache.holidays, tagsMap)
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

    /** 防抖后的搜索关键词，用于实际过滤 */
    private val _debouncedSearchQuery = _searchQuery
        .debounce(300)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "")

    // 标签筛选状态
    private val _selectedTagIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTagIds: StateFlow<Set<Long>> = _selectedTagIds.asStateFlow()

    // 选择管理器（多选、批量删除、批量标签）
    val selectionManager = HolidaySelectionManager(
        holidayRepository = holidayRepository,
        tagRepository = tagRepository,
        errorFlow = _error,
        scope = viewModelScope,
        onDataChanged = {
            val cache = holidayRepository.getHolidaysWithVirtual().first()
            _allHolidays.value = cache
            loadHolidayTagsMap(cache.holidays)
        }
    )

    // 委托给 selectionManager
    val selectedIds: StateFlow<Set<Long>> = selectionManager.selectedIds
    val isSelectionMode: StateFlow<Boolean> = selectionManager.isSelectionMode
    val batchTagItems: StateFlow<List<BatchTagItem>> = selectionManager.batchTagItems

    val displayHolidays: StateFlow<List<Holiday>> = combine(
        _debouncedSearchQuery,
        _selectedTagIds,
        _allHolidays,
        _holidayTagsMap
    ) { query, selectedTagIds, cache, tagsMap ->
        holidayFilterUseCase.filterHolidays(cache.holidays, query, selectedTagIds, tagsMap, cache.distanceMap)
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

    // ==================== 数据加载 ====================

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
                tagUseCase.getAllTags().collectLatest { tags ->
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
                holidayRepository.getHolidaysWithVirtual().collect { cache ->
                    _allHolidays.value = cache
                    _loadState.value = LoadState.FINISH
                    _refreshing.value = false

                    // 加载每个节假日的标签
                    loadHolidayTagsMap(cache.holidays)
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
        _holidayTagsMap.value = holidayFilterUseCase.loadHolidayTagsMap(holidays)
    }

    // ==================== 公开方法 ====================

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
     */
    fun toggleTag(tagId: Long) {
        _selectedTagIds.value = holidayFilterUseCase.toggleTag(_selectedTagIds.value, tagId)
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
     * 切换单项选中/取消选中
     */
    fun toggleSelection(id: Long) = selectionManager.toggleSelection(id)

    /**
     * 全选
     */
    fun selectAll(ids: List<Long>) = selectionManager.selectAll(ids)

    /**
     * 清空选择（退出选择模式）
     */
    fun clearSelection() = selectionManager.clearSelection()

    /**
     * 批量删除选中的节假日
     *
     * @return 删除的数量
     */
    suspend fun deleteSelected(): Int = selectionManager.deleteSelected()

    /**
     * 加载批量标签关联状态
     */
    suspend fun loadBatchTagItems() = selectionManager.loadBatchTagItems()

    /**
     * 应用批量标签变更
     */
    suspend fun applyBatchTagChange(tagId: Long, newState: BatchTagState) =
        selectionManager.applyBatchTagChange(tagId, newState)

    /**
     * 获取单个节假日
     */
    fun getHoliday(id: Long) {
        viewModelScope.launch {
            val result = holidayUseCase.getHoliday(id, _error)
            _holiday.value = result ?: Holiday()
            // 加载该节假日的标签
            if (result != null) {
                _holidayTags.value = holidayUseCase.getTagsForHoliday(id)
            } else {
                _holidayTags.value = emptyList()
            }
        }
    }

    /**
     * 获取描述（双行情境化，包含距离天数）
     *
     * @return DescriptionResult
     */
    fun getDescriptionPair(holiday: Holiday): DescriptionResult {
        val tags = _holidayTagsMap.value[holiday.id] ?: emptyList()
        return holidayUseCase.getDescriptionPair(holiday, tags)
    }

    /**
     * 获取通知用的节日表情
     */
    fun getNotificationEmoji(holidayId: Long): String {
        val tags = _holidayTagsMap.value[holidayId] ?: emptyList()
        return holidayUseCase.getNotificationEmoji(tags)
    }

    /**
     * 获取 TopBar 标题数据
     */
    fun getTopBarTitleData(): TopBarTitleData {
        return calendarService.getTopBarTitleData(_allHolidays.value.holidays, _holidayTagsMap.value)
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
     * @param color 自定义颜色（ARGB Long），null 使用 TagType 默认颜色
     * @return 创建的标签，如果名称已存在或为空则返回 null
     */
    suspend fun createTag(name: String, type: TagType, color: Long? = null): HolidayTag? {
        return tagUseCase.createTag(name, type, color, _error)
    }

    // ==================== CalendarService 包装方法 ====================

    /**
     * 计算距离节假日的天数
     */
    fun calculateDistance(holiday: Holiday): Int {
        return holidayUseCase.calculateDistance(holiday)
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
