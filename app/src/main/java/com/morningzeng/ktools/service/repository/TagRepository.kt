package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 标签 Repository
 *
 * 封装标签相关的数据访问逻辑。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Singleton
class TagRepository @Inject constructor(
    private val tagDAO: TagDAO,
    private val relationDAO: HolidayTagRelationDAO
) {

    /**
     * 获取所有标签（Flow）
     */
    fun getAllTags(): Flow<List<HolidayTag>> = tagDAO.getAll()

    /**
     * 获取所有标签（同步）
     */
    suspend fun getAllTagsSync(): List<HolidayTag> = tagDAO.getAllSync()

    /**
     * 获取单个标签
     */
    suspend fun getTag(id: Long): HolidayTag? = tagDAO.get(id)

    /**
     * 根据名称获取标签
     */
    suspend fun getTagByName(name: String): HolidayTag? = tagDAO.getByName(name)

    /**
     * 批量根据名称获取标签
     */
    suspend fun getTagsByNames(names: List<String>): List<HolidayTag> {
        if (names.isEmpty()) return emptyList()
        return tagDAO.getByNames(names)
    }

    /**
     * 创建标签（如果已存在则返回已有标签）
     *
     * @param color 自定义颜色（ARGB Long），null 使用 TagType 默认颜色
     */
    suspend fun createTag(name: String, type: TagType, color: Long? = null): HolidayTag {
        val trimmedName = name.trim()
        require(trimmedName.isNotBlank()) { "Tag name cannot be blank" }
        val existing = tagDAO.getByName(trimmedName)
        if (existing != null) return existing

        val tag = HolidayTag(name = trimmedName, type = type, color = color)
        val id = tagDAO.insert(tag)
        return tag.copy(id = id)
    }

    /**
     * 更新标签
     */
    suspend fun updateTag(tag: HolidayTag) {
        tagDAO.update(tag.copy(updatedAt = System.currentTimeMillis()))
    }

    /**
     * 删除标签
     */
    suspend fun deleteTag(tag: HolidayTag) {
        tagDAO.delete(tag)
    }

    /**
     * 批量删除标签
     */
    suspend fun deleteTagsByIds(ids: List<Long>) {
        tagDAO.deleteByIds(ids)
    }

    /**
     * 获取指定标签关联的节假日数量
     */
    suspend fun getHolidayCountForTag(tagId: Long): Int {
        return relationDAO.countHolidaysByTagId(tagId)
    }

    /**
     * 批量获取节假日-标签关联关系
     */
    suspend fun getRelationsByHolidayIds(holidayIds: List<Long>): List<HolidayTagRelation> {
        if (holidayIds.isEmpty()) return emptyList()
        return relationDAO.getRelationsByHolidayIds(holidayIds)
    }

    /**
     * 获取指定节假日的标签列表
     */
    suspend fun getTagsForHoliday(holidayId: Long): List<HolidayTag> {
        val tagIds = relationDAO.getTagIdsByHolidayId(holidayId)
        if (tagIds.isEmpty()) return emptyList()
        return tagDAO.getAllByIds(tagIds)
    }

    /**
     * 获取指定节假日的标签 ID 列表
     */
    suspend fun getTagIdsForHoliday(holidayId: Long): List<Long> {
        return relationDAO.getTagIdsByHolidayId(holidayId)
    }

    /**
     * 设置节假日的标签（替换所有）
     */
    suspend fun setTagsForHoliday(holidayId: Long, tagIds: List<Long>) {
        relationDAO.replaceTagsForHoliday(holidayId, tagIds)
    }

    /**
     * 获取指定标签关联的节假日 ID 列表
     */
    suspend fun getHolidayIdsForTag(tagId: Long): List<Long> {
        return relationDAO.getHolidayIdsByTagId(tagId)
    }

    /**
     * 批量获取标签（通过 ID 列表）
     */
    suspend fun getTagsByIds(ids: List<Long>): List<HolidayTag> {
        if (ids.isEmpty()) return emptyList()
        return tagDAO.getAllByIds(ids)
    }

    /**
     * 检查标签名称是否已存在
     */
    suspend fun isTagNameExists(name: String, excludeId: Long? = null): Boolean {
        val existing = tagDAO.getByName(name.trim())
        return existing != null && existing.id != excludeId
    }

    /**
     * 批量为节假日添加标签
     */
    suspend fun addTagToHolidays(holidayIds: List<Long>, tagId: Long) {
        relationDAO.addTagToHolidays(holidayIds, tagId)
    }

    /**
     * 批量从节假日移除标签
     */
    suspend fun removeTagFromHolidays(holidayIds: List<Long>, tagId: Long) {
        relationDAO.removeTagFromHolidays(holidayIds, tagId)
    }

    /**
     * 获取所有标签及其关联的节假日数量
     */
    /**
     * 直接插入标签（不进行创建校验），返回插入行 ID
     */
    suspend fun insertTagDirect(tag: HolidayTag): Long = tagDAO.insert(tag)

    /**
     * 获取所有标签关联关系（同步）
     */
    suspend fun getAllRelationsSync(): List<HolidayTagRelation> = relationDAO.getAllSync()

    /**
     * 检查标签关联是否存在
     */
    suspend fun relationExists(holidayId: Long, tagId: Long): Boolean =
        relationDAO.exists(holidayId, tagId)

    /**
     * 批量查询已存在的关联关系对
     */
    suspend fun getExistingPairs(holidayIds: List<Long>, tagIds: List<Long>): List<HolidayTagRelation> {
        if (holidayIds.isEmpty() || tagIds.isEmpty()) return emptyList()
        return relationDAO.getExistingPairs(holidayIds, tagIds)
    }

    /**
     * 插入单个标签关联
     */
    suspend fun insertRelation(relation: HolidayTagRelation) = relationDAO.insert(relation)

    /**
     * 批量插入标签关联
     */
    suspend fun insertAllRelations(relations: List<HolidayTagRelation>) =
        relationDAO.insertAll(relations)

    /**
     * 删除所有标签关联
     */
    suspend fun deleteAllRelations() = relationDAO.deleteAll()

    /**
     * 删除没有被关联的标签
     */
    suspend fun deleteUnused(): Int = tagDAO.deleteUnused()

    /**
     * 获取所有标签及其关联的节假日数量
     */
    suspend fun getTagsWithHolidayCount(): List<Pair<HolidayTag, Int>> {
        val tags = tagDAO.getAllSync()
        return tags.map { tag ->
            val count = relationDAO.countHolidaysByTagId(tag.id)
            tag to count
        }
    }
}
