package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.seal.TagTypeCount
import kotlinx.coroutines.flow.Flow

/**
 * 节假日-标签关联表数据访问对象
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Dao
interface HolidayTagRelationDAO {

    /**
     * 获取所有关联关系
     */
    @Query("SELECT * FROM holiday_tag_relation")
    fun getAll(): Flow<List<HolidayTagRelation>>

    /**
     * 获取所有关联关系（同步）
     */
    @Query("SELECT * FROM holiday_tag_relation")
    suspend fun getAllSync(): List<HolidayTagRelation>

    /**
     * 获取指定节假日关联的所有标签 ID
     */
    @Query("SELECT tag_id FROM holiday_tag_relation WHERE holiday_id = :holidayId")
    suspend fun getTagIdsByHolidayId(holidayId: Long): List<Long>

    /**
     * 获取指定标签关联的所有节假日 ID
     */
    @Query("SELECT holiday_id FROM holiday_tag_relation WHERE tag_id = :tagId")
    suspend fun getHolidayIdsByTagId(tagId: Long): List<Long>

    /**
     * 获取指定节假日关联的所有标签 ID（Flow）
     */
    @Query("SELECT tag_id FROM holiday_tag_relation WHERE holiday_id = :holidayId")
    fun getTagIdsByHolidayIdFlow(holidayId: Long): Flow<List<Long>>

    /**
     * 插入关联关系
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(relation: HolidayTagRelation)

    /**
     * 批量插入关联关系
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(relations: List<HolidayTagRelation>)

    /**
     * 删除关联关系
     */
    @Delete
    suspend fun delete(relation: HolidayTagRelation)

    /**
     * 删除指定节假日的所有关联关系
     */
    @Query("DELETE FROM holiday_tag_relation WHERE holiday_id = :holidayId")
    suspend fun deleteByHolidayId(holidayId: Long)

    /**
     * 删除指定标签的所有关联关系
     */
    @Query("DELETE FROM holiday_tag_relation WHERE tag_id = :tagId")
    suspend fun deleteByTagId(tagId: Long)

    /**
     * 删除指定节假日和标签的关联关系
     */
    @Query("DELETE FROM holiday_tag_relation WHERE holiday_id = :holidayId AND tag_id = :tagId")
    suspend fun deleteByHolidayIdAndTagId(holidayId: Long, tagId: Long)

    /**
     * 统计指定标签关联的节假日数量
     */
    @Query("SELECT COUNT(*) FROM holiday_tag_relation WHERE tag_id = :tagId")
    suspend fun countHolidaysByTagId(tagId: Long): Int

    /**
     * 检查关联关系是否存在
     */
    @Query("SELECT EXISTS(SELECT 1 FROM holiday_tag_relation WHERE holiday_id = :holidayId AND tag_id = :tagId)")
    suspend fun exists(holidayId: Long, tagId: Long): Boolean

    /**
     * 替换指定节假日的标签关联（事务）
     *
     * 先删除旧关联，再插入新关联
     */
    @Transaction
    suspend fun replaceTagsForHoliday(holidayId: Long, tagIds: List<Long>) {
        deleteByHolidayId(holidayId)
        if (tagIds.isNotEmpty()) {
            insertAll(tagIds.map { HolidayTagRelation(holidayId, it) })
        }
    }

    /**
     * 为多个节假日批量添加标签
     */
    @Transaction
    suspend fun addTagToHolidays(holidayIds: List<Long>, tagId: Long) {
        insertAll(holidayIds.map { HolidayTagRelation(it, tagId) })
    }

    /**
     * 批量移除指定节假日的某个标签
     */
    @Query("DELETE FROM holiday_tag_relation WHERE holiday_id IN (:holidayIds) AND tag_id = :tagId")
    suspend fun removeTagFromHolidays(holidayIds: List<Long>, tagId: Long)

    /**
     * 删除所有关联关系
     */
    @Query("DELETE FROM holiday_tag_relation")
    suspend fun deleteAll()

    /**
     * 批量获取指定节假日的标签 ID 列表
     *
     * 一次查询返回所有关联关系，避免 N+1 问题
     */
    @Query("SELECT * FROM holiday_tag_relation WHERE holiday_id IN (:holidayIds)")
    suspend fun getRelationsByHolidayIds(holidayIds: List<Long>): List<HolidayTagRelation>

    /**
     * 批量检查关联关系是否存在
     *
     * @return 所有匹配的关联关系
     */
    @Query("SELECT * FROM holiday_tag_relation WHERE holiday_id IN (:holidayIds) AND tag_id IN (:tagIds)")
    suspend fun getExistingPairs(holidayIds: List<Long>, tagIds: List<Long>): List<HolidayTagRelation>

    /**
     * 按标签情绪类型分组统计节假日关联数
     */
    @Query("""
        SELECT ht.type as tagType, COUNT(DISTINCT htr.holiday_id) as count
        FROM holiday_tag_relation htr
        INNER JOIN holiday_tag ht ON ht.id = htr.tag_id
        GROUP BY ht.type
    """)
    suspend fun countByTagType(): List<TagTypeCount>
}
