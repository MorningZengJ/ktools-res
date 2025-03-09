package com.morningzeng.ktools.model

import android.os.Parcel
import android.os.Parcelable
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import net.time4j.PlainDate
import net.time4j.calendar.ChineseCalendar
import net.time4j.format.expert.ChronoFormatter
import net.time4j.format.expert.PatternType
import java.util.Locale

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
            val plainDate = PlainDate.of(year!!, month!!, day!!)
            val calendar = plainDate.transform(ChineseCalendar::class.java)
            val formatter = ChronoFormatter.ofPattern(
                "YYYY年MM月dd",
                PatternType.CLDR,
                Locale.CHINESE,
                ChineseCalendar.axis()
            )
            formatter.format(calendar)
        }
    }

    fun desc(): String {
        return "$year-$month-$day"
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