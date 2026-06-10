package com.morningzeng.ktools.ui.view.holiday.report

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.seal.CalendarTypeCount
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 日历类型环形图卡片
 *
 * 展示公历 vs 农历的节假日分布。
 *
 * @param calendarTypeDistribution 日历类型分布数据
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun CalendarTypeCard(
    calendarTypeDistribution: List<CalendarTypeCount>,
    modifier: Modifier = Modifier
) {
    ReportCard(
        title = stringResource(R.string.report_calendar_type_title),
        emoji = "🌙",
        modifier = modifier
    ) {
        if (calendarTypeDistribution.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val solarColor = Color(0xFF4A7FB5)
            val lunarColor = Color(0xFFFFB74D)
            val trackColor = MaterialTheme.colorScheme.surfaceVariant

            val total = calendarTypeDistribution.sumOf { it.count }.toFloat()
            val slices = calendarTypeDistribution.map { item ->
                val color = when (item.calendarType) {
                    CalendarType.SOLAR -> solarColor
                    CalendarType.LUNAR -> lunarColor
                }
                DonutSliceData(color = color, percentage = item.count / total)
            }

            // 动画
            val animationProgress = remember { Animatable(0f) }
            LaunchedEffect(calendarTypeDistribution) {
                animationProgress.snapTo(0f)
                animationProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = AnimationDurations.slow)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DonutChart(
                    slices = slices,
                    progress = animationProgress.value,
                    trackColor = trackColor,
                    modifier = Modifier.size(Dimens.spacing2xl * 4)
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                // 图例
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
                ) {
                    calendarTypeDistribution.forEach { item ->
                        val color = when (item.calendarType) {
                            CalendarType.SOLAR -> solarColor
                            CalendarType.LUNAR -> lunarColor
                        }
                        val label = when (item.calendarType) {
                            CalendarType.SOLAR -> stringResource(R.string.calendar_type_solar)
                            CalendarType.LUNAR -> stringResource(R.string.calendar_type_lunar)
                        }
                        LegendItem(
                            color = color,
                            label = "$label ${item.count}",
                        )
                    }
                }
            }
        }
    }
}

/**
 * 通用环形图数据
 */
data class DonutSliceData(
    val color: Color,
    val percentage: Float,
)

/**
 * 通用环形图组件
 */
@Composable
fun DonutChart(
    slices: List<DonutSliceData>,
    progress: Float,
    trackColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 24f,
) {
    Canvas(modifier = modifier) {
        val canvasSize = size.minDimension
        val radius = (canvasSize - strokeWidth) / 2
        val center = Offset(size.width / 2, size.height / 2)
        val arcSize = Size(radius * 2, radius * 2)
        val topLeft = Offset(center.x - radius, center.y - radius)

        // 背景轨道
        drawCircle(
            color = trackColor,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // 各段弧线
        var startAngle = -90f
        slices.forEach { slice ->
            val sweepAngle = slice.percentage * 360f * progress
            if (sweepAngle > 0f) {
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            startAngle += slice.percentage * 360f
        }
    }
}
