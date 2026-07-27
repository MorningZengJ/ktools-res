package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchStatus
import com.squareup.moshi.JsonClass
import java.util.UUID

/**
 * 影视清单实体
 *
 * 用于持久化 TMDB 影视想看清单，支持五态观看状态标记。
 * syncId 与 syncUpdatedAt 用于跨设备同步和导入导出时的增量合并。
 *
 * @author Morning Zeng
 * @since 2026-02-21
 */
@Entity(
    tableName = "watchlist_item",
    indices = [
        Index(value = ["tmdb_id", "media_type"], name = "idx_watchlist_tmdb", unique = true),
        Index(value = ["watch_status"], name = "idx_watchlist_watch_status"),
        Index(value = ["created_at"], name = "idx_watchlist_created"),
        Index(value = ["sync_id"], name = "idx_watchlist_sync_id")
    ]
)
@JsonClass(generateAdapter = true)
data class WatchlistItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "tmdb_id") val tmdbId: Int,
    @ColumnInfo(name = "media_type") val mediaType: MediaType,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "original_title") val originalTitle: String? = null,
    @ColumnInfo(name = "poster_path") val posterPath: String? = null,
    @ColumnInfo(name = "release_date") val releaseDate: String? = null,
    @ColumnInfo(name = "overview") val overview: String? = null,
    @ColumnInfo(name = "vote_average") val voteAverage: Float? = null,
    @ColumnInfo(name = "watch_status") val watchStatus: WatchStatus = WatchStatus.WANT_TO_WATCH,
    @ColumnInfo(name = "user_notes") val userNotes: String? = null,
    @ColumnInfo(name = "user_rating") val userRating: Float? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "sync_id") val syncId: String = "",
    @ColumnInfo(name = "sync_updated_at") val syncUpdatedAt: Long = 0L,
) {
    companion object {
        /**
         * 创建新的 WatchlistItem（自动生成 syncId 和 syncUpdatedAt）
         */
        fun new(
            tmdbId: Int,
            mediaType: MediaType,
            title: String,
            originalTitle: String? = null,
            posterPath: String? = null,
            releaseDate: String? = null,
            overview: String? = null,
            voteAverage: Float? = null,
            watchStatus: WatchStatus = WatchStatus.WANT_TO_WATCH,
            userNotes: String? = null,
            userRating: Float? = null,
        ): WatchlistItem = WatchlistItem(
            tmdbId = tmdbId,
            mediaType = mediaType,
            title = title,
            originalTitle = originalTitle,
            posterPath = posterPath,
            releaseDate = releaseDate,
            overview = overview,
            voteAverage = voteAverage,
            watchStatus = watchStatus,
            userNotes = userNotes,
            userRating = userRating,
            syncId = UUID.randomUUID().toString(),
            syncUpdatedAt = System.currentTimeMillis(),
        )
    }
}
