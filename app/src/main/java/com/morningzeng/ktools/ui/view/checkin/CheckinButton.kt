package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.LocalGlassEffect
import com.morningzeng.ktools.ui.theme.glassEffect

/**
 * 签到操作按钮（Hero Element）。
 *
 * 未签到状态：primary 实心圆 + 脉冲光环 + 弹簧按压动画。
 * 已签到状态：primaryContainer 圆 + 大号勾号 + 完成文案。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Composable
fun CheckinButton(
    checkedInToday: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val useGlass = LocalGlassEffect.current

    // 脉冲光环（仅未签到时显示）
    val glowTransition = rememberInfiniteTransition(label = "checkin_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val glowScale by glowTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    // 弹簧按压缩放
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = 0.4f,
            stiffness = 400f
        ),
        label = "checkin_scale"
    )

    // 按压旋转
    val pressRotation by animateFloatAsState(
        targetValue = if (isPressed) -3f else 0f,
        animationSpec = spring(stiffness = 400f),
        label = "checkin_rotation"
    )

    // 颜色动画
    val containerColor by animateColorAsState(
        targetValue = if (checkedInToday) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(AnimationDurations.normal),
        label = "checkin_color"
    )

    val contentColor by animateColorAsState(
        targetValue = if (checkedInToday) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = tween(AnimationDurations.normal),
        label = "checkin_content_color"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // ===== 脉冲光环（仅未签到状态） =====
        if (!checkedInToday) {
            Box(
                modifier = Modifier
                    .size(156.dp)
                    .graphicsLayer {
                        scaleX = glowScale
                        scaleY = glowScale
                    }
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha)
                    )
            )
        }

        // ===== 主按钮 =====
        Box(
            modifier = Modifier
                .scale(pressScale)
                .rotate(pressRotation)
                .shadow(
                    elevation = if (isPressed) 6.dp else 16.dp,
                    shape = CircleShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                )
                .clip(CircleShape)
                .then(
                    if (useGlass) {
                        Modifier.glassEffect(
                            backgroundColor = containerColor,
                            cornerRadius = 1000.dp
                        )
                    } else {
                        Modifier.background(containerColor)
                    }
                )
                .size(136.dp),
            contentAlignment = Alignment.Center
        ) {
            // 内容切换动画
            AnimatedContent(
                targetState = checkedInToday,
                transitionSpec = {
                    (fadeIn(tween(300)) + scaleIn(spring(stiffness = 200f)))
                        .togetherWith(fadeOut(tween(200)))
                },
                label = "checkin_content"
            ) { checked ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (checked) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = contentColor
                        )
                        Spacer(modifier = Modifier.height(Dimens.spacingXxs))
                        Text(
                            text = stringResource(R.string.checkin_button_done),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.checkin_button_today),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
