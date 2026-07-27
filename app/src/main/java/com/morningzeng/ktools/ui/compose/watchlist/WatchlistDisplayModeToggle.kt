package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.WatchlistDisplayMode
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 影视清单显示模式切换按钮组件
 *
 * 两个等大的图标按钮并排，当前选中项以 primary 色 + 圆角背景高亮。
 *
 * @author Morning Zeng
 * @since 2026-07-27
 */
@Composable
fun WatchlistDisplayModeToggle(
    currentMode: WatchlistDisplayMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        DisplayModeButton(
            icon = Icons.AutoMirrored.Outlined.ViewList,
            contentDescription = stringResource(R.string.watchlist_display_mode_list),
            isSelected = currentMode == WatchlistDisplayMode.LIST,
            onClick = {
                if (currentMode != WatchlistDisplayMode.LIST) onToggle()
            },
        )

        DisplayModeButton(
            icon = Icons.Outlined.GridView,
            contentDescription = stringResource(R.string.watchlist_display_mode_grid),
            isSelected = currentMode == WatchlistDisplayMode.GRID,
            onClick = {
                if (currentMode != WatchlistDisplayMode.GRID) onToggle()
            },
        )
    }
}

/**
 * 单个显示模式按钮 —— 固定尺寸容器 + 居中图标，保证两个按钮严格等大。
 */
@Composable
private fun DisplayModeButton(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonSize = Dimens.iconLg  // 28.dp
    val iconSize = Dimens.iconSm    // 20.dp

    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(RoundedCornerShape(Dimens.radiusXs))
            .then(
                if (isSelected) {
                    Modifier.background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}