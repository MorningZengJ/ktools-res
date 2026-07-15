package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.TopBarTitleData
import dagger.hilt.android.qualifiers.ApplicationContext
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.DescriptionResult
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
    @param:ApplicationContext private val context: Context,
    private val calculator: CalendarCalculator,
    private val descriptionBuilder: HolidayDescriptionBuilder
) {

    // ==================== 委托给 CalendarCalculator ====================

    fun toSolarString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType, showYear: Boolean = true): String =
        calculator.toSolarString(year, month, day, calendarType, showYear)

    fun toLunarString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType, showYear: Boolean = true): String =
        calculator.toLunarString(year, month, day, calendarType, showYear)

    fun toDateString(year: Int?, month: Int?, day: Int?, calendarType: CalendarType, showYear: Boolean = true): String =
        calculator.toDateString(year, month, day, calendarType, showYear)

    fun toSolarAndLunarString(year: Int, month: Int, day: Int, calendarType: CalendarType, showYear: Boolean = true): String =
        calculator.toSolarAndLunarString(year, month, day, calendarType, showYear)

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
    ): DescriptionResult = descriptionBuilder.getDescriptionPair(title, year, month, day, tags, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)

    fun getNotificationEmoji(tags: List<HolidayTag>): String =
        descriptionBuilder.getNotificationEmoji(tags)

    // ==================== TopBar 标题 ====================

    /**
     * 获取 TopBar 标题数据
     *
     * @param holidays 节假日列表（建议已按距离排序，可减少计算次数）
     * @param holidayTagsMap 节假日标签映射
     * @param distanceCache 预计算的距离缓存（来自 HolidayDistanceCache），避免重复计算
     * @return TopBar 标题数据
     */
    fun getTopBarTitleData(
        holidays: List<Holiday>,
        holidayTagsMap: Map<Long, List<HolidayTag>> = emptyMap(),
        distanceCache: Map<Long, Int> = emptyMap()
    ): TopBarTitleData {
        val now = LocalDate.now()
        val todayCalendar = ChineseCalendar(now)

        // 主日期行：6月3日 · 四月十八
        val primaryLine = context.getString(R.string.calendar_today_date_format, now.monthValue, now.dayOfMonth, todayCalendar.lunar.toString(false))

        // 列表已按距离排序，按需扫描即可（最多到距离 7 天）
        val todayHolidays = mutableListOf<Holiday>()
        var upcomingHoliday: Pair<Holiday, Int>? = null

        for (holiday in holidays) {
            val distance = distanceCache[holiday.id]
                ?: calculateDistance(holiday.year, holiday.month, holiday.day, holiday.calendarType, holiday.repeatType, holiday.repeatInterval, holiday.dayOfWeek, holiday.repeatCount)
            when {
                distance == 0 -> todayHolidays.add(holiday)
                distance in 1..7 && upcomingHoliday == null ->
                    upcomingHoliday = holiday to distance

                distance > 7 -> break  // 列表已排序，后面的只会更大
            }
        }

        if (todayHolidays.isNotEmpty()) {
            val first = todayHolidays.first()
            val firstTags = holidayTagsMap[first.id] ?: emptyList()
            val emoji = getNotificationEmoji(firstTags)
            val names = todayHolidays.joinToString(context.getString(R.string.list_separator)) { it.title }
            val primaryType = firstTags.firstOrNull()?.type

            val secondaryLine = when (primaryType) {
                TagType.WARM ->
                    context.getString(R.string.calendar_notification_birthday, emoji, names)
                TagType.SOLEMN, TagType.SORROWFUL ->
                    context.getString(R.string.calendar_notification_memorial, emoji, names)
                TagType.DIGNIFIED, TagType.NOSTALGIC ->
                    context.getString(R.string.calendar_notification_anniversary, emoji, names)
                else ->
                    context.getString(R.string.calendar_notification_celebration, emoji, names)
            }
            return TopBarTitleData(primaryLine, secondaryLine)
        }

        upcomingHoliday?.let { (holiday, distance) ->
            val holidayTags = holidayTagsMap[holiday.id] ?: emptyList()
            val emoji = getNotificationEmoji(holidayTags)

            val secondaryLine = when (distance) {
                1 -> context.getString(R.string.calendar_notification_tomorrow, emoji, holiday.title)
                else -> context.getString(R.string.calendar_notification_upcoming, emoji, holiday.title, distance)
            }
            return TopBarTitleData(primaryLine, secondaryLine)
        }

        return TopBarTitleData(primaryLine)
    }
}
