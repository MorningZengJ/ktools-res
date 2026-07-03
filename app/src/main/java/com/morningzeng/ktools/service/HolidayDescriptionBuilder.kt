package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.enums.TagType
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
 * 情境化文案由 TagType（情绪类型）驱动，每个情绪类型有独立的文案风格。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class HolidayDescriptionBuilder @Inject constructor(
    @param:ApplicationContext private val context: Context,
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
     * @return Triple<主日期, 副日期, 情境文案>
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
    ): Triple<String, String, String> {
        val now = LocalDate.now()
        val distance = calculator.calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)
        val (primaryDate, secondaryDate) = buildDateLine(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)
        val contextLine = buildContextLine(tags, distance)
        return Triple(primaryDate, secondaryDate, contextLine)
    }

    /**
     * 构建日期行
     *
     * 返回 Pair<主日期, 副日期>。主日期基于节假日的 calendarType；副日期为对侧日历日期。
     * WEEKLY/DAILY/CUSTOM 类型仅返回主日期，副日期为空。
     */
    fun buildDateLine(
        year: Int?, month: Int?, day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType,
        repeatInterval: Int?,
        dayOfWeek: DayOfWeek?,
        repeatCount: Int?
    ): Pair<String, String> {
        val primary = when (repeatType) {
            RepeatType.YEARLY -> {
                if (month == null || day == null) return "" to ""
                if (calendarType == CalendarType.LUNAR) {
                    val calendar = ChineseCalendar(Year.now().value, month, day, calendarType)
                    calendar.lunar.toString(false)
                } else {
                    context.getString(R.string.holiday_date_monthly_format_no_prefix, month, day)
                }
            }
            RepeatType.MONTHLY -> {
                if (day == null) return "" to ""
                if (calendarType == CalendarType.LUNAR) {
                    context.getString(R.string.holiday_date_monthly_lunar_format, day)
                } else if (month != null) {
                    context.getString(R.string.holiday_date_monthly_format, month, day)
                } else {
                    context.getString(R.string.holiday_date_monthly_day_format, day)
                }
            }
            RepeatType.WEEKLY -> {
                if (dayOfWeek == null) return "" to ""
                context.getString(R.string.holiday_date_weekly_format, getDayOfWeekName(dayOfWeek))
            }
            RepeatType.DAILY -> context.getString(R.string.holiday_date_daily)
            RepeatType.CUSTOM -> {
                if (repeatInterval == null) return "" to ""
                context.getString(R.string.holiday_date_custom_format, repeatInterval)
            }
        }

        val secondary = if (repeatType == RepeatType.YEARLY && month != null && day != null) {
            buildSecondaryDate(year, month, day, calendarType)
        } else {
            ""
        }

        return appendRepeatCountSuffix(primary, repeatCount) to secondary
    }

    /**
     * 构建副日期（对侧日历）
     *
     * 给定一个基于某日历类型的日期，返回另一日历系统的对应日期字符串。
     */
    private fun buildSecondaryDate(
        year: Int?, month: Int, day: Int, calendarType: CalendarType
    ): String {
        val targetYear = year ?: Year.now().value
        return if (calendarType == CalendarType.SOLAR) {
            // 阳历 → 副日期为阴历
            val calendar = ChineseCalendar(targetYear, month, day, CalendarType.SOLAR)
            calendar.lunar.toString(false)
        } else {
            // 阴历 → 副日期为阳历
            val calendar = ChineseCalendar(targetYear, month, day, CalendarType.LUNAR)
            context.getString(
                R.string.holiday_date_monthly_format_no_prefix,
                calendar.solar.month,
                calendar.solar.day
            )
        }
    }

    /**
     * 获取通知用的节日表情（由情绪类型决定）
     */
    fun getNotificationEmoji(tags: List<HolidayTag>): String {
        return tags.firstOrNull()?.type?.emoji ?: "🎉"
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

    /**
     * 构建情境行 — 由 TagType（情绪类型）驱动
     */
    private fun buildContextLine(
        tags: List<HolidayTag>,
        distance: Int
    ): String {
        val primaryType = tags.firstOrNull()?.type
            ?: return buildDefaultContext(distance)
        return when (primaryType) {
            TagType.JOYFUL -> buildJoyfulContext(distance)
            TagType.SOLEMN -> buildSolemnContext(distance)
            TagType.SORROWFUL -> buildSorrowfulContext(distance)
            TagType.WARM -> buildWarmContext(distance)
            TagType.GRATEFUL -> buildGratefulContext(distance)
            TagType.ROMANTIC -> buildRomanticContext(distance)
            TagType.DIGNIFIED -> buildDignifiedContext(distance)
            TagType.RELAXED -> buildRelaxedContext(distance)
            TagType.NOSTALGIC -> buildNostalgicContext(distance)
            TagType.ANTICIPATING -> buildAnticipatingContext(distance)
        }
    }

    // ==================== 情绪化文案构建器 ====================

    private fun buildDefaultContext(distance: Int): String {
        return when (distance) {
            0 -> context.getString(R.string.context_default_today)
            1 -> context.getString(R.string.context_default_tomorrow)
            in 2..7 -> context.getString(R.string.context_default_3days, distance)
            in 8..30 -> context.getString(R.string.context_default_30days, distance)
            else -> context.getString(R.string.context_default_default, distance)
        }
    }

    private fun buildJoyfulContext(distance: Int): String {
        val emoji = TagType.JOYFUL.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_joyful_today, emoji)
            1 -> context.getString(R.string.context_joyful_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_joyful_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_joyful_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_joyful_30days, emoji, distance)
            else -> context.getString(R.string.context_joyful_default, emoji, distance)
        }
    }

    private fun buildSolemnContext(distance: Int): String {
        val emoji = TagType.SOLEMN.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_solemn_today, emoji)
            1 -> context.getString(R.string.context_solemn_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_solemn_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_solemn_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_solemn_30days, emoji, distance)
            else -> context.getString(R.string.context_solemn_default, emoji, distance)
        }
    }

    private fun buildSorrowfulContext(distance: Int): String {
        val emoji = TagType.SORROWFUL.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_sorrowful_today, emoji)
            1 -> context.getString(R.string.context_sorrowful_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_sorrowful_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_sorrowful_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_sorrowful_30days, emoji, distance)
            else -> context.getString(R.string.context_sorrowful_default, emoji, distance)
        }
    }

    private fun buildWarmContext(distance: Int): String {
        val emoji = TagType.WARM.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_warm_today, emoji)
            1 -> context.getString(R.string.context_warm_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_warm_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_warm_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_warm_30days, emoji, distance)
            else -> context.getString(R.string.context_warm_default, emoji, distance)
        }
    }

    private fun buildGratefulContext(distance: Int): String {
        val emoji = TagType.GRATEFUL.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_grateful_today, emoji)
            1 -> context.getString(R.string.context_grateful_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_grateful_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_grateful_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_grateful_30days, emoji, distance)
            else -> context.getString(R.string.context_grateful_default, emoji, distance)
        }
    }

    private fun buildRomanticContext(distance: Int): String {
        val emoji = TagType.ROMANTIC.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_romantic_today, emoji)
            1 -> context.getString(R.string.context_romantic_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_romantic_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_romantic_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_romantic_30days, emoji, distance)
            else -> context.getString(R.string.context_romantic_default, emoji, distance)
        }
    }

    private fun buildDignifiedContext(distance: Int): String {
        val emoji = TagType.DIGNIFIED.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_dignified_today, emoji)
            1 -> context.getString(R.string.context_dignified_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_dignified_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_dignified_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_dignified_30days, emoji, distance)
            else -> context.getString(R.string.context_dignified_default, emoji, distance)
        }
    }

    private fun buildRelaxedContext(distance: Int): String {
        val emoji = TagType.RELAXED.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_relaxed_today, emoji)
            1 -> context.getString(R.string.context_relaxed_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_relaxed_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_relaxed_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_relaxed_30days, emoji, distance)
            else -> context.getString(R.string.context_relaxed_default, emoji, distance)
        }
    }

    private fun buildNostalgicContext(distance: Int): String {
        val emoji = TagType.NOSTALGIC.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_nostalgic_today, emoji)
            1 -> context.getString(R.string.context_nostalgic_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_nostalgic_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_nostalgic_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_nostalgic_30days, emoji, distance)
            else -> context.getString(R.string.context_nostalgic_default, emoji, distance)
        }
    }

    private fun buildAnticipatingContext(distance: Int): String {
        val emoji = TagType.ANTICIPATING.emoji
        return when (distance) {
            0 -> context.getString(R.string.context_anticipating_today, emoji)
            1 -> context.getString(R.string.context_anticipating_tomorrow, emoji)
            in 2..3 -> context.getString(R.string.context_anticipating_3days, emoji, distance)
            in 4..7 -> context.getString(R.string.context_anticipating_7days, emoji, distance)
            in 8..30 -> context.getString(R.string.context_anticipating_30days, emoji, distance)
            else -> context.getString(R.string.context_anticipating_default, emoji, distance)
        }
    }
}
