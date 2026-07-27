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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 影视清单网格卡片 —— 海报 + 标题 + 评分 + 类型标签 + 观看状态。
 *
 * 采用垂直布局：上方海报（2:3），下方为元数据区域。
 * 支持按压缩放反馈和图片轮廓线。
 * 状态徽章可点击切换观看状态。
 *
 * @author Morning Zeng
 * @since 2026-07-27
 */
@Composable
fun WatchlistGridCard(
    item: WatchlistItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onStatusChange: (WatchStatus) -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    var showStatusMenu by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = AnimationDurations.fast,
        ),
        label = "cardScale",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) { onClick() },
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(Dimens.radiusMd),
    ) {
        Column {
            // 海报区域
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .imageOutline(),
                contentAlignment = Alignment.Center,
            ) {
                if (item.posterPath != null) {
                    MediaPoster(
                        model = TmdbImageUrl.posterList(item.posterPath),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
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

                // 媒体类型徽章（右上角）
                MediaTypeBadge(
                    mediaType = item.mediaType,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Dimens.spacingXs),
                )
            }

            // 信息区域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.spacingXs),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXxs),
            ) {
                // 标题
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // 年份
                item.releaseDate?.take(4)?.let { year ->
                    Text(
                        text = year,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 评分 + 观看状态 行
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.voteAverage != null) {
                        VoteBadge(voteAverage = item.voteAverage)
                    }

                    // 观看状态徽章（可点击切换）
                    Box {
                        WatchStatusBadge(
                            status = item.watchStatus,
                            onClick = { showStatusMenu = true },
                        )
                        WatchStatusMenu(
                            expanded = showStatusMenu,
                            onDismissRequest = { showStatusMenu = false },
                            currentStatus = item.watchStatus,
                            onStatusSelected = onStatusChange,
                        )
                    }
                }
            }
        }
    }
}