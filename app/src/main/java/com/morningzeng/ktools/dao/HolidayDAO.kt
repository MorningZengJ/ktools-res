package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.seal.CalendarTypeCount
import com.morningzeng.ktools.model.seal.MonthCount
import com.morningzeng.ktools.model.seal.RepeatTypeCount
import kotlinx.coroutines.flow.Flow

/**
 * 节假日数据访问对象
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
@Dao
interface HolidayDAO {
    @Query("SELECT * FROM holiday")
    fun getAll(): Flow<List<Holiday>>

    @Query("SELECT * FROM holiday")
    suspend fun getAllSync(): List<Holiday>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(holiday: Holiday)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(holidays: List<Holiday>)

    @Update
    suspend fun update(holiday: Holiday)

    @Delete
    suspend fun delete(holiday: Holiday)

    @Query("DELETE FROM holiday")
    suspend fun deleteAll()

    @Query("DELETE FROM holiday WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM holiday WHERE id = :id")
    suspend fun get(id: Long): Holiday?

    @Query("SELECT * FROM holiday WHERE id IN (:ids)")
    suspend fun getAllByIds(ids: List<Long>): List<Holiday>

    @Query("SELECT * FROM holiday WHERE title LIKE '%' || :keyword || '%'")
    fun searchByTitle(keyword: String): Flow<List<Holiday>>

    @Query("SELECT COUNT(*) FROM holiday")
    suspend fun count(): Int

    /**
     * 根据 syncId 查询记录
     */
    @Query("SELECT * FROM holiday WHERE sync_id = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): Holiday?

    @Query("SELECT * FROM holiday WHERE sync_id IN (:syncIds)")
    suspend fun getBySyncIds(syncIds: List<String>): List<Holiday>

    /**
     * 查询缺少 syncId 的记录（用于迁移后填充）
     */
    @Query("SELECT * FROM holiday WHERE sync_id = '' OR sync_id IS NULL")
    suspend fun getWithoutSyncId(): List<Holiday>

    /**
     * 批量导入数据（事务）
     * 先清空现有数据，再插入新数据
     */
    @Transaction
    suspend fun importAll(holidays: List<Holiday>) {
        deleteAll()
        insertAll(holidays)
    }

    /**
     * 同步合并：根据 syncId 做增量 upsert
     *
     * - 远端记录本地不存在 → 插入（id=0 自增）
     * - 远端记录本地存在且 updatedAt 更新 → 覆盖（保留本地 id）
     * - 远端记录本地存在但 updatedAt 更旧 → 跳过
     *
     * 使用批量查询避免 N+1 问题。
     */
    @Transaction
    suspend fun syncMerge(incoming: List<Holiday>) {
        val existingMap = getBySyncIds(incoming.map { it.syncId }).associateBy { it.syncId }
        for (item in incoming) {
            val existing = existingMap[item.syncId]
            when {
                existing == null -> insert(item.copy(id = 0))
                item.updatedAt > existing.updatedAt -> update(item.copy(id = existing.id))
            }
        }
    }

    // ==================== 报表查询 ====================

    /**
     * 按月份分组计数（仅含 month 不为 null 的记录）
     */
    @Query("SELECT month, COUNT(*) as count FROM holiday WHERE month IS NOT NULL GROUP BY month ORDER BY month")
    suspend fun countByMonth(): List<MonthCount>

    /**
     * 按日历类型分组计数
     */
    @Query("SELECT calendar_type as calendarType, COUNT(*) as count FROM holiday GROUP BY calendar_type")
    suspend fun countByCalendarType(): List<CalendarTypeCount>

    /**
     * 按重复类型分组计数
     */
    @Query("SELECT repeat_type as repeatType, COUNT(*) as count FROM holiday GROUP BY repeat_type")
    suspend fun countByRepeatType(): List<RepeatTypeCount>

    /**
     * 获取所有有日期信息的节假日（用于全年时间线）
     */
    @Query("SELECT * FROM holiday WHERE month IS NOT NULL AND day IS NOT NULL")
    suspend fun getAllWithDate(): List<Holiday>
}
