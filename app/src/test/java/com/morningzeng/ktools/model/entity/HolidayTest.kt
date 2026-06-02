package com.morningzeng.ktools.model.entity

import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/**
 * Holiday 实体单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class HolidayTest {

    // ========== 基本属性测试 ==========

    @Test
    fun `default values`() {
        val holiday = Holiday()
        assertEquals(0, holiday.id)
        assertEquals("", holiday.title)
        assertNull(holiday.year)
        assertNull(holiday.month)
        assertNull(holiday.day)
        assertEquals(HolidayType.BIRTHDAY, holiday.holidayType)
        assertEquals(CalendarType.SOLAR, holiday.calendarType)
    }

    @Test
    fun `custom values`() {
        val holiday = Holiday(
            id = 1,
            title = "Birthday",
            year = 1990,
            month = 6,
            day = 15,
            holidayType = HolidayType.BIRTHDAY,
            calendarType = CalendarType.SOLAR
        )
        assertEquals(1, holiday.id)
        assertEquals("Birthday", holiday.title)
        assertEquals(1990, holiday.year)
        assertEquals(6, holiday.month)
        assertEquals(15, holiday.day)
        assertEquals(HolidayType.BIRTHDAY, holiday.holidayType)
        assertEquals(CalendarType.SOLAR, holiday.calendarType)
    }

    // ========== dateString 测试 ==========

    @Test
    fun `dateString with solar calendar`() {
        val holiday = Holiday(
            title = "Test",
            year = 2025,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        val dateString = holiday.dateString()
        assertTrue(dateString.contains("阳历"))
    }

    @Test
    fun `dateString with lunar calendar`() {
        val holiday = Holiday(
            title = "Test",
            year = 2025,
            month = 6,
            day = 15,
            calendarType = CalendarType.LUNAR
        )
        val dateString = holiday.dateString()
        assertTrue(dateString.contains("阴历"))
    }

    @Test
    fun `dateString with null month`() {
        val holiday = Holiday(
            title = "Test",
            year = 2025,
            month = null,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        val dateString = holiday.dateString()
        assertTrue(dateString.contains("阳历"))
    }

    // ========== solar 和 lunar 方法测试 ==========

    @Test
    fun `solar method returns formatted string`() {
        val holiday = Holiday(
            title = "Test",
            year = 2025,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        val solar = holiday.solar()
        assertTrue(solar.startsWith("阳历："))
        assertTrue(solar.contains("2025"))
    }

    @Test
    fun `lunar method returns formatted string`() {
        val holiday = Holiday(
            title = "Test",
            year = 2025,
            month = 6,
            day = 15,
            calendarType = CalendarType.LUNAR
        )
        val lunar = holiday.lunar()
        assertTrue(lunar.startsWith("阴历："))
    }

    // ========== tempCalendar 测试 ==========

    @Test
    fun `tempCalendar with year set`() {
        val holiday = Holiday(
            title = "Birthday",
            year = 1990,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        val now = LocalDate.of(2025, 6, 1)
        val calendar = holiday.tempCalendar(now)
        assertNotNull(calendar)
        assertEquals(2025, holiday.tempYear)
    }

    @Test
    fun `tempCalendar without year`() {
        val holiday = Holiday(
            title = "Birthday",
            year = null,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        val now = LocalDate.of(2025, 6, 1)
        val calendar = holiday.tempCalendar(now)
        assertNotNull(calendar)
        assertEquals(2025, holiday.tempYear)
    }

    @Test
    fun `tempCalendar with past year`() {
        val holiday = Holiday(
            title = "Birthday",
            year = 2020,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        val now = LocalDate.of(2025, 6, 20)
        val calendar = holiday.tempCalendar(now)
        assertNotNull(calendar)
        // 2025年6月20日已经过了6月15日，所以应该是2026年
        assertEquals(2026, holiday.tempYear)
    }

    // ========== distance 测试 ==========

    @Test
    fun `distance returns correct days`() {
        val holiday = Holiday(
            title = "Birthday",
            year = null,
            month = 6,
            day = 20,
            calendarType = CalendarType.SOLAR
        )
        val now = LocalDate.of(2025, 6, 15)
        val distance = holiday.distance(now)
        assertEquals(5, distance)
    }

    @Test
    fun `distance with today is zero`() {
        val holiday = Holiday(
            title = "Birthday",
            year = null,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        val now = LocalDate.of(2025, 6, 15)
        val distance = holiday.distance(now)
        assertEquals(0, distance)
    }

    @Test
    fun `distance with past date returns next year distance`() {
        val holiday = Holiday(
            title = "Birthday",
            year = null,
            month = 6,
            day = 10,
            calendarType = CalendarType.SOLAR
        )
        val now = LocalDate.of(2025, 6, 15)
        val distance = holiday.distance(now)
        // 6月10日已过，应该是到明年6月10日的距离
        assertTrue(distance > 0)
        assertTrue(distance > 300) // 应该是300多天
    }

    // ========== desc 测试 ==========

    @Test
    fun `desc with today`() {
        val holiday = Holiday(
            title = "Birthday",
            year = null,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        // 需要先调用 tempCalendar 来初始化
        val now = LocalDate.of(2025, 6, 15)
        holiday.tempCalendar(now)
        holiday.distance(now)

        val desc = holiday.desc()
        assertTrue(desc.contains("今天是"))
        assertTrue(desc.contains("Birthday"))
    }

    @Test
    fun `desc with future date`() {
        val holiday = Holiday(
            title = "Birthday",
            year = null,
            month = 6,
            day = 20,
            calendarType = CalendarType.SOLAR
        )
        // 需要先调用 tempCalendar 来初始化
        val now = LocalDate.of(2025, 6, 15)
        holiday.tempCalendar(now)
        holiday.distance(now)

        val desc = holiday.desc()
        assertTrue(desc.contains("距离"))
        assertTrue(desc.contains("Birthday"))
        assertTrue(desc.contains("天"))
    }

    @Test
    fun `desc with anniversary`() {
        val holiday = Holiday(
            title = "Birthday",
            year = 1990,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        // 需要先调用 tempCalendar 来初始化
        val now = LocalDate.of(2025, 6, 15)
        holiday.tempCalendar(now)
        holiday.distance(now)

        val desc = holiday.desc()
        assertTrue(desc.contains("周年"))
    }

    // ========== copy 测试 ==========

    @Test
    fun `copy creates new instance`() {
        val holiday = Holiday(
            id = 1,
            title = "Original",
            year = 2025,
            month = 6,
            day = 15
        )
        val copied = holiday.copy(id = 0, title = "Copy")
        assertEquals(0, copied.id)
        assertEquals("Copy", copied.title)
        assertEquals(2025, copied.year)
        assertEquals(6, copied.month)
        assertEquals(15, copied.day)
    }
}
