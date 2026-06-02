package com.morningzeng.ktools.utils.calendar

import com.morningzeng.ktools.enums.CalendarType
import java.time.LocalDate
import kotlin.math.abs

/**
 * 中国日历门面类
 *
 * 提供公历/农历互转的统一入口。构造时自动进行双向转换。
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

    init {
        if (calendarType == CalendarType.SOLAR) {
            solar = Solar(year, month, day)
            lunar = solar.convert()
        } else {
            lunar = Lunar(year, month, day)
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
