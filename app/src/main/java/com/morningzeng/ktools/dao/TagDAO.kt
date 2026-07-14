package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.morningzeng.ktools.model.entity.HolidayTag
import kotlinx.coroutines.flow.Flow

/**
 * 标签数据访问对象
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Dao
interface TagDAO {

    @Query("SELECT * FROM holiday_tag ORDER BY name ASC")
    fun getAll(): Flow<List<HolidayTag>>

    @Query("SELECT * FROM holiday_tag ORDER BY name ASC")
    suspend fun getAllSync(): List<HolidayTag>

    @Query("SELECT * FROM holiday_tag WHERE id = :id")
    suspend fun get(id: Long): HolidayTag?

    @Query("SELECT * FROM holiday_tag WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): HolidayTag?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: HolidayTag): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<HolidayTag>)

    @Update
    suspend fun update(tag: HolidayTag)

    @Delete
    suspend fun delete(tag: HolidayTag)

    @Query("DELETE FROM holiday_tag WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM holiday_tag WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM holiday_tag WHERE id IN (:ids)")
    suspend fun getAllByIds(ids: List<Long>): List<HolidayTag>

    @Query("SELECT * FROM holiday_tag WHERE name IN (:names)")
    suspend fun getByNames(names: List<String>): List<HolidayTag>

    @Query("SELECT COUNT(*) FROM holiday_tag")
    suspend fun count(): Int

    /** 删除没有被任何节假日关联的标签（孤儿标签） */
    @Query("DELETE FROM holiday_tag WHERE id NOT IN (SELECT DISTINCT tag_id FROM holiday_tag_relation)")
    suspend fun deleteUnused(): Int
}
