package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.DescriptionResult
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import com.nlf.calendar.LunarYear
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

    // ==================== 情境文案资源映射 ====================

    /**
     * 每个 TagType 对应的 6 个情境文案资源 ID
     */
    private data class TagContextResIds(
        @androidx.annotation.StringRes val today: Int,
        @androidx.annotation.StringRes val tomorrow: Int,
        @androidx.annotation.StringRes val days3: Int,
        @androidx.annotation.StringRes val days7: Int,
        @androidx.annotation.StringRes val days30: Int,
        @androidx.annotation.StringRes val default: Int,
    )

    private val tagContextResIdsMap: Map<TagType, TagContextResIds> = mapOf(
        TagType.JOYFUL to TagContextResIds(
            R.string.context_joyful_today,
            R.string.context_joyful_tomorrow,
            R.string.context_joyful_3days,
            R.string.context_joyful_7days,
            R.string.context_joyful_30days,
            R.string.context_joyful_default,
        ),
        TagType.SOLEMN to TagContextResIds(
            R.string.context_solemn_today,
            R.string.context_solemn_tomorrow,
            R.string.context_solemn_3days,
            R.string.context_solemn_7days,
            R.string.context_solemn_30days,
            R.string.context_solemn_default,
        ),
        TagType.SORROWFUL to TagContextResIds(
            R.string.context_sorrowful_today,
            R.string.context_sorrowful_tomorrow,
            R.string.context_sorrowful_3days,
            R.string.context_sorrowful_7days,
            R.string.context_sorrowful_30days,
            R.string.context_sorrowful_default,
        ),
        TagType.WARM to TagContextResIds(
            R.string.context_warm_today,
            R.string.context_warm_tomorrow,
            R.string.context_warm_3days,
            R.string.context_warm_7days,
            R.string.context_warm_30days,
            R.string.context_warm_default,
        ),
        TagType.GRATEFUL to TagContextResIds(
            R.string.context_grateful_today,
            R.string.context_grateful_tomorrow,
            R.string.context_grateful_3days,
            R.string.context_grateful_7days,
            R.string.context_grateful_30days,
            R.string.context_grateful_default,
        ),
        TagType.ROMANTIC to TagContextResIds(
            R.string.context_romantic_today,
            R.string.context_romantic_tomorrow,
            R.string.context_romantic_3days,
            R.string.context_romantic_7days,
            R.string.context_romantic_30days,
            R.string.context_romantic_default,
        ),
        TagType.DIGNIFIED to TagContextResIds(
            R.string.context_dignified_today,
            R.string.context_dignified_tomorrow,
            R.string.context_dignified_3days,
            R.string.context_dignified_7days,
            R.string.context_dignified_30days,
            R.string.context_dignified_default,
        ),
        TagType.RELAXED to TagContextResIds(
            R.string.context_relaxed_today,
            R.string.context_relaxed_tomorrow,
            R.string.context_relaxed_3days,
            R.string.context_relaxed_7days,
            R.string.context_relaxed_30days,
            R.string.context_relaxed_default,
        ),
        TagType.NOSTALGIC to TagContextResIds(
            R.string.context_nostalgic_today,
            R.string.context_nostalgic_tomorrow,
            R.string.context_nostalgic_3days,
            R.string.context_nostalgic_7days,
            R.string.context_nostalgic_30days,
            R.string.context_nostalgic_default,
        ),
        TagType.ANTICIPATING to TagContextResIds(
            R.string.context_anticipating_today,
            R.string.context_anticipating_tomorrow,
            R.string.context_anticipating_3days,
            R.string.context_anticipating_7days,
            R.string.context_anticipating_30days,
            R.string.context_anticipating_default,
        ),
    )

    // ==================== 公开方法 ====================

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
    ): DescriptionResult {
        val now = LocalDate.now()
        val distance = calculator.calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)
        val (primaryDate, secondaryDate) = buildDateLine(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)
        val contextLine = buildContextLine(tags, distance)
        return DescriptionResult(primaryDate, secondaryDate, contextLine, distance)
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
                    val targetYear = Year.now().value
                    val safeDay = clampLunarDay(targetYear, month, day)
                    val calendar = ChineseCalendar(targetYear, month, safeDay, calendarType)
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
        // 始终使用当前年份进行转换，确保与主日期一致
        val targetYear = Year.now().value
        return if (calendarType == CalendarType.SOLAR) {
            // 阳历 → 副日期为阴历
            val calendar = ChineseCalendar(targetYear, month, day, CalendarType.SOLAR)
            calendar.lunar.toString(false)
        } else {
            // 阴历 → 副日期为阳历
            val safeDay = clampLunarDay(targetYear, month, day)
            val calendar = ChineseCalendar(targetYear, month, safeDay, CalendarType.LUNAR)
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

    /**
     * 将农历日期钳位到该月实际天数范围内。
     * 农历月天数每年可能为 29 或 30 天，存储的 day 值在当前年可能超出实际天数。
     */
    private fun clampLunarDay(year: Int, month: Int, day: Int): Int {
        val maxDay = LunarYear.fromYear(year).getMonth(month)?.dayCount ?: return day
        return day.coerceAtMost(maxDay)
    }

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
        val resIds = tagContextResIdsMap[primaryType]
            ?: return buildDefaultContext(distance)
        return when (distance) {
            0 -> context.getString(resIds.today, primaryType.emoji)
            1 -> context.getString(resIds.tomorrow, primaryType.emoji)
            in 2..3 -> context.getString(resIds.days3, primaryType.emoji, distance)
            in 4..7 -> context.getString(resIds.days7, primaryType.emoji, distance)
            in 8..30 -> context.getString(resIds.days30, primaryType.emoji, distance)
            else -> context.getString(resIds.default, primaryType.emoji, distance)
        }
    }

    private fun buildDefaultContext(distance: Int): String {
        return when (distance) {
            0 -> context.getString(R.string.context_default_today)
            1 -> context.getString(R.string.context_default_tomorrow)
            in 2..7 -> context.getString(R.string.context_default_3days, distance)
            in 8..30 -> context.getString(R.string.context_default_30days, distance)
            else -> context.getString(R.string.context_default_default, distance)
        }
    }
}
