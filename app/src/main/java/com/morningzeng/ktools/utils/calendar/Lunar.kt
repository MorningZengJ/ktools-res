package com.morningzeng.ktools.utils.calendar

import com.nlf.calendar.Lunar as LibLunar
import com.nlf.calendar.Solar as LibSolar
import com.nlf.calendar.LunarYear
import com.nlf.calendar.LunarMonth

/**
 * 农历日期表示
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
data class Lunar(
    val year: Int,
    val month: Int,
    val day: Int,
    val leap: Boolean = false
) {

    companion object {
        /** 农历数字表示 */
        private val LUNAR_YEAR_BASE = arrayOf(
            "〇", "一", "二", "三", "四", "五", "六", "七", "八", "九"
        )

        /** 农历月份表示 */
        private val LUNAR_MONTH = arrayOf(
            "正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊"
        )

        /** 农历日期表示 */
        private val LUNAR_DAY = arrayOf(
            "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
            "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
            "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
        )

        /** 农历日期数组长度 */
        private const val LUNAR_DAY_COUNT = 30

        private const val MIN_YEAR = 1900
        private const val MAX_YEAR = 2100
    }

    init {
        require(year in MIN_YEAR..MAX_YEAR) { "农历年份超出支持范围：$year，支持范围为 $MIN_YEAR-$MAX_YEAR" }
        require(month in 1..12) { "农历月份必须在 1-12 之间：$month" }
        require(day in 1..30) { "农历日期必须在 1-30 之间：$day" }
        // 注意：ChineseCalendar 会在构造 Lunar 前自动钳位 day 到当月实际最大天数。
        // 直接构造 Lunar 的调用者需自行处理 day 超出当月天数的情况。
        val libMonth = LunarYear.fromYear(year).getMonth(if (leap) -month else month)
        if (libMonth != null) {
            require(day <= libMonth.dayCount) {
                "农历${year}年${month}月只有${libMonth.dayCount}天，不能设为${day}日"
            }
        }
    }

    /**
     * 转换为公历日期
     *
     * @return 对应的公历日期
     */
    fun convert(): Solar {
        val libLunar = LibLunar.fromYmd(year, if (leap) -month else month, day)
        val libSolar = libLunar.solar
        return Solar(libSolar.year, libSolar.month, libSolar.day)
    }

    override fun toString(): String {
        return toString(false)
    }

    /**
     * 转换为中文字符串表示
     *
     * @param showYear 是否显示年份
     * @return 中文字符串
     */
    @Suppress("MemberVisibilityCanBePrivate")
    fun toString(showYear: Boolean = false): String {
        val yearStr = year.toString().map {
            LUNAR_YEAR_BASE[it.toString().toInt()]
        }.joinToString(separator = "")

        val dayIndex = (day - 1).coerceIn(0, LUNAR_DAY_COUNT - 1)
        val monthStr = LUNAR_MONTH[month - 1]
        val leapStr = if (leap) "闰" else ""
        val dayStr = LUNAR_DAY[dayIndex]

        return "${if (showYear) "${yearStr}年" else ""}${monthStr}${leapStr}月${dayStr}"
    }
}
