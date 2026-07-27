package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

/**
 * 签到站点配置实体。
 *
 * 每个站点对应一个签到服务的 URL 和元信息，支持多站点扩展。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Entity(
    tableName = "checkin_site",
    indices = [
        Index(value = ["sort_order"], name = "idx_checkin_site_sort_order"),
        Index(value = ["base_url"], name = "idx_checkin_site_base_url")
    ]
)
@JsonClass(generateAdapter = true)
data class CheckinSite(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "base_url")
    val baseUrl: String,

    @ColumnInfo(name = "description")
    val description: String = "",

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,

    @ColumnInfo(name = "enabled")
    val enabled: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = 0L,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L,
)
