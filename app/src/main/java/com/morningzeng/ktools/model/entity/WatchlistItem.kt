package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchStatus

@Entity(
    tableName = "watchlist_item",
    indices = [
        Index(value = ["tmdb_id", "media_type"], name = "idx_watchlist_tmdb", unique = true),
        Index(value = ["watch_status"], name = "idx_watchlist_watch_status"),
        Index(value = ["created_at"], name = "idx_watchlist_created")
    ]
)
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
)
