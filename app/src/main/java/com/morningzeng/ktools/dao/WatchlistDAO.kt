package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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
}
