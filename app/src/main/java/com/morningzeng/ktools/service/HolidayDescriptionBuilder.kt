package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.enums.TagCategory
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.Year
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 节假日描述生成器
 *
 * 负责生成各种格式的节假日描述文案、情境行和 emoji 映射。
 * 所有用户可见文案均通过 string resource 国际化。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class HolidayDescriptionBuilder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calculator: CalendarCalculator
) {

    /**
     * 获取描述（无 Context 版本，仅用于日志等非 UI 场景）
     */
    fun getDescription(
        title: String,
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): String {
        val now = LocalDate.now()
        val distance = calculator.calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)

        val anniversary = if (year == null || month == null || day == null || repeatType != RepeatType.YEARLY) "" else {
            val targetYear = calculator.calculateTargetYear(year, month, day, calendarType, now)
            " (${targetYear - year})"
        }

        return if (distance == 0) "Today: $title$anniversary" else "$title: ${distance}d"
    }

    /**
     * 获取描述（有国际化）
     */
    fun getDescription(
        context: Context,
        title: String,
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): String {
        val now = LocalDate.now()
        val distance = calculator.calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)

        val anniversary = if (year == null || month == null || day == null || repeatType != RepeatType.YEARLY) "" else {
            val targetYear = calculator.calculateTargetYear(year, month, day, calendarType, now)
            context.getString(R.string.holiday_desc_anniversary, targetYear - year)
        }

        if (distance == 0) {
            return context.getString(R.string.holiday_desc_today, title, anniversary)
        }

        return context.getString(R.string.holiday_desc_distance, title, "", "", anniversary, distance)
    }

    // ==================== 双行情境化文案 ====================

    /**
     * 获取描述（双行情境化）
     *
     * @return Pair<第一行日期, 第二行情境文案>
     */
    fun getDescriptionPair(
        title: String,
        year: Int?, month: Int?, day: Int?,
        tags: List<HolidayTag>,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): Pair<String, String> {
        val now = LocalDate.now()
        val distance = calculator.calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)
        val dateLine = buildDateLine(year, month, day, tags, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)
        val contextLine = buildContextLine(title, year, month, day, tags, calendarType, repeatType, repeatInterval, dayOfWeek, distance, now)
        return dateLine to contextLine
    }

    /**
     * 构建日期行
     */
    fun buildDateLine(
        year: Int?, month: Int?, day: Int?,
        tags: List<HolidayTag>,
        calendarType: CalendarType,
        repeatType: RepeatType,
        repeatInterval: Int?,
        dayOfWeek: DayOfWeek?,
        repeatCount: Int?
    ): String {
        if (tags.any { it.category == TagCategory.SUBSCRIPTION }) {
            val base = if (month != null && day != null) {
                context.getString(R.string.holiday_date_monthly_format, month, day)
            } else ""
            return appendRepeatCountSuffix(base, repeatCount)
        }

        val base = when (repeatType) {
            RepeatType.YEARLY -> {
                if (month == null || day == null) return ""
                if (calendarType == CalendarType.LUNAR) {
                    val calendar = ChineseCalendar(Year.now().value, month, day, calendarType)
                    calendar.lunar.toString(false)
                } else {
                    context.getString(R.string.holiday_date_monthly_format_no_prefix, month, day)
                }
            }
            RepeatType.MONTHLY -> {
                if (day == null) return ""
                if (calendarType == CalendarType.LUNAR) {
                    context.getString(R.string.holiday_date_monthly_lunar_format, day)
                } else {
                    context.getString(R.string.holiday_date_monthly_day_format, day)
                }
            }
            RepeatType.WEEKLY -> {
                if (dayOfWeek == null) return ""
                context.getString(R.string.holiday_date_weekly_format, getDayOfWeekName(dayOfWeek))
            }
            RepeatType.DAILY -> context.getString(R.string.holiday_date_daily)
            RepeatType.CUSTOM -> {
                if (repeatInterval == null) return ""
                context.getString(R.string.holiday_date_custom_format, repeatInterval)
            }
        }

        return appendRepeatCountSuffix(base, repeatCount)
    }

    /**
     * 获取通知用的节日表情（由语义分类决定）
     */
    fun getNotificationEmoji(tags: List<HolidayTag>): String {
        return tags.firstOrNull()?.category?.emoji ?: "🎉"
    }

    // ==================== 私有方法 ====================

    private fun appendRepeatCountSuffix(base: String, repeatCount: Int?): String {
        if (base.isEmpty()) return base
        return when {
            repeatCount == null || repeatCount <= 0 -> base
            else -> context.getString(R.string.holiday_date_repeat_count_format, base, repeatCount)
        }
    }

    private fun getDayOfWeekName(dayOfWeek: DayOfWeek): String {
        return context.getString(when (dayOfWeek) {
            DayOfWeek.MONDAY -> R.string.day_of_week_monday
            DayOfWeek.TUESDAY -> R.string.day_of_week_tuesday
            DayOfWeek.WEDNESDAY -> R.string.day_of_week_wednesday
            DayOfWeek.THURSDAY -> R.string.day_of_week_thursday
            DayOfWeek.FRIDAY -> R.string.day_of_week_friday
            DayOfWeek.SATURDAY -> R.string.day_of_week_saturday
            DayOfWeek.SUNDAY -> R.string.day_of_week_sunday
        })
    }

    private fun buildContextLine(
        title: String,
        year: Int?, month: Int?, day: Int?,
        tags: List<HolidayTag>,
        calendarType: CalendarType,
        repeatType: RepeatType,
        repeatInterval: Int?,
        dayOfWeek: DayOfWeek?,
        distance: Int,
        now: LocalDate
    ): String {
        val primaryTag = tags.firstOrNull()
        val primaryCategory = primaryTag?.category
            ?: return buildCelebrationFestivalContext(title, distance)
        val emoji = primaryCategory.emoji

        return when (primaryCategory) {
            TagCategory.BIRTHDAY ->
                buildBirthdayContext(year, month, day, calendarType, distance, now)
            TagCategory.DEATH_ANNIVERSARY ->
                buildDeathAnniversaryContext(year, month, day, calendarType, distance, now)
            TagCategory.SUBSCRIPTION ->
                buildSubscriptionContext(distance)
            TagCategory.MARKETING ->
                buildMarketingContext(title, distance)
            TagCategory.MEMORIAL ->
                buildMemorialFestivalContext(title, distance, emoji)
            TagCategory.SOLAR_TERM ->
                buildSolarTermContext(title, distance, emoji)
            TagCategory.FESTIVAL ->
                buildCelebrationFestivalContext(title, distance, emoji)
        }
    }

    private fun calculateAge(year: Int?, month: Int, day: Int, calendarType: CalendarType, now: LocalDate): Int? {
        if (year == null) return null
        val targetYear = calculator.calculateTargetYear(year, month, day, calendarType, now)
        return targetYear - year
    }

    private fun buildBirthdayContext(
        year: Int?, month: Int?, day: Int?, calendarType: CalendarType,
        distance: Int, now: LocalDate
    ): String {
        if (month == null || day == null) return ""
        val age = calculateAge(year, month, day, calendarType, now)
        val ageStr = if (age != null) context.getString(R.string.context_birthday_age, age)
            else context.getString(R.string.context_birthday)

        return when {
            distance == 0 -> context.getString(R.string.context_birthday_today, ageStr)
            distance == 1 -> context.getString(R.string.context_birthday_tomorrow, ageStr)
            distance <= 3 -> context.getString(R.string.context_birthday_3days, distance, ageStr)
            distance <= 7 -> context.getString(R.string.context_birthday_7days, ageStr)
            distance <= 30 -> context.getString(R.string.context_birthday_30days, ageStr, distance)
            distance <= 90 -> context.getString(R.string.context_birthday_90days, distance)
            else -> context.getString(R.string.context_birthday_default, ageStr, distance)
        }
    }

    private fun buildDeathAnniversaryContext(
        year: Int?, month: Int?, day: Int?, calendarType: CalendarType,
        distance: Int, now: LocalDate
    ): String {
        if (month == null || day == null) return ""
        val years = calculateAge(year, month, day, calendarType, now)
        val yearsStr = if (years != null) context.getString(R.string.context_death_years, years) else ""

        return when {
            distance == 0 -> context.getString(R.string.context_death_today, yearsStr)
            distance == 1 -> context.getString(R.string.context_death_tomorrow, yearsStr)
            distance <= 7 -> context.getString(R.string.context_death_7days, distance, yearsStr)
            else -> context.getString(R.string.context_death_default, yearsStr, distance)
        }
    }

    private fun buildMemorialFestivalContext(title: String, distance: Int, emoji: String = "🕯️"): String {
        return when {
            distance == 0 -> context.getString(R.string.context_memorial_today, emoji, title)
            distance == 1 -> context.getString(R.string.context_memorial_tomorrow, title)
            distance <= 3 -> context.getString(R.string.context_memorial_3days, distance, title)
            distance <= 7 -> context.getString(R.string.context_memorial_7days, title, distance)
            distance <= 30 -> context.getString(R.string.context_memorial_30days, title, distance)
            else -> context.getString(R.string.context_memorial_default, title, distance)
        }
    }

    private fun buildSolarTermContext(title: String, distance: Int, emoji: String = "🌿"): String {
        return when {
            distance == 0 -> context.getString(R.string.context_solar_today, emoji, title)
            distance == 1 -> context.getString(R.string.context_solar_tomorrow, title)
            distance <= 3 -> context.getString(R.string.context_solar_3days, distance, title)
            distance <= 7 -> context.getString(R.string.context_solar_7days, title, distance)
            else -> context.getString(R.string.context_solar_default, title, distance)
        }
    }

    private fun buildCelebrationFestivalContext(title: String, distance: Int, emoji: String = "🎉"): String {
        return when {
            distance == 0 -> context.getString(R.string.context_celebration_today, emoji, title)
            distance == 1 -> context.getString(R.string.context_celebration_tomorrow, title)
            distance <= 3 -> context.getString(R.string.context_celebration_3days, distance, title)
            distance <= 7 -> context.getString(R.string.context_celebration_7days, title, distance)
            distance <= 30 -> context.getString(R.string.context_celebration_30days, title, distance)
            else -> context.getString(R.string.context_celebration_default, title, distance)
        }
    }

    private fun buildSubscriptionContext(distance: Int): String {
        return when {
            distance == 0 -> context.getString(R.string.context_subscription_today)
            distance == 1 -> context.getString(R.string.context_subscription_tomorrow)
            distance <= 3 -> context.getString(R.string.context_subscription_3days, distance)
            distance <= 7 -> context.getString(R.string.context_subscription_7days, distance)
            else -> context.getString(R.string.context_subscription_default, distance)
        }
    }

    private fun buildMarketingContext(title: String, distance: Int): String {
        return when {
            distance == 0 -> context.getString(R.string.context_marketing_today, title)
            distance == 1 -> context.getString(R.string.context_marketing_tomorrow, title)
            distance <= 7 -> context.getString(R.string.context_marketing_7days, title, distance)
            else -> context.getString(R.string.context_marketing_default, title, distance)
        }
    }
}
