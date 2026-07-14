package com.morningzeng.ktools.model.entity

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.TagType
import com.squareup.moshi.JsonClass

/**
 * 节假日标签实体
 *
 * 用于对节假日进行分类标记，支持多对多关系。
 *
 * @param color 自定义颜色（ARGB Long），null 时使用 [TagType.colorSeed] 默认颜色。
 * @param effectiveColor 最终生效的颜色：优先使用 [color]，fallback 到 [TagType.colorSeed]。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Immutable
@Entity(
    tableName = "holiday_tag",
    indices = [
        Index(value = ["name"], name = "idx_holiday_tag_name")
    ]
)
@JsonClass(generateAdapter = true)
data class HolidayTag(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "type")
    val type: TagType = TagType.JOYFUL,

    @ColumnInfo(name = "color")
    val color: Long? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
) {
    /** 最终生效的颜色：自定义颜色优先，否则使用 TagType 默认颜色 */
    val effectiveColor: Long
        get() = color ?: type.colorSeed
}
