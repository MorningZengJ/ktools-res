package com.morningzeng.ktools.ui.view.holiday.report

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.model.seal.RepeatTypeCount
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 重复模式环形图卡片
 *
 * 展示各重复类型（每年/每月/每周/每天/自定义）的分布。
 *
 * @param repeatTypeDistribution 重复类型分布数据
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun RepeatTypeCard(
    repeatTypeDistribution: List<RepeatTypeCount>,
    modifier: Modifier = Modifier
) {
    ReportCard(
        title = stringResource(R.string.report_repeat_type_title),
        emoji = "🔄",
        modifier = modifier
    ) {
        if (repeatTypeDistribution.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val repeatColors = mapOf(
                RepeatType.YEARLY to Color(0xFFC4704B),
                RepeatType.MONTHLY to Color(0xFF4A7FB5),
                RepeatType.WEEKLY to Color(0xFF5E8C6A),
                RepeatType.DAILY to Color(0xFF8B7EC8),
                RepeatType.CUSTOM to Color(0xFFD4726A),
            )

            val total = repeatTypeDistribution.sumOf { it.count }.toFloat()
            val slices = repeatTypeDistribution.map { item ->
                DonutSliceData(
                    color = repeatColors[item.repeatType] ?: Color.Gray,
                    percentage = item.count / total
                )
            }

            // 动画
            val animationProgress = remember { Animatable(0f) }
            LaunchedEffect(repeatTypeDistribution) {
                animationProgress.snapTo(0f)
                animationProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = AnimationDurations.slow)
                )
            }

            val trackColor = MaterialTheme.colorScheme.surfaceVariant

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

                // 图例（换行排列）
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                ) {
                    repeatTypeDistribution.forEach { item ->
                        val color = repeatColors[item.repeatType] ?: Color.Gray
                        val label = stringResource(item.repeatType.descResId)
                        LegendItem(
                            color = color,
                            label = "$label ${item.count}",
                            modifier = Modifier.padding(end = Dimens.spacingSm)
                        )
                    }
                }
            }
        }
    }
}
