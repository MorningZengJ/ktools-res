package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * TMDB 评分徽章 —— 圆形彩色标签
 *
 * 绿色 ≥ 7.0，黄色 ≥ 5.0，红色 < 5.0，无评分时隐藏
 */
@Composable
fun VoteBadge(
    voteAverage: Float?,
    modifier: Modifier = Modifier,
) {
    if (voteAverage == null) return
    val color = when {
        voteAverage >= 7f -> MaterialTheme.colorScheme.primary
        voteAverage >= 5f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = Dimens.spacingXs, vertical = 2.dp),
    ) {
        Text(
            text = String.format("%.1f", voteAverage),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}
