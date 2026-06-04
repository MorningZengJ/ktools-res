package com.morningzeng.ktools.model.entity

import com.morningzeng.ktools.enums.CalendarType
import org.junit.Assert.*
import org.junit.Test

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
            calendarType = CalendarType.SOLAR
        )
        assertEquals(1, holiday.id)
        assertEquals("Birthday", holiday.title)
        assertEquals(1990, holiday.year)
        assertEquals(6, holiday.month)
        assertEquals(15, holiday.day)
        assertEquals(CalendarType.SOLAR, holiday.calendarType)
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

    // ========== equals 测试 ==========

    @Test
    fun `equals with same values`() {
        val holiday1 = Holiday(
            id = 1,
            title = "Birthday",
            year = 2025,
            month = 6,
            day = 15
        )
        val holiday2 = Holiday(
            id = 1,
            title = "Birthday",
            year = 2025,
            month = 6,
            day = 15
        )
        assertEquals(holiday1, holiday2)
    }

    @Test
    fun `equals with different values`() {
        val holiday1 = Holiday(
            id = 1,
            title = "Birthday",
            year = 2025,
            month = 6,
            day = 15
        )
        val holiday2 = Holiday(
            id = 2,
            title = "Other",
            year = 2025,
            month = 6,
            day = 15
        )
        assertNotEquals(holiday1, holiday2)
    }

    // ========== hashCode 测试 ==========

    @Test
    fun `hashCode consistent with equals`() {
        val holiday1 = Holiday(
            id = 1,
            title = "Birthday",
            year = 2025,
            month = 6,
            day = 15
        )
        val holiday2 = Holiday(
            id = 1,
            title = "Birthday",
            year = 2025,
            month = 6,
            day = 15
        )
        assertEquals(holiday1.hashCode(), holiday2.hashCode())
    }

    // ========== toString 测试 ==========

    @Test
    fun `toString contains key fields`() {
        val holiday = Holiday(
            id = 1,
            title = "Birthday",
            year = 2025,
            month = 6,
            day = 15
        )
        val str = holiday.toString()
        assertTrue(str.contains("1"))
        assertTrue(str.contains("Birthday"))
        assertTrue(str.contains("2025"))
    }

    // ========== new() 工厂方法测试 ==========

    @Test
    fun `new - creates holiday with syncId and updatedAt`() {
        val holiday = Holiday.new(
            title = "Test Holiday",
            year = 2025,
            month = 12,
            day = 25,
            calendarType = CalendarType.SOLAR
        )

        assertEquals("Test Holiday", holiday.title)
        assertEquals(2025, holiday.year)
        assertEquals(12, holiday.month)
        assertEquals(25, holiday.day)
        assertEquals(CalendarType.SOLAR, holiday.calendarType)
        assertTrue(holiday.syncId.isNotBlank())
        assertTrue(holiday.updatedAt > 0)
    }
}
