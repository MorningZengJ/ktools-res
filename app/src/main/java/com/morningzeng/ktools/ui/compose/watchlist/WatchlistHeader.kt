package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.enums.WatchlistTab
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

// ═══════════════════════════════════════════
//  WatchlistHeader —— 统计横幅 + 搜索 + 筛选
// ═══════════════════════════════════════════

/**
 * Watchlist 页面头部容器，包含统计栏、可折叠搜索栏和筛选标签行。
 */
@Composable
fun WatchlistHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    currentTab: WatchlistTab,
    onTabSelect: (WatchlistTab) -> Unit,
    totalCount: Int,
    statusCounts: Map<WatchStatus, Int>,
    modifier: Modifier = Modifier,
) {
    var isSearchExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
    ) {
        // 统计横幅
        WatchlistStatBar(
            totalCount = totalCount,
            statusCounts = statusCounts,
        )

        // 可折叠搜索栏
        if (isSearchExpanded) {
            AnimatedVisibility(
                visible = isSearchExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(text = stringResource(R.string.watchlist_search_placeholder))
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    onClearSearch()
                                    isSearchExpanded = false
                                }) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.watchlist_remove),
                                    )
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(Dimens.radiusMd),
                )
            }

            // 搜索结果计数
            if (searchQuery.isNotEmpty()) {
                AnimatedVisibility(
                    visible = searchQuery.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Text(
                        text = stringResource(R.string.watchlist_search_results, totalCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Dimens.spacingXs),
                    )
                }
            }
        } else {
            // 折叠态 —— 搜索触发器
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Dimens.radiusMd))
                    .clickable { isSearchExpanded = true },
                shape = RoundedCornerShape(Dimens.radiusMd),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSmMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    Text(
                        text = stringResource(R.string.watchlist_search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }

        // 筛选标签行
        WatchlistFilterRow(
            currentTab = currentTab,
            onTabSelect = onTabSelect,
        )
    }
}

// ═══════════════════════════════════════════
//  WatchlistStatBar —— 收藏统计横幅
// ═══════════════════════════════════════════

/**
 * 收藏统计横幅，带「胶卷齿孔」左侧色条。
 * 显示收藏总数及有内容的各状态计数。
 */
@Composable
private fun WatchlistStatBar(
    totalCount: Int,
    statusCounts: Map<WatchStatus, Int>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusMd),
        tonalElevation = Dimens.cardElevationLow,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // 左侧色条（胶卷齿孔 motif）
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(56.dp)
                    .align(Alignment.CenterStart)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            ),
                        ),
                    ),
            )

            // 统计内容（水平可滚动）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd),
            ) {
                // 收藏总数
                StatItem(
                    icon = Icons.Outlined.Videocam,
                    label = stringResource(R.string.watchlist_stat_collection),
                    count = totalCount,
                )
                // 各状态计数（仅非零显示）
                WatchStatus.entries.forEach { status ->
                    val count = statusCounts[status] ?: 0
                    if (count > 0) {
                        StatItem(
                            icon = status.icon,
                            label = stringResource(status.labelRes),
                            count = count,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 单个统计项（图标 + 数字 + 标签）。
 */
@Composable
private fun StatItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconSm),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ═══════════════════════════════════════════
//  WatchlistFilterRow —— 自定义药丸筛选标签
// ═══════════════════════════════════════════

/**
 * 自定义药丸形筛选标签行，替代 M3 [androidx.compose.material3.FilterChip]。
 * 横向可滚动以容纳全部 6 个标签。
 */
@Composable
private fun WatchlistFilterRow(
    currentTab: WatchlistTab,
    onTabSelect: (WatchlistTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
    ) {
        WatchlistTab.entries.forEach { tab ->
            FilterPill(
                label = stringResource(tab.labelRes),
                isSelected = currentTab == tab,
                onClick = { onTabSelect(tab) },
            )
        }
    }
}

/**
 * 单个药丸形筛选标签。
 */
@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = AnimationDurations.fast,
        ),
        label = "pillBg",
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = AnimationDurations.fast,
        ),
        label = "pillContent",
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = AnimationDurations.fast,
        ),
        label = "pillBorder",
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusXl))
            .clickable { onClick() },
        shape = RoundedCornerShape(Dimens.radiusXl),
        color = backgroundColor,
        tonalElevation = if (isSelected) 2.dp else 0.dp,
    ) {
        Box(
            modifier = Modifier
                .border(
                    width = Dimens.borderThin,
                    color = borderColor,
                    shape = RoundedCornerShape(Dimens.radiusXl),
                )
                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingXs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
            )
        }
    }
}
