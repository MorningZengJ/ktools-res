package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.AlphaValues
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 观影清单空状态 —— 诗意排版 + Canvas 装饰画。
 *
 * 设计理念来自「Cinematic Journal」：以胶卷齿孔状的同心虚线圆
 * 作为装饰元素，配合诗意标题和发现按钮，让空状态成为一次邀请。
 *
 * @param hasError 是否有错误（显示错误提示和重试引导）
 * @param onDiscoverClick 点击「发现影视」按钮的回调
 * @param modifier 修饰符
 */
@Composable
fun WatchlistEmptyState(
    hasError: Boolean = false,
    onDiscoverClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = AnimationDurations.slow,
            ),
        ),
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                modifier = Modifier.padding(Dimens.spacingXl),
            ) {
                // Canvas 装饰画 —— 胶卷齿孔同心圆
                FilmReelDecoration(
                    modifier = Modifier.size(120.dp),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                // 诗意标题
                Text(
                    text = stringResource(R.string.watchlist_empty_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraLight,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // 描述文字
                Text(
                    text = if (hasError) {
                        stringResource(R.string.watchlist_load_detail_failed)
                    } else {
                        stringResource(R.string.watchlist_empty)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(0.85f),
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMd))

                // CTA 按钮
                FilledTonalButton(
                    onClick = onDiscoverClick,
                    shape = RoundedCornerShape(Dimens.radiusXl),
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingXs))
                    Text(text = stringResource(R.string.watchlist_discover))
                }
            }
        }
    }
}

/**
 * 胶卷齿孔装饰画 —— 使用 Canvas 绘制同心虚线圆。
 *
 * 绘制三个同心圆，每个使用虚线描边模拟「胶卷齿孔」的视觉效果。
 */
@Composable
private fun FilmReelDecoration(
    modifier: Modifier = Modifier,
) {
    val surfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val dashEffect = PathEffect.dashPathEffect(
            intervals = floatArrayOf(8f, 16f),
            phase = 0f,
        )

        // 最外层虚线圆
        drawCircle(
            color = surfaceVariant.copy(alpha = 0.15f),
            radius = size.minDimension / 2 - 4.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx(), pathEffect = dashEffect),
        )

        // 中间层虚线圆
        drawCircle(
            color = surfaceVariant.copy(alpha = 0.25f),
            radius = size.minDimension / 2 - 24.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx(), pathEffect = dashEffect),
        )

        // 内层实心圆（胶卷中心轴孔）
        val innerRadius = 20.dp.toPx()
        drawCircle(
            color = accent.copy(alpha = 0.12f),
            radius = innerRadius,
            center = center,
        )
        drawCircle(
            color = accent.copy(alpha = 0.3f),
            radius = innerRadius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // 最内层小实心圆
        drawCircle(
            color = accent.copy(alpha = 0.6f),
            radius = 4.dp.toPx(),
            center = center,
        )
    }
}
