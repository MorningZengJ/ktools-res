package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 观影清单卡片 —— 海报 + 标题 + 评分 + 类型标签 + 观看状态。
 *
 * 采用非对称布局：左侧海报（5:8），右侧为元数据区域。
 * 支持按压缩放反馈和图片轮廓线。
 */
@Composable
fun MediaCard(
    item: WatchlistItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = AnimationDurations.fast,
        ),
        label = "cardScale",
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusLg))
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) { onClick() },
        tonalElevation = Dimens.cardElevationLow,
        shape = RoundedCornerShape(Dimens.radiusLg),
    ) {
        Row(modifier = Modifier.padding(Dimens.spacingSm)) {
            // ── 左侧：海报（5:8）──
            PosterSection(
                posterPath = item.posterPath,
                modifier = Modifier.weight(0.38f),
            )

            // ── 右侧：元数据 ──
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .padding(
                        start = Dimens.spacingSmMd,
                        top = Dimens.spacingXxs,
                        bottom = Dimens.spacingXxs,
                    ),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
            ) {
                // 标题
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // 原标题（如果有且与标题不同）
                if (!item.originalTitle.isNullOrBlank() && item.originalTitle != item.title) {
                    Text(
                        text = item.originalTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // 评分 + 类型标签 行
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.voteAverage != null) {
                        VoteBadge(voteAverage = item.voteAverage)
                    }
                    MediaTypeBadge(mediaType = item.mediaType)
                }

                // 年份
                item.releaseDate?.take(4)?.let { year ->
                    Text(
                        text = year,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 观看状态
                if (item.watched) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconTiny),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "已看",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = Dimens.spacingXxxs),
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════
//  海报区域
// ═══════════════════════════════════════════

/**
 * 海报区域，使用 [MediaPoster] 加载图片并添加轮廓线。
 *
 * 当海报路径为 null 时，显示 surfaceVariant 背景 + 电影图标占位。
 */
@Composable
private fun PosterSection(
    posterPath: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .imageOutline(),
        contentAlignment = Alignment.Center,
    ) {
        if (posterPath != null) {
            MediaPoster(
                model = TmdbImageUrl.posterList(posterPath),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // 无海报时的占位符
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Movie,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconXl),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                )
            }
        }
    }
}
