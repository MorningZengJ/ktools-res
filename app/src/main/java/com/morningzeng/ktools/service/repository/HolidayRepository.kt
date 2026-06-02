package com.morningzeng.ktools.service.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.utils.calendar.ChineseFestival
import com.morningzeng.ktools.utils.calendar.SolarTermCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 节假日 Repository
 * 封装数据访问逻辑，隔离 ViewModel 和数据源
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@Singleton
class HolidayRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val holidayDAO: HolidayDAO,
    private val dataStore: DataStore<Preferences>,
    private val calendarService: CalendarService
) {
    companion object {
        private const val SOLAR_TERM_ID_OFFSET = 1000L
        private const val FESTIVAL_ID_OFFSET = 2000L
    }

    /**
     * 获取所有节假日（数据库）
     */
    fun getAllHolidays(): Flow<List<Holiday>> = holidayDAO.getAll()

    /**
     * 获取所有节假日（包含虚拟节假日）
     * 组合数据库节假日 + 虚拟节假日（节气、中国节日），并按距离排序
     */
    fun getHolidaysWithVirtual(): Flow<List<Holiday>> {
        return combine(
            holidayDAO.getAll(),
            dataStore.data,
            dataStore.data
        ) { holidays, prefs1, prefs2 ->
            val showSolarTerms = prefs1[Constants.Settings.showSolarTermsKey] ?: false
            val showChineseFestivals = prefs2[Constants.Settings.showChineseFestivalsKey] ?: false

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
        }
    }

    /**
     * 获取单个节假日
     */
    suspend fun getHoliday(id: Long): Holiday? = holidayDAO.get(id)

    /**
     * 插入节假日
     */
    suspend fun insertHoliday(holiday: Holiday) = holidayDAO.insert(holiday)

    /**
     * 更新节假日
     */
    suspend fun updateHoliday(holiday: Holiday) = holidayDAO.update(holiday)

    /**
     * 删除节假日
     */
    suspend fun deleteHoliday(holiday: Holiday) = holidayDAO.delete(holiday)

    /**
     * 构建24节气虚拟节假日列表
     */
    private fun buildSolarTermHolidays(): List<Holiday> {
        val today = LocalDate.now()
        return SolarTermCalculator.getAllNextOccurrences(today).map { termDate ->
            Holiday(
                id = -(termDate.term.ordinal.toLong() + SOLAR_TERM_ID_OFFSET),
                title = context.getString(termDate.term.nameResId),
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
     */
    private fun buildChineseFestivalHolidays(): List<Holiday> {
        val today = LocalDate.now()
        return ChineseFestival.getAllNextOccurrences(today).map { festivalDate ->
            Holiday(
                id = -(festivalDate.festival.ordinal.toLong() + FESTIVAL_ID_OFFSET),
                title = context.getString(festivalDate.festival.nameResId),
                year = null,
                month = festivalDate.date.monthValue,
                day = festivalDate.date.dayOfMonth,
                holidayType = HolidayType.CN,
                calendarType = CalendarType.SOLAR
            )
        }
    }
}
