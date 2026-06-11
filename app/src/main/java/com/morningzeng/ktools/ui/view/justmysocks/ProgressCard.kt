package com.morningzeng.ktools.ui.view.justmysocks

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import kotlinx.coroutines.delay

/**
 * 进度卡片组件
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
@Composable
fun ProgressCard(
    modifier: Modifier = Modifier,
    data: JustMySocksDTO,
    isFromCache: Boolean = false
) {
    // 进度条动画
    val animatedProgress by animateFloatAsState(
        targetValue = data.progress().toFloat(),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "progress_animation"
    )

    Card(
        modifier = modifier
            .shadow(
                elevation = Dimens.cardElevation,
                shape = RoundedCornerShape(Dimens.radius2xl),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            ),
        shape = RoundedCornerShape(Dimens.radius2xl),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
        ) {
            // 标题行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.jms_traffic_usage),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                AnimatedVisibility(
                    visible = isFromCache,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 2 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 2 })
                ) {
                    SuggestionChip(
                        onClick = {},
                        label = {
                            Text(
                                text = stringResource(R.string.jms_cached),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        shape = RoundedCornerShape(Dimens.radiusSm)
                    )
                }
            }

            // 进度指示器
            Box(
                modifier = Modifier
                    .size(Dimens.progressIndicatorSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .size(Dimens.progressIndicatorInnerSize)
                        .padding(Dimens.spacingSm),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = Dimens.progressIndicatorStrokeWidth
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = stringResource(R.string.jms_traffic_used),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 详细信息
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                TrafficInfoRow(
                    label = stringResource(R.string.jms_traffic_total),
                    value = data.total(),
                    icon = "▲"
                )
                TrafficInfoRow(
                    label = stringResource(R.string.jms_traffic_used),
                    value = data.used(),
                    icon = "▼"
                )
                TrafficInfoRow(
                    label = stringResource(R.string.jms_traffic_remaining),
                    value = data.remaining(),
                    icon = "▶"
                )
            }

            // 倒计时
            var countdown by remember(data.reset) { mutableLongStateOf(data.countdown()) }
            LaunchedEffect(data.reset) {
                while (true) {
                    countdown--
                    delay(AnimationDurations.countdownInterval.toLong())
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = Dimens.spacingSm),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 重置倒计时
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.jms_traffic_reset),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(Dimens.spacingXs))
                Text(
                    text = formatCountdown(LocalContext.current, countdown),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun TrafficInfoRow(
    label: String,
    value: String,
    icon: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            Text(
                text = icon,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatCountdown(context: android.content.Context, seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60

    return when {
        days > 0 -> context.getString(R.string.jms_time_days_hours, days, hours)
        hours > 0 -> context.getString(R.string.jms_time_hours_minutes, hours, minutes)
        minutes > 0 -> context.getString(R.string.jms_time_minutes_seconds, minutes, secs)
        else -> context.getString(R.string.jms_time_seconds, secs)
    }
}
