package com.morningzeng.ktools

import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import org.junit.Test
import java.time.LocalDate

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        val calendar = ChineseCalendar(2025, 6, 25, CalendarType.SOLAR)
        println("${calendar.date} - solar: ${calendar.solar}, lunar: ${calendar.lunar}")
    }

    @Test
    fun chinese_calendar() {
        val calendar = ChineseCalendar(2025, 6, 25, CalendarType.LUNAR)
        println(calendar.date)
    }
}
