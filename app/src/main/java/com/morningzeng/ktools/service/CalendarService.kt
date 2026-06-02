package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import java.time.LocalDate
import java.time.Year
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 日历转换服务
 *
 * 封装日历转换、日期计算和描述生成逻辑。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Singleton
class CalendarService @Inject constructor() {

    /**
     * 转换为公历字符串
     *
     * @param year 年份（可选）
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @return 公历字符串，格式为 "阳历：yyyy-MM-dd"
     */
    fun toSolarString(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType
    ): String {
        val msg = if (month == null || day == null) "" else {
            val chineseCalendar = ChineseCalendar(year ?: Year.now().value, month, day, calendarType)
            chineseCalendar.solar.toString()
        }
        return "阳历：$msg"
    }

    /**
     * 转换为农历字符串
     *
     * @param year 年份（可选）
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @return 农历字符串，格式为 "阴历：xxxx年x月xx日"
     */
    fun toLunarString(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType
    ): String {
        val msg = if (month == null || day == null) "" else {
            val chineseCalendar = ChineseCalendar(year ?: Year.now().value, month, day, calendarType)
            chineseCalendar.lunar.toString()
        }
        return "阴历：$msg"
    }

    /**
     * 获取日期字符串
     *
     * @param year 年份（可选）
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @return 日期字符串
     */
    fun toDateString(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType
    ): String {
        return if (calendarType == CalendarType.SOLAR) {
            toSolarString(year, month, day, calendarType)
        } else {
            toLunarString(year, month, day, calendarType)
        }
    }

    /**
     * 计算距离天数
     *
     * @param year 年份（可选）
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @param now 当前日期（默认为今天）
     * @return 距离天数
     */
    fun calculateDistance(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        now: LocalDate = LocalDate.now()
    ): Int {
        if (month == null || day == null) return -1

        val targetYear = calculateTargetYear(year, month, day, calendarType, now)
        val targetCalendar = ChineseCalendar(targetYear, month, day, calendarType)
        val nowCalendar = ChineseCalendar(now)

        return nowCalendar.distance(targetCalendar)
    }

    /**
     * 计算目标年份
     *
     * @param year 年份（可选）
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @param now 当前日期
     * @return 目标年份
     */
    private fun calculateTargetYear(
        year: Int?,
        month: Int,
        day: Int,
        calendarType: CalendarType,
        now: LocalDate
    ): Int {
        val targetYear = if (year == null) now.year else {
            if (year < now.year) now.year else year
        }
        val holiday = ChineseCalendar(targetYear, month, day, calendarType).date
        return if (now.isAfter(holiday)) targetYear + 1 else targetYear
    }

    /**
     * 获取描述（无国际化）
     *
     * @param title 标题
     * @param year 年份（可选）
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @return 描述字符串
     */
    fun getDescription(
        title: String,
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType
    ): String {
        val now = LocalDate.now()
        val targetYear = calculateTargetYear(year, month!!, day!!, calendarType, now)
        val calendar = ChineseCalendar(targetYear, month, day, calendarType)
        val distance = calculateDistance(year, month, day, calendarType, now)

        val anniversary = if (year == null) "" else {
            "，${targetYear - year} 周年"
        }

        if (distance == 0) {
            return "今天是$title$anniversary"
        }

        return "距离${title}【阳历：${calendar.solar}，阴历：${calendar.lunar}$anniversary】还有 $distance 天"
    }

    /**
     * 获取描述（有国际化）
     *
     * @param context 上下文
     * @param title 标题
     * @param year 年份（可选）
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @return 描述字符串
     */
    fun getDescription(
        context: Context,
        title: String,
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType
    ): String {
        val now = LocalDate.now()
        val targetYear = calculateTargetYear(year, month!!, day!!, calendarType, now)
        val calendar = ChineseCalendar(targetYear, month, day, calendarType)
        val distance = calculateDistance(year, month, day, calendarType, now)

        val anniversary = if (year == null) "" else {
            context.getString(R.string.holiday_desc_anniversary, targetYear - year)
        }

        if (distance == 0) {
            return context.getString(R.string.holiday_desc_today, title, anniversary)
        }

        return context.getString(
            R.string.holiday_desc_distance,
            title,
            calendar.solar,
            calendar.lunar,
            anniversary,
            distance
        )
    }

    /**
     * 获取公历和农历字符串组合
     *
     * @param year 年份
     * @param month 月份
     * @param day 日期
     * @param calendarType 日历类型
     * @return 公历和农历字符串，以换行符分隔
     */
    fun toSolarAndLunarString(
        year: Int,
        month: Int,
        day: Int,
        calendarType: CalendarType
    ): String {
        val chineseCalendar = ChineseCalendar(year, month, day, calendarType)
        return "阳历：${chineseCalendar.solar}\n阴历：${chineseCalendar.lunar}"
    }
}
