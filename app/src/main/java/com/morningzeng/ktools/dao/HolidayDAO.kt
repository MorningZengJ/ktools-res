package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.morningzeng.ktools.model.entity.Holiday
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

    @Query("SELECT * FROM holiday WHERE title LIKE '%' || :keyword || '%'")
    fun searchByTitle(keyword: String): Flow<List<Holiday>>

    @Query("SELECT COUNT(*) FROM holiday")
    suspend fun count(): Int

    /**
     * 根据 syncId 查询记录
     */
    @Query("SELECT * FROM holiday WHERE sync_id = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): Holiday?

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
     */
    @Transaction
    suspend fun syncMerge(incoming: List<Holiday>) {
        for (item in incoming) {
            val existing = getBySyncId(item.syncId)
            when {
                existing == null -> insert(item.copy(id = 0))
                item.updatedAt > existing.updatedAt -> update(item.copy(id = existing.id))
            }
        }
    }
}
