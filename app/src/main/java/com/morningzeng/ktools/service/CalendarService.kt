package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.TopBarTitleData
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 日历转换服务（门面）
 *
 * 组合 CalendarCalculator（距离计算）和 HolidayDescriptionBuilder（文案生成），
 * 并提供 TopBar 标题生成能力。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Singleton
class CalendarService @Inject constructor(
    private val calculator: CalendarCalculator,
    private val descriptionBuilder: HolidayDescriptionBuilder
) {

    // ==================== 委托给 CalendarCalculator ====================

    fun toSolarString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType): String =
        calculator.toSolarString(year, month, day, calendarType)

    fun toLunarString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType): String =
        calculator.toLunarString(year, month, day, calendarType)

    fun toDateString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType): String =
        calculator.toDateString(year, month, day, calendarType)

    fun toSolarAndLunarString(year: Int, month: Int, day: Int, calendarType: CalendarType): String =
        calculator.toSolarAndLunarString(year, month, day, calendarType)

    fun calculateDistance(
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null,
        now: LocalDate = LocalDate.now()
    ): Int = calculator.calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)

    /** 简化版距离计算（仅需公历/农历类型） */
    fun calculateDistance(year: Int?, month: Int?, day: Int?, calendarType: CalendarType): Int =
        calculator.calculateDistance(year, month, day, calendarType)

    // ==================== 委托给 HolidayDescriptionBuilder ====================

    fun getDescription(
        title: String,
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): String = descriptionBuilder.getDescription(title, year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)

    fun getDescription(
        context: Context,
        title: String,
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): String = descriptionBuilder.getDescription(context, title, year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)

    fun getDescriptionPair(
        title: String,
        year: Int?, month: Int?, day: Int?,
        tags: List<HolidayTag>,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): Pair<String, String> = descriptionBuilder.getDescriptionPair(title, year, month, day, tags, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)

    fun getNotificationEmoji(title: String, tags: List<HolidayTag>): String =
        descriptionBuilder.getNotificationEmoji(title, tags)

    // ==================== TopBar 标题 ====================

    /**
     * 获取 TopBar 标题数据
     *
     * @param holidays 节假日列表
     * @param holidayTagsMap 节假日标签映射
     * @return TopBar 标题数据
     */
    fun getTopBarTitleData(
        holidays: List<Holiday>,
        holidayTagsMap: Map<Long, List<HolidayTag>> = emptyMap()
    ): TopBarTitleData {
        val now = LocalDate.now()
        val todayCalendar = ChineseCalendar(now)

        // 主日期行：6月3日 · 四月十八
        val primaryLine = "${now.monthValue}月${now.dayOfMonth}日 · ${todayCalendar.lunar.toString(false)}"

        // 查找今日节日
        val todayHolidays = holidays.filter { holiday ->
            calculateDistance(
                holiday.year, holiday.month, holiday.day,
                holiday.calendarType, holiday.repeatType,
                holiday.repeatInterval, holiday.dayOfWeek,
                holiday.repeatCount
            ) == 0
        }

        if (todayHolidays.isNotEmpty()) {
            val first = todayHolidays.first()
            val firstTags = holidayTagsMap[first.id] ?: emptyList()
            val firstTagNames = firstTags.map { it.name }.toSet()
            val emoji = getNotificationEmoji(first.title, firstTags)
            val names = todayHolidays.joinToString("、") { it.title }

            val secondaryLine = when {
                firstTagNames.contains(Constants.TagNames.BIRTHDAY) ->
                    "$emoji ${names}今天生日"
                descriptionBuilder.isMemorialFestival(first.title, firstTagNames) ->
                    "$emoji 今日${names}，缅怀先人"
                descriptionBuilder.isElderlyFestival(first.title) ->
                    "$emoji 今日${names}，敬老爱老"
                firstTagNames.contains(Constants.TagNames.SOLAR_TERM) ->
                    "$emoji 今日${names}"
                else ->
                    "$emoji ${names}快乐！"
            }
            return TopBarTitleData(primaryLine, secondaryLine)
        }

        // 查找最近节日（7天内）
        val upcomingHolidays = holidays.mapNotNull { holiday ->
            val distance = calculateDistance(
                holiday.year, holiday.month, holiday.day,
                holiday.calendarType, holiday.repeatType,
                holiday.repeatInterval, holiday.dayOfWeek,
                holiday.repeatCount
            )
            if (distance in 1..7) holiday to distance else null
        }.sortedBy { it.second }

        if (upcomingHolidays.isNotEmpty()) {
            val (holiday, distance) = upcomingHolidays.first()
            val holidayTags = holidayTagsMap[holiday.id] ?: emptyList()
            val emoji = getNotificationEmoji(holiday.title, holidayTags)

            val secondaryLine = when (distance) {
                1 -> "$emoji 明天就是${holiday.title}了"
                else -> "$emoji ${holiday.title}还有 $distance 天"
            }
            return TopBarTitleData(primaryLine, secondaryLine)
        }

        return TopBarTitleData(primaryLine)
    }
}
