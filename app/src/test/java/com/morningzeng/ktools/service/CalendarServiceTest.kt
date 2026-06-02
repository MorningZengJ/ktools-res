package com.morningzeng.ktools.service

import com.morningzeng.ktools.enums.CalendarType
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

    private lateinit var calendarService: CalendarService

    @Before
    fun setUp() {
        calendarService = CalendarService()
    }

    // ========== toSolarString 测试 ==========

    @Test
    fun `toSolarString - solar calendar type`() {
        val result = calendarService.toSolarString(2025, 6, 25, CalendarType.SOLAR)
        assertTrue(result.startsWith("阳历："))
        assertTrue(result.contains("2025"))
    }

    @Test
    fun `toSolarString - lunar calendar type`() {
        val result = calendarService.toSolarString(2025, 6, 15, CalendarType.LUNAR)
        assertTrue(result.startsWith("阳历："))
        assertTrue(result.contains("2025"))
    }

    @Test
    fun `toSolarString - null month returns empty message`() {
        val result = calendarService.toSolarString(2025, null, 25, CalendarType.SOLAR)
        assertEquals("阳历：", result)
    }

    @Test
    fun `toSolarString - null day returns empty message`() {
        val result = calendarService.toSolarString(2025, 6, null, CalendarType.SOLAR)
        assertEquals("阳历：", result)
    }

    @Test
    fun `toSolarString - null year uses current year`() {
        val result = calendarService.toSolarString(null, 6, 25, CalendarType.SOLAR)
        assertTrue(result.contains(LocalDate.now().year.toString()))
    }

    // ========== toLunarString 测试 ==========

    @Test
    fun `toLunarString - solar calendar type`() {
        val result = calendarService.toLunarString(2025, 6, 25, CalendarType.SOLAR)
        assertTrue(result.startsWith("阴历："))
    }

    @Test
    fun `toLunarString - lunar calendar type`() {
        val result = calendarService.toLunarString(2025, 6, 15, CalendarType.LUNAR)
        assertTrue(result.startsWith("阴历："))
        assertTrue(result.contains("六"))
    }

    @Test
    fun `toLunarString - null month returns empty message`() {
        val result = calendarService.toLunarString(2025, null, 25, CalendarType.SOLAR)
        assertEquals("阴历：", result)
    }

    // ========== toDateString 测试 ==========

    @Test
    fun `toDateString - solar type returns solar string`() {
        val result = calendarService.toDateString(2025, 6, 25, CalendarType.SOLAR)
        assertTrue(result.startsWith("阳历："))
    }

    @Test
    fun `toDateString - lunar type returns lunar string`() {
        val result = calendarService.toDateString(2025, 6, 15, CalendarType.LUNAR)
        assertTrue(result.startsWith("阴历："))
    }

    // ========== calculateDistance 测试 ==========

    @Test
    fun `calculateDistance - same date returns zero`() {
        val today = LocalDate.now()
        val distance = calendarService.calculateDistance(
            today.year, today.monthValue, today.dayOfMonth, CalendarType.SOLAR
        )
        assertEquals(0, distance)
    }

    @Test
    fun `calculateDistance - future date returns positive`() {
        val future = LocalDate.now().plusDays(10)
        val distance = calendarService.calculateDistance(
            future.year, future.monthValue, future.dayOfMonth, CalendarType.SOLAR
        )
        assertEquals(10, distance)
    }

    @Test
    fun `calculateDistance - past date returns positive (cyclic)`() {
        val past = LocalDate.now().minusDays(5)
        val distance = calendarService.calculateDistance(
            past.year, past.monthValue, past.dayOfMonth, CalendarType.SOLAR
        )
        // 对于过去的日期，应该计算到下一次发生的距离
        assertTrue(distance >= 0)
    }

    @Test
    fun `calculateDistance - null year calculates cyclic distance`() {
        val distance = calendarService.calculateDistance(
            null, 6, 25, CalendarType.SOLAR
        )
        assertTrue(distance >= 0)
    }

    @Test
    fun `calculateDistance - null month returns -1`() {
        val distance = calendarService.calculateDistance(
            2025, null, 25, CalendarType.SOLAR
        )
        assertEquals(-1, distance)
    }

    @Test
    fun `calculateDistance - null day returns -1`() {
        val distance = calendarService.calculateDistance(
            2025, 6, null, CalendarType.SOLAR
        )
        assertEquals(-1, distance)
    }

    // ========== getDescription 测试 ==========

    @Test
    fun `getDescription - today returns today message`() {
        val today = LocalDate.now()
        val result = calendarService.getDescription(
            "测试", today.year, today.monthValue, today.dayOfMonth, CalendarType.SOLAR
        )
        assertTrue(result.startsWith("今天是"))
    }

    @Test
    fun `getDescription - future date returns distance message`() {
        val future = LocalDate.now().plusDays(10)
        val result = calendarService.getDescription(
            "测试", future.year, future.monthValue, future.dayOfMonth, CalendarType.SOLAR
        )
        assertTrue(result.startsWith("距离"))
        assertTrue(result.contains("还有"))
        assertTrue(result.contains("天"))
    }

    @Test
    fun `getDescription - null year includes anniversary`() {
        val result = calendarService.getDescription(
            "测试", null, 6, 25, CalendarType.SOLAR
        )
        // null year 不应该包含周年信息
        assertFalse(result.contains("周年"))
    }

    @Test
    fun `getDescription - with year includes anniversary`() {
        val result = calendarService.getDescription(
            "测试", 2020, 6, 25, CalendarType.SOLAR
        )
        assertTrue(result.contains("周年"))
    }

    // ========== toSolarAndLunarString 测试 ==========

    @Test
    fun `toSolarAndLunarString - contains both solar and lunar`() {
        val result = calendarService.toSolarAndLunarString(2025, 6, 25, CalendarType.SOLAR)
        assertTrue(result.contains("阳历："))
        assertTrue(result.contains("阴历："))
        assertTrue(result.contains("\n"))
    }

    @Test
    fun `toSolarAndLunarString - lunar input`() {
        val result = calendarService.toSolarAndLunarString(2025, 6, 15, CalendarType.LUNAR)
        assertTrue(result.contains("阳历："))
        assertTrue(result.contains("阴历："))
    }

    // ========== 边界情况测试 ==========

    @Test(expected = Exception::class)
    fun `calculateDistance - invalid month throws exception`() {
        calendarService.calculateDistance(2025, 13, 25, CalendarType.SOLAR)
    }

    @Test(expected = Exception::class)
    fun `calculateDistance - invalid day throws exception`() {
        calendarService.calculateDistance(2025, 6, 32, CalendarType.SOLAR)
    }
}
