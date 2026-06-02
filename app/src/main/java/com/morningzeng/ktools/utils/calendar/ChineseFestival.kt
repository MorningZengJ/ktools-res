package com.morningzeng.ktools.utils.calendar

import androidx.annotation.StringRes
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import java.time.LocalDate

/**
 * 中国节日定义
 *
 * 农历节日通过 ChineseCalendar 动态计算公历日期，不硬编码。
 * 公历节日直接使用固定日期。
 * 节日按一年中的时间顺序排列。
 *
 * @author Morning Zeng
 * @since 2025-06-02
 */
enum class ChineseFestival(
    val calendarType: CalendarType,
    val month: Int,
    val day: Int,
    @StringRes val nameResId: Int
) {
    /** 元旦 — 公历 1/1 */
    NEW_YEAR(CalendarType.SOLAR, 1, 1, R.string.festival_new_year),

    /** 腊八节 — 农历 12/8 */
    LABA_FESTIVAL(CalendarType.LUNAR, 12, 8, R.string.festival_laba),

    /** 小年 — 农历 12/23 */
    LITTLE_NEW_YEAR(CalendarType.LUNAR, 12, 23, R.string.festival_little_new_year),

    /** 除夕 — 农历 12/末日，特殊处理 */
    CHINESE_NEW_YEAR_EVE(CalendarType.LUNAR, 12, 30, R.string.festival_chinese_new_year_eve),

    /** 春节 — 农历 1/1 */
    SPRING_FESTIVAL(CalendarType.LUNAR, 1, 1, R.string.festival_spring_festival),

    /** 元宵节 — 农历 1/15 */
    LANTERN_FESTIVAL(CalendarType.LUNAR, 1, 15, R.string.festival_lantern),

    /** 龙抬头 — 农历 2/2 */
    DRAGON_HEAD_RAISING(CalendarType.LUNAR, 2, 2, R.string.festival_dragon_head),

    /** 上巳节 — 农历 3/3 */
    SHANGSI_FESTIVAL(CalendarType.LUNAR, 3, 3, R.string.festival_shangsi),

    /** 端午节 — 农历 5/5 */
    DRAGON_BOAT_FESTIVAL(CalendarType.LUNAR, 5, 5, R.string.festival_dragon_boat),

    /** 七夕节 — 农历 7/7 */
    QIXI_FESTIVAL(CalendarType.LUNAR, 7, 7, R.string.festival_qixi),

    /** 中元节 — 农历 7/15 */
    GHOST_FESTIVAL(CalendarType.LUNAR, 7, 15, R.string.festival_ghost),

    /** 中秋节 — 农历 8/15 */
    MID_AUTUMN_FESTIVAL(CalendarType.LUNAR, 8, 15, R.string.festival_mid_autumn),

    /** 重阳节 — 农历 9/9 */
    DOUBLE_NINTH_FESTIVAL(CalendarType.LUNAR, 9, 9, R.string.festival_double_ninth),

    /** 寒衣节 — 农历 10/1 */
    CLOTHING_FESTIVAL(CalendarType.LUNAR, 10, 1, R.string.festival_clothing),

    /** 下元节 — 农历 10/15 */
    XIA_YUAN_FESTIVAL(CalendarType.LUNAR, 10, 15, R.string.festival_xia_yuan);

    companion object {

        /**
         * 获取所有中国节日的下一次出现日期
         *
         * @param fromDate 从该日期开始计算
         * @return 所有中国节日的下一次出现日期
         */
        fun getAllNextOccurrences(fromDate: LocalDate): List<FestivalDate> {
            return entries.map { festival ->
                getNextOccurrence(festival, fromDate)
            }
        }

        /**
         * 获取指定节日的下一次出现日期
         */
        private fun getNextOccurrence(festival: ChineseFestival, fromDate: LocalDate): FestivalDate {
            val date = when (festival.calendarType) {
                CalendarType.SOLAR -> getNextSolarOccurrence(festival, fromDate)
                CalendarType.LUNAR -> getNextLunarOccurrence(festival, fromDate)
            }
            return FestivalDate(festival, date)
        }

        /**
         * 公历节日：直接用固定日期
         */
        private fun getNextSolarOccurrence(festival: ChineseFestival, fromDate: LocalDate): LocalDate {
            val thisYear = safeDate(fromDate.year, festival.month, festival.day)
            return if (thisYear != null && thisYear >= fromDate) {
                thisYear
            } else {
                safeDate(fromDate.year + 1, festival.month, festival.day) ?: fromDate.plusYears(1)
            }
        }

        /**
         * 农历节日：用 ChineseCalendar 动态转换
         *
         * 算法：检查 fromDate.year-1、fromDate.year、fromDate.year+1 三个农历年份，
         * 返回满足 >= fromDate 的最早日期。
         *
         * 需要检查 3 个农历年份的原因：农历年末（10-12月）的公历对应日期在下一年，
         * 当 fromDate 在公历年初时，农历前一年的年末节日可能是最近的。
         *
         * 除夕特殊处理：农历 12 月可能只有 29 天，需尝试 30 和 29。
         */
        private fun getNextLunarOccurrence(festival: ChineseFestival, fromDate: LocalDate): LocalDate {
            val candidates = mutableListOf<LocalDate>()

            for (lunarYear in (fromDate.year - 1)..(fromDate.year + 1)) {
                val solarDate = lunarToSolar(lunarYear, festival)
                if (solarDate != null && solarDate >= fromDate) {
                    candidates.add(solarDate)
                }
            }

            return candidates.minOrNull() ?: fromDate.plusYears(1)
        }

        /**
         * 将农历节日转为公历日期
         *
         * @param solarYear 公历年份（用作农历年份的参考）
         * @param festival 节日定义
         * @return 公历日期，转换失败返回 null
         */
        private fun lunarToSolar(solarYear: Int, festival: ChineseFestival): LocalDate? {
            // 除夕特殊处理：尝试 30 和 29
            if (festival == CHINESE_NEW_YEAR_EVE) {
                return lunarToSolar(solarYear, 12, 30)
                    ?: lunarToSolar(solarYear, 12, 29)
            }
            return lunarToSolar(solarYear, festival.month, festival.day)
        }

        /**
         * 将农历日期转为公历日期
         */
        private fun lunarToSolar(lunarYear: Int, lunarMonth: Int, lunarDay: Int): LocalDate? {
            return try {
                val cal = ChineseCalendar(lunarYear, lunarMonth, lunarDay, CalendarType.LUNAR)
                cal.date
            } catch (e: Exception) {
                null
            }
        }

        /**
         * 安全创建 LocalDate，处理无效日期
         */
        private fun safeDate(year: Int, month: Int, day: Int): LocalDate? {
            return try {
                LocalDate.of(year, month, day)
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * 节日日期结果
     */
    data class FestivalDate(
        val festival: ChineseFestival,
        val date: LocalDate
    )
}
