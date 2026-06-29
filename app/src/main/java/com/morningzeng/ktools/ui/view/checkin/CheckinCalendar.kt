package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.CheckinRecord
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * 签到日历网格。
 *
 * 7 列布局（一~日），月份首日前的空位用 day=0 补齐。
 * 月份切换时有水平滑动过渡动画。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Composable
fun CheckinCalendar(
    days: List<CheckinRecord>,
    selectedMonth: String,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val yearMonth = YearMonth.parse(selectedMonth, MONTH_FORMATTER)
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfWeek = yearMonth.atDay(1).dayOfWeek.value // 1=Mon

    // 构造显示列表：前导空白 + 实际日期
    val displayDays = buildList<CalendarItem?> {
        // 前导空白格（周一为第一天，周日为第7天）
        val leadingBlanks = if (firstDayOfWeek == 7) 0 else firstDayOfWeek - 1
        repeat(leadingBlanks) { add(null) }
        // 实际日期
        for (day in 1..daysInMonth) {
            val dateStr = yearMonth.atDay(day).format(DATE_FORMATTER)
            val record = days.find { it.checkinDate == dateStr }
            add(CalendarItem(day, record != null, record?.quotaAwarded ?: 0L))
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // ===== 星期标题行（pill 背景） =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Dimens.radiusSm))
                .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WEEKDAY_LABEL_IDS.forEach { id ->
                    Text(
                        text = stringResource(id),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingXs))

        // ===== 日期网格（AnimatedContent 实现月份切换动画） =====
        AnimatedContent(
            targetState = selectedMonth,
            transitionSpec = {
                (slideInHorizontally(
                    animationSpec = tween(AnimationDurations.normal)
                ) { it } togetherWith slideOutHorizontally(
                    animationSpec = tween(AnimationDurations.normal)
                ) { -it })
            },
            label = "month_transition"
        ) { _ ->
            Column {
                val rows = displayDays.chunked(7)
                for (rowIndex in rows.indices) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (item in rows[rowIndex]) {
                            if (item == null) {
                                CheckinDayCell(
                                    day = 0,
                                    isChecked = false,
                                    isToday = false,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                val (day, isChecked, quota) = item
                                val dateStr = yearMonth.atDay(day).format(DATE_FORMATTER)
                                val isToday = dateStr == today.format(DATE_FORMATTER)
                                CheckinDayCell(
                                    day = day,
                                    isChecked = isChecked,
                                    isToday = isToday,
                                    quotaAwarded = quota,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        // 补齐不足 7 个的尾行
                        val missing = 7 - rows[rowIndex].size
                        repeat(missing) {
                            CheckinDayCell(
                                day = 0,
                                isChecked = false,
                                isToday = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    // 行间距
                    if (rowIndex < rows.lastIndex) {
                        Spacer(modifier = Modifier.height(Dimens.spacingXxs))
                    }
                }
            }
        }
    }
}

private val MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM")
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")

/** 日历格子显示项 */
private data class CalendarItem(
    val day: Int,
    val isChecked: Boolean,
    val quotaAwarded: Long
)

private val WEEKDAY_LABEL_IDS = listOf(
    R.string.weekday_mon, R.string.weekday_tue, R.string.weekday_wed,
    R.string.weekday_thu, R.string.weekday_fri, R.string.weekday_sat, R.string.weekday_sun
)
