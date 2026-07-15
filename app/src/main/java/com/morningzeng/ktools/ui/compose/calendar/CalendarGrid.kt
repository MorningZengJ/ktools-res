package com.morningzeng.ktools.ui.compose.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import java.time.LocalDate
import java.time.YearMonth

/**
 * 自定义日历网格组件
 *
 * 墨历风格：融合传统农历历法排版与现代极简美学。
 * 每个日期格子上方显示公历日，下方以小字显示对应农历日。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun CalendarGrid(
    displayYear: Int,
    displayMonth: Int,
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    weekdayLabels: List<String>,
    inkDark: Color,
    inkMuted: Color,
    inkFaint: Color,
    accentRed: Color,
    surfaceElevated: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onYearClick: (() -> Unit)? = null
) {
    val today = LocalDate.now()
    val yearMonth = YearMonth.of(displayYear, displayMonth)
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfWeek = yearMonth.atDay(1).dayOfWeek.value % 7 // 0=周日

    // 预计算本月每天的农历文本（缓存，仅年月变化时重算）
    val lunarTexts = remember(displayYear, displayMonth) {
        (1..daysInMonth).map { day ->
            try {
                ChineseCalendar(displayYear, displayMonth, day, CalendarType.SOLAR).lunar.toString()
            } catch (_: Exception) {
                ""
            }
        }
    }

    // 构建网格数据
    val cells = remember(displayYear, displayMonth, selectedYear, selectedMonth, selectedDay, today) {
        buildList {
            repeat(firstDayOfWeek) { add(null) }
            for (day in 1..daysInMonth) {
                val date = LocalDate.of(displayYear, displayMonth, day)
                val dow = date.dayOfWeek.value % 7
                add(
                    CalendarDay(
                        solarDay = day,
                        lunarText = lunarTexts[day - 1],
                        date = date,
                        isToday = date == today,
                        isSelected = date.year == selectedYear
                                && date.monthValue == selectedMonth
                                && date.dayOfMonth == selectedDay,
                        isCurrentMonth = true,
                        isWeekend = dow == 0 || dow == 6
                    )
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // ── 月份导航栏 ──
        MonthNavigationBar(
            displayYear = displayYear,
            displayMonth = displayMonth,
            accentColor = accentRed,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onYearClick = onYearClick
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // ── 星期标题行 ──
        WeekdayHeader(
            labels = weekdayLabels,
            accentColor = accentRed,
            inkFaint = inkFaint
        )

        Spacer(modifier = Modifier.height(Dimens.spacingSm))

        // ── 日期网格 ──
        val rows = cells.chunked(7)
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                val paddedRow = row + List(7 - row.size) { null }
                paddedRow.forEach { day ->
                    if (day != null) {
                        CalendarDayCell(
                            day = day,
                            inkDark = inkDark,
                            inkMuted = inkMuted,
                            inkFaint = inkFaint,
                            accentRed = accentRed,
                            surfaceElevated = surfaceElevated,
                            onClick = { onDaySelected(day.date) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
