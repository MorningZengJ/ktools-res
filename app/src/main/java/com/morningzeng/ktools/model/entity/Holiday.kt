package com.morningzeng.ktools.model.entity

import android.os.Parcel
import android.os.Parcelable
import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.squareup.moshi.JsonClass
import java.util.UUID

/**
 * 节假日/事件实体
 *
 * 纯数据模型，不包含业务逻辑。业务逻辑由 CalendarService 处理。
 * 标签关联通过 HolidayTagRelation 中间表管理。
 *
 * @author Morning Zeng
 * @since 2025-02-11
 */
@Immutable
@Entity(
    tableName = "holiday",
    indices = [
        Index(value = ["sync_id"], name = "idx_holiday_sync_id"),
        Index(value = ["month"], name = "idx_holiday_month"),
        Index(value = ["day"], name = "idx_holiday_day"),
        Index(value = ["calendar_type"], name = "idx_holiday_calendar_type"),
        Index(value = ["repeat_type"], name = "idx_holiday_repeat_type"),
        Index(value = ["month", "day"], name = "idx_holiday_month_day")
    ]
)
@JsonClass(generateAdapter = true)
data class Holiday(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    @ColumnInfo(name = "title") val title: String = "",
    @ColumnInfo(name = "year") val year: Int? = null,
    @ColumnInfo(name = "month") val month: Int? = null,
    @ColumnInfo(name = "day") val day: Int? = null,
    @ColumnInfo(name = "calendar_type") val calendarType: CalendarType = CalendarType.SOLAR,
    @ColumnInfo(name = "repeat_type") val repeatType: RepeatType = RepeatType.YEARLY,
    @ColumnInfo(name = "repeat_interval") val repeatInterval: Int? = null,
    @ColumnInfo(name = "day_of_week") val dayOfWeek: DayOfWeek? = null,
    @ColumnInfo(name = "repeat_count") val repeatCount: Int? = null,
    @ColumnInfo(name = "sync_id") val syncId: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readLong(),
        title = parcel.readString().toString(),
        year = parcel.readValue(Int::class.java.classLoader) as? Int,
        month = parcel.readValue(Int::class.java.classLoader) as? Int,
        day = parcel.readValue(Int::class.java.classLoader) as? Int,
        calendarType = CalendarType.valueOf(parcel.readString().toString()),
        repeatType = RepeatType.valueOf(parcel.readString().toString()),
        repeatInterval = parcel.readValue(Int::class.java.classLoader) as? Int,
        dayOfWeek = parcel.readString()?.let { DayOfWeek.valueOf(it) },
        repeatCount = parcel.readValue(Int::class.java.classLoader) as? Int,
        syncId = parcel.readString().toString(),
        updatedAt = parcel.readLong()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeLong(id)
        parcel.writeString(title)
        parcel.writeValue(year)
        parcel.writeValue(month)
        parcel.writeValue(day)
        parcel.writeString(calendarType.name)
        parcel.writeString(repeatType.name)
        parcel.writeValue(repeatInterval)
        parcel.writeString(dayOfWeek?.name)
        parcel.writeValue(repeatCount)
        parcel.writeString(syncId)
        parcel.writeLong(updatedAt)
    }

    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<Holiday> {
        override fun createFromParcel(parcel: Parcel): Holiday {
            return Holiday(parcel)
        }

        override fun newArray(size: Int): Array<Holiday?> {
            return arrayOfNulls(size)
        }

        /**
         * 创建新的 Holiday（自动生成 syncId 和 updatedAt）
         */
        fun new(
            title: String,
            year: Int?,
            month: Int?,
            day: Int?,
            calendarType: CalendarType,
            repeatType: RepeatType = RepeatType.YEARLY,
            repeatInterval: Int? = null,
            dayOfWeek: DayOfWeek? = null,
            repeatCount: Int? = null
        ): Holiday = Holiday(
            syncId = UUID.randomUUID().toString(),
            updatedAt = System.currentTimeMillis(),
            title = title,
            year = year,
            month = month,
            day = day,
            calendarType = calendarType,
            repeatType = repeatType,
            repeatInterval = repeatInterval,
            dayOfWeek = dayOfWeek,
            repeatCount = repeatCount
        )
    }
}
