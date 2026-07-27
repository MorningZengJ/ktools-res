package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.model.entity.WatchlistItem
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDAO {
    @Query("SELECT * FROM watchlist_item ORDER BY created_at DESC")
    fun getAll(): Flow<List<WatchlistItem>>

    @Query("SELECT * FROM watchlist_item WHERE watch_status = :status ORDER BY created_at DESC")
    fun getByWatchStatus(status: String): Flow<List<WatchlistItem>>

    @Query("SELECT * FROM watchlist_item WHERE tmdb_id = :tmdbId AND media_type = :mediaType LIMIT 1")
    suspend fun getByTmdbId(tmdbId: Int, mediaType: MediaType): WatchlistItem?

    @Query("SELECT * FROM watchlist_item WHERE tmdb_id = :tmdbId AND media_type = :mediaType LIMIT 1")
    fun getByTmdbIdAsFlow(tmdbId: Int, mediaType: MediaType): Flow<WatchlistItem?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WatchlistItem)

    @Update
    suspend fun update(item: WatchlistItem)

    @Delete
    suspend fun delete(item: WatchlistItem)

    @Query("DELETE FROM watchlist_item WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM watchlist_item WHERE tmdb_id = :tmdbId AND media_type = :mediaType")
    suspend fun countByTmdbId(tmdbId: Int, mediaType: MediaType): Int

    @Query("SELECT COUNT(*) FROM watchlist_item")
    suspend fun count(): Int

    // ──────────── Sync ────────────

    /** 获取所有记录用于同步/导出 */
    @Query("SELECT * FROM watchlist_item ORDER BY created_at ASC")
    suspend fun getAllSync(): List<WatchlistItem>

    /** 批量删除所有记录 */
    @Query("DELETE FROM watchlist_item")
    suspend fun deleteAll()

    /** 按 tmdbId + mediaType 查找（合并键） */
    @Query("SELECT * FROM watchlist_item WHERE tmdb_id = :tmdbId AND media_type = :mediaType LIMIT 1")
    suspend fun getByTmdbIdAndMediaType(tmdbId: Int, mediaType: MediaType): WatchlistItem?

    /** 获取缺少 syncId 的记录（初始化用） */
    @Query("SELECT * FROM watchlist_item WHERE sync_id = ''")
    suspend fun getWithoutSyncId(): List<WatchlistItem>

    /**
     * 事务增量合并 —— 按 (tmdbId, mediaType) 配对，syncUpdatedAt 最后写入胜。
     * 传入的 items 的 id 会被置为 0 以避免主键冲突，合并后由 Room 自动分配新 ID。
     */
    @Transaction
    suspend fun syncMerge(items: List<WatchlistItem>) {
        for (item in items) {
            val existing = getByTmdbIdAndMediaType(item.tmdbId, item.mediaType)
            if (existing != null) {
                // 仅当远程数据更新时才覆盖
                if (item.syncUpdatedAt > existing.syncUpdatedAt) {
                    update(item.copy(id = existing.id))
                }
            } else {
                insert(item.copy(id = 0))
            }
        }
    }
}
