package com.morningzeng.ktools

import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import org.junit.Test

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
                27, "zxq", 1966, 3, 11, calendarType = CalendarType.LUNAR
            ),
            Holiday(
                19, "ssj", null, 3, 3, calendarType = CalendarType.LUNAR
            ),
            Holiday(
                59, "wjl", 1996, 4, 13, calendarType = CalendarType.LUNAR
            ),
        )
        list.sortedBy(Holiday::distance).forEach { println(it.desc()) }

    }
}