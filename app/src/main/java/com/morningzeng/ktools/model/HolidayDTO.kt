package com.morningzeng.ktools.model

import android.os.Parcel
import android.os.Parcelable
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.utils.ChineseCalendar
import java.time.LocalDate

/**
 * @author Morning Zeng
 * @since 2025-02-11
 */
data class HolidayDTO(
    var id: Long,
    var title: String = "",
    var year: Int? = null,
    var month: Int? = null,
    var day: Int? = null,
    var holidayType: HolidayType = HolidayType.BIRTHDAY,
    var calendarType: CalendarType = CalendarType.SOLAR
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

    fun dateString(): String {
        return if (calendarType == CalendarType.SOLAR) {
            if (year == null) "$month-$day" else "$year-$month-$day"
        } else {
            ChineseCalendar(year!!, month!!, day!!).lunar.toString()
        }
    }

    fun desc(): String {
        val now = LocalDate.now()
        val holiday = LocalDate.of(year ?: now.year, month!!, day!!)
        val calendar = ChineseCalendar(
            year ?: (now.year + if (now.isAfter(holiday)) 1 else 0), month!!, day!!
        )
        val nowCC = ChineseCalendar(now)
        val distance = nowCC.distance(calendar)
        if (distance == 0) {
            return "今天是$title"
        }
        return "距离${title}【${dateString()}】还有 $distance 天"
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

    companion object CREATOR : Parcelable.Creator<HolidayDTO> {
        override fun createFromParcel(parcel: Parcel): HolidayDTO {
            return HolidayDTO(parcel)
        }

        override fun newArray(size: Int): Array<HolidayDTO?> {
            return arrayOfNulls(size)
        }
    }
}