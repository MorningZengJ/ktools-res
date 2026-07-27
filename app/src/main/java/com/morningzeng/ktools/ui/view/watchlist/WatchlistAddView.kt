package com.morningzeng.ktools.ui.view.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.WatchlistViewModel

/**
 * Tab 切换枚举：搜索 / 热门推荐 / 浏览
 */
enum class AddTab { SEARCH, TRENDING, BROWSE }

/**
 * 添加影视到清单页面（Navigation 路由版本）。
 * 替代原有的 [AddToWatchlistSheet] Dialog 实现，
 * 利用 NavController backstack 保证从详情返回时正确回到此页。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistAddView(
    viewModel: WatchlistViewModel = hiltViewModel(),
) {
    val navController = LocalNavController.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableStateOf(AddTab.SEARCH) }

    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            snackbarHostState.showSnackbar(message.toString())
        }
    }
    LaunchedEffect(Unit) {
        viewModel.success.collect { message ->
            snackbarHostState.showSnackbar(message.toString())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.watchlist_add),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(android.R.string.cancel),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        ) {
            // Tab row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.spacingMd),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            ) {
                FilterChip(
                    selected = selectedTab == AddTab.SEARCH,
                    onClick = { selectedTab = AddTab.SEARCH },
                    label = { Text(stringResource(R.string.watchlist_search_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                )
                FilterChip(
                    selected = selectedTab == AddTab.TRENDING,
                    onClick = { selectedTab = AddTab.TRENDING },
                    label = { Text(stringResource(R.string.watchlist_trending)) },
                )
                FilterChip(
                    selected = selectedTab == AddTab.BROWSE,
                    onClick = { selectedTab = AddTab.BROWSE },
                    label = { Text(stringResource(R.string.watchlist_browse)) },
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            when (selectedTab) {
                AddTab.SEARCH -> SearchTab(viewModel = viewModel, navController = navController)
                AddTab.TRENDING -> TrendingTab(viewModel = viewModel, navController = navController)
                AddTab.BROWSE -> BrowseTab(viewModel = viewModel, navController = navController)
            }
        }
    }
}
