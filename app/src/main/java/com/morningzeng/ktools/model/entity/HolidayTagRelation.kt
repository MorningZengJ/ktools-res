package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.squareup.moshi.JsonClass

/**
 * 节假日-标签关联表（多对多中间表）
 *
 * 建立节假日与标签的多对多关系。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Entity(
    tableName = "holiday_tag_relation",
    primaryKeys = ["holiday_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = Holiday::class,
            parentColumns = ["id"],
            childColumns = ["holiday_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HolidayTag::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["holiday_id"]),
        Index(value = ["tag_id"])
    ]
)
@JsonClass(generateAdapter = true)
data class HolidayTagRelation(
    @ColumnInfo(name = "holiday_id")
    val holidayId: Long,

    @ColumnInfo(name = "tag_id")
    val tagId: Long
)
