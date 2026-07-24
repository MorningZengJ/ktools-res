package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.utils.Logger
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek as JavaDayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 日历计算器
 *
 * 负责日期格式化和距离天数计算，纯逻辑无 UI 依赖。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class CalendarCalculator @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "CalendarCalculator"
    }

    /**
     * ChineseCalendar 缓存键
     */
    private data class CalendarCacheKey(
        val year: Int,
        val month: Int,
        val day: Int,
        val calendarType: CalendarType
    )

    /**
     * ChineseCalendar LRU 缓存，避免重复创建昂贵的农历转换对象。
     * 容量 200，足够覆盖 ~100 个节假日 + 24 节气 + 16 节日 + 日期选择器使用。
     */
    private val calendarCache = Collections.synchronizedMap(object :
        LinkedHashMap<CalendarCacheKey, ChineseCalendar>(200, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CalendarCacheKey, ChineseCalendar>?): Boolean =
            size > 200
    })

    /**
     * 获取缓存的 ChineseCalendar 实例
     */
    private fun getCachedCalendar(
        year: Int, month: Int, day: Int, calendarType: CalendarType
    ): ChineseCalendar {
        val key = CalendarCacheKey(year, month, day, calendarType)
        return calendarCache.getOrPut(key) {
            ChineseCalendar(year, month, day, calendarType)
        }
    }

    /**
     * 通过 LocalDate 获取缓存的 ChineseCalendar 实例
     */
    private fun getCachedCalendar(date: LocalDate): ChineseCalendar {
        return getCachedCalendar(date.year, date.monthValue, date.dayOfMonth, CalendarType.SOLAR)
    }

    /**
     * 转换为公历字符串
     *
     * @param showYear 是否显示年份，默认 true 保持向后兼容
     */
    fun toSolarString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType, showYear: Boolean = true): String {
        val msg = if (month == null || day == null) "" else {
            if (showYear) {
                val y = year ?: Year.now().value
                val chineseCalendar = try {
                    getCachedCalendar(y, month, day, calendarType)
                } catch (e: Exception) {
                    Logger.w(TAG, "toSolarString 失败: year=$y, month=$month, day=$day, type=$calendarType", e)
                    return context.getString(R.string.holiday_desc_solar, "")
                }
                chineseCalendar.solar.toString()
            } else {
                context.getString(R.string.holiday_date_monthly_format_no_prefix, month, day)
            }
        }
        return context.getString(R.string.holiday_desc_solar, msg)
    }

    /**
     * 转换为农历字符串
     *
     * @param showYear 是否显示年份，默认 true 保持向后兼容
     */
    fun toLunarString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType, showYear: Boolean = true): String {
        val msg = if (month == null || day == null) "" else {
            val y = year ?: Year.now().value
            val chineseCalendar = try {
                getCachedCalendar(y, month, day, calendarType)
            } catch (e: Exception) {
                Logger.w(TAG, "toLunarString 失败: year=$y, month=$month, day=$day, type=$calendarType", e)
                return context.getString(R.string.holiday_desc_lunar, "")
            }
            chineseCalendar.lunar.toString(showYear)
        }
        return context.getString(R.string.holiday_desc_lunar, msg)
    }

    /**
     * 获取日期字符串
     *
     * @param showYear 是否显示年份，默认 true 保持向后兼容
     */
    fun toDateString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType, showYear: Boolean = true): String {
        return if (calendarType == CalendarType.SOLAR) {
            toSolarString(year, month, day, calendarType, showYear)
        } else {
            toLunarString(year, month, day, calendarType, showYear)
        }
    }

    /**
     * 获取公历和农历字符串组合
     */
    fun toSolarAndLunarString(year: Int, month: Int, day: Int, calendarType: CalendarType, showYear: Boolean = true): String {
        val chineseCalendar = try {
            getCachedCalendar(year, month, day, calendarType)
        } catch (e: Exception) {
            Logger.w(TAG, "toSolarAndLunarString 失败: year=$year, month=$month, day=$day, type=$calendarType", e)
            return ""
        }
        val solarText = if (showYear) {
            chineseCalendar.solar.toString()
        } else {
            context.getString(R.string.holiday_date_monthly_format_no_prefix, chineseCalendar.solar.month, chineseCalendar.solar.day)
        }
        val solar = context.getString(R.string.holiday_desc_solar, solarText)
        val lunar = context.getString(R.string.holiday_desc_lunar, chineseCalendar.lunar.toString(showYear))
        return "$solar\n$lunar"
    }

    /**
     * 判断循环是否已用尽
     *
     * @param repeatCount 循环次数（null/0 = 无限循环）
     * @return true 表示已用尽，不再计算距离
     */
    fun isRepeatExhausted(
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType, repeatType: RepeatType,
        repeatInterval: Int?, repeatCount: Int?,
        now: LocalDate
    ): Boolean {
        if (repeatCount == null || repeatCount <= 0) return false
        if (year == null || month == null || day == null) return false

        val startDate = if (calendarType == CalendarType.LUNAR) {
            try {
                getCachedCalendar(year, month, day, CalendarType.LUNAR).date
            } catch (e: Exception) {
                Logger.w(TAG, "isRepeatExhausted 失败: year=$year, month=$month, day=$day, type=$calendarType", e)
                return false
            }
        } else {
            LocalDate.of(year, month, day)
        }

        if (now.isBefore(startDate)) return false

        val currentOccurrence = when (repeatType) {
            RepeatType.YEARLY -> now.year - startDate.year + 1
            RepeatType.MONTHLY -> {
                val monthsDiff = (now.year - startDate.year) * 12 + (now.monthValue - startDate.monthValue)
                monthsDiff + 1
            }
            RepeatType.WEEKLY -> {
                val daysBetween = now.toEpochDay() - startDate.toEpochDay()
                (daysBetween / 7 + 1).toInt()
            }
            RepeatType.DAILY -> {
                (now.toEpochDay() - startDate.toEpochDay() + 1).toInt()
            }
            RepeatType.CUSTOM -> {
                if (repeatInterval == null || repeatInterval <= 0) return false
                val daysBetween = now.toEpochDay() - startDate.toEpochDay()
                (daysBetween / repeatInterval + 1).toInt()
            }
        }

        return currentOccurrence > repeatCount
    }

    /**
     * 计算距离天数
     */
    fun calculateDistance(
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null,
        now: LocalDate = LocalDate.now()
    ): Int {
        if (isRepeatExhausted(year, month, day, calendarType, repeatType, repeatInterval, repeatCount, now)) {
            return -1
        }
        return when (repeatType) {
            RepeatType.YEARLY -> calculateYearlyDistance(year, month, day, calendarType, now)
            RepeatType.MONTHLY -> calculateMonthlyDistance(day, calendarType, now)
            RepeatType.WEEKLY -> calculateWeeklyDistance(dayOfWeek, now)
            RepeatType.DAILY -> 0
            RepeatType.CUSTOM -> calculateCustomDistance(year, month, day, calendarType, repeatInterval, now)
        }
    }

    /**
     * 计算目标年份
     */
    fun calculateTargetYear(year: Int?, month: Int, day: Int, calendarType: CalendarType, now: LocalDate): Int {
        val targetYear = if (year == null) now.year else {
            if (year < now.year) now.year else year
        }
        val holiday = try {
            getCachedCalendar(targetYear, month, day, calendarType).date
        } catch (e: Exception) {
            Logger.w(TAG, "calculateTargetYear 失败: targetYear=$targetYear, month=$month, day=$day, type=$calendarType", e)
            return now.year
        }
        return if (now.isAfter(holiday)) targetYear + 1 else targetYear
    }

    // ==================== 私有计算方法 ====================

    private fun calculateYearlyDistance(
        year: Int?, month: Int?, day: Int?, calendarType: CalendarType, now: LocalDate
    ): Int {
        if (month == null || day == null) return -1
        val targetYear = calculateTargetYear(year, month, day, calendarType, now)
        val targetCalendar = try {
            getCachedCalendar(targetYear, month, day, calendarType)
        } catch (e: Exception) {
            Logger.w(TAG, "calculateYearlyDistance 失败: targetYear=$targetYear, month=$month, day=$day, type=$calendarType", e)
            return -1
        }
        val nowCalendar = getCachedCalendar(now)
        return nowCalendar.distance(targetCalendar)
    }

    private fun calculateMonthlyDistance(day: Int?, calendarType: CalendarType, now: LocalDate): Int {
        if (day == null) return -1
        return if (calendarType == CalendarType.LUNAR) {
            calculateLunarMonthlyDistance(day, now)
        } else {
            calculateSolarMonthlyDistance(day, now)
        }
    }

    private fun calculateSolarMonthlyDistance(day: Int, now: LocalDate): Int {
        var targetMonth = now.monthValue
        var targetYear = now.year
        val lastDayOfCurrentMonth = YearMonth.of(targetYear, targetMonth).lengthOfMonth()
        val currentMonthDay = minOf(day, lastDayOfCurrentMonth)
        val currentDate = LocalDate.of(targetYear, targetMonth, currentMonthDay)

        if (now.isBefore(currentDate) || now.isEqual(currentDate)) {
            return now.until(currentDate).days
        }

        targetMonth++
        if (targetMonth > 12) {
            targetMonth = 1
            targetYear++
        }

        val lastDayOfTargetMonth = YearMonth.of(targetYear, targetMonth).lengthOfMonth()
        val targetDay = minOf(day, lastDayOfTargetMonth)
        val targetDate = LocalDate.of(targetYear, targetMonth, targetDay)
        return now.until(targetDate).days
    }

    private fun calculateLunarMonthlyDistance(day: Int, now: LocalDate): Int {
        val nowCalendar = getCachedCalendar(now)
        val currentLunarDay = nowCalendar.lunar.day
        if (currentLunarDay == day) return 0

        val currentLunarMonth = nowCalendar.lunar.month
        val currentLunarYear = nowCalendar.lunar.year

        try {
            val targetCalendar = getCachedCalendar(currentLunarYear, currentLunarMonth, day, CalendarType.LUNAR)
            val distance = nowCalendar.distance(targetCalendar)
            if (distance > 0) return distance
        } catch (e: Exception) {
            Logger.w(TAG, "calculateLunarMonthlyDistance 失败: day=$day, month=$currentLunarMonth, year=$currentLunarYear", e)
        }

        var nextLunarMonth = currentLunarMonth + 1
        var nextLunarYear = currentLunarYear
        if (nextLunarMonth > 12) {
            nextLunarMonth = 1
            nextLunarYear++
        }

        return try {
            val targetCalendar = getCachedCalendar(nextLunarYear, nextLunarMonth, day, CalendarType.LUNAR)
            nowCalendar.distance(targetCalendar)
        } catch (e: Exception) {
            Logger.w(TAG, "calculateLunarMonthlyDistance fallback 失败: day=$day, month=$nextLunarMonth, year=$nextLunarYear", e)
            -1
        }
    }

    private fun calculateWeeklyDistance(dayOfWeek: DayOfWeek?, now: LocalDate): Int {
        if (dayOfWeek == null) return -1
        val targetDayOfWeek = when (dayOfWeek) {
            DayOfWeek.MONDAY -> JavaDayOfWeek.MONDAY
            DayOfWeek.TUESDAY -> JavaDayOfWeek.TUESDAY
            DayOfWeek.WEDNESDAY -> JavaDayOfWeek.WEDNESDAY
            DayOfWeek.THURSDAY -> JavaDayOfWeek.THURSDAY
            DayOfWeek.FRIDAY -> JavaDayOfWeek.FRIDAY
            DayOfWeek.SATURDAY -> JavaDayOfWeek.SATURDAY
            DayOfWeek.SUNDAY -> JavaDayOfWeek.SUNDAY
        }
        val currentDayOfWeek = now.dayOfWeek
        val daysUntil = (targetDayOfWeek.value - currentDayOfWeek.value + 7) % 7
        return if (daysUntil == 0 && now.dayOfWeek == targetDayOfWeek) 0 else daysUntil
    }

    private fun calculateCustomDistance(
        year: Int?, month: Int?, day: Int?, calendarType: CalendarType,
        repeatInterval: Int?, now: LocalDate
    ): Int {
        if (year == null || month == null || day == null || repeatInterval == null || repeatInterval <= 0) return -1

        val startDate = if (calendarType == CalendarType.LUNAR) {
            try {
                getCachedCalendar(year, month, day, CalendarType.LUNAR).date
            } catch (e: Exception) {
                Logger.w(TAG, "calculateCustomDistance 失败: year=$year, month=$month, day=$day, type=$calendarType", e)
                return -1
            }
        } else {
            LocalDate.of(year, month, day)
        }

        val daysSinceStart = startDate.toEpochDay() - now.toEpochDay()
        if (daysSinceStart > 0) return daysSinceStart.toInt()

        val absDaysSinceStart = Math.abs(daysSinceStart).toInt()
        val remainder = absDaysSinceStart % repeatInterval
        return if (remainder == 0) 0 else repeatInterval - remainder
    }
}
