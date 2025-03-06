package com.morningzeng.ktools.model

import android.content.Context
import android.os.Parcel
import android.os.Parcelable
import android.widget.ImageView
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType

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

    fun icon(context: Context, imageView: ImageView) {
        this.holidayType.render(context, imageView)
    }

    fun dateString(): String {
        return "$year-$month-$day"
    }

    fun dateString(date: String) {
        date.split("-").let {
            if (it.size == 3) {
                year = it[0].toInt()
                month = it[1].toInt()
                day = it[2].toInt()
            } else {
                month = it[0].toInt()
                day = it[1].toInt()
            }
        }
    }

    fun dateMillis(): Long {
        // 返回rememberDatePickerState可以使用initialSelectedDateMillis的值
        return 0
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