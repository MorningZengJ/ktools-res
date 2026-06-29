package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.CheckinRecord
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * 签到奖励趋势折线图。
 *
 * 展示当前月份每日签到获得的 RMB 奖励金额变化趋势。
 * 未签到的日期显示为 0。
 *
 * @param days 当月签到记录列表
 * @param selectedMonth 当前选中月份，格式 "yyyy-MM"
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Composable
fun CheckinRewardChart(
    days: List<CheckinRecord>,
    selectedMonth: String,
    modifier: Modifier = Modifier
) {
    val yearMonth = YearMonth.parse(selectedMonth, MONTH_FORMATTER)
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
            lineSeries { series(*rewardData.toTypedArray()) }
        }
    }

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = { _, value, _ ->
                    val day = value.toInt() + 1 // Vico x 轴从 0 开始
                    if (day in 1..daysInMonth) day.toString() else ""
                }
            ),
        ),
        modelProducer = modelProducer,
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
    )
}

private val MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM")
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")
