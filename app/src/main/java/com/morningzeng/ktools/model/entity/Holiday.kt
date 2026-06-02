package com.morningzeng.ktools.model.entity

import android.os.Parcel
import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.squareup.moshi.JsonClass
import java.util.UUID

/**
 * 节假日/事件实体
 *
 * 纯数据模型，不包含业务逻辑。业务逻辑由 CalendarService 处理。
 *
 * @author Morning Zeng
 * @since 2025-02-11
 */
@Entity(tableName = "holiday")
@JsonClass(generateAdapter = true)
data class Holiday(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    @ColumnInfo(name = "title") var title: String = "",
    @ColumnInfo(name = "year") var year: Int? = null,
    @ColumnInfo(name = "month") var month: Int? = null,
    @ColumnInfo(name = "day") var day: Int? = null,
    @ColumnInfo(name = "holiday_type") var holidayType: HolidayType = HolidayType.BIRTHDAY,
    @ColumnInfo(name = "calendar_type") var calendarType: CalendarType = CalendarType.SOLAR,
    @ColumnInfo(name = "sync_id") var syncId: String = "",
    @ColumnInfo(name = "updated_at") var updatedAt: Long = 0L
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readLong(),
        title = parcel.readString().toString(),
        year = parcel.readValue(Int::class.java.classLoader) as? Int,
        month = parcel.readValue(Int::class.java.classLoader) as? Int,
        day = parcel.readValue(Int::class.java.classLoader) as? Int,
        holidayType = HolidayType.valueOf(parcel.readString().toString()),
        calendarType = CalendarType.valueOf(parcel.readString().toString()),
        syncId = parcel.readString().toString(),
        updatedAt = parcel.readLong()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeLong(id)
        parcel.writeString(title)
        parcel.writeValue(year)
        parcel.writeValue(month)
        parcel.writeValue(day)
        parcel.writeString(holidayType.name)
        parcel.writeString(calendarType.name)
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
            holidayType: HolidayType,
            calendarType: CalendarType
        ): Holiday = Holiday(
            syncId = UUID.randomUUID().toString(),
            updatedAt = System.currentTimeMillis(),
            title = title,
            year = year,
            month = month,
            day = day,
            holidayType = holidayType,
            calendarType = calendarType
        )
    }
}