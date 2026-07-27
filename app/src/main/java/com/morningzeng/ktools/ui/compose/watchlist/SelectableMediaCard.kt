package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType

private val CORNER_SIZE = 64.dp
private val TRIANGLE_COLOR = Color.Black.copy(alpha = 0.55f)

/**
 * 瀑布流媒体卡片 —— 右上角渐变斜三角折叠角 + 心形心愿标识。
 *
 * 点击卡片主体跳转详情页，点击心形切换心愿状态。
 * 斜三角从角落沿对角线渐变至透明，形成精致的折叠角视觉效果。
 *
 * @param isInWishlist 当前是否已在心愿单（实心心形 vs 空心心形）
 * @param onClick      点击卡片主体 → 跳转详情页
 * @param onToggleWishlist 点击心形 → 添加/移除心愿
 */
@Composable
fun SelectableMediaCard(
    posterPath: String?,
    title: String,
    year: String?,
    voteAverage: Float?,
    mediaType: MediaType,
    isInWishlist: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WaterfallMediaCard(
        posterPath = posterPath,
        title = title,
        year = year,
        voteAverage = voteAverage,
        mediaType = mediaType,
        onClick = onClick,
        modifier = modifier,
        overlay = {
            Box(modifier = Modifier.fillMaxSize()) {
                // 渐变斜三角 — 角落深色沿对角线渐变至透明，形成折叠角效果
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(CORNER_SIZE),
                ) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(x = w, y = 0f)       // 右上角顶点
                        lineTo(x = w, y = h)         // 右边缘向下
                        lineTo(x = 0f, y = 0f)       // 上边缘向左
                        close()
                    }
                    val gradient = Brush.linearGradient(
                        start = Offset(x = w, y = 0f),          // 角落最暗
                        end = Offset(x = 0f, y = h),             // 对角渐隐
                        colors = listOf(TRIANGLE_COLOR, Color.Transparent),
                    )
                    drawPath(path = path, brush = gradient)
                }

                // 心形 — 斜三角上方
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 5.dp)
                        .size(28.dp),
                ) {
                    Icon(
                        imageVector = if (isInWishlist) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isInWishlist) R.string.watchlist_heart_remove else R.string.watchlist_heart_add
                        ),
                        tint = if (isInWishlist) Color(0xFFFF4081) else Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        },
    )
}
