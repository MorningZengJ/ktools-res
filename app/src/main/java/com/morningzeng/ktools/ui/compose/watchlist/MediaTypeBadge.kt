package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 媒体类型标签 —— "电影" / "电视剧"
 */
@Composable
fun MediaTypeBadge(
    mediaType: MediaType,
    modifier: Modifier = Modifier,
) {
    val (text, bg) = when (mediaType) {
        MediaType.MOVIE -> "电影" to MaterialTheme.colorScheme.primaryContainer
        MediaType.TV -> "电视剧" to MaterialTheme.colorScheme.secondaryContainer
    }
    Text(
        text = text,
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusXs))
            .background(bg)
            .padding(horizontal = Dimens.spacingXs, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
    )
}
