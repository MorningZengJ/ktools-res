package com.morningzeng.ktools.utils.calendar

/**
 * 农历日期表示
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
data class Lunar(
    override val year: Int,
    override val month: Int,
    override val day: Int,
    val leap: Boolean = false,
) : BaseCalendar(year, month, day) {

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
    }

    init {
        validateYear(year)
        require(month in 1..12) { "农历月份必须在 1-12 之间：$month" }
        require(day in 1..30) { "农历日期必须在 1-30 之间：$day" }
    }

    /**
     * 转换为公历日期
     *
     * @return 对应的公历日期
     */
    fun convert(): Solar {
        val days = lunarMonthDays[year - lunarMonthDays[0]]
        val leap = getBitInt(days, 4, 13)
        var loopend = leap
        if (!this.leap) {
            loopend = month - (if (month <= leap || leap == 0) 1 else 0)
        }
        var offset = 0
        (0..<loopend).forEach {
            offset += if (getBitInt(days, 1, 12 - it) == 1) 30 else 29
        }
        offset += day

        val solar11Value = solar11[year - solar11[0]]
        val y = getBitInt(solar11Value, 12, 9)
        val m = getBitInt(solar11Value, 4, 5)
        val d = getBitInt(solar11Value, 5, 0)

        return solarFromInt(solarToInt(y, m, d) + offset - 1)
    }

    /**
     * 从整数表示转换为公历日期
     *
     * @param value 整数表示
     * @return 公历日期
     */
    private fun solarFromInt(value: Long): Solar {
        var y = (10_000 * value + 14_780) / 3_652_425
        var ddd = value - (365 * y + y / 4 - y / 100 + y / 400)
        if (ddd < 0) {
            y--
            ddd = value - (365 * y + y / 4 - y / 100 + y / 400)
        }
        val mi = (100 * ddd + 52) / 3_060
        val mm = (mi + 2) % 12 + 1
        y += (mi + 2) / 12
        val dd = ddd - (mi * 306 + 5) / 10 + 1
        return Solar(y.toInt(), mm.toInt(), dd.toInt())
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
        val yearStr = this.year.toString().map {
            LUNAR_YEAR_BASE[it.toString().toInt()]
        }.joinToString(separator = "")

        val dayIndex = (this.day - 1).coerceIn(0, LUNAR_DAY_COUNT - 1)
        val monthStr = LUNAR_MONTH[this.month - 1]
        val leapStr = if (leap) "润" else ""
        val dayStr = LUNAR_DAY[dayIndex]

        return "${if (showYear) "${yearStr}年" else ""}${monthStr}${leapStr}月${dayStr}"
    }
}
