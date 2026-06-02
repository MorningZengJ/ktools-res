package com.morningzeng.ktools.utils.calendar

/**
 * 公历日期表示
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
data class Solar(override val year: Int, override val month: Int, override val day: Int) :
    BaseCalendar(year, month, day) {

    init {
        validateYear(year)
    }

    /**
     * 转换为农历日期
     *
     * @return 对应的农历日期
     */
    fun convert(): Lunar {
        var index = year - solar11[0]
        val data = (year shl 9) or (month shl 5) or day
        if (data < solar11[index]) {
            index--
        }
        val solar11Value: Int = solar11[index]
        val y = getBitInt(solar11Value, 12, 9)
        val m = getBitInt(solar11Value, 4, 5)
        val d = getBitInt(solar11Value, 5, 0)

        var offset = solarToInt(year, month, day) - solarToInt(y, m, d)
        val days = lunarMonthDays[index]
        val leap = getBitInt(days, 4, 13)

        val lunarY = index + solar11[0]
        var lunarM = 1

        offset += 1
        (0..12).forEach {
            val dm = if (getBitInt(days, 1, 12 - it) == 1) 30 else 29
            if (offset > dm) {
                lunarM++
                offset -= dm
            } else {
                return@forEach
            }
        }
        val lunarD: Int = offset.toInt()

        if (leap != 0 && lunarM > leap) {
            lunarM -= 1
            if (lunarM == leap) {
                return Lunar(lunarY, lunarM, lunarD, true)
            }
        }
        return Lunar(lunarY, lunarM, lunarD)
    }

    override fun toString(): String {
        return "$year-$month-$day"
    }
}
