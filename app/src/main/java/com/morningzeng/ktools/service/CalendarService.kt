package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import java.time.LocalDate
import java.time.Year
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
        holidayType: com.morningzeng.ktools.enums.HolidayType,
        calendarType: CalendarType
    ): Pair<String, String> {
        if (month == null || day == null) return "" to ""

        val now = LocalDate.now()
        val distance = calculateDistance(year, month, day, calendarType, now)

        // 第一行：日期信息
        val dateLine = buildDateLine(year, month, day, holidayType, calendarType)

        // 第二行：情境文案
        val contextLine = buildContextLine(title, year, month, day, holidayType, calendarType, distance, now)

        return dateLine to contextLine
    }

    /**
     * 构建日期行
     */
    private fun buildDateLine(
        year: Int?,
        month: Int,
        day: Int,
        holidayType: com.morningzeng.ktools.enums.HolidayType,
        calendarType: CalendarType
    ): String {
        // 续订类特殊处理
        if (holidayType == com.morningzeng.ktools.enums.HolidayType.SUBSCRIPTION_RENEWAL) {
            return "每月${month}月${day}日"
        }

        // 根据日历类型显示
        return if (calendarType == CalendarType.LUNAR) {
            val calendar = ChineseCalendar(Year.now().value, month, day, calendarType)
            calendar.lunar.toString(false)
        } else {
            "${month}月${day}日"
        }
    }

    /**
     * 构建情境行
     */
    private fun buildContextLine(
        title: String,
        year: Int?,
        month: Int,
        day: Int,
        holidayType: com.morningzeng.ktools.enums.HolidayType,
        calendarType: CalendarType,
        distance: Int,
        now: LocalDate
    ): String {
        return when (holidayType) {
            com.morningzeng.ktools.enums.HolidayType.BIRTHDAY ->
                buildBirthdayContext(year, month, day, calendarType, distance, now)
            com.morningzeng.ktools.enums.HolidayType.DEAD_ANNIVERSARY ->
                buildMemorialContext(year, month, day, calendarType, distance, now)
            com.morningzeng.ktools.enums.HolidayType.SUBSCRIPTION_RENEWAL ->
                buildSubscriptionContext(distance)
            com.morningzeng.ktools.enums.HolidayType.RED_FESTIVAL,
            com.morningzeng.ktools.enums.HolidayType.OTHER_FESTIVAL,
            com.morningzeng.ktools.enums.HolidayType.CN ->
                buildFestivalContext(title, distance)
            com.morningzeng.ktools.enums.HolidayType.MARKETING_FESTIVAL ->
                buildMarketingContext(title, distance)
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
     * 生日类情境文案
     */
    private fun buildBirthdayContext(
        year: Int?,
        month: Int,
        day: Int,
        calendarType: CalendarType,
        distance: Int,
        now: LocalDate
    ): String {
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
     * 纪念日类情境文案
     */
    private fun buildMemorialContext(
        year: Int?,
        month: Int,
        day: Int,
        calendarType: CalendarType,
        distance: Int,
        now: LocalDate
    ): String {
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
     * 节日类情境文案
     */
    private fun buildFestivalContext(title: String, distance: Int): String {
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
    fun getNotificationEmoji(title: String, holidayType: HolidayType): String {
        return when (holidayType) {
            HolidayType.BIRTHDAY -> "🎂"
            HolidayType.DEAD_ANNIVERSARY -> "🕯️"
            HolidayType.SUBSCRIPTION_RENEWAL -> "💳"
            else -> getFestivalEmoji(title)
        }
    }

    // ==================== TopBar 标题 ====================

    /**
     * 获取 TopBar 标题数据
     *
     * @param holidays 节假日列表
     * @return TopBar 标题数据
     */
    fun getTopBarTitleData(holidays: List<Holiday>): TopBarTitleData {
        val now = LocalDate.now()
        val todayCalendar = ChineseCalendar(now)

        // 主日期行：6月3日 · 四月十八
        val primaryLine = "${now.monthValue}月${now.dayOfMonth}日 · ${todayCalendar.lunar.toString(false)}"

        // 查找今日节日
        val todayHolidays = holidays.filter { holiday ->
            val month = holiday.month ?: return@filter false
            val day = holiday.day ?: return@filter false
            calculateDistance(holiday.year, month, day, holiday.calendarType) == 0
        }

        if (todayHolidays.isNotEmpty()) {
            val first = todayHolidays.first()
            val emoji = getNotificationEmoji(first.title, first.holidayType)
            val names = todayHolidays.joinToString("、") { it.title }

            // 生日类特殊处理
            val secondaryLine = if (first.holidayType == HolidayType.BIRTHDAY) {
                "$emoji ${names}今天生日"
            } else {
                "$emoji ${names}快乐！"
            }
            return TopBarTitleData(primaryLine, secondaryLine)
        }

        // 查找最近节日（7天内）
        val upcomingHolidays = holidays.mapNotNull { holiday ->
            val month = holiday.month ?: return@mapNotNull null
            val day = holiday.day ?: return@mapNotNull null
            val distance = calculateDistance(holiday.year, month, day, holiday.calendarType)
            if (distance in 1..7) holiday to distance else null
        }.sortedBy { it.second }

        if (upcomingHolidays.isNotEmpty()) {
            val (holiday, distance) = upcomingHolidays.first()
            val emoji = getNotificationEmoji(holiday.title, holiday.holidayType)

            val secondaryLine = when (distance) {
                1 -> "$emoji 明天就是${holiday.title}了"
                else -> "$emoji ${holiday.title}还有 $distance 天"
            }
            return TopBarTitleData(primaryLine, secondaryLine)
        }

        return TopBarTitleData(primaryLine)
    }
}
