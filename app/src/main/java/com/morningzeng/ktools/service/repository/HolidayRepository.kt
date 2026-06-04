package com.morningzeng.ktools.service.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.enums.CalendarType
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
    private val tagDAO: TagDAO,
    private val relationDAO: HolidayTagRelationDAO,
    private val dataStore: DataStore<Preferences>,
    private val calendarService: CalendarService
) {
    companion object {
        private const val SOLAR_TERM_ID_OFFSET = 1000L
        private const val FESTIVAL_ID_OFFSET = 2000L
        private const val TAG_NAME_CHINESE_HOLIDAY = "中国节假日"
        private const val TAG_NAME_SOLAR_TERM = "节气"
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
     * 批量删除节假日
     */
    suspend fun deleteHolidaysByIds(ids: List<Long>) = holidayDAO.deleteByIds(ids)

    /**
     * 获取指定节假日的标签 ID 列表
     */
    suspend fun getTagIdsForHoliday(holidayId: Long): List<Long> {
        return relationDAO.getTagIdsByHolidayId(holidayId)
    }

    /**
     * 设置节假日的标签
     */
    suspend fun setTagsForHoliday(holidayId: Long, tagIds: List<Long>) {
        relationDAO.replaceTagsForHoliday(holidayId, tagIds)
    }

    /**
     * 根据标签 ID 列表筛选节假日
     *
     * @param tagIds 标签 ID 列表，为空时返回所有节假日
     * @return 筛选后的节假日列表
     */
    suspend fun getHolidaysByTagIds(tagIds: List<Long>): List<Holiday> {
        if (tagIds.isEmpty()) return holidayDAO.getAllSync()

        // 获取每个标签关联的节假日 ID，取交集
        val holidayIdSets = tagIds.map { tagId ->
            relationDAO.getHolidayIdsByTagId(tagId).toSet()
        }
        val commonHolidayIds = holidayIdSets.reduce { acc, set -> acc.intersect(set) }

        return commonHolidayIds.mapNotNull { holidayDAO.get(it) }
    }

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
                calendarType = CalendarType.SOLAR
            )
        }
    }

    /**
     * 获取虚拟节假日的默认标签 ID 列表
     *
     * @param isSolarTerm 是否为节气
     * @return 标签 ID 列表
     */
    suspend fun getVirtualHolidayTagIds(isSolarTerm: Boolean): List<Long> {
        val chineseHolidayTag = tagDAO.getByName(TAG_NAME_CHINESE_HOLIDAY)
        val solarTermTag = tagDAO.getByName(TAG_NAME_SOLAR_TERM)

        return buildList {
            chineseHolidayTag?.let { add(it.id) }
            if (isSolarTerm) {
                solarTermTag?.let { add(it.id) }
            }
        }
    }
}
