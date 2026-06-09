package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.percent

/**
 * @author Morning Zeng
 * @since 2025-03-14
 */
@Composable
fun LinearProgressIndicatorText(value: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        val animatedProgress by animateFloatAsState(
            value,
            ProgressIndicatorDefaults.ProgressAnimationSpec,
            label = "progress_animation"
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            // 进度条
            LinearProgressIndicatorT(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
            )

            // 百分比文字
            Text(
                text = value.percent(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinearProgressIndicatorT(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    strokeCap: StrokeCap = StrokeCap.Round,
    gapSize: Dp = 0.dp,
    drawStopIndicator: DrawScope.() -> Unit = {
        // 不绘制停止指示器，使用圆角
    },
) {
    val coercedProgress = { progress().coerceIn(0f, 1f) }

    Canvas(
        modifier = modifier
            .then(IncreaseSemanticsBounds)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(coercedProgress(), 0f..1f)
            }
            .clip(RoundedCornerShape(6.dp))
    ) {
        val width = size.width
        val height = size.height
        val cornerRadius = CornerRadius(height / 2, height / 2)

        // 绘制轨道
        drawRoundRect(
            color = trackColor,
            cornerRadius = cornerRadius,
            size = Size(width, height)
        )

        // 绘制进度
        val progressWidth = width * coercedProgress()
        if (progressWidth > 0) {
            drawRoundRect(
                color = color,
                cornerRadius = cornerRadius,
                size = Size(progressWidth, height)
            )
        }
    }
}

val IncreaseSemanticsBounds: Modifier =
    Modifier
        .layout { measurable, constraints ->
            val paddingPx = 10.dp.roundToPx()
            val newConstraint = constraints.offset(0, paddingPx * 2)
            val placeable = measurable.measure(newConstraint)

            val height = placeable.height - paddingPx * 2
            val width = placeable.width
            layout(width, height) { placeable.place(0, -paddingPx) }
        }
        .semantics(mergeDescendants = true) {}
        .padding(vertical = 10.dp)
