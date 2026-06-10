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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.seal.TagTypeCount
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 情绪光谱卡片
 *
 * 水平条形图展示各 TagType 的节假日分布，
 * 每条带有 emoji 标签和百分比，颜色取自 TagType.colorSeed。
 *
 * @param emotionSpectrum 情绪分布数据
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun EmotionSpectrumCard(
    emotionSpectrum: List<TagTypeCount>,
    modifier: Modifier = Modifier
) {
    ReportCard(
        title = stringResource(R.string.report_emotion_spectrum_title),
        emoji = "🎭",
        modifier = modifier
    ) {
        if (emotionSpectrum.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val total = emotionSpectrum.sumOf { it.count }
            val sorted = emotionSpectrum.sortedByDescending { it.count }

            // 动画进度
            val animationProgress = remember { Animatable(0f) }
            LaunchedEffect(sorted) {
                animationProgress.snapTo(0f)
                animationProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = AnimationDurations.slow)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                sorted.forEach { item ->
                    EmotionBar(
                        tagType = item.tagType,
                        count = item.count,
                        percentage = if (total > 0) item.count.toFloat() / total else 0f,
                        progress = animationProgress.value
                    )
                }
            }
        }
    }
}

@Composable
private fun EmotionBar(
    tagType: TagType,
    count: Int,
    percentage: Float,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val barColor = Color(tagType.colorSeed)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Emoji + 标签名
        Text(
            text = "${tagType.emoji} ${stringResource(tagType.labelRes)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(80.dp)
        )

        // 条形图
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(Dimens.spacingLg)
        ) {
            val barHeight = size.height
            val barWidth = size.width * percentage * progress

            // 背景轨道
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(barHeight / 2),
                size = Size(size.width, barHeight)
            )
            // 前景条
            if (barWidth > 0f) {
                drawRoundRect(
                    color = barColor,
                    cornerRadius = CornerRadius(barHeight / 2),
                    size = Size(barWidth.coerceAtLeast(barHeight), barHeight)
                )
            }
        }

        Spacer(modifier = Modifier.width(Dimens.spacingSm))

        // 百分比
        Text(
            text = "${(percentage * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(36.dp)
        )
    }
}
