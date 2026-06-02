package com.morningzeng.ktools.enums

import android.icu.util.Calendar
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import androidx.annotation.StringRes
import com.morningzeng.ktools.R
import java.io.Serializable
import java.util.Locale

/**
 * @author Morning Zeng
 * @since 2025-02-12
 */
enum class CalendarType(
    val code: Int,
    val desc: String,
    @StringRes val descResId: Int
) : Serializable {
    /**
     * 阴历
     */
    LUNAR(1, "阴历", R.string.calendar_type_lunar) {
        override fun calendarInstance(): Calendar {
            return ChineseCalendar(TimeZone.getDefault(), Locale.getDefault())
        }

        override fun setYear(calendar: Calendar, year: Int) {
            calendar.set(ChineseCalendar.EXTENDED_YEAR, year)
        }
    },

    /**
     * 阳历
     */
    SOLAR(2, "阳历", R.string.calendar_type_solar) {
        override fun calendarInstance(): Calendar {
            return Calendar.getInstance(TimeZone.getDefault(), Locale.getDefault())
        }

        override fun setYear(calendar: Calendar, year: Int) {
            calendar.set(Calendar.YEAR, year)
        }
    },

    ;

    abstract fun calendarInstance(): Calendar

    abstract fun setYear(calendar: Calendar, year: Int)

}
