package com.morningzeng.ktools.ui.compose.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 日历网格中的单个日期格子
 *
 * 墨历风格设计：
 * - 选中状态：圆角矩形背景 + 主色
 * - 今天：底部小圆点指示器
 * - 周末：公历日数字用强调色
 * - 农历日以小字显示在公历日下方，如历书批注
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun CalendarDayCell(
    day: CalendarDay,
    inkDark: Color,
    inkMuted: Color,
    inkFaint: Color,
    accentRed: Color,
    surfaceElevated: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelected = day.isSelected
    val isToday = day.isToday
    val isWeekend = day.isWeekend

    // 背景色
    val backgroundColor = when {
        isSelected -> accentRed
        else -> Color.Transparent
    }

    // 公历日数字颜色
    val solarColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> accentRed
        isWeekend -> accentRed.copy(alpha = 0.8f)
        else -> inkDark
    }

    // 农历文字颜色
    val lunarColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
        isToday -> accentRed.copy(alpha = 0.7f)
        else -> inkFaint
    }

    // 农历文字粗细（初一、十五等重要日子加粗）
    val lunarWeight = when {
        day.lunarText == "初一" || day.lunarText == "十五" -> FontWeight.Medium
        else -> FontWeight.Normal
    }

    Box(
        modifier = modifier
            .aspectRatio(0.85f) // 略扁，给文字更多横向空间
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 公历日
            Text(
                text = day.solarDay.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp,
                color = solarColor,
                maxLines = 1
            )

            // 农历日（如历书批注）
            Text(
                text = day.lunarText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = lunarWeight,
                color = lunarColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = 0.sp
            )
        }

        // 今天指示器（底部小圆点，仅未选中时显示）
        if (isToday && !isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .size(4.dp)
                    .background(accentRed, CircleShape)
            )
        }
    }
}
