package com.morningzeng.ktools.ui.view.holiday.report

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.MonthCount
import com.morningzeng.ktools.ui.theme.Dimens
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries

/**
 * 月份分布柱状图卡片
 *
 * 使用 Vico CartesianChartHost 展示 1-12 月的节假日分布。
 *
 * @param monthDistribution 按月份分布数据
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun MonthlyDistributionCard(
    monthDistribution: List<MonthCount>,
    modifier: Modifier = Modifier
) {
    ReportCard(
        title = stringResource(R.string.report_monthly_distribution_title),
        emoji = "📅",
        modifier = modifier
    ) {
        if (monthDistribution.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val monthLabels = listOf(
                stringResource(R.string.month_jan),
                stringResource(R.string.month_feb),
                stringResource(R.string.month_mar),
                stringResource(R.string.month_apr),
                stringResource(R.string.month_may),
                stringResource(R.string.month_jun),
                stringResource(R.string.month_jul),
                stringResource(R.string.month_aug),
                stringResource(R.string.month_sep),
                stringResource(R.string.month_oct),
                stringResource(R.string.month_nov),
                stringResource(R.string.month_dec),
            )

            // 构建 12 个月的数据（缺失月份补 0）
            val monthlyData = (1..12).map { month ->
                monthDistribution.firstOrNull { it.month == month }?.count ?: 0
            }

            val modelProducer = remember { CartesianChartModelProducer() }
            LaunchedEffect(monthlyData) {
                modelProducer.runTransaction {
                    columnSeries { series(*monthlyData.toTypedArray()) }
                }
            }

            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberColumnCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        valueFormatter = { _, value, _ ->
                            monthLabels.getOrElse(value.toInt()) { "" }
                        }
                    ),
                ),
                modelProducer = modelProducer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.spacing2xl * 5)
            )
        }
    }
}
