package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.enums.WatchlistTab
import com.morningzeng.ktools.enums.WatchlistDisplayMode
import com.morningzeng.ktools.enums.color
import com.morningzeng.ktools.ui.theme.Dimens

// ═══════════════════════════════════════════
//  WatchlistHeader —— 搜索 + 带计数的筛选
// ═══════════════════════════════════════════

/**
 * Watchlist 页面头部容器，包含可折叠搜索栏和带计数的筛选标签行。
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
    displayMode: WatchlistDisplayMode,
    onToggleDisplayMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSearchExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
    ) {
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

        // 筛选下拉选择器 + 显示模式切换
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 筛选下拉选择器（占满剩余空间）
            WatchlistFilterSelector(
                currentTab = currentTab,
                onTabSelect = onTabSelect,
                totalCount = totalCount,
                statusCounts = statusCounts,
                modifier = Modifier.weight(1f),
            )

            // 显示模式切换按钮
            WatchlistDisplayModeToggle(
                currentMode = displayMode,
                onToggle = onToggleDisplayMode,
            )
        }
    }
}

// ═══════════════════════════════════════════
//  WatchlistFilterSelector —— 下拉筛选选择器
// ═══════════════════════════════════════════

/**
 * 紧凑的下拉筛选选择器，替代横向滚动的药丸标签行。
 *
 * 收起态显示当前选中状态的图标 + 名称 + 计数 + 下拉箭头；
 * 点击展开 [DropdownMenu]，列出全部 [WatchlistTab] 选项并高亮当前选中项。
 * 计数为 0 的非选中项降低视觉权重。
 */
@Composable
private fun WatchlistFilterSelector(
    currentTab: WatchlistTab,
    onTabSelect: (WatchlistTab) -> Unit,
    totalCount: Int,
    statusCounts: Map<WatchStatus, Int>,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val currentStatus = currentTab.filterStatus
    val currentCount = currentStatus?.let { statusCounts[it] } ?: totalCount

    Box(modifier = modifier) {
        // ── 收起态触发器 ──
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(Dimens.radiusMd))
                .clickable { expanded = true },
            shape = RoundedCornerShape(Dimens.radiusMd),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            tonalElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 状态图标（「全部」不显示图标）
                if (currentStatus != null) {
                    Icon(
                        imageVector = currentStatus.icon,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                        tint = currentStatus.colorRole.color(),
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                }

                // 状态名称
                Text(
                    text = stringResource(currentTab.labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // 计数
                Text(
                    text = " · $currentCount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.weight(1f))

                // 下拉箭头
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ── 展开态下拉菜单 ──
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(Dimens.radiusLg),
        ) {
            WatchlistTab.entries.forEach { tab ->
                val isSelected = currentTab == tab
                val status = tab.filterStatus
                val count = status?.let { statusCounts[it] } ?: totalCount
                val isDimmed = count == 0 && !isSelected

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .then(
                            if (isSelected) {
                                Modifier.background(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(RoundedCornerShape(Dimens.radiusSm))
                        .clickable {
                            expanded = false
                            onTabSelect(tab)
                        }
                        .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 状态图标
                    if (status != null) {
                        Icon(
                            imageVector = status.icon,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSm),
                            tint = status.colorRole.color().copy(
                                alpha = if (isDimmed) 0.4f else 1f,
                            ),
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    }

                    // 状态名称
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = (if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }).copy(alpha = if (isDimmed) 0.4f else 1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // 右侧计数
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        color = (if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }).copy(alpha = if (isDimmed) 0.4f else 0.7f),
                    )
                }
            }
        }
    }
}
