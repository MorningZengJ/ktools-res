package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 瀑布流网格卡片 — 适用于 [AddToWatchlistSheet] 的两列垂直网格布局。
 *
 * 纵向布局：海报 (2:3) + 底部信息区（标题 + 年份 + 评分），
 * 默认 [MediaTypeBadge] 叠加在海报右上角，可通过 [overlay] 自定义。
 */
@Composable
fun WaterfallMediaCard(
    posterPath: String?,
    title: String,
    year: String?,
    voteAverage: Float?,
    mediaType: MediaType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    overlay: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd)),
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(Dimens.radiusMd),
    ) {
        Column {
            // 海报区域
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
            ) {
                MediaPoster(
                    model = TmdbImageUrl.posterList(posterPath),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                if (overlay != null) {
                    overlay()
                } else {
                    MediaTypeBadge(
                        mediaType = mediaType,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Dimens.spacingXs),
                    )
                }
            }
            // 信息区域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.spacingXs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                year?.let { y ->
                    Text(
                        text = y,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                VoteBadge(voteAverage = voteAverage)
            }
        }
    }
}
