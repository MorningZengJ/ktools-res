package com.morningzeng.ktools.utils.calendar

import com.morningzeng.ktools.enums.CalendarType
import com.nlf.calendar.LunarYear
import java.time.LocalDate
import kotlin.math.abs

/**
 * 中国日历门面类
 *
 * 提供公历/农历互转的统一入口。构造时自动进行双向转换。
 * 当 calendarType 为 LUNAR 且给定日超出当月实际天数时，自动钳位到当月最后一天。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class ChineseCalendar(
    year: Int,
    month: Int,
    day: Int,
    calendarType: CalendarType = CalendarType.SOLAR
) {
    /** 公历日期 */
    val solar: Solar

    /** 农历日期 */
    val lunar: Lunar

    /** LocalDate 表示（基于公历） */
    val date: LocalDate

    /** 农历日是否被钳位（当月实际天数不足） */
    val lunarDayClamped: Boolean

    /** 原始农历日（钳位前），仅 [lunarDayClamped] 为 true 时有意义 */
    val originalLunarDay: Int

    init {
        if (calendarType == CalendarType.SOLAR) {
            solar = Solar(year, month, day)
            lunar = solar.convert()
            lunarDayClamped = false
            originalLunarDay = day
        } else {
            // 钳位农历日到当月实际最大天数。
            // 农历月有 29 或 30 天；存储的 day 在当前年可能超出实际天数。
            val maxDay = LunarYear.fromYear(year).getMonth(month)?.dayCount ?: 30
            val clampedDay = day.coerceAtMost(maxDay)
            lunarDayClamped = day != clampedDay
            originalLunarDay = day
            lunar = Lunar(year, month, clampedDay)
            solar = lunar.convert()
        }
        date = LocalDate.of(solar.year, solar.month, solar.day)
    }

    /**
     * 通过 LocalDate 构造
     *
     * @param date 公历日期
     */
    constructor(date: LocalDate) : this(date.year, date.monthValue, date.dayOfMonth)

    /**
     * 计算与另一个日期的距离（天数）
     *
     * @param other 另一个日期
     * @return 距离天数（绝对值）
     */
    fun distance(other: ChineseCalendar): Int {
        return abs(other.date.toEpochDay() - this.date.toEpochDay()).toInt()
    }

    override fun toString(): String {
        return "$solar【$lunar】"
    }
}
