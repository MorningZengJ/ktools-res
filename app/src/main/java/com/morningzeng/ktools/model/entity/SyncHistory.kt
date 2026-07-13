package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncDirection

/**
 * 同步历史记录实体
 *
 * 记录每次设备间同步的摘要信息。
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@Entity(
    tableName = "sync_history",
    indices = [Index(value = ["timestamp"])]
)
data class SyncHistory(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "remote_device_name")
    val remoteDeviceName: String,

    @ColumnInfo(name = "direction")
    val direction: SyncDirection,

    @ColumnInfo(name = "merge_mode")
    val mergeMode: MergeMode,

    @ColumnInfo(name = "holidays_added")
    val holidaysAdded: Int = 0,

    @ColumnInfo(name = "holidays_updated")
    val holidaysUpdated: Int = 0,

    @ColumnInfo(name = "holidays_skipped")
    val holidaysSkipped: Int = 0,

    @ColumnInfo(name = "holidays_deleted")
    val holidaysDeleted: Int = 0,

    @ColumnInfo(name = "tags_created")
    val tagsCreated: Int = 0,

    @ColumnInfo(name = "tags_linked")
    val tagsLinked: Int = 0,

    @ColumnInfo(name = "config_updated")
    val configUpdated: Boolean = false
)
