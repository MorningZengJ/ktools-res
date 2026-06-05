package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import java.time.DayOfWeek as JavaDayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * TopBar 标题数据
 *
 * @param primaryLine 主日期行
 * @param secondaryLine 节日提示行（可选）
 */
data class TopBarTitleData(
    val primaryLine: String,
    val secondaryLine: String? = null
)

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

    companion object {
        // 标签名称常量
        private const val TAG_NAME_BIRTHDAY = "生日"
        private const val TAG_NAME_DEAD_ANNIVERSARY = "逝世周年纪念日"
        private const val TAG_NAME_SUBSCRIPTION = "续订"
        private const val TAG_NAME_RED_FESTIVAL = "红节"
        private const val TAG_NAME_OTHER_FESTIVAL = "其他节日"
        private const val TAG_NAME_CHINESE_HOLIDAY = "中国节假日"
        private const val TAG_NAME_MARKETING = "营销节日"
        private const val TAG_NAME_MEMORIAL_FESTIVAL = "祭祀节日"
        private const val TAG_NAME_SOLAR_TERM = "节气"

        // 祭祀类节日关键词
        private val MEMORIAL_KEYWORDS = listOf("清明", "中元", "寒衣", "下元", "祭", "忌")

        // 敬老类节日关键词
        private val ELDERLY_KEYWORDS = listOf("重阳")
    }

    /**
     * 转换为公历字符串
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
     * 判断循环是否已用尽
     *
     * @param repeatCount 循环次数（null/0 = 无限循环）
     * @return true 表示已用尽，不再计算距离
     */
    private fun isRepeatExhausted(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType,
        repeatInterval: Int?,
        repeatCount: Int?,
        now: LocalDate
    ): Boolean {
        if (repeatCount == null || repeatCount <= 0) return false
        if (year == null || month == null || day == null) return false

        val startDate = if (calendarType == CalendarType.LUNAR) {
            ChineseCalendar(year, month, day, CalendarType.LUNAR).date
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
        year: Int?,
        month: Int?,
        day: Int?,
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
     * 计算年周期距离
     */
    private fun calculateYearlyDistance(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        now: LocalDate
    ): Int {
        if (month == null || day == null) return -1

        val targetYear = calculateTargetYear(year, month, day, calendarType, now)
        val targetCalendar = ChineseCalendar(targetYear, month, day, calendarType)
        val nowCalendar = ChineseCalendar(now)

        return nowCalendar.distance(targetCalendar)
    }

    /**
     * 计算月周期距离
     */
    private fun calculateMonthlyDistance(
        day: Int?,
        calendarType: CalendarType,
        now: LocalDate
    ): Int {
        if (day == null) return -1

        if (calendarType == CalendarType.LUNAR) {
            // 农历月周期：找到下一个农历 day 匹配的月份
            return calculateLunarMonthlyDistance(day, now)
        }

        // 公历月周期：找到下一个 day 匹配的月份
        return calculateSolarMonthlyDistance(day, now)
    }

    /**
     * 计算公历月周期距离
     */
    private fun calculateSolarMonthlyDistance(day: Int, now: LocalDate): Int {
        // 从当前月份开始，找到下一个 day 匹配的月份
        var targetMonth = now.monthValue
        var targetYear = now.year

        // 检查当前月是否还有该 day
        val lastDayOfCurrentMonth = YearMonth.of(targetYear, targetMonth).lengthOfMonth()
        val currentMonthDay = minOf(day, lastDayOfCurrentMonth)

        val currentDate = LocalDate.of(targetYear, targetMonth, currentMonthDay)
        if (now.isBefore(currentDate) || now.isEqual(currentDate)) {
            return now.until(currentDate).days
        }

        // 移动到下一个月
        targetMonth++
        if (targetMonth > 12) {
            targetMonth = 1
            targetYear++
        }

        // 计算目标日期（处理月末）
        val lastDayOfTargetMonth = YearMonth.of(targetYear, targetMonth).lengthOfMonth()
        val targetDay = minOf(day, lastDayOfTargetMonth)
        val targetDate = LocalDate.of(targetYear, targetMonth, targetDay)

        return now.until(targetDate).days
    }

    /**
     * 计算农历月周期距离
     */
    private fun calculateLunarMonthlyDistance(day: Int, now: LocalDate): Int {
        val nowCalendar = ChineseCalendar(now)
        val currentLunarDay = nowCalendar.lunar.day

        // 如果今天就是农历 day，返回 0
        if (currentLunarDay == day) return 0

        // 从当前农历月开始，找到下一个匹配的农历日
        val currentLunarMonth = nowCalendar.lunar.month
        val currentLunarYear = nowCalendar.lunar.year

        // 尝试当前农历月
        try {
            val targetCalendar = ChineseCalendar(currentLunarYear, currentLunarMonth, day, CalendarType.LUNAR)
            val distance = nowCalendar.distance(targetCalendar)
            if (distance > 0) return distance
        } catch (_: Exception) {
            // 当前月没有该日（如三十但该月只有29天），继续下一个月
        }

        // 尝试下一农历月
        var nextLunarMonth = currentLunarMonth + 1
        var nextLunarYear = currentLunarYear
        if (nextLunarMonth > 12) {
            nextLunarMonth = 1
            nextLunarYear = nextLunarYear + 1
        }

        try {
            val targetCalendar = ChineseCalendar(nextLunarYear, nextLunarMonth, day, CalendarType.LUNAR)
            return nowCalendar.distance(targetCalendar)
        } catch (_: Exception) {
            // 下月也没有该日，返回 -1
            return -1
        }
    }

    /**
     * 计算周周期距离
     */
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

    /**
     * 计算自定义天数周期距离
     */
    private fun calculateCustomDistance(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        repeatInterval: Int?,
        now: LocalDate
    ): Int {
        if (year == null || month == null || day == null || repeatInterval == null || repeatInterval <= 0) return -1

        val startDate = if (calendarType == CalendarType.LUNAR) {
            ChineseCalendar(year, month, day, CalendarType.LUNAR).date
        } else {
            LocalDate.of(year, month, day)
        }

        val daysSinceStart = startDate.toEpochDay() - now.toEpochDay()

        // 起始日期在未来
        if (daysSinceStart > 0) return daysSinceStart.toInt()

        // 计算下一次重复的距离
        val absDaysSinceStart = Math.abs(daysSinceStart).toInt()
        val remainder = absDaysSinceStart % repeatInterval
        return if (remainder == 0) 0 else repeatInterval - remainder
    }

    /**
     * 计算目标年份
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
     */
    fun getDescription(
        title: String,
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): String {
        val now = LocalDate.now()
        val distance = calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)

        val anniversary = if (year == null || month == null || day == null || repeatType != RepeatType.YEARLY) "" else {
            val targetYear = calculateTargetYear(year, month, day, calendarType, now)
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
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): String {
        val now = LocalDate.now()
        val distance = calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)

        val anniversary = if (year == null || month == null || day == null || repeatType != RepeatType.YEARLY) "" else {
            val targetYear = calculateTargetYear(year, month, day, calendarType, now)
            context.getString(R.string.holiday_desc_anniversary, targetYear - year)
        }

        if (distance == 0) {
            return context.getString(R.string.holiday_desc_today, title, anniversary)
        }

        return context.getString(
            R.string.holiday_desc_distance,
            title,
            "",
            "",
            anniversary,
            distance
        )
    }

    /**
     * 获取公历和农历字符串组合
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

    // ==================== 双行情境化文案 ====================

    /**
     * 获取描述（双行情境化）
     *
     * @return Pair<第一行日期, 第二行情境文案>
     */
    fun getDescriptionPair(
        title: String,
        year: Int?,
        month: Int?,
        day: Int?,
        tags: List<HolidayTag>,
        calendarType: CalendarType,
        repeatType: RepeatType = RepeatType.YEARLY,
        repeatInterval: Int? = null,
        dayOfWeek: DayOfWeek? = null,
        repeatCount: Int? = null
    ): Pair<String, String> {
        val now = LocalDate.now()
        val distance = calculateDistance(year, month, day, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount, now)

        // 第一行：日期信息
        val dateLine = buildDateLine(year, month, day, tags, calendarType, repeatType, repeatInterval, dayOfWeek, repeatCount)

        // 第二行：情境文案
        val contextLine = buildContextLine(title, year, month, day, tags, calendarType, repeatType, repeatInterval, dayOfWeek, distance, now)

        return dateLine to contextLine
    }

    /**
     * 构建日期行
     */
    private fun buildDateLine(
        year: Int?,
        month: Int?,
        day: Int?,
        tags: List<HolidayTag>,
        calendarType: CalendarType,
        repeatType: RepeatType,
        repeatInterval: Int?,
        dayOfWeek: DayOfWeek?,
        repeatCount: Int?
    ): String {
        // 续订类特殊处理
        if (tags.any { it.name == TAG_NAME_SUBSCRIPTION }) {
            val base = if (month != null && day != null) "每月${month}月${day}日" else ""
            return appendRepeatCountSuffix(base, repeatCount)
        }

        // 根据周期类型显示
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
                if (calendarType == CalendarType.LUNAR) {
                    "每月初${day}" // 简化显示
                } else {
                    "每月${day}日"
                }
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
     * 追加循环次数后缀
     */
    private fun appendRepeatCountSuffix(base: String, repeatCount: Int?): String {
        if (base.isEmpty()) return base
        return when {
            repeatCount == null || repeatCount <= 0 -> base
            else -> "$base，共${repeatCount}次"
        }
    }

    /**
     * 获取星期名称
     */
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

    /**
     * 构建情境行
     */
    private fun buildContextLine(
        title: String,
        year: Int?,
        month: Int?,
        day: Int?,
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
            tagNames.contains(TAG_NAME_BIRTHDAY) ->
                buildBirthdayContext(year, month, day, calendarType, distance, now)
            tagNames.contains(TAG_NAME_DEAD_ANNIVERSARY) ->
                buildDeathAnniversaryContext(year, month, day, calendarType, distance, now)
            tagNames.contains(TAG_NAME_SUBSCRIPTION) ->
                buildSubscriptionContext(distance)
            tagNames.contains(TAG_NAME_MARKETING) ->
                buildMarketingContext(title, distance)
            isMemorialFestival(title, tagNames) ->
                buildMemorialFestivalContext(title, distance)
            isElderlyFestival(title) ->
                buildElderlyFestivalContext(title, distance)
            tagNames.contains(TAG_NAME_SOLAR_TERM) ->
                buildSolarTermContext(title, distance)
            tagNames.contains(TAG_NAME_RED_FESTIVAL) ||
            tagNames.contains(TAG_NAME_OTHER_FESTIVAL) ||
            tagNames.contains(TAG_NAME_CHINESE_HOLIDAY) ->
                buildCelebrationFestivalContext(title, distance)
            else -> buildCelebrationFestivalContext(title, distance)
        }
    }

    /**
     * 计算年龄
     */
    private fun calculateAge(year: Int?, month: Int, day: Int, calendarType: CalendarType, now: LocalDate): Int? {
        if (year == null) return null
        val targetYear = calculateTargetYear(year, month, day, calendarType, now)
        return targetYear - year
    }

    /**
     * 判断是否为祭祀/纪念类节日
     */
    private fun isMemorialFestival(title: String, tagNames: Set<String>): Boolean {
        if (tagNames.contains(TAG_NAME_MEMORIAL_FESTIVAL)) return true
        return MEMORIAL_KEYWORDS.any { title.contains(it) }
    }

    /**
     * 判断是否为敬老类节日
     */
    private fun isElderlyFestival(title: String): Boolean {
        return ELDERLY_KEYWORDS.any { title.contains(it) }
    }

    /**
     * 生日类情境文案
     */
    private fun buildBirthdayContext(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        distance: Int,
        now: LocalDate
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

    /**
     * 逝世周年纪念日情境文案
     */
    private fun buildDeathAnniversaryContext(
        year: Int?,
        month: Int?,
        day: Int?,
        calendarType: CalendarType,
        distance: Int,
        now: LocalDate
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

    /**
     * 祭祀类节日情境文案
     */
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

    /**
     * 敬老类节日情境文案
     */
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

    /**
     * 节气类情境文案
     */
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

    /**
     * 庆祝类节日情境文案
     */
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

    /**
     * 续订类情境文案
     */
    private fun buildSubscriptionContext(distance: Int): String {
        return when {
            distance == 0 -> "💳 今天到期，记得续费"
            distance == 1 -> "⚠️ 明天到期，别忘了续费"
            distance <= 3 -> "还有${distance}天到期，提前续费更安心"
            distance <= 7 -> "下周到期，还有${distance}天"
            else -> "下次续费：还有${distance}天"
        }
    }

    /**
     * 营销节日情境文案
     */
    private fun buildMarketingContext(title: String, distance: Int): String {
        return when {
            distance == 0 -> "🛍️ ${title}来了！准备好剁手了吗"
            distance == 1 -> "明天${title}，购物车清空了吗"
            distance <= 7 -> "${title}倒计时，还有${distance}天"
            else -> "${title}还有${distance}天，可以先加购物车"
        }
    }

    /**
     * 获取节日表情
     */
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

    /**
     * 获取通知用的节日表情
     */
    fun getNotificationEmoji(title: String, tags: List<HolidayTag>): String {
        val tagNames = tags.map { it.name }.toSet()
        return when {
            tagNames.contains(TAG_NAME_BIRTHDAY) -> "🎂"
            tagNames.contains(TAG_NAME_DEAD_ANNIVERSARY) -> "🕯️"
            tagNames.contains(TAG_NAME_SUBSCRIPTION) -> "💳"
            else -> getFestivalEmoji(title)
        }
    }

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

            // 根据节日类型选择不同文案
            val secondaryLine = when {
                firstTagNames.contains(TAG_NAME_BIRTHDAY) ->
                    "$emoji ${names}今天生日"
                isMemorialFestival(first.title, firstTagNames) ->
                    "$emoji 今日${names}，缅怀先人"
                isElderlyFestival(first.title) ->
                    "$emoji 今日${names}，敬老爱老"
                firstTagNames.contains(TAG_NAME_SOLAR_TERM) ->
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
