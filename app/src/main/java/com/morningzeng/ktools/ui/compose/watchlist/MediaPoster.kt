package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * TMDB 海报 / 背景图加载组件。
 *
 * @param model 图片 URL 或任意 Coil 可识别的数据模型
 * @param contentScale 图片缩放模式（默认 CenterCrop）
 * @param modifier 外部修饰符
 * @param placeholder 占位 Painter
 * @param error 错误 Painter
 */
@Composable
fun MediaPoster(
    model: Any?,
    modifier: Modifier = Modifier,
    contentScale: androidx.compose.ui.layout.ContentScale = ContentScale.Crop,
    placeholder: androidx.compose.ui.graphics.painter.Painter? = null,
    error: androidx.compose.ui.graphics.painter.Painter? = null,
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(model)
            .crossfade(true)
            .build(),
        contentDescription = null,
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentScale = contentScale,
        placeholder = placeholder,
        error = error,
    )
}
