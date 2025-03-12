package com.morningzeng.ktools.vm

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.entity.Holiday
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
class HolidayRepository @Inject constructor(private val holidayDAO: HolidayDAO) {
    fun getAllHolidays() = holidayDAO.getAll()

    suspend fun insertHoliday(holiday: Holiday) = holidayDAO.insert(holiday)

    suspend fun updateHoliday(holiday: Holiday) = holidayDAO.update(holiday)

    suspend fun deleteHoliday(holiday: Holiday) = holidayDAO.delete(holiday)

    suspend fun getHoliday(id: Long) = holidayDAO.get(id)
}

@HiltViewModel
class HolidayViewModel @Inject constructor(
    application: Application,
    private val holidayRepository: HolidayRepository
) : AndroidViewModel(application) {

    private val _allHolidays = MutableStateFlow<List<Holiday>>(emptyList())
    val allHoliday: StateFlow<List<Holiday>> = _allHolidays
    private val _holiday = MutableStateFlow<Holiday?>(null)
    val holiday: StateFlow<Holiday?> = _holiday

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    private val _loadState = MutableStateFlow(LoadState.LOADING)

    private val _refreshTrigger = MutableSharedFlow<Unit>()
    val refreshTrigger: SharedFlow<Unit> = _refreshTrigger.asSharedFlow()

    init {
        refresh()
    }

    private fun getHolidays() {
        _loadState.value = LoadState.LOADING
        viewModelScope.launch {
            try {
                val start = SystemClock.currentThreadTimeMillis()
                holidayRepository.getAllHolidays().collectLatest {
                    _allHolidays.value = it.sortedBy(Holiday::distance)
                    _loadState.value = LoadState.FINISH
                    val end = SystemClock.currentThreadTimeMillis()
                    if (end - start < 100) {
                        delay(100)
                    }
                    _refreshing.value = false
                }
            } catch (e: Exception) {
                _loadState.value = LoadState.FAILED
                _refreshing.value = false
                e.printStackTrace()
            }
        }
    }

    fun refresh() {
        _refreshing.value = true
        getHolidays()
    }

    fun triggerRefresh() {
        viewModelScope.launch {
            _refreshTrigger.emit(Unit)
        }
    }

    fun insertHoliday(holiday: Holiday) {
        viewModelScope.launch {
            holidayRepository.insertHoliday(holiday)
        }
    }

    fun updateHoliday(holiday: Holiday) {
        viewModelScope.launch {
            holidayRepository.updateHoliday(holiday)
        }
    }

    fun deleteHoliday(holiday: Holiday) {
        viewModelScope.launch {
            holidayRepository.deleteHoliday(holiday)
        }
    }

    fun getHoliday(id: Long) {
        viewModelScope.launch {
            try {
                val res = holidayRepository.getHoliday(id)
                _holiday.value = res ?: Holiday()
            } catch (e: Exception) {
                Log.e("TAG", "getHoliday: ", e)
                _holiday.value = Holiday()
            }
        }
    }

}