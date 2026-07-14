package com.morningzeng.ktools.ui.view

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.seal.DescriptionResult
import com.morningzeng.ktools.ui.compose.BatchTagSheet
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.compose.SelectableItem
import com.morningzeng.ktools.ui.compose.SelectionToolbar
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.ui.view.holiday.HolidaySearchBar
import com.morningzeng.ktools.ui.view.holiday.SearchResultCount
import com.morningzeng.ktools.ui.view.holiday.SwipeItem
import com.morningzeng.ktools.ui.view.holiday.TagFilter
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.view.holiday.VirtualHolidayItem
import com.morningzeng.ktools.vm.HolidayViewModel
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.RefreshBus
import kotlinx.coroutines.launch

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
    viewModel: HolidayViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val navController = LocalNavController.current
    val holidays by viewModel.displayHolidays.collectAsState()
    val holidayTagsMap by viewModel.holidayTagsMap.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val associatedTags by viewModel.associatedTags.collectAsState()
    val hasUntaggedHolidays by viewModel.hasUntaggedHolidays.collectAsState()
    val selectedTagIds by viewModel.selectedTagIds.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val isFiltering by viewModel.isFiltering.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    val descriptionMap by viewModel.descriptionMap.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()

    // 多选删除状态
    val selectedIds by viewModel.selectedIds.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // 批量标签关联状态
    val batchTagItems by viewModel.batchTagItems.collectAsState()
    var showBatchTagSheet by remember { mutableStateOf(false) }

    // 选择模式下按返回键退出选择模式
    BackHandler(enabled = isSelectionMode) {
        viewModel.clearSelection()
    }

    LaunchedEffect(Unit) {
        // 设置初始标题
        mainViewModel.modifyTopBarTitleData(viewModel.getTopBarTitleData())

        // 监听节假日变化，动态更新标题
        viewModel.allHoliday.collect { cache ->
            val titleData = viewModel.getTopBarTitleData()
            mainViewModel.modifyTopBarTitleData(titleData)
        }
    }

    LaunchedEffect(Unit) {
        // 监听编辑器保存后的刷新信号
        RefreshBus.refreshHolidayList.collect {
            viewModel.refresh()
        }
    }

    // 监听错误事件
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            val text = when (message) {
                is com.morningzeng.ktools.model.seal.UiMessage.Resource -> context.getString(message.resId, *message.args.toTypedArray())
                is com.morningzeng.ktools.model.seal.UiMessage.Raw -> message.text
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // 选择模式工具栏（覆盖在顶部）
        SelectionToolbar(
            selectedCount = selectedIds.size,
            totalCount = holidays.count { it.id > 0 },
            isSelectionMode = isSelectionMode,
            onClose = { viewModel.clearSelection() },
            onSelectAll = {
                viewModel.selectAll(holidays.filter { it.id > 0 }.map { it.id })
            },
            onDeselectAll = { viewModel.clearSelection() },
            onDelete = { showDeleteConfirm = true },
            onTagAssociate = {
                coroutineScope.launch {
                    viewModel.loadBatchTagItems()
                    showBatchTagSheet = true
                }
            }
        )

        PullToRefreshBox(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isSelectionMode) Dimens.spacing3xl else 0.dp),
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
                    bottom = Dimens.spacingFabBottom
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagFilter(
                            tags = associatedTags,
                            selectedTagIds = selectedTagIds,
                            onTagToggle = viewModel::toggleTag,
                            hasUntaggedHolidays = hasUntaggedHolidays,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { navController.navigate(Route.TagManager.pattern) }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Star,
                                contentDescription = stringResource(R.string.tag_manager_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
                    val tags = holidayTagsMap[holiday.id] ?: emptyList()
                    val result = descriptionMap[holiday.id] ?: DescriptionResult("", "", "", 0)
                    val dateLine = result.dateLine
                    val secondaryDateLine = result.secondaryDateLine
                    val contextLine = result.contextLine
                    val distance = result.distance

                    // 仅前 N 项有入场动画，减少大列表的组合开销
                    if (index < AnimationDurations.maxListAnimationItems) {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(
                                animationSpec = tween(durationMillis = AnimationDurations.listItemDuration)
                            ) + slideInVertically(
                                animationSpec = tween(durationMillis = AnimationDurations.listItemDuration),
                                initialOffsetY = { it / 2 }
                            )
                        ) {
                            HolidayItemContent(
                                holiday = holiday, tags = tags,
                                dateLine = dateLine, secondaryDateLine = secondaryDateLine,
                                contextLine = contextLine, distance = distance,
                                isSelectionMode = isSelectionMode, selectedIds = selectedIds,
                                viewModel = viewModel, navController = navController
                            )
                        }
                    } else {
                        HolidayItemContent(
                            holiday = holiday, tags = tags,
                            dateLine = dateLine, secondaryDateLine = secondaryDateLine,
                            contextLine = contextLine, distance = distance,
                            isSelectionMode = isSelectionMode, selectedIds = selectedIds,
                            viewModel = viewModel, navController = navController
                        )
                    }
                }
            }

            // FAB（选择模式下隐藏）
            AnimatedVisibility(
                visible = !isSelectionMode,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                DraggableFloatingButton(
                    onClick = { navController.navigate(Route.HolidayEditor.createRoute()) }
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add),
                        tint = Color.White
                    )
                }
            }
        }

        // Snackbar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = Dimens.spacingBottomBar)
        )
    }

    // 删除确认对话框
    if (showDeleteConfirm) {
        val deleteSuccessMessage = stringResource(R.string.selection_delete_success, selectedIds.size)
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.selection_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.selection_delete_confirm_message,
                        selectedIds.size
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        coroutineScope.launch {
                            val count = viewModel.deleteSelected()
                            if (count > 0) {
                                snackbarHostState.showSnackbar(deleteSuccessMessage)
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // 批量标签关联底部面板
    if (showBatchTagSheet) {
        BatchTagSheet(
            batchTagItems = batchTagItems,
            onTagToggle = { tagId, newState ->
                coroutineScope.launch {
                    viewModel.applyBatchTagChange(tagId, newState)
                }
            },
            onCreateTag = { name, type ->
                coroutineScope.launch {
                    viewModel.createTag(name, type)
                    viewModel.loadBatchTagItems()
                }
            },
            onDismiss = { showBatchTagSheet = false },
            selectedCount = selectedIds.size
        )
    }
}

/**
 * 列表项内容组件（提取以避免在 AnimatedVisibility 内/外重复代码）
 */
@Composable
private fun HolidayItemContent(
    holiday: Holiday,
    tags: List<com.morningzeng.ktools.model.entity.HolidayTag>,
    dateLine: String,
    secondaryDateLine: String,
    contextLine: String,
    distance: Int,
    isSelectionMode: Boolean,
    selectedIds: Set<Long>,
    viewModel: HolidayViewModel,
    navController: androidx.navigation.NavController
) {
    if (holiday.id < 0) {
        VirtualHolidayItem(
            holiday = holiday,
            tags = tags,
            dateLine = dateLine,
            secondaryDateLine = secondaryDateLine,
            contextLine = contextLine,
            distance = distance,
            onClick = {
                navController.navigate(
                    com.morningzeng.ktools.ui.navigation.Route.HolidayDetail.createVirtualRoute(
                        holidayId = holiday.id,
                        title = holiday.title,
                        calendarTypeOrdinal = holiday.calendarType.ordinal,
                        month = holiday.month ?: 1,
                        day = holiday.day ?: 1,
                        repeatTypeOrdinal = holiday.repeatType.ordinal,
                        repeatInterval = holiday.repeatInterval,
                        dayOfWeekOrdinal = holiday.dayOfWeek?.ordinal
                    )
                )
            }
        )
    } else {
        SelectableItem(
            isSelected = selectedIds.contains(holiday.id),
            isSelectionMode = isSelectionMode,
            onLongPress = { viewModel.toggleSelection(holiday.id) },
            onToggle = { viewModel.toggleSelection(holiday.id) }
        ) {
            SwipeItem(
                holiday = holiday,
                tags = tags,
                dateLine = dateLine,
                secondaryDateLine = secondaryDateLine,
                contextLine = contextLine,
                distance = distance,
                onDelete = { viewModel.deleteHoliday(it) },
                isSelectionMode = isSelectionMode,
                onClick = {
                    navController.navigate(
                        com.morningzeng.ktools.ui.navigation.Route.HolidayDetail.createRoute(holiday.id)
                    )
                }
            )
        }
    }
}
