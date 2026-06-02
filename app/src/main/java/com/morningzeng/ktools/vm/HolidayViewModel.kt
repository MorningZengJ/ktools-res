package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.utils.calendar.ChineseFestival
import com.morningzeng.ktools.utils.calendar.SolarTermCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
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
    private val holidayDAO: HolidayDAO,
    private val dataStore: DataStore<Preferences>,
    val calendarService: CalendarService,
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HolidayVM"
        private const val SOLAR_TERM_ID_OFFSET = 1000L
        private const val FESTIVAL_ID_OFFSET = 2000L
    }

    private val _allHolidays = MutableStateFlow<List<Holiday>>(emptyList())
    val allHoliday: StateFlow<List<Holiday>> = _allHolidays

    private val _holiday = MutableStateFlow<Holiday?>(null)
    val holiday: StateFlow<Holiday?> = _holiday

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    private val _loadState = MutableStateFlow(LoadState.LOADING)
    val loadState: StateFlow<LoadState> = _loadState.asStateFlow()

    private val _error = MutableSharedFlow<String>()
    val error: SharedFlow<String> = _error.asSharedFlow()

    private val _refreshTrigger = MutableSharedFlow<Unit>()
    val refreshTrigger: SharedFlow<Unit> = _refreshTrigger.asSharedFlow()

    // 搜索相关状态
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // 类型筛选状态
    private val _selectedTypes = MutableStateFlow<Set<HolidayType>>(emptySet())
    val selectedTypes: StateFlow<Set<HolidayType>> = _selectedTypes.asStateFlow()

    val displayHolidays: StateFlow<List<Holiday>> = combine(
        _searchQuery,
        _selectedTypes,
        _allHolidays
    ) { query, types, holidays ->
        holidays.filter { holiday ->
            val matchesQuery = query.isBlank() || holiday.title.contains(query, ignoreCase = true)
            val matchesType = types.isEmpty() || types.contains(holiday.holidayType)
            matchesQuery && matchesType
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

    val isFiltering: StateFlow<Boolean> = _selectedTypes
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
        viewModelScope.launch {
            try {
                combine(
                    holidayDAO.getAll(),
                    dataStore.data.map { it[Constants.Settings.showSolarTermsKey] ?: false },
                    dataStore.data.map { it[Constants.Settings.showChineseFestivalsKey] ?: false }
                ) { holidays, showSolarTerms, showChineseFestivals ->
                    val allHolidays = holidays.toMutableList()
                    if (showSolarTerms) {
                        allHolidays.addAll(buildSolarTermHolidays())
                    }
                    if (showChineseFestivals) {
                        allHolidays.addAll(buildChineseFestivalHolidays())
                    }
                    allHolidays.sortedBy { holiday ->
                        calendarService.calculateDistance(
                            holiday.year,
                            holiday.month,
                            holiday.day,
                            holiday.calendarType
                        )
                    }
                }.collectLatest { sortedHolidays ->
                    _allHolidays.value = sortedHolidays
                    _loadState.value = LoadState.FINISH
                    _refreshing.value = false
                }
            } catch (e: Exception) {
                Log.e(TAG, "getHolidays failed", e)
                _loadState.value = LoadState.FAILED
                _refreshing.value = false
                _error.emit(e.message ?: "加载节假日数据失败")
            }
        }
    }

    /**
     * 构建24节气虚拟节假日列表
     *
     * 计算所有24节气的下一次出现日期，转为虚拟 Holiday 对象。
     * 使用负数 ID 避免与 Room 数据冲突。
     */
    private fun buildSolarTermHolidays(): List<Holiday> {
        val today = LocalDate.now()
        return SolarTermCalculator.getAllNextOccurrences(today).map { termDate ->
            Holiday(
                id = -(termDate.term.ordinal.toLong() + SOLAR_TERM_ID_OFFSET),
                title = getApplication<Application>().getString(termDate.term.nameResId),
                year = null,
                month = termDate.date.monthValue,
                day = termDate.date.dayOfMonth,
                holidayType = HolidayType.CN,
                calendarType = CalendarType.SOLAR
            )
        }
    }

    /**
     * 构建中国节日虚拟节假日列表
     *
     * 计算所有中国节日的下一次出现日期，转为虚拟 Holiday 对象。
     * 使用负数 ID 避免与 Room 数据冲突。
     */
    private fun buildChineseFestivalHolidays(): List<Holiday> {
        val today = LocalDate.now()
        return ChineseFestival.getAllNextOccurrences(today).map { festivalDate ->
            Holiday(
                id = -(festivalDate.festival.ordinal.toLong() + FESTIVAL_ID_OFFSET),
                title = getApplication<Application>().getString(festivalDate.festival.nameResId),
                year = null,
                month = festivalDate.date.monthValue,
                day = festivalDate.date.dayOfMonth,
                holidayType = HolidayType.CN,
                calendarType = CalendarType.SOLAR
            )
        }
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
     * 切换类型筛选
     */
    fun toggleType(type: HolidayType) {
        _selectedTypes.value = _selectedTypes.value.let { types ->
            if (types.contains(type)) {
                types - type
            } else {
                types + type
            }
        }
    }

    /**
     * 清空类型筛选
     */
    fun clearTypeFilter() {
        _selectedTypes.value = emptySet()
    }

    /**
     * 插入节假日
     */
    fun insertHoliday(holiday: Holiday) {
        viewModelScope.launch {
            try {
                holidayDAO.insert(holiday)
            } catch (e: Exception) {
                Log.e(TAG, "insertHoliday failed", e)
                _error.emit(e.message ?: "插入节假日数据失败")
            }
        }
    }

    /**
     * 更新节假日
     */
    fun updateHoliday(holiday: Holiday) {
        viewModelScope.launch {
            try {
                holidayDAO.update(holiday)
            } catch (e: Exception) {
                Log.e(TAG, "updateHoliday failed", e)
                _error.emit(e.message ?: "更新节假日数据失败")
            }
        }
    }

    /**
     * 删除节假日
     */
    fun deleteHoliday(holiday: Holiday) {
        viewModelScope.launch {
            try {
                holidayDAO.delete(holiday)
            } catch (e: Exception) {
                Log.e(TAG, "deleteHoliday failed", e)
                _error.emit(e.message ?: "删除节假日数据失败")
            }
        }
    }

    /**
     * 获取单个节假日
     */
    fun getHoliday(id: Long) {
        viewModelScope.launch {
            try {
                val result = holidayDAO.get(id)
                _holiday.value = result ?: Holiday()
            } catch (e: Exception) {
                Log.e(TAG, "getHoliday failed", e)
                _holiday.value = Holiday()
                _error.emit(e.message ?: "获取节假日数据失败")
            }
        }
    }
}
