package com.morningzeng.ktools.model.entity

import android.os.Parcel
import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.utils.ChineseCalendar
import java.time.LocalDate
import java.time.Year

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
    @Transient
    var distanceValue = -1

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
            solar(year, month, day, calendarType)
        } else {
            lunar(year, month, day, calendarType)
        }
    }

    fun solar(
        year: Int? = this.year,
        month: Int? = this.month,
        day: Int? = this.day,
        calendarType: CalendarType = this.calendarType
    ): String {
        val msg = if (month == null || day == null) "" else {
            val chineseCalendar =
                ChineseCalendar(year ?: Year.now().value, month, day, calendarType)
            chineseCalendar.solar.toString()
        }
        return "阳历：$msg"
    }

    fun lunar(
        year: Int? = this.year,
        month: Int? = this.month,
        day: Int? = this.day,
        calendarType: CalendarType = this.calendarType
    ): String {
        val msg = if (month == null || day == null) "" else {
            val chineseCalendar =
                ChineseCalendar(year ?: Year.now().value, month, day, calendarType)
            chineseCalendar.lunar.toString()
        }
        return "阴历：$msg"
    }

    fun desc(): String {
        val now = LocalDate.now()
        var year: Int = if (year == null) now.year else {
            if (year!! < now.year) now.year else year!!
        }
        val holiday = ChineseCalendar(year, month!!, day!!, calendarType).date
        year += if (now.isAfter(holiday)) 1 else 0
        val calendar = ChineseCalendar(
            year, month!!, day!!, calendarType
        )
        val nowCC = ChineseCalendar(now)
        val distance = nowCC.distance(calendar)

        val anniversary = if (this.year == null) "" else {
            "，${year - this.year!!} 周年"
        }
        if (distance == 0) {
            return "今天是$title$anniversary"
        }
        return "距离${title}【阳历：${calendar.solar}，阴历：${calendar.lunar}$anniversary】还有 $distance 天"
    }

    fun distance(): Int {
        if (distanceValue == -1) {
            val now = LocalDate.now()
            var year: Int = if (year == null) now.year else {
                if (year!! < now.year) now.year else year!!
            }
            val holiday = ChineseCalendar(year, month!!, day!!, calendarType).date
            year += if (now.isAfter(holiday)) 1 else 0
            val calendar = ChineseCalendar(
                year, month!!, day!!, calendarType
            )
            val nowCC = ChineseCalendar(now)
            distanceValue = nowCC.distance(calendar)
        }
        return distanceValue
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