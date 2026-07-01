package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.CheckinRecord
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerPadding
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * 签到奖励趋势折线图。
 *
 * 展示当前月份每日签到获得的 RMB 奖励金额变化趋势。
 * 未签到的日期显示为 0。
 *
 * @param days 当月签到记录列表
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Composable
fun CheckinRewardChart(
    days: List<CheckinRecord>,
    modifier: Modifier = Modifier
) {
    val yearMonth = YearMonth.now()
    val daysInMonth = yearMonth.lengthOfMonth()

    // 构建当月每一天的奖励数据（未签到的日期为 0.0）
    val rewardData = (1..daysInMonth).map { day ->
        val dateStr = yearMonth.atDay(day).format(DATE_FORMATTER)
        val record = days.find { it.checkinDate == dateStr }
        if (record != null) {
            Constants.Checkin.quotaToRmb(record.quotaAwarded)
        } else {
            0.0
        }
    }

    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(rewardData) {
        modelProducer.runTransaction {
            add(LineCartesianLayerModel.partial { series(*rewardData.toTypedArray()) })
        }
    }

    // 渐变区域填充（折线下方的半透明渐变）
    val areaFillBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.02f)
        )
    )

    val lineLayer = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.Line(
                fill = LineCartesianLayer.LineFill.single(
                    Fill(MaterialTheme.colorScheme.primary)
                ),
                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp),
                areaFill = LineCartesianLayer.AreaFill.single(Fill(areaFillBrush)),
                interpolator = LineCartesianLayer.Interpolator.cubic()
            )
        )
    )

    CartesianChartHost(
        chart = rememberCartesianChart(
            lineLayer,
            startAxis = VerticalAxis.rememberStart(
                valueFormatter = CartesianValueFormatter.decimal(
                    decimalCount = 2,
                    prefix = "¥"
                )
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = CartesianValueFormatter { _, value, _ ->
                    val day = value.toInt() + 1
                    if (day in 1..daysInMonth) day.toString() else " "
                }
            ),
            layerPadding = {
                CartesianLayerPadding(
                    unscalableStart = 4.dp,
                    unscalableEnd = 4.dp
                )
            }
        ),
        modelProducer = modelProducer,
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp),
        animationSpec = tween(AnimationDurations.slow)
    )
}

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")
