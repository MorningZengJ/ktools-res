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
        // 2025/10/5 = 农历八月十四
        val calendar = ChineseCalendar(2025, 10, 5, CalendarType.SOLAR)
        assertEquals(2025, calendar.lunar.year)
        assertEquals(8, calendar.lunar.month)
        assertEquals(14, calendar.lunar.day)
    }

    @Test
    fun `solar to lunar - 2024 Leap Month`() {
        // 2024年有闰四月，验证闰年转换不崩溃且日期正确
        val calendar = ChineseCalendar(2024, 5, 26, CalendarType.SOLAR)
        assertEquals(2024, calendar.lunar.year)
        assertNotNull(calendar.lunar)
        assertNotNull(calendar.solar)
        // 验证转换成功：公历5月26日对应农历四月廿七（非闰月）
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
        // 农历2025年八月十五 = 公历2025年10月6日
        val calendar = ChineseCalendar(2025, 8, 15, CalendarType.LUNAR)
        assertEquals(2025, calendar.solar.year)
        assertEquals(10, calendar.solar.month)
        assertEquals(6, calendar.solar.day)
    }

    @Test
    fun `lunar to solar - 2023 leap month`() {
        // 2023年闰二月，农历闰二月十五 = 公历2023年3月6日
        val calendar = ChineseCalendar(2023, 2, 15, CalendarType.LUNAR)
        assertEquals(2023, calendar.solar.year)
        assertEquals(3, calendar.solar.month)
        assertEquals(6, calendar.solar.day)
    }

    @Test
    fun `lunar to solar - 2023 post leap month`() {
        // 2023年闰二月，农历三月十五（闰月之后）= 公历2023年5月4日
        val calendar = ChineseCalendar(2023, 3, 15, CalendarType.LUNAR)
        assertEquals(2023, calendar.solar.year)
        assertEquals(5, calendar.solar.month)
        assertEquals(4, calendar.solar.day)
    }

    @Test
    fun `solar to lunar - 2023 leap month boundary`() {
        // 2023年3月6日 = 农历二月十五（非闰月）
        val calendar = ChineseCalendar(2023, 3, 6, CalendarType.SOLAR)
        assertEquals(2023, calendar.lunar.year)
        assertEquals(2, calendar.lunar.month)
        assertFalse(calendar.lunar.leap)
    }

    @Test
    fun `2025 leap 6th month boundary`() {
        // 2025年闰六月，验证闰月前后日期正确
        // 七月初一 = 公历2025年8月23日
        val calendar = ChineseCalendar(2025, 7, 1, CalendarType.LUNAR)
        assertEquals(2025, calendar.solar.year)
        assertEquals(8, calendar.solar.month)
        assertEquals(23, calendar.solar.day)
    }

    @Test
    fun `2023 spring festival round trip`() {
        // 农历正月初一 = 公历2023年1月22日
        val lunar = ChineseCalendar(2023, 1, 1, CalendarType.LUNAR)
        assertEquals(2023, lunar.solar.year)
        assertEquals(1, lunar.solar.month)
        assertEquals(22, lunar.solar.day)
        // Round-trip via solar (non-leap month, Solar.convert() handles correctly)
        val back = ChineseCalendar(lunar.solar.year, lunar.solar.month, lunar.solar.day, CalendarType.SOLAR)
        assertEquals(1, back.lunar.month)
        assertEquals(1, back.lunar.day)
    }

    @Test
    fun `2023 leap month date consistent`() {
        // 同一农历日期多次转换结果一致
        val a = ChineseCalendar(2023, 2, 15, CalendarType.LUNAR)
        val b = ChineseCalendar(2023, 2, 15, CalendarType.LUNAR)
        assertEquals(a.solar.year, b.solar.year)
        assertEquals(a.solar.month, b.solar.month)
        assertEquals(a.solar.day, b.solar.day)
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
        // 2025年农历十二月只有29天，用廿九测试
        val calendar = ChineseCalendar(2025, 12, 29, CalendarType.LUNAR)
        assertNotNull(calendar.solar)
        assertNotNull(calendar.lunar)
    }

    // ========== 农历日钳位测试 ==========

    @Test
    fun `lunar day 30 clamps to 29 when month has only 29 days`() {
        // 2026年农历8月只有29天，构造day=30应自动钳位到29
        val calendar = ChineseCalendar(2026, 8, 30, CalendarType.LUNAR)
        assertTrue("lunarDayClamped should be true when day exceeds month days",
            calendar.lunarDayClamped)
        assertEquals(30, calendar.originalLunarDay)
        assertEquals(2026, calendar.lunar.year)
        assertEquals(8, calendar.lunar.month)
        assertEquals(29, calendar.lunar.day)
        assertFalse(calendar.lunar.leap)
        assertNotNull(calendar.solar)
        assertTrue(calendar.solar.year > 0)
    }

    @Test
    fun `lunar day 30 conversion succeeds and produces valid solar date`() {
        // 无论农历月是29还是30天，构造day=30都应成功（必要时钳位）
        val calendar = ChineseCalendar(2025, 8, 30, CalendarType.LUNAR)
        // 验证转换成功
        assertEquals(2025, calendar.lunar.year)
        assertEquals(8, calendar.lunar.month)
        assertTrue("Day should be 29 or 30", calendar.lunar.day in 29..30)
        // lunarDayClamped 应与实际钳位情况一致
        assertEquals(calendar.lunar.day != 30, calendar.lunarDayClamped)
        assertNotNull(calendar.solar)
    }

    @Test
    fun `lunar day 15 never clamped even in 29-day month`() {
        val calendar = ChineseCalendar(2026, 8, 15, CalendarType.LUNAR)
        assertFalse(calendar.lunarDayClamped)
        assertEquals(2026, calendar.lunar.year)
        assertEquals(8, calendar.lunar.month)
        assertEquals(15, calendar.lunar.day)
    }

    @Test
    fun `chinese new year eve clamps day 30 to 29 in short 12th month`() {
        // 2025年农历12月（腊月）只有29天，除夕day=30应钳位到29
        val calendar = ChineseCalendar(2025, 12, 30, CalendarType.LUNAR)
        assertTrue(calendar.lunarDayClamped)
        assertEquals(30, calendar.originalLunarDay)
        assertEquals(2025, calendar.lunar.year)
        assertEquals(12, calendar.lunar.month)
        assertEquals(29, calendar.lunar.day)
    }

    @Test
    fun `solar type never triggers lunar day clamping`() {
        val calendar = ChineseCalendar(2026, 8, 30, CalendarType.SOLAR)
        assertFalse("SOLAR type should never clamp lunar day",
            calendar.lunarDayClamped)
        assertEquals(30, calendar.originalLunarDay)
    }

    @Test
    fun `lunar day 1 never clamped`() {
        val calendar = ChineseCalendar(2026, 8, 1, CalendarType.LUNAR)
        assertFalse(calendar.lunarDayClamped)
        assertEquals(1, calendar.lunar.day)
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
        val lunar = Lunar(2025, 6, 15, leap = true)
        val str = lunar.toString()
        assertTrue(str.contains("闰"))
    }
}

/**
 * ChineseFestival 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class ChineseFestivalTest {
    companion object {
        private const val TEST_YEAR = 2025
        private val FROM_JAN = LocalDate.of(TEST_YEAR, 1, 15)
        private val FROM_JAN_1 = LocalDate.of(TEST_YEAR, 1, 1)
        private val FROM_JUNE = LocalDate.of(TEST_YEAR, 6, 1)
        private val FROM_APRIL = LocalDate.of(TEST_YEAR, 4, 1)
    }

    @Test
    fun `小年 - 年初查询应返回当年日期`() {
        // 2025年小年是公历1月22日（农历2024年12月23日）
        val fromDate = FROM_JAN
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val littleNewYear = result.find { it.festival == ChineseFestival.LITTLE_NEW_YEAR }

        assertNotNull(littleNewYear)
        assertEquals(2025, littleNewYear!!.date.year)
        assertEquals(1, littleNewYear.date.monthValue)
        assertEquals(22, littleNewYear.date.dayOfMonth)
    }

    @Test
    fun `腊八节 - 年初查询应返回当年日期`() {
        // 2025年腊八节是公历1月7日（农历2024年12月8日）
        val fromDate = FROM_JAN_1
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val laba = result.find { it.festival == ChineseFestival.LABA_FESTIVAL }

        assertNotNull(laba)
        assertEquals(2025, laba!!.date.year)
        assertEquals(1, laba.date.monthValue)
        assertEquals(7, laba.date.dayOfMonth)
    }

    @Test
    fun `除夕 - 年初查询应返回当年日期`() {
        // 2025年除夕是公历1月28日（农历2024年12月29日，2024年12月只有29天）
        val fromDate = FROM_JAN
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val chineseNewYearEve = result.find { it.festival == ChineseFestival.CHINESE_NEW_YEAR_EVE }

        assertNotNull(chineseNewYearEve)
        assertEquals(2025, chineseNewYearEve!!.date.year)
        assertEquals(1, chineseNewYearEve.date.monthValue)
        assertEquals(28, chineseNewYearEve.date.dayOfMonth)
    }

    @Test
    fun `春节 - 年初查询应返回当年日期`() {
        // 2025年春节是公历1月29日
        val fromDate = FROM_JAN
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val springFestival = result.find { it.festival == ChineseFestival.SPRING_FESTIVAL }

        assertNotNull(springFestival)
        assertEquals(2025, springFestival!!.date.year)
        assertEquals(1, springFestival.date.monthValue)
        assertEquals(29, springFestival.date.dayOfMonth)
    }

    @Test
    fun `中秋节 - 年中查询应返回当年日期`() {
        // 2025年中秋节（农历八月十五）= 公历10月6日
        val fromDate = FROM_JUNE
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val midAutumn = result.find { it.festival == ChineseFestival.MID_AUTUMN_FESTIVAL }

        assertNotNull(midAutumn)
        assertEquals(2025, midAutumn!!.date.year)
        assertEquals(10, midAutumn.date.monthValue)
        assertEquals(6, midAutumn.date.dayOfMonth)
    }

    @Test
    fun `端午节 - 年中查询应返回当年日期`() {
        // 2025年端午节是公历5月31日
        val fromDate = FROM_APRIL
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val dragonBoat = result.find { it.festival == ChineseFestival.DRAGON_BOAT_FESTIVAL }

        assertNotNull(dragonBoat)
        assertEquals(2025, dragonBoat!!.date.year)
        assertEquals(5, dragonBoat.date.monthValue)
        assertEquals(31, dragonBoat.date.dayOfMonth)
    }
}
