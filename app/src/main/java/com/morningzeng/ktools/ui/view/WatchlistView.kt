package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.WatchlistTab
import com.morningzeng.ktools.model.TopBarTitleData
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.ui.compose.watchlist.MediaCard
import com.morningzeng.ktools.ui.compose.watchlist.VoteBadge
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.watchlist.AddToWatchlistSheet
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

    val watchlist by viewModel.filteredWatchlist.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val currentTab by viewModel.selectedTab.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isInitialLoading by viewModel.isInitialLoading.collectAsState()
    var showAddSheet by remember { mutableStateOf(false) }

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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    viewModel.resetAddSheetState()
                    showAddSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.watchlist_add))
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 搜索栏
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.spacingMd),
                placeholder = { Text(text = stringResource(R.string.watchlist_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Star, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearSearch() }) {
                            Text(text = stringResource(android.R.string.cancel))
                        }
                    }
                },
                singleLine = true,
            )

            // 标签过滤
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.spacingMd),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            ) {
                FilterChip(
                    selected = currentTab == WatchlistTab.ALL,
                    onClick = { viewModel.selectTab(WatchlistTab.ALL) },
                    label = { Text(text = stringResource(R.string.watchlist_tab_all)) },
                    leadingIcon = {
                        if (currentTab == WatchlistTab.ALL) {
                            Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    },
                )
                FilterChip(
                    selected = currentTab == WatchlistTab.UNWATCHED,
                    onClick = { viewModel.selectTab(WatchlistTab.UNWATCHED) },
                    label = { Text(text = stringResource(R.string.watchlist_tab_unwatched)) },
                )
                FilterChip(
                    selected = currentTab == WatchlistTab.WATCHED,
                    onClick = { viewModel.selectTab(WatchlistTab.WATCHED) },
                    label = { Text(text = stringResource(R.string.watchlist_tab_watched)) },
                )
            }

            // 列表内容
            if (isInitialLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (watchlist.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Star,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconXxl),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                        Text(
                            text = stringResource(R.string.watchlist_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = Dimens.spacingMd),
                        )
                    }
                }
            } else {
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
                    items(
                        items = watchlist,
                        key = { it.id },
                    ) { item ->
                        MediaCard(
                            item = item,
                            onClick = {
                                navController.navigate(
                                    Route.WatchlistDetail.createRoute(item.tmdbId, item.mediaType)
                                )
                            },
                        )
                    }
                }
            }
        }
    }
    if (showAddSheet) {
        AddToWatchlistSheet(
            viewModel = viewModel,
            onDismiss = { showAddSheet = false },
            navController = navController,
        )
    }
}
