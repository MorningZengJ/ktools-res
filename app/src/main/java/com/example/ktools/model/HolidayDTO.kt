package com.example.ktools.model

import android.content.Context
import android.widget.ImageView
import com.example.ktools.enums.CalendarType
import com.example.ktools.enums.HolidayType
import java.io.Serializable

/**
 * @author Morning Zeng
 * @since 2025-02-11
 */
data class HolidayDTO(
    var id: String = "",
    var title: String = "",
    var year: Int? = null,
    var month: Int? = null,
    var day: Int? = null,
    var holidayType: HolidayType = HolidayType.BIRTHDAY,
    var calendarType: CalendarType = CalendarType.SOLAR
) : Serializable {
    fun icon(context: Context, imageView: ImageView) {
        this.holidayType.render(context, imageView)
    }

    fun desc(): String {
        return "$year-$month-$day"
    }
}