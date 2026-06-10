package com.morningzeng.ktools.ui.view.holiday.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.HolidayReportData
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 报表概览卡片
 *
 * 展示总节假日数、标签数、日历类型分布等核心指标。
 *
 * @param data 报表数据
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun ReportOverviewCard(
    data: HolidayReportData,
    modifier: Modifier = Modifier
) {
    ReportCard(
        title = stringResource(R.string.report_overview_title),
        emoji = "📊",
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            OverviewStat(
                value = "${data.totalCount}",
                label = stringResource(R.string.report_total_holidays),
                color = MaterialTheme.colorScheme.primary
            )
            OverviewStat(
                value = "${data.tagCount}",
                label = stringResource(R.string.report_total_tags),
                color = MaterialTheme.colorScheme.secondary
            )
            val solarCount = data.calendarTypeDistribution
                .firstOrNull { it.calendarType.name == "SOLAR" }?.count ?: 0
            val lunarCount = data.calendarTypeDistribution
                .firstOrNull { it.calendarType.name == "LUNAR" }?.count ?: 0
            OverviewStat(
                value = "$solarCount",
                label = stringResource(R.string.report_solar_count),
                color = MaterialTheme.colorScheme.tertiary
            )
            OverviewStat(
                value = "$lunarCount",
                label = stringResource(R.string.report_lunar_count),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun OverviewStat(
    value: String,
    label: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = color,
            fontWeight = FontWeight.Light
        )
        Spacer(modifier = Modifier.height(Dimens.spacingXxs))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
