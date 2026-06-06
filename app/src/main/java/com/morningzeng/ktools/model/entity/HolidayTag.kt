package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.TagCategory
import com.morningzeng.ktools.enums.TagType
import com.squareup.moshi.JsonClass

/**
 * 节假日标签实体
 *
 * 用于对节假日进行分类标记，支持多对多关系。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Entity(tableName = "holiday_tag")
@JsonClass(generateAdapter = true)
data class HolidayTag(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "type")
    val type: TagType = TagType.JOYFUL,

    @ColumnInfo(name = "category")
    val category: TagCategory = TagCategory.FESTIVAL,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
