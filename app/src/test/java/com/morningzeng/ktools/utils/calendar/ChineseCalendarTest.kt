package com.morningzeng.ktools.utils.calendar

import com.morningzeng.ktools.enums.CalendarType
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/**
 * ChineseCalendar 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class ChineseCalendarTest {

    // ========== 公历转农历测试 ==========

    @Test
    fun `solar to lunar - 2025 Spring Festival`() {
        // 2025年春节是1月29日（农历正月初一）
        val calendar = ChineseCalendar(2025, 1, 29, CalendarType.SOLAR)
        assertEquals(2025, calendar.lunar.year)
        assertEquals(1, calendar.lunar.month)
        assertEquals(1, calendar.lunar.day)
        assertFalse(calendar.lunar.leap)
    }

    @Test
    fun `solar to lunar - 2025 Mid-Autumn`() {
        // 2025年中秋节是10月6日（农历八月十五）
        val calendar = ChineseCalendar(2025, 10, 6, CalendarType.SOLAR)
        assertEquals(2025, calendar.lunar.year)
        assertEquals(8, calendar.lunar.month)
        assertEquals(15, calendar.lunar.day)
    }

    @Test
    fun `solar to lunar - 2024 Leap Month`() {
        // 2024年有闰四月
        val calendar = ChineseCalendar(2024, 5, 26, CalendarType.SOLAR)
        assertEquals(2024, calendar.lunar.year)
        assertNotNull(calendar.lunar)
        assertNotNull(calendar.solar)
        // 验证转换成功
        assertEquals(2024, calendar.solar.year)
        assertEquals(5, calendar.solar.month)
        assertEquals(26, calendar.solar.day)
    }

    // ========== 农历转公历测试 ==========

    @Test
    fun `lunar to solar - 2025 Spring Festival`() {
        // 农历2025年正月初一应该是公历2025年1月29日
        val calendar = ChineseCalendar(2025, 1, 1, CalendarType.LUNAR)
        assertEquals(2025, calendar.solar.year)
        assertEquals(1, calendar.solar.month)
        assertEquals(29, calendar.solar.day)
    }

    @Test
    fun `lunar to solar - 2025 Mid-Autumn`() {
        // 农历2025年八月十五应该是公历2025年10月6日
        val calendar = ChineseCalendar(2025, 8, 15, CalendarType.LUNAR)
        assertEquals(2025, calendar.solar.year)
        assertEquals(10, calendar.solar.month)
        assertEquals(6, calendar.solar.day)
    }

    // ========== LocalDate 构造函数测试 ==========

    @Test
    fun `constructor with LocalDate`() {
        val date = LocalDate.of(2025, 6, 25)
        val calendar = ChineseCalendar(date)
        assertEquals(date, calendar.date)
        assertEquals(2025, calendar.solar.year)
        assertEquals(6, calendar.solar.month)
        assertEquals(25, calendar.solar.day)
    }

    // ========== 距离计算测试 ==========

    @Test
    fun `distance between same date is zero`() {
        val calendar1 = ChineseCalendar(2025, 6, 25, CalendarType.SOLAR)
        val calendar2 = ChineseCalendar(2025, 6, 25, CalendarType.SOLAR)
        assertEquals(0, calendar1.distance(calendar2))
    }

    @Test
    fun `distance between consecutive days`() {
        val calendar1 = ChineseCalendar(2025, 6, 25, CalendarType.SOLAR)
        val calendar2 = ChineseCalendar(2025, 6, 26, CalendarType.SOLAR)
        assertEquals(1, calendar1.distance(calendar2))
    }

    @Test
    fun `distance is symmetric`() {
        val calendar1 = ChineseCalendar(2025, 6, 25, CalendarType.SOLAR)
        val calendar2 = ChineseCalendar(2025, 7, 1, CalendarType.SOLAR)
        assertEquals(calendar1.distance(calendar2), calendar2.distance(calendar1))
    }

    @Test
    fun `distance across months`() {
        val calendar1 = ChineseCalendar(2025, 6, 30, CalendarType.SOLAR)
        val calendar2 = ChineseCalendar(2025, 7, 1, CalendarType.SOLAR)
        assertEquals(1, calendar1.distance(calendar2))
    }

    @Test
    fun `distance across years`() {
        val calendar1 = ChineseCalendar(2025, 12, 31, CalendarType.SOLAR)
        val calendar2 = ChineseCalendar(2026, 1, 1, CalendarType.SOLAR)
        assertEquals(1, calendar1.distance(calendar2))
    }

    // ========== toString 测试 ==========

    @Test
    fun `toString format`() {
        val calendar = ChineseCalendar(2025, 6, 25, CalendarType.SOLAR)
        val str = calendar.toString()
        assertTrue(str.contains("2025"))
        assertTrue(str.contains("【"))
        assertTrue(str.contains("】"))
    }

    // ========== 边界情况测试 ==========

    @Test
    fun `solar to lunar - first day of year`() {
        val calendar = ChineseCalendar(2025, 1, 1, CalendarType.SOLAR)
        assertNotNull(calendar.lunar)
        assertNotNull(calendar.solar)
        assertEquals(2025, calendar.solar.year)
        assertEquals(1, calendar.solar.month)
        assertEquals(1, calendar.solar.day)
    }

    @Test
    fun `solar to lunar - last day of year`() {
        val calendar = ChineseCalendar(2025, 12, 31, CalendarType.SOLAR)
        assertNotNull(calendar.lunar)
        assertNotNull(calendar.solar)
        assertEquals(2025, calendar.solar.year)
        assertEquals(12, calendar.solar.month)
        assertEquals(31, calendar.solar.day)
    }

    @Test
    fun `lunar to solar - first day of year`() {
        val calendar = ChineseCalendar(2025, 1, 1, CalendarType.LUNAR)
        assertNotNull(calendar.solar)
        assertNotNull(calendar.lunar)
    }

    @Test
    fun `lunar to solar - last day of 12th month`() {
        val calendar = ChineseCalendar(2025, 12, 30, CalendarType.LUNAR)
        assertNotNull(calendar.solar)
        assertNotNull(calendar.lunar)
    }
}

/**
 * Solar 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class SolarTest {

    @Test
    fun `convert to lunar and back`() {
        val solar = Solar(2025, 6, 25)
        val lunar = solar.convert()
        val solarBack = lunar.convert()
        assertEquals(solar.year, solarBack.year)
        assertEquals(solar.month, solarBack.month)
        assertEquals(solar.day, solarBack.day)
    }

    @Test
    fun `toString format`() {
        val solar = Solar(2025, 6, 25)
        assertEquals("2025-6-25", solar.toString())
    }
}

/**
 * Lunar 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class LunarTest {

    @Test
    fun `convert to solar and back`() {
        val lunar = Lunar(2025, 6, 15)
        val solar = lunar.convert()
        val lunarBack = Solar(solar.year, solar.month, solar.day).convert()
        assertEquals(lunar.year, lunarBack.year)
        assertEquals(lunar.month, lunarBack.month)
        assertEquals(lunar.day, lunarBack.day)
    }

    @Test
    fun `toString format without year`() {
        val lunar = Lunar(2025, 6, 15)
        val str = lunar.toString(false)
        assertTrue(str.contains("六"))
        assertTrue(str.contains("十五"))
        assertFalse(str.contains("年"))
    }

    @Test
    fun `toString format with year`() {
        val lunar = Lunar(2025, 6, 15)
        val str = lunar.toString(true)
        assertTrue(str.contains("年"))
        assertTrue(str.contains("六"))
        assertTrue(str.contains("十五"))
    }

    @Test
    fun `leap month toString`() {
        val lunar = Lunar(2024, 4, 15, leap = true)
        val str = lunar.toString()
        assertTrue(str.contains("润"))
    }
}
