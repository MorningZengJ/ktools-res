package com.morningzeng.ktools

import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.utils.ChineseCalendar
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
        val list = listOf(
            Holiday(
                27, "zxq", 1973, 6, 11, calendarType = CalendarType.LUNAR
            ),
            Holiday(
                19, "ssj", null, 6, 26, calendarType = CalendarType.LUNAR
            ),
            Holiday(
                59, "wjl", null, 6, 21, calendarType = CalendarType.LUNAR
            ),
        )
        list.stream()
            .peek { it.tempCalendar(LocalDate.of(2025, 6, 25)) }
            .sorted(compareBy { it.distance() })
            .forEach { println("${it.tempCalendar?.date},${it.desc()}") }
    }

    @Test
    fun chinese_calendar() {
        val calendar = ChineseCalendar(2025, 6, 25, CalendarType.LUNAR)
        println(calendar.date)
    }
}