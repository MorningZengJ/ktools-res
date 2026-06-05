package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import java.time.LocalDate
import java.time.Year
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 节假日描述生成器
 *
 * 负责生成各种格式的节假日描述文案、情境行和 emoji 映射。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class HolidayDescriptionBuilder @Inject constructor(
    private val calculator: CalendarCalculator
) {
    companion object {
        // 祭祀类节日关键词
        private val MEMORIAL_KEYWORDS = listOf("清明", "中元", "寒衣", "下元", "祭", "忌")

        // 敬老类节日关键词
        private val ELDERLY_KEYWORDS = listOf("重阳")
    }

    /**
     * 获取描述（无国际化）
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
            "，${targetYear - year} 周年"
        }

        if (distance == 0) {
            return "今天是$title$anniversary"
        }

        return "距离${title}还有 $distance 天"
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
        if (tags.any { it.name == Constants.TagNames.SUBSCRIPTION }) {
            val base = if (month != null && day != null) "每月${month}月${day}日" else ""
            return appendRepeatCountSuffix(base, repeatCount)
        }

        val base = when (repeatType) {
            RepeatType.YEARLY -> {
                if (month == null || day == null) return ""
                if (calendarType == CalendarType.LUNAR) {
                    val calendar = ChineseCalendar(Year.now().value, month, day, calendarType)
                    calendar.lunar.toString(false)
                } else {
                    "${month}月${day}日"
                }
            }
            RepeatType.MONTHLY -> {
                if (day == null) return ""
                if (calendarType == CalendarType.LUNAR) "每月初${day}" else "每月${day}日"
            }
            RepeatType.WEEKLY -> {
                if (dayOfWeek == null) return ""
                "每${getDayOfWeekName(dayOfWeek)}"
            }
            RepeatType.DAILY -> "每天"
            RepeatType.CUSTOM -> {
                if (repeatInterval == null) return ""
                "每${repeatInterval}天"
            }
        }

        return appendRepeatCountSuffix(base, repeatCount)
    }

    /**
     * 判断是否为祭祀/纪念类节日
     */
    fun isMemorialFestival(title: String, tagNames: Set<String>): Boolean {
        if (tagNames.contains(Constants.TagNames.MEMORIAL_FESTIVAL)) return true
        return MEMORIAL_KEYWORDS.any { title.contains(it) }
    }

    /**
     * 判断是否为敬老类节日
     */
    fun isElderlyFestival(title: String): Boolean {
        return ELDERLY_KEYWORDS.any { title.contains(it) }
    }

    /**
     * 获取通知用的节日表情
     */
    fun getNotificationEmoji(title: String, tags: List<HolidayTag>): String {
        val tagNames = tags.map { it.name }.toSet()
        return when {
            tagNames.contains(Constants.TagNames.BIRTHDAY) -> "🎂"
            tagNames.contains(Constants.TagNames.DEAD_ANNIVERSARY) -> "🕯️"
            tagNames.contains(Constants.TagNames.SUBSCRIPTION) -> "💳"
            else -> getFestivalEmoji(title)
        }
    }

    // ==================== 私有方法 ====================

    private fun appendRepeatCountSuffix(base: String, repeatCount: Int?): String {
        if (base.isEmpty()) return base
        return when {
            repeatCount == null || repeatCount <= 0 -> base
            else -> "$base，共${repeatCount}次"
        }
    }

    private fun getDayOfWeekName(dayOfWeek: DayOfWeek): String {
        return when (dayOfWeek) {
            DayOfWeek.MONDAY -> "周一"
            DayOfWeek.TUESDAY -> "周二"
            DayOfWeek.WEDNESDAY -> "周三"
            DayOfWeek.THURSDAY -> "周四"
            DayOfWeek.FRIDAY -> "周五"
            DayOfWeek.SATURDAY -> "周六"
            DayOfWeek.SUNDAY -> "周日"
        }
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
        val tagNames = tags.map { it.name }.toSet()

        return when {
            tagNames.contains(Constants.TagNames.BIRTHDAY) ->
                buildBirthdayContext(year, month, day, calendarType, distance, now)
            tagNames.contains(Constants.TagNames.DEAD_ANNIVERSARY) ->
                buildDeathAnniversaryContext(year, month, day, calendarType, distance, now)
            tagNames.contains(Constants.TagNames.SUBSCRIPTION) ->
                buildSubscriptionContext(distance)
            tagNames.contains(Constants.TagNames.MARKETING) ->
                buildMarketingContext(title, distance)
            isMemorialFestival(title, tagNames) ->
                buildMemorialFestivalContext(title, distance)
            isElderlyFestival(title) ->
                buildElderlyFestivalContext(title, distance)
            tagNames.contains(Constants.TagNames.SOLAR_TERM) ->
                buildSolarTermContext(title, distance)
            tagNames.contains(Constants.TagNames.RED_FESTIVAL) ||
            tagNames.contains(Constants.TagNames.OTHER_FESTIVAL) ||
            tagNames.contains(Constants.TagNames.CHINESE_HOLIDAY) ->
                buildCelebrationFestivalContext(title, distance)
            else -> buildCelebrationFestivalContext(title, distance)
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
        val ageStr = if (age != null) "${age}岁生日" else "生日"

        return when {
            distance == 0 -> "🎂 生日快乐！${ageStr}，新的一岁开始了"
            distance == 1 -> "明天就${ageStr}啦！准备好了吗"
            distance <= 3 -> "还有${distance}天就${ageStr}了，倒计时开始"
            distance <= 7 -> "下周的今天，${ageStr}派对"
            distance <= 30 -> "${ageStr}，还有${distance}天值得期待"
            distance <= 90 -> "还有${distance}天，可以开始准备礼物了"
            else -> "${ageStr}，还有${distance}天"
        }
    }

    private fun buildDeathAnniversaryContext(
        year: Int?, month: Int?, day: Int?, calendarType: CalendarType,
        distance: Int, now: LocalDate
    ): String {
        if (month == null || day == null) return ""
        val years = calculateAge(year, month, day, calendarType, now)
        val yearsStr = if (years != null) "第${years}年" else ""

        return when {
            distance == 0 -> "🕯️ 永远怀念，$yearsStr"
            distance == 1 -> "明天是纪念日，$yearsStr"
            distance <= 7 -> "还有${distance}天，${yearsStr}纪念"
            else -> "${yearsStr}纪念，还有${distance}天"
        }
    }

    private fun buildMemorialFestivalContext(title: String, distance: Int): String {
        val emoji = getFestivalEmoji(title)
        return when {
            distance == 0 -> "$emoji 今日${title}，缅怀先人"
            distance == 1 -> "明日${title}，提前准备祭扫"
            distance <= 3 -> "还有${distance}天到${title}"
            distance <= 7 -> "下周${title}，还有${distance}天"
            distance <= 30 -> "${title}倒计时，还有${distance}天"
            else -> "${title}还有${distance}天"
        }
    }

    private fun buildElderlyFestivalContext(title: String, distance: Int): String {
        val emoji = getFestivalEmoji(title)
        return when {
            distance == 0 -> "$emoji 今日${title}，敬老爱老"
            distance == 1 -> "明天就是${title}了！"
            distance <= 3 -> "还有${distance}天就到${title}"
            distance <= 7 -> "下周${title}，还有${distance}天"
            distance <= 30 -> "${title}倒计时，还有${distance}天"
            else -> "${title}还有${distance}天"
        }
    }

    private fun buildSolarTermContext(title: String, distance: Int): String {
        val emoji = getFestivalEmoji(title)
        return when {
            distance == 0 -> "$emoji 今日${title}，愿您顺遂安康"
            distance == 1 -> "明天就是${title}了"
            distance <= 3 -> "还有${distance}天到${title}"
            distance <= 7 -> "下周${title}，还有${distance}天"
            else -> "${title}还有${distance}天"
        }
    }

    private fun buildCelebrationFestivalContext(title: String, distance: Int): String {
        val emoji = getFestivalEmoji(title)
        return when {
            distance == 0 -> "$emoji ${title}快乐！"
            distance == 1 -> "明天就是${title}了！"
            distance <= 3 -> "还有${distance}天就到${title}"
            distance <= 7 -> "下周${title}，还有${distance}天"
            distance <= 30 -> "${title}倒计时，还有${distance}天"
            else -> "${title}还有${distance}天"
        }
    }

    private fun buildSubscriptionContext(distance: Int): String {
        return when {
            distance == 0 -> "💳 今天到期，记得续费"
            distance == 1 -> "⚠️ 明天到期，别忘了续费"
            distance <= 3 -> "还有${distance}天到期，提前续费更安心"
            distance <= 7 -> "下周到期，还有${distance}天"
            else -> "下次续费：还有${distance}天"
        }
    }

    private fun buildMarketingContext(title: String, distance: Int): String {
        return when {
            distance == 0 -> "🛍️ ${title}来了！准备好剁手了吗"
            distance == 1 -> "明天${title}，购物车清空了吗"
            distance <= 7 -> "${title}倒计时，还有${distance}天"
            else -> "${title}还有${distance}天，可以先加购物车"
        }
    }

    private fun getFestivalEmoji(title: String): String {
        return when {
            title.contains("春节") || title.contains("过年") -> "🧧"
            title.contains("中秋") -> "🥮"
            title.contains("端午") -> "🐉"
            title.contains("元宵") -> "🏮"
            title.contains("清明") -> "🌿"
            title.contains("重阳") -> "🏔️"
            title.contains("七夕") -> "💕"
            title.contains("除夕") -> "🧨"
            title.contains("元旦") -> "🎊"
            else -> "🎉"
        }
    }
}
