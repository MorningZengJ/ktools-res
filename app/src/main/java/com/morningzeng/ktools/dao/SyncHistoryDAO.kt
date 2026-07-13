package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.morningzeng.ktools.model.entity.SyncHistory
import kotlinx.coroutines.flow.Flow

/**
 * 同步历史数据访问对象
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@Dao
interface SyncHistoryDAO {

    /** 获取全部同步历史（按时间倒序） */
    @Query("SELECT * FROM sync_history ORDER BY timestamp DESC")
    fun getAll(): Flow<List<SyncHistory>>

    /** 获取最近 N 条同步历史 */
    @Query("SELECT * FROM sync_history ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<SyncHistory>

    /** 插入一条同步记录 */
    @Insert
    suspend fun insert(history: SyncHistory)

    /** 删除指定时间之前的记录 */
    @Query("DELETE FROM sync_history WHERE timestamp < :before")
    suspend fun deleteOlderThan(before: Long): Int
}
