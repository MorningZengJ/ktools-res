package com.morningzeng.ktools.ui.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.enums.WatchlistTab
import com.morningzeng.ktools.enums.WatchlistDisplayMode
import com.morningzeng.ktools.model.TopBarTitleData
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.ui.compose.watchlist.MediaCard
import com.morningzeng.ktools.ui.compose.watchlist.WatchlistEmptyState
import com.morningzeng.ktools.ui.compose.watchlist.WatchlistGridCard
import com.morningzeng.ktools.ui.compose.watchlist.WatchlistHeader
import com.morningzeng.ktools.ui.compose.watchlist.WatchlistLoadingState
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.WatchlistViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistView(
    mainViewModel: MainViewModel = hiltViewModel(),
    viewModel: WatchlistViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = LocalNavController.current
    val screenTitle = stringResource(R.string.nav_watchlist)

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitleData(TopBarTitleData(primaryLine = screenTitle))
    }

    // 收集 ViewModel 状态
    val fullWatchlist by viewModel.watchlist.collectAsState()
    val filteredWatchlist by viewModel.filteredWatchlist.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentTab by viewModel.selectedTab.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isInitialLoading by viewModel.isInitialLoading.collectAsState()
    val displayMode by viewModel.displayMode.collectAsState()

    // 错误/成功 Snackbar
    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            scope.launch { snackbarHostState.showSnackbar(message.toString()) }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.success.collect { message ->
            scope.launch { snackbarHostState.showSnackbar(message.toString()) }
        }
    }

    // 客户端搜索过滤（标题 + 原标题）
    val displayedItems by remember(filteredWatchlist, searchQuery) {
        derivedStateOf {
            if (searchQuery.length < 2) {
                filteredWatchlist
            } else {
                val q = searchQuery.trim()
                filteredWatchlist.filter { item ->
                    item.title.contains(q, ignoreCase = true) ||
                        (item.originalTitle?.contains(q, ignoreCase = true) == true)
                }
            }
        }
    }

    // 统计计数
    val totalCount = fullWatchlist.size
    val statusCounts by remember(fullWatchlist) {
        derivedStateOf { fullWatchlist.groupingBy { it.watchStatus }.eachCount() }
    }
    val isSearchActive = searchQuery.isNotEmpty()
    val hasNoResults = isSearchActive && displayedItems.isEmpty() && !isInitialLoading
    val showEmptyState = !isInitialLoading && fullWatchlist.isEmpty()
    val showContent = !isInitialLoading && !showEmptyState

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // ── 下拉刷新 ──
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = { /* Room Flow 自动响应数据变更；下拉刷新主要提供视觉反馈 */ },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                // 初始加载中
                isInitialLoading -> {
                    WatchlistLoadingState()
                }

                // 空收藏（非搜索状态下）
                showEmptyState -> {
                    WatchlistEmptyState(
                        hasError = false,
                        onDiscoverClick = {
                            viewModel.resetAddSheetState()
                            navController.navigate(Route.WatchlistAdd.pattern)
                        },
                    )
                }

                // 有内容（或搜索无结果）
                else -> {
                    when (displayMode) {
                        WatchlistDisplayMode.LIST -> {
                            // ── 列表模式 ──
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                state = rememberLazyListState(),
                                contentPadding = PaddingValues(
                                    start = Dimens.spacingMd,
                                    end = Dimens.spacingMd,
                                    top = Dimens.spacingSm,
                                    bottom = Dimens.spacingFabBottom,
                                ),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                            ) {
                                item(key = "header") {
                                    WatchlistHeader(
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = viewModel::setSearchQuery,
                                        onClearSearch = { viewModel.clearSearch() },
                                        currentTab = currentTab,
                                        onTabSelect = viewModel::selectTab,
                                        totalCount = totalCount,
                                        statusCounts = statusCounts,
                                        displayMode = displayMode,
                                        onToggleDisplayMode = viewModel::toggleDisplayMode,
                                    )
                                }

                                if (hasNoResults) {
                                    item(key = "no_results") {
                                        WatchlistNoResultsHint()
                                    }
                                }

                                itemsIndexed(
                                    items = displayedItems,
                                    key = { _, item -> item.id },
                                ) { index, item ->
                                    val shouldAnimate = index < AnimationDurations.maxListAnimationItems

                                    if (shouldAnimate) {
                                        AnimatedVisibility(
                                            visible = true,
                                            enter = fadeIn(
                                                animationSpec = tween(
                                                    durationMillis = AnimationDurations.listItemDuration,
                                                    delayMillis = index * AnimationDurations.waterfallDelay,
                                                ),
                                            ) + slideInVertically(
                                                animationSpec = tween(
                                                    durationMillis = AnimationDurations.listItemDuration,
                                                    delayMillis = index * AnimationDurations.waterfallDelay,
                                                ),
                                                initialOffsetY = { it / 2 },
                                            ),
                                        ) {
                                            MediaCard(
                                                item = item,
                                                onClick = {
                                                    navController.navigate(
                                                        Route.WatchlistDetail.createRoute(
                                                            item.tmdbId,
                                                            item.mediaType,
                                                        ),
                                                    )
                                                },
                                                onStatusChange = { status ->
                                                    scope.launch { viewModel.updateWatchStatus(item, status) }
                                                },
                                            )
                                        }
                                    } else {
                                        MediaCard(
                                            item = item,
                                            onClick = {
                                                navController.navigate(
                                                    Route.WatchlistDetail.createRoute(
                                                        item.tmdbId,
                                                        item.mediaType,
                                                    ),
                                                )
                                            },
                                            onStatusChange = { status ->
                                                scope.launch { viewModel.updateWatchStatus(item, status) }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        WatchlistDisplayMode.GRID -> {
                            // ── 网格模式 ──
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                state = rememberLazyGridState(),
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                                contentPadding = PaddingValues(
                                    start = Dimens.spacingMd,
                                    end = Dimens.spacingMd,
                                    top = Dimens.spacingSm,
                                    bottom = Dimens.spacingFabBottom,
                                ),
                            ) {
                                item(
                                    key = "header",
                                    span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                                ) {
                                    WatchlistHeader(
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = viewModel::setSearchQuery,
                                        onClearSearch = { viewModel.clearSearch() },
                                        currentTab = currentTab,
                                        onTabSelect = viewModel::selectTab,
                                        totalCount = totalCount,
                                        statusCounts = statusCounts,
                                        displayMode = displayMode,
                                        onToggleDisplayMode = viewModel::toggleDisplayMode,
                                    )
                                }

                                if (hasNoResults) {
                                    item(
                                        key = "no_results",
                                        span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                                    ) {
                                        WatchlistNoResultsHint()
                                    }
                                }

                                items(
                                    items = displayedItems,
                                    key = { it.id },
                                ) { item ->
                                    WatchlistGridCard(
                                        item = item,
                                        onClick = {
                                            navController.navigate(
                                                Route.WatchlistDetail.createRoute(
                                                    item.tmdbId,
                                                    item.mediaType,
                                                ),
                                            )
                                        },
                                        onStatusChange = { status ->
                                            scope.launch { viewModel.updateWatchStatus(item, status) }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── FAB（仅在非空状态下显示）──
        AnimatedVisibility(
            visible = showContent,
            enter = fadeIn(
                animationSpec = tween(AnimationDurations.normal),
            ) + scaleIn(
                animationSpec = tween(AnimationDurations.normal),
            ),
            exit = fadeOut(
                animationSpec = tween(AnimationDurations.fast),
            ) + scaleOut(
                animationSpec = tween(AnimationDurations.fast),
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Dimens.spacingMd, bottom = Dimens.spacingMd),
        ) {
            FloatingActionButton(
                onClick = {
                    viewModel.resetAddSheetState()
                    navController.navigate(Route.WatchlistAdd.pattern)
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.watchlist_add),
                )
            }
        }

        // ── Snackbar ──
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

// ═══════════════════════════════════════════
//  搜索无结果提示
// ═══════════════════════════════════════════

@Composable
private fun WatchlistNoResultsHint() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = Dimens.spacingXl),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.watchlist_no_results),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
