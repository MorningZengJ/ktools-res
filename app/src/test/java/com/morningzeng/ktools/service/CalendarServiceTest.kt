package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.enums.CalendarType
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * CalendarService 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class CalendarServiceTest {

    @MockK
    private lateinit var context: Context

    @MockK
    private lateinit var calculator: CalendarCalculator

    @MockK
    private lateinit var descriptionBuilder: HolidayDescriptionBuilder

    private lateinit var calendarService: CalendarService

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        calendarService = CalendarService(context, calculator, descriptionBuilder)
    }

    // ========== 委托测试 ==========

    @Test
    fun `toSolarString - delegates to calculator`() {
        every { calculator.toSolarString(2025, 6, 25, CalendarType.SOLAR) } returns "阳历：2025-6-25"
        val result = calendarService.toSolarString(2025, 6, 25, CalendarType.SOLAR)
        assertEquals("阳历：2025-6-25", result)
    }

    @Test
    fun `toLunarString - delegates to calculator`() {
        every { calculator.toLunarString(2025, 6, 15, CalendarType.LUNAR) } returns "阴历：六月十五"
        val result = calendarService.toLunarString(2025, 6, 15, CalendarType.LUNAR)
        assertEquals("阴历：六月十五", result)
    }

    @Test
    fun `toDateString - solar type delegates to calculator`() {
        every { calculator.toDateString(2025, 6, 25, CalendarType.SOLAR) } returns "阳历：2025-6-25"
        val result = calendarService.toDateString(2025, 6, 25, CalendarType.SOLAR)
        assertEquals("阳历：2025-6-25", result)
    }

    @Test
    fun `toDateString - lunar type delegates to calculator`() {
        every { calculator.toDateString(2025, 6, 15, CalendarType.LUNAR) } returns "阴历：六月十五"
        val result = calendarService.toDateString(2025, 6, 15, CalendarType.LUNAR)
        assertEquals("阴历：六月十五", result)
    }

    @Test
    fun `calculateDistance - delegates to calculator`() {
        every { calculator.calculateDistance(2025, 6, 25, CalendarType.SOLAR) } returns 10
        val result = calendarService.calculateDistance(2025, 6, 25, CalendarType.SOLAR)
        assertEquals(10, result)
    }

    @Test
    fun `getDescription - delegates to descriptionBuilder`() {
        every {
            descriptionBuilder.getDescription("测试", 2025, 6, 25, CalendarType.SOLAR)
        } returns "距离测试还有10天"
        val result = calendarService.getDescription("测试", 2025, 6, 25, CalendarType.SOLAR)
        assertEquals("距离测试还有10天", result)
    }

    @Test
    fun `toSolarAndLunarString - contains both labels`() {
        every { calculator.toSolarAndLunarString(2025, 6, 25, CalendarType.SOLAR) } returns "阳历：2025-6-25\n阴历：五月三十"
        val result = calendarService.toSolarAndLunarString(2025, 6, 25, CalendarType.SOLAR)
        assertTrue(result.contains("阳历："))
        assertTrue(result.contains("阴历："))
    }
}
