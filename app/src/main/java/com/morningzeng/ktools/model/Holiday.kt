package com.morningzeng.ktools.model

import android.os.Parcel
import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.utils.ChineseCalendar
import java.time.LocalDate

/**
 * @author Morning Zeng
 * @since 2025-02-11
 */
@Entity(tableName = "holiday")
data class Holiday(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    @ColumnInfo(name = "title") var title: String = "",
    @ColumnInfo(name = "year") var year: Int? = null,
    @ColumnInfo(name = "month") var month: Int? = null,
    @ColumnInfo(name = "day") var day: Int? = null,
    @ColumnInfo(name = "holiday_type") var holidayType: HolidayType = HolidayType.BIRTHDAY,
    @ColumnInfo(name = "calendar_type") var calendarType: CalendarType = CalendarType.SOLAR
) : Parcelable {
    constructor(parcel: Parcel) : this(
        parcel.readLong(),
        parcel.readString().toString(),
        parcel.readInt(),
        parcel.readInt(),
        parcel.readInt(),
        HolidayType.valueOf(parcel.readString().toString()),
        CalendarType.valueOf(parcel.readString().toString())
    )

    fun dateString(
        year: Int? = this.year,
        month: Int? = this.month,
        day: Int? = this.day,
        calendarType: CalendarType = this.calendarType
    ): String {
        return if (calendarType == CalendarType.SOLAR) {
            if (year == null) "${month ?: ""}-${day ?: ""}"
            else "$year-${month ?: ""}-${day ?: ""}"
        } else {
            ChineseCalendar(year!!, month!!, day!!).lunar.toString()
        }
    }

    fun desc(): String {
        val now = LocalDate.now()
        val holiday = LocalDate.of(year ?: now.year, month!!, day!!)
        val year = now.year + if (now.isAfter(holiday)) 1 else 0
        val calendar = ChineseCalendar(
            year, month!!, day!!
        )
        val nowCC = ChineseCalendar(now)
        val distance = nowCC.distance(calendar)
        if (distance == 0) {
            return "今天是$title"
        }
        return "距离${title}【${dateString(year)}】还有 $distance 天"
    }

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeLong(id)
        parcel.writeString(title)
        parcel.writeValue(year)
        parcel.writeValue(month)
        parcel.writeValue(day)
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
    }
}