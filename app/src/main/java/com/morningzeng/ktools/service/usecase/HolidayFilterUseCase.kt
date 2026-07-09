package com.morningzeng.ktools.service.usecase

import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 节假日筛选业务逻辑 UseCase
 *
 * 封装节假日的筛选、搜索和过滤逻辑，从 ViewModel 中解耦。
 *
 * @author Morning Zeng
 * @since 2026-06-11
 */
@Singleton
class HolidayFilterUseCase @Inject constructor(
    private val tagRepository: TagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val calendarService: CalendarService
) {
    companion object {
        /** 未关联标签筛选的特殊 ID */
        const val UNTAGGED_FILTER_ID = -1L
    }

    /**
     * 筛选节假日列表
     *
     * @param holidays 所有节假日列表
     * @param searchQuery 搜索关键词
     * @param selectedTagIds 选中的标签 ID 集合
     * @param holidayTagsMap 节假日标签映射
     * @return 筛选后的节假日列表
     */
    fun filterHolidays(
        holidays: List<Holiday>,
        searchQuery: String,
        selectedTagIds: Set<Long>,
        holidayTagsMap: Map<Long, List<HolidayTag>>,
        distanceCache: Map<Long, Int> = emptyMap()
    ): List<Holiday> {
        return holidays.filter { holiday ->
            val matchesQuery = searchQuery.isBlank() || holiday.title.contains(searchQuery, ignoreCase = true)
            val matchesTags = selectedTagIds.isEmpty() || run {
                val holidayTags = holidayTagsMap[holiday.id] ?: emptyList()
                val holidayTagIds = holidayTags.map { it.id }.toSet()
                if (UNTAGGED_FILTER_ID in selectedTagIds) {
                    holidayTagIds.isEmpty()
                } else {
                    selectedTagIds.any { it in holidayTagIds }
                }
            }
            // 过滤掉循环已用尽的节假日（使用预计算的距离缓存）
            val isNotExhausted = if (holiday.id > 0) {
                (distanceCache[holiday.id] ?: 0) >= 0
            } else true
            matchesQuery && matchesTags && isNotExhausted
        }
    }

    /**
     * 切换标签筛选
     *
     * "未关联标签"与普通标签互斥：选择"未关联标签"时清除其他标签，选择普通标签时清除"未关联标签"。
     *
     * @param currentSelectedIds 当前选中的标签 ID 集合
     * @param tagId 要切换的标签 ID
     * @return 新的选中标签 ID 集合
     */
    fun toggleTag(currentSelectedIds: Set<Long>, tagId: Long): Set<Long> {
        return if (currentSelectedIds.contains(tagId)) {
            currentSelectedIds - tagId
        } else if (tagId == UNTAGGED_FILTER_ID) {
            // 选择"未关联标签"时，清除其他标签
            setOf(UNTAGGED_FILTER_ID)
        } else {
            // 选择普通标签时，移除"未关联标签"
            (currentSelectedIds - UNTAGGED_FILTER_ID) + tagId
        }
    }

    /**
     * 加载节假日标签映射
     *
     * @param holidays 节假日列表
     * @return 节假日标签映射
     */
    suspend fun loadHolidayTagsMap(holidays: List<Holiday>): Map<Long, List<HolidayTag>> {
        val tagsMap = mutableMapOf<Long, List<HolidayTag>>()

        // 预加载虚拟节假日的用户配置标签
        val solarTermTagIds = preferencesRepository.getSolarTermTagIds()
        val chineseFestivalTagIds = preferencesRepository.getChineseFestivalTagIds()
        val solarTermTags = solarTermTagIds.mapNotNull { tagRepository.getTag(it) }
        val chineseFestivalTags = chineseFestivalTagIds.mapNotNull { tagRepository.getTag(it) }

        // 批量加载真实节假日的标签（避免 N+1 查询）
        val realHolidayIds = holidays.filter { it.id > 0 }.map { it.id }
        val relations = tagRepository.getRelationsByHolidayIds(realHolidayIds)
        val allTagIds = relations.map { it.tagId }.distinct()
        val allTags = tagRepository.getTagsByIds(allTagIds)
        val tagsById = allTags.associateBy { it.id }

        val relationsByHoliday = relations.groupBy { it.holidayId }

        for (holiday in holidays) {
            if (holiday.id > 0) {
                val tagIds = relationsByHoliday[holiday.id]?.map { it.tagId } ?: emptyList()
                tagsMap[holiday.id] = tagIds.mapNotNull { tagsById[it] }
            } else {
                // 虚拟节假日：使用用户配置的标签
                val isSolarTerm = Constants.VirtualHolidayIds.isSolarTerm(holiday.id)
                tagsMap[holiday.id] = if (isSolarTerm) solarTermTags else chineseFestivalTags
            }
        }
        return tagsMap
    }

    /**
     * 获取只包含被节假日关联的标签（用于过滤栏）
     *
     * @param allTags 所有标签列表
     * @param holidayTagsMap 节假日标签映射
     * @return 被关联的标签列表
     */
    fun getAssociatedTags(
        allTags: List<HolidayTag>,
        holidayTagsMap: Map<Long, List<HolidayTag>>
    ): List<HolidayTag> {
        val associatedIds = holidayTagsMap.values
            .flatMap { tags -> tags.map { it.id } }
            .toSet()
        return allTags.filter { it.id in associatedIds }
    }

    /**
     * 检查是否存在未关联标签的节假日（仅统计真实节假日）
     *
     * @param holidays 所有节假日列表
     * @param holidayTagsMap 节假日标签映射
     * @return true 表示存在未关联标签的节假日
     */
    fun hasUntaggedHolidays(
        holidays: List<Holiday>,
        holidayTagsMap: Map<Long, List<HolidayTag>>
    ): Boolean {
        return holidays.any { holiday ->
            holiday.id > 0 && (holidayTagsMap[holiday.id]?.isEmpty() != false)
        }
    }
}
