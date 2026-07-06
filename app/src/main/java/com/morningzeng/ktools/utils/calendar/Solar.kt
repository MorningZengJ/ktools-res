package com.morningzeng.ktools.utils.calendar

import com.nlf.calendar.Lunar as LibLunar
import com.nlf.calendar.Solar as LibSolar

/**
 * 公历日期表示
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
data class Solar(
    val year: Int,
    val month: Int,
    val day: Int
) {

    init {
        require(year in 1900..2100) { "公历年份超出支持范围：$year，支持范围为 1900-2100" }
        require(month in 1..12) { "月份必须在 1-12 之间：$month" }
        require(day in 1..31) { "日期必须在 1-31 之间：$day" }
    }

    /**
     * 转换为农历日期
     *
     * @return 对应的农历日期
     */
    fun convert(): Lunar {
        val libSolar = LibSolar.fromYmd(year, month, day)
        val libLunar = libSolar.lunar
        val libMonth = libLunar.month
        return Lunar(
            year = libLunar.year,
            month = if (libMonth < 0) -libMonth else libMonth,
            day = libLunar.day,
            leap = libMonth < 0
        )
    }

    override fun toString(): String {
        return "$year-$month-$day"
    }
}
