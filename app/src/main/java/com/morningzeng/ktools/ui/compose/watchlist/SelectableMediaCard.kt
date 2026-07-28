package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.enums.color
import com.morningzeng.ktools.ui.theme.Dimens

private val CORNER_SIZE = 64.dp
private val TRIANGLE_COLOR = Color.Black.copy(alpha = 0.55f)

/**
 * 瀑布流媒体卡片 —— 右上角渐变斜三角折叠角 + 心形心愿标识。
 *
 * 点击卡片主体跳转详情页，点击心形切换心愿状态。
 * - 已在心愿单：点击心形直接移除
 * - 不在心愿单：点击心形弹出状态选择菜单，选择后以指定状态添加
 *
 * 斜三角从角落沿对角线渐变至透明，形成精致的折叠角视觉效果。
 *
 * @param isInWishlist 当前是否已在心愿单（实心心形 vs 空心心形）
 * @param onClick      点击卡片主体 → 跳转详情页
 * @param onToggleWishlist 点击实心心形 → 从心愿单移除
 * @param onAddWithStatus  选择收藏状态 → 以指定状态添加到心愿单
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
    onAddWithStatus: (WatchStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showStatusMenu by remember { mutableStateOf(false) }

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

                // 心形 + 下拉菜单包裹在一起，使菜单相对于心形位置显示
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 5.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (isInWishlist) {
                                onToggleWishlist()
                            } else {
                                showStatusMenu = true
                            }
                        },
                        modifier = Modifier.size(28.dp),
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

                    // 状态选择下拉菜单 — 相对于心形位置显示
                    WatchStatusDropdown(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false },
                        onStatusSelected = { status ->
                            showStatusMenu = false
                            onAddWithStatus(status)
                        },
                    )
                }
            }
        },
    )
}

/**
 * 收藏状态选择下拉菜单。
 *
 * 展示全部 5 种 [WatchStatus]，用于新增收藏时选择初始状态。
 * 视觉风格与 [WatchStatusMenu] 一致，但无"当前状态高亮"（新增场景无当前状态）。
 */
@Composable
private fun WatchStatusDropdown(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onStatusSelected: (WatchStatus) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(Dimens.radiusLg),
    ) {
        WatchStatus.entries.forEach { status ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Dimens.radiusSm))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onStatusSelected(status) }
                    .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = status.icon,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = status.colorRole.color(),
                )
                Spacer(modifier = Modifier.width(Dimens.spacingSm))
                Text(
                    text = status.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
