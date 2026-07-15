package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * CalendarCalculator 单元测试
 *
 * 覆盖距离计算、循环耗尽判断、目标年份计算等核心逻辑。
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
class CalendarCalculatorTest {

    @MockK
    private lateinit var context: Context

    private lateinit var calculator: CalendarCalculator

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        calculator = CalendarCalculator(context)
    }

    // ========== isRepeatExhausted 测试 ==========

    @Test
    fun `isRepeatExhausted - repeatCount null returns false`() {
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, null, null,
            LocalDate.of(2030, 6, 25)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - repeatCount zero returns false`() {
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, null, 0,
            LocalDate.of(2030, 6, 25)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - YEARLY within limit returns false`() {
        // 2025年开始，repeatCount=3，2027年（第3次）未超出
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, null, 3,
            LocalDate.of(2027, 6, 25)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - YEARLY exceeded returns true`() {
        // 2025年开始，repeatCount=3，2028年（第4次）超出
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, null, 3,
            LocalDate.of(2028, 6, 25)
        )
        assertTrue(result)
    }

    @Test
    fun `isRepeatExhausted - MONTHLY within limit returns false`() {
        // 2025年1月开始，repeatCount=3，2025年3月（第3次）未超出
        val result = calculator.isRepeatExhausted(
            2025, 1, 15, CalendarType.SOLAR,
            RepeatType.MONTHLY, null, 3,
            LocalDate.of(2025, 3, 15)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - MONTHLY exceeded returns true`() {
        // 2025年1月开始，repeatCount=3，2025年4月（第4次）超出
        val result = calculator.isRepeatExhausted(
            2025, 1, 15, CalendarType.SOLAR,
            RepeatType.MONTHLY, null, 3,
            LocalDate.of(2025, 4, 15)
        )
        assertTrue(result)
    }

    @Test
    fun `isRepeatExhausted - DAILY within limit returns false`() {
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.DAILY, null, 3,
            LocalDate.of(2025, 6, 27)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - DAILY exceeded returns true`() {
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.DAILY, null, 3,
            LocalDate.of(2025, 6, 29)
        )
        assertTrue(result)
    }

    @Test
    fun `isRepeatExhausted - CUSTOM with null interval returns false`() {
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.CUSTOM, null, 3,
            LocalDate.of(2030, 6, 25)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - CUSTOM within limit returns false`() {
        // 每10天一次，repeatCount=3，第20天（第3次）未超出
        val result = calculator.isRepeatExhausted(
            2025, 6, 1, CalendarType.SOLAR,
            RepeatType.CUSTOM, 10, 3,
            LocalDate.of(2025, 6, 21)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - CUSTOM exceeded returns true`() {
        // 每10天一次，repeatCount=3，第31天（第4次）超出
        val result = calculator.isRepeatExhausted(
            2025, 6, 1, CalendarType.SOLAR,
            RepeatType.CUSTOM, 10, 3,
            LocalDate.of(2025, 7, 2)
        )
        assertTrue(result)
    }

    @Test
    fun `isRepeatExhausted - before startDate returns false`() {
        val result = calculator.isRepeatExhausted(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, null, 1,
            LocalDate.of(2024, 6, 25)
        )
        assertFalse(result)
    }

    @Test
    fun `isRepeatExhausted - null year returns false`() {
        val result = calculator.isRepeatExhausted(
            null, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, null, 3,
            LocalDate.of(2030, 6, 25)
        )
        assertFalse(result)
    }

    // ========== calculateDistance 测试 ==========

    @Test
    fun `calculateDistance - DAILY returns 0`() {
        val result = calculator.calculateDistance(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.DAILY, now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(0, result)
    }

    @Test
    fun `calculateDistance - WEEKLY same day returns 0`() {
        // 2025-06-25 is Wednesday
        val result = calculator.calculateDistance(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.WEEKLY, dayOfWeek = DayOfWeek.WEDNESDAY,
            now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(0, result)
    }

    @Test
    fun `calculateDistance - WEEKLY next day returns correct distance`() {
        // 2025-06-25 is Wednesday, next Monday is 5 days away
        val result = calculator.calculateDistance(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.WEEKLY, dayOfWeek = DayOfWeek.MONDAY,
            now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(5, result)
    }

    @Test
    fun `calculateDistance - WEEKLY null dayOfWeek returns -1`() {
        val result = calculator.calculateDistance(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.WEEKLY, dayOfWeek = null,
            now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(-1, result)
    }

    @Test
    fun `calculateDistance - YEARLY future date returns positive`() {
        // 生日 6月25日，当前 6月20日，距离 5 天
        val result = calculator.calculateDistance(
            2000, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, now = LocalDate.of(2025, 6, 20)
        )
        assertEquals(5, result)
    }

    @Test
    fun `calculateDistance - YEARLY today returns 0`() {
        val result = calculator.calculateDistance(
            2000, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(0, result)
    }

    @Test
    fun `calculateDistance - YEARLY past date wraps to next year`() {
        // 生日 6月25日，当前 6月30日，距离到明年
        val result = calculator.calculateDistance(
            2000, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, now = LocalDate.of(2025, 6, 30)
        )
        assertTrue(result > 0)
        assertTrue(result < 366)
    }

    @Test
    fun `calculateDistance - MONTHLY same day returns 0`() {
        val result = calculator.calculateDistance(
            2025, 6, 15, CalendarType.SOLAR,
            RepeatType.MONTHLY, now = LocalDate.of(2025, 7, 15)
        )
        assertEquals(0, result)
    }

    @Test
    fun `calculateDistance - MONTHLY future day returns positive`() {
        val result = calculator.calculateDistance(
            2025, 6, 20, CalendarType.SOLAR,
            RepeatType.MONTHLY, now = LocalDate.of(2025, 7, 15)
        )
        assertEquals(5, result)
    }

    @Test
    fun `calculateDistance - exhausted returns -1`() {
        // 2025年开始，repeatCount=1，2026年已超出
        val result = calculator.calculateDistance(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, repeatCount = 1,
            now = LocalDate.of(2026, 6, 25)
        )
        assertEquals(-1, result)
    }

    @Test
    fun `calculateDistance - CUSTOM normal interval returns correct`() {
        // 每10天一次，起始 6月1日，当前 6月5日（已过4天），距离下一个周期 6 天
        val result = calculator.calculateDistance(
            2025, 6, 1, CalendarType.SOLAR,
            RepeatType.CUSTOM, repeatInterval = 10,
            now = LocalDate.of(2025, 6, 5)
        )
        assertEquals(6, result)
    }

    @Test
    fun `calculateDistance - CUSTOM on interval day returns 0`() {
        // 每10天一次，起始 6月1日，当前 6月11日（正好第10天）
        val result = calculator.calculateDistance(
            2025, 6, 1, CalendarType.SOLAR,
            RepeatType.CUSTOM, repeatInterval = 10,
            now = LocalDate.of(2025, 6, 11)
        )
        assertEquals(0, result)
    }

    @Test
    fun `calculateDistance - CUSTOM null interval returns -1`() {
        val result = calculator.calculateDistance(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.CUSTOM, repeatInterval = null,
            now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(-1, result)
    }

    @Test
    fun `calculateDistance - null month returns -1 for YEARLY`() {
        val result = calculator.calculateDistance(
            2025, null, 25, CalendarType.SOLAR,
            RepeatType.YEARLY, now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(-1, result)
    }

    @Test
    fun `calculateDistance - null day returns -1 for YEARLY`() {
        val result = calculator.calculateDistance(
            2025, 6, null, CalendarType.SOLAR,
            RepeatType.YEARLY, now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(-1, result)
    }

    // ========== calculateTargetYear 测试 ==========

    @Test
    fun `calculateTargetYear - future date returns current year`() {
        val result = calculator.calculateTargetYear(
            2000, 12, 25, CalendarType.SOLAR,
            LocalDate.of(2025, 6, 25)
        )
        assertEquals(2025, result)
    }

    @Test
    fun `calculateTargetYear - past date returns next year`() {
        val result = calculator.calculateTargetYear(
            2000, 1, 1, CalendarType.SOLAR,
            LocalDate.of(2025, 6, 25)
        )
        assertEquals(2026, result)
    }

    @Test
    fun `calculateTargetYear - null year returns current year or next`() {
        val result = calculator.calculateTargetYear(
            null, 6, 25, CalendarType.SOLAR,
            LocalDate.of(2025, 6, 25)
        )
        // 当天，应该返回当年
        assertTrue(result == 2025 || result == 2026)
    }

    @Test
    fun `calculateTargetYear - specific future year preserved`() {
        val result = calculator.calculateTargetYear(
            2030, 6, 25, CalendarType.SOLAR,
            LocalDate.of(2025, 6, 25)
        )
        assertEquals(2030, result)
    }

    @Test
    fun `calculateTargetYear - specific past year advances`() {
        val result = calculator.calculateTargetYear(
            2020, 6, 25, CalendarType.SOLAR,
            LocalDate.of(2025, 6, 25)
        )
        assertEquals(2025, result)
    }

    // ========== calculateDistance null year for CUSTOM ==========

    @Test
    fun `calculateDistance - null year returns -1 for CUSTOM`() {
        val result = calculator.calculateDistance(
            null, 6, 25, CalendarType.SOLAR,
            RepeatType.CUSTOM, repeatInterval = 10,
            now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(-1, result)
    }

    // ========== WEEKLY day matching edge cases ==========

    @Test
    fun `calculateDistance - WEEKLY Sunday returns correct distance`() {
        // 2025-06-25 is Wednesday, next Sunday is 4 days away
        val result = calculator.calculateDistance(
            2025, 6, 25, CalendarType.SOLAR,
            RepeatType.WEEKLY, dayOfWeek = DayOfWeek.SUNDAY,
            now = LocalDate.of(2025, 6, 25)
        )
        assertEquals(4, result)
    }

    // ========== Lunar month boundary ==========

    @Test
    fun `calculateLunarMonthlyDistance - current day past target looks to next month`() {
        // 如果当前农历日期大于目标日期，应该计算到下个月
        val result = calculator.calculateDistance(
            2025, 6, 15, CalendarType.LUNAR,
            RepeatType.MONTHLY, now = LocalDate.of(2025, 7, 20)
        )
        // 7月20日，农历六月十五已过，应返回到下个月农历六月十五的距离
        assertTrue(result > 0)
    }

    @Test
    fun `calculateLunarMonthlyDistance - current day before target returns positive`() {
        val result = calculator.calculateDistance(
            2025, 6, 20, CalendarType.LUNAR,
            RepeatType.MONTHLY, now = LocalDate.of(2025, 6, 10)
        )
        assertTrue(result > 0)
    }

    // ========== Invalid lunar date edge cases (crash prevention) ==========

    @Test
    fun `calculateDistance - YEARLY lunar day 30 clamps and returns positive distance`() {
        // 2026年农历8月只有29天，day=30 会钳位到29，距离计算应正常
        // year=2025, month=8, day=30, calendarType=LUNAR, now=2026-07-06
        val result = calculator.calculateDistance(
            2025, 8, 30, CalendarType.LUNAR,
            RepeatType.YEARLY, now = LocalDate.of(2026, 7, 6)
        )
        // Should not throw; should return positive distance after clamping
        assertTrue("Distance should be positive after clamping", result > 0)
    }

    @Test
    fun `calculateDistance - YEARLY valid lunar date returns positive distance`() {
        // 2025年农历8月有30天，8月15是有效日期
        val result = calculator.calculateDistance(
            2025, 8, 15, CalendarType.LUNAR,
            RepeatType.YEARLY, now = LocalDate.of(2025, 7, 6)
        )
        assertTrue(result > 0)
    }

    @Test
    fun `calculateTargetYear - lunar day 30 clamps and returns valid year`() {
        // 2026年农历8月只有29天，day=30 钳位到29后转换成功
        val result = calculator.calculateTargetYear(
            2025, 8, 30, CalendarType.LUNAR,
            LocalDate.of(2026, 7, 6)
        )
        // Should not throw; should return a valid target year (2026 or 2027)
        assertTrue("Target year should be valid after clamping", result >= 2026)
    }

    @Test
    fun `isRepeatExhausted - lunar day 30 clamps and computes correctly`() {
        // 2026年农历8月只有29天，day=30 钳位到29后正常计算
        val result = calculator.isRepeatExhausted(
            2025, 8, 30, CalendarType.LUNAR,
            RepeatType.YEARLY, null, 3,
            LocalDate.of(2026, 7, 6)
        )
        // Should not throw; repeatCount=3, only 2 occurrences passed → not exhausted
        assertFalse(result)
    }

    @Test
    fun `calculateCustomDistance - lunar day 30 clamps and returns distance`() {
        val result = calculator.calculateDistance(
            2025, 8, 30, CalendarType.LUNAR,
            RepeatType.CUSTOM, repeatInterval = 10,
            now = LocalDate.of(2026, 7, 6)
        )
        // Should not throw; should return actual distance after clamping (>= 0)
        assertTrue("Distance should be >= 0 after clamping", result >= 0)
    }

    @Test
    fun `toSolarString - lunar day 30 clamps and produces solar date`() {
        every { context.getString(any(), any()) } returns "2026-1-1"
        val result = calculator.toSolarString(
            2026, 8, 30, CalendarType.LUNAR
        )
        // Should not throw; should produce a valid solar date string after clamping
        assertTrue("Result should contain real solar date", result.isNotEmpty())
    }

    @Test
    fun `toLunarString - lunar day 30 clamps and produces lunar date`() {
        every { context.getString(any(), any()) } returns "八月初一"
        val result = calculator.toLunarString(
            2026, 8, 30, CalendarType.LUNAR
        )
        // Should not throw; should produce a valid lunar date string after clamping
        assertTrue("Result should contain real lunar date", result.isNotEmpty())
    }

    @Test
    fun `toSolarAndLunarString - lunar day 30 clamps and produces valid string`() {
        every { context.getString(any<Int>(), any<String>()) } returns "ok"
        val result = calculator.toSolarAndLunarString(
            2026, 8, 30, CalendarType.LUNAR
        )
        // Should not throw; should produce a valid combined string after clamping
        assertTrue("Result should be non-empty after clamping", result.isNotEmpty())
    }

    // ========== SOLAR type: secondary date shows same solar date ==========

    @Test
    fun `toSolarString - SOLAR type returns same solar date`() {
        every { context.getString(any<Int>(), any<String>()) } answers {
            val vararg = invocation.args[1]
            val dateStr = when (vararg) {
                is Array<*> -> vararg.firstOrNull() as? String ?: ""
                is String -> vararg
                else -> ""
            }
            String.format("阳历：%s", dateStr)
        }
        val result = calculator.toSolarString(2026, 5, 26, CalendarType.SOLAR)
        assertEquals("阳历：2026-5-26", result)
    }

    // ========== LUNAR type: secondary date shows solar conversion ==========

    @Test
    fun `toSolarString - LUNAR 2026-5-26 converts to solar 7-10`() {
        every { context.getString(any<Int>(), any<String>()) } answers {
            val vararg = invocation.args[1]
            val dateStr = when (vararg) {
                is Array<*> -> vararg.firstOrNull() as? String ?: ""
                is String -> vararg
                else -> ""
            }
            String.format("阳历：%s", dateStr)
        }
        val result = calculator.toSolarString(2026, 5, 26, CalendarType.LUNAR)
        assertEquals("阳历：2026-7-10", result)
    }

    @Test
    fun `toSolarString - LUNAR 2026-5-28 converts to solar 7-12`() {
        every { context.getString(any<Int>(), any<String>()) } answers {
            val vararg = invocation.args[1]
            val dateStr = when (vararg) {
                is Array<*> -> vararg.firstOrNull() as? String ?: ""
                is String -> vararg
                else -> ""
            }
            String.format("阳历：%s", dateStr)
        }
        val result = calculator.toSolarString(2026, 5, 28, CalendarType.LUNAR)
        assertEquals("阳历：2026-7-12", result)
    }

    @Test
    fun `toSolarString - LUNAR 2026-7-1 converts to solar 8-13`() {
        every { context.getString(any<Int>(), any<String>()) } answers {
            val vararg = invocation.args[1]
            val dateStr = when (vararg) {
                is Array<*> -> vararg.firstOrNull() as? String ?: ""
                is String -> vararg
                else -> ""
            }
            String.format("阳历：%s", dateStr)
        }
        val result = calculator.toSolarString(2026, 7, 1, CalendarType.LUNAR)
        assertEquals("阳历：2026-8-13", result)
    }

    // ========== ChineseCalendar direct conversion (2026 leap 6th month) ==========

    @Test
    fun `ChineseCalendar - LUNAR 2026-5-26 to SOLAR 7-10`() {
        val cal = ChineseCalendar(2026, 5, 26, CalendarType.LUNAR)
        assertEquals(2026, cal.solar.year)
        assertEquals(7, cal.solar.month)
        assertEquals(10, cal.solar.day)
    }

    @Test
    fun `ChineseCalendar - LUNAR 2026-5-28 to SOLAR 7-12`() {
        val cal = ChineseCalendar(2026, 5, 28, CalendarType.LUNAR)
        assertEquals(2026, cal.solar.year)
        assertEquals(7, cal.solar.month)
        assertEquals(12, cal.solar.day)
    }

    @Test
    fun `ChineseCalendar - LUNAR 2026-5-29 to SOLAR 7-13`() {
        val cal = ChineseCalendar(2026, 5, 29, CalendarType.LUNAR)
        assertEquals(2026, cal.solar.year)
        assertEquals(7, cal.solar.month)
        assertEquals(13, cal.solar.day)
    }

    // ========== buildSecondaryDate year consistency ==========

    @Test
    fun `buildSecondaryDate - LUNAR uses current year not stored year`() {
        // When holiday year=2025 (stored from last year) but now is 2026,
        // secondary solar date should use 2026, not 2025
        val builder = HolidayDescriptionBuilder(context, calculator)
        every { context.getString(any<Int>(), *anyVararg()) } answers {
            val fmt = "%d/%d"
            val a = invocation.args
            val v = if (a.size > 1) a[1] else null
            val argsArray = when (v) {
                is IntArray -> v
                is Array<*> -> v.filterIsInstance<Int>().toIntArray()
                else -> intArrayOf()
            }
            String.format(fmt, *argsArray.map { it }.toTypedArray())
        }

        // LUNAR 5/26 with stored year=2025 → secondary should be 2026 solar (7/10)
        val (_, secondary) = builder.buildDateLine(
            year = 2025, month = 5, day = 26,
            calendarType = CalendarType.LUNAR,
            repeatType = RepeatType.YEARLY, repeatInterval = null,
            dayOfWeek = null, repeatCount = null
        )

        assertEquals("7/10", secondary)
    }

    @Test
    fun `buildSecondaryDate - SOLAR shows lunar conversion`() {
        val builder = HolidayDescriptionBuilder(context, calculator)
        every { context.getString(any<Int>(), *anyVararg()) } answers {
            val fmt = "%d/%d"
            val a = invocation.args
            val v = if (a.size > 1) a[1] else null
            val argsArray = when (v) {
                is IntArray -> v
                is Array<*> -> v.filterIsInstance<Int>().toIntArray()
                else -> intArrayOf()
            }
            String.format(fmt, *argsArray.map { it }.toTypedArray())
        }

        // SOLAR 5/26 → secondary should be lunar date
        val (_, secondary) = builder.buildDateLine(
            year = null, month = 5, day = 26,
            calendarType = CalendarType.SOLAR,
            repeatType = RepeatType.YEARLY, repeatInterval = null,
            dayOfWeek = null, repeatCount = null
        )

        // Verify it's a non-empty Chinese lunar text (format depends on library)
        assertTrue("Secondary should be non-empty lunar text", secondary.isNotEmpty())
        assertFalse("Secondary should not be numeric", secondary.all { it.isDigit() || it == '/' })
    }
}
