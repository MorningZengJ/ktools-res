package com.morningzeng.ktools.ui.view

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.ui.view.holiday.HolidaySearchBar
import com.morningzeng.ktools.ui.view.holiday.SearchResultCount
import com.morningzeng.ktools.ui.view.holiday.SwipeItem
import com.morningzeng.ktools.ui.view.holiday.TagFilter
import com.morningzeng.ktools.ui.view.holiday.VirtualHolidayItem
import com.morningzeng.ktools.vm.HolidayViewModel
import com.morningzeng.ktools.vm.MainViewModel

/**
 * 节假日列表页面
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayView(
    mainViewModel: MainViewModel,
    viewModel: HolidayViewModel = hiltViewModel()
) {
    val navController = mainViewModel.navController()
    val holidays by viewModel.displayHolidays.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val selectedTagIds by viewModel.selectedTagIds.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val isFiltering by viewModel.isFiltering.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(Unit) {
        // 设置初始标题
        mainViewModel.modifyTopBarTitleData(viewModel.getTopBarTitleData())

        // 监听节假日变化，动态更新标题
        viewModel.allHoliday.collect { allHolidays ->
            val titleData = viewModel.getTopBarTitleData()
            mainViewModel.modifyTopBarTitleData(titleData)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshTrigger.collect {
            viewModel.refresh()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PullToRefreshBox(
            modifier = Modifier.align(Alignment.TopCenter),
            state = pullRefreshState,
            isRefreshing = refreshing,
            onRefresh = { viewModel.refresh() }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.spacingMd,
                    end = Dimens.spacingMd,
                    top = Dimens.spacingSm,
                    bottom = 100.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                item {
                    HolidaySearchBar(
                        query = searchQuery,
                        onQueryChange = viewModel::updateSearchQuery,
                        onClearClick = viewModel::clearSearch
                    )
                }

                item {
                    TagFilter(
                        tags = allTags,
                        selectedTagIds = selectedTagIds,
                        onTagToggle = viewModel::toggleTag
                    )
                }

                if (isSearching || isFiltering) {
                    item {
                        SearchResultCount(
                            count = holidays.size,
                            isSearching = true
                        )
                    }
                }

                itemsIndexed(
                    items = holidays,
                    key = { _: Int, item: Holiday -> item.id }
                ) { index, holiday ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = AnimationDurations.listItemDuration,
                                delayMillis = index * AnimationDurations.listItemDelay
                            )
                        ) + slideInVertically(
                            animationSpec = tween(
                                durationMillis = AnimationDurations.listItemDuration,
                                delayMillis = index * AnimationDurations.listItemDelay
                            ),
                            initialOffsetY = { it / 2 }
                        )
                    ) {
                        if (holiday.id < 0) {
                            VirtualHolidayItem(holiday, viewModel)
                        } else {
                            SwipeItem(navController, holiday, viewModel)
                        }
                    }
                }
            }

            DraggableFloatingButton(
                modifier = Modifier,
                onClick = { navController.navigate("holiday_editor") }
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add),
                    tint = Color.White
                )
            }
        }
    }
}
