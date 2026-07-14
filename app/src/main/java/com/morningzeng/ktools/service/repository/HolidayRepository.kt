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
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.CalendarTypeCount
import com.morningzeng.ktools.model.seal.HolidayDistance
import com.morningzeng.ktools.model.seal.HolidayReportData
import com.morningzeng.ktools.model.seal.MonthCount
import com.morningzeng.ktools.model.seal.RepeatTypeCount
import com.morningzeng.ktools.model.seal.TagTypeCount
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.model.seal.HolidayDistanceCache
import com.morningzeng.ktools.utils.calendar.ChineseFestival
import com.morningzeng.ktools.utils.calendar.SolarTermCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
    @param:ApplicationContext private val context: Context,
    private val holidayDAO: HolidayDAO,
    private val relationDAO: HolidayTagRelationDAO,
    private val tagDAO: TagDAO,
    private val dataStore: DataStore<Preferences>,
    private val calendarService: CalendarService
) {

    // ==================== 基础数据访问 ====================

    /**
     * 获取所有节假日（数据库）
     */
    fun getAllHolidays(): Flow<List<Holiday>> = holidayDAO.getAll()

    /**
     * 获取所有节假日（包含虚拟节假日）
     * 组合数据库节假日 + 虚拟节假日（节气、中国节日），并按距离排序
     */
    fun getHolidaysWithVirtual(): Flow<HolidayDistanceCache> {
        val prefsFlow: Flow<Pair<Boolean, Boolean>> = dataStore.data
            .map { prefs: Preferences ->
                (prefs[Constants.Settings.showSolarTermsKey] ?: false) to
                        (prefs[Constants.Settings.showChineseFestivalsKey] ?: false)
            }
            .distinctUntilChanged()
            .catch { emit(false to false) }

        return combine(
            holidayDAO.getAll(),
            prefsFlow
        ) { holidays: List<Holiday>, pair: Pair<Boolean, Boolean> ->
            val (showSolarTerms, showChineseFestivals) = pair

            val allHolidays = holidays.toMutableList()

            if (showSolarTerms) {
                allHolidays.addAll(buildSolarTermHolidays())
            }
            if (showChineseFestivals) {
                allHolidays.addAll(buildChineseFestivalHolidays())
            }

            val distanceMap = mutableMapOf<Long, Int>()
            val sorted = allHolidays.sortedBy { holiday ->
                val distance = try {
                    calendarService.calculateDistance(
                        holiday.year,
                        holiday.month,
                        holiday.day,
                        holiday.calendarType
                    )
                } catch (e: Exception) {
                    Int.MAX_VALUE
                }
                distanceMap[holiday.id] = distance
                distance
            }
            HolidayDistanceCache(sorted, distanceMap)
        }
    }

    /**
     * 获取单个节假日
     */
    suspend fun getHoliday(id: Long): Holiday? = holidayDAO.get(id)

    /**
     * 批量获取节假日
     */
    suspend fun getHolidaysByIds(ids: List<Long>): List<Holiday> {
        if (ids.isEmpty()) return emptyList()
        return holidayDAO.getAllByIds(ids)
    }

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
     * 获取所有节假日（同步，一次性）
     */
    suspend fun getAllSync(): List<Holiday> = holidayDAO.getAllSync()

    /**
     * 根据 syncId 获取节假日
     */
    suspend fun getBySyncId(syncId: String): Holiday? = holidayDAO.getBySyncId(syncId)

    /**
     * 统计节假日总数
     */
    suspend fun count(): Int = holidayDAO.count()

    /**
     * 删除所有节假日
     */
    suspend fun deleteAll() = holidayDAO.deleteAll()

    /**
     * 插入节假日并返回数据库实体（含生成 ID）
     */
    suspend fun insertHolidayReturning(holiday: Holiday): Holiday? {
        holidayDAO.insert(holiday.copy(id = 0))
        return holidayDAO.getBySyncId(holiday.syncId)
    }

    /**
     * 同步合并节假日数据
     */
    suspend fun syncMerge(incoming: List<Holiday>) = holidayDAO.syncMerge(incoming)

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

        if (commonHolidayIds.isEmpty()) return emptyList()
        return holidayDAO.getAllByIds(commonHolidayIds.toList())
    }

    // ==================== 报表数据 ====================

    /**
     * 获取全量报表数据
     */
    suspend fun getReportData(): HolidayReportData {
        val totalCount = holidayDAO.count()
        val monthDistribution = holidayDAO.countByMonth()
        val calendarTypeDistribution = holidayDAO.countByCalendarType()
        val repeatTypeDistribution = holidayDAO.countByRepeatType()
        val emotionSpectrum = relationDAO.countByTagType()
        val tagCount = tagDAO.count()

        // 全年时间线：获取所有有日期的节假日，计算距今距离
        val holidaysWithDate = holidayDAO.getAllWithDate()
        val yearlyTimeline = buildYearlyTimeline(holidaysWithDate)

        return HolidayReportData(
            totalCount = totalCount,
            tagCount = tagCount,
            monthDistribution = monthDistribution,
            calendarTypeDistribution = calendarTypeDistribution,
            repeatTypeDistribution = repeatTypeDistribution,
            emotionSpectrum = emotionSpectrum,
            yearlyTimeline = yearlyTimeline,
        )
    }

    /**
     * 按标签筛选获取报表数据
     */
    suspend fun getReportDataByTagIds(tagIds: Set<Long>): HolidayReportData {
        if (tagIds.isEmpty()) return getReportData()

        // 获取筛选后的节假日 ID
        val holidayIdSets = tagIds.map { tagId ->
            relationDAO.getHolidayIdsByTagId(tagId).toSet()
        }
        val filteredHolidayIds = holidayIdSets.reduce { acc, set -> acc.intersect(set) }

        val filteredHolidays = holidayDAO.getAllSync().filter { it.id in filteredHolidayIds }

        val totalCount = filteredHolidays.size
        val monthDistribution = filteredHolidays
            .filter { it.month != null }
            .groupBy { it.month!! }
            .map { (month, list) -> MonthCount(month, list.size) }
            .sortedBy { it.month }
        val calendarTypeDistribution = filteredHolidays
            .groupBy { it.calendarType }
            .map { (type, list) -> CalendarTypeCount(type, list.size) }
        val repeatTypeDistribution = filteredHolidays
            .groupBy { it.repeatType }
            .map { (type, list) -> RepeatTypeCount(type, list.size) }

        // 情绪光谱：统计筛选后节假日关联的标签类型
        val allRelations = relationDAO.getAllSync()
        val filteredRelations = allRelations.filter { it.holidayId in filteredHolidayIds }
        val tagIdsInFilter = filteredRelations.map { it.tagId }.distinct()
        val tagCount = tagIdsInFilter.size

        val emotionSpectrum = filteredRelations
            .groupBy { it.tagId }
            .flatMap { (tagId, _) ->
                val tag = tagDAO.get(tagId)
                if (tag != null) listOf(tag.type) else emptyList()
            }
            .groupBy { it }
            .map { (type, list) -> TagTypeCount(type, list.size) }

        // 全年时间线
        val yearlyTimeline = buildYearlyTimeline(filteredHolidays)

        return HolidayReportData(
            totalCount = totalCount,
            tagCount = tagCount,
            monthDistribution = monthDistribution,
            calendarTypeDistribution = calendarTypeDistribution,
            repeatTypeDistribution = repeatTypeDistribution,
            emotionSpectrum = emotionSpectrum,
            yearlyTimeline = yearlyTimeline,
        )
    }

    // ==================== 标签辅助方法 ====================

    /**
     * 构建全年时间线（通用逻辑）
     *
     * 使用批量查询避免 N+1 问题：先一次性加载所有节假日的关系和标签，再逐个映射。
     */
    private suspend fun buildYearlyTimeline(holidays: List<Holiday>): List<HolidayDistance> {
        val validHolidays = holidays.filter { it.month != null && it.day != null }
        if (validHolidays.isEmpty()) return emptyList()

        // 批量加载标签关系（2 次查询，替换 N 次单独查询）
        val holidayIds = validHolidays.map { it.id }
        val allRelations = relationDAO.getRelationsByHolidayIds(holidayIds)
        val allTagIds = allRelations.map { it.tagId }.distinct()
        val tagMap = if (allTagIds.isNotEmpty()) {
            tagDAO.getAllByIds(allTagIds).associateBy { it.id }
        } else {
            emptyMap()
        }
        val holidayTagsMap: Map<Long, List<HolidayTag>> = allRelations
            .groupBy({ it.holidayId }, { tagMap[it.tagId] })
            .mapValues { (_, tags) -> tags.filterNotNull() }

        return validHolidays.map { holiday ->
            val distance = try {
                calendarService.calculateDistance(
                    holiday.year, holiday.month, holiday.day,
                    holiday.calendarType, holiday.repeatType,
                    holiday.repeatInterval, holiday.dayOfWeek,
                    holiday.repeatCount
                )
            } catch (e: Exception) {
                -1
            }
            val tags = holidayTagsMap[holiday.id] ?: emptyList()
            val dateLine = try {
                calendarService.toDateString(
                    holiday.year, holiday.month, holiday.day,
                    holiday.calendarType
                )
            } catch (e: Exception) {
                "${holiday.year}/${holiday.month}/${holiday.day}"
            }
            HolidayDistance(holiday, tags, distance, dateLine)
        }.sortedBy { it.distance }
    }

    // ==================== 虚拟节假日构建 ====================

    /**
     * 构建24节气虚拟节假日列表
     */
    fun buildSolarTermHolidays(): List<Holiday> {
        val today = LocalDate.now()
        return SolarTermCalculator.getAllNextOccurrences(today).map { termDate ->
            Holiday(
                id = -(termDate.term.ordinal.toLong() + Constants.VirtualHolidayIds.SOLAR_TERM_ID_OFFSET),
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
    fun buildChineseFestivalHolidays(): List<Holiday> {
        val today = LocalDate.now()
        return ChineseFestival.getAllNextOccurrences(today).map { festivalDate ->
            Holiday(
                id = -(festivalDate.festival.ordinal.toLong() + Constants.VirtualHolidayIds.FESTIVAL_ID_OFFSET),
                title = context.getString(festivalDate.festival.nameResId),
                year = null,
                month = festivalDate.date.monthValue,
                day = festivalDate.date.dayOfMonth,
                calendarType = CalendarType.SOLAR
            )
        }
    }
}
