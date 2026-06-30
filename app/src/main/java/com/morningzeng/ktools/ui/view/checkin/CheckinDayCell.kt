package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 签到日历中的单日格子。
 *
 * 四种视觉状态：
 * - 空白格（day=0）：不渲染
 * - 已签到：统一 40dp 圆角方形，有奖励时显示金额，否则显示勾号
 * - 今天（未签到）：40dp 圆形脉冲描边
 * - 普通日：40dp 圆角小方块 + 日期数字
 *
 * @param day 日期数字（1-31），0 表示空白格
 * @param isChecked 该日期是否已签到
 * @param isToday 该日期是否为今天
 * @param quotaAwarded 该日期获得的千刀点数（0 表示无奖励或非签到日）
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Composable
fun CheckinDayCell(
    day: Int,
    isChecked: Boolean,
    isToday: Boolean,
    quotaAwarded: Long = 0,
    modifier: Modifier = Modifier
) {
    // 今天脉冲动画
    val infiniteTransition = rememberInfiniteTransition(label = "today_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(Dimens.spacingXxs),
        contentAlignment = Alignment.Center
    ) {
        when {
            day == 0 -> { /* 空白格：月首补齐 */ }

            // 今天且已签到：已签到样式 + 脉冲描边
            isToday && isChecked -> {
                CheckedContent(quotaAwarded)
                // 脉冲描边叠加层
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(Dimens.radiusMd))
                        .border(
                            width = Dimens.borderMedium,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha),
                            shape = RoundedCornerShape(Dimens.radiusMd)
                        )
                )
            }

            // 已签到（非今天）：圆角方形 + RMB 金额 + 勾号
            isChecked -> {
                CheckedContent(quotaAwarded)
            }

            // 今天（未签到）：脉冲描边圆
            isToday -> {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha * 0.08f)
                        )
                        .border(
                            width = Dimens.borderMedium,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 普通未签到日：日期数字 + 微弱背景
            else -> {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(Dimens.radiusSm))
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** 已签到日期的内容：金额 或 勾号，内嵌在统一尺寸的圆角方形内 */
@Composable
private fun CheckedContent(quotaAwarded: Long) {
    val hasReward = quotaAwarded > 0

    Box(
        modifier = Modifier
            .size(40.dp)
            .shadow(
                elevation = Dimens.cardElevationLow,
                shape = RoundedCornerShape(Dimens.radiusMd),
                ambientColor = MaterialTheme.colorScheme.primaryContainer,
                spotColor = MaterialTheme.colorScheme.primaryContainer
            )
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (hasReward) {
            Text(
                text = "%.2f".format(Constants.Checkin.quotaToRmb(quotaAwarded)),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconMd),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
