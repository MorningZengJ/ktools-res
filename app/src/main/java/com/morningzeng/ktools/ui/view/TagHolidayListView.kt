package com.morningzeng.ktools.ui.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.ui.compose.SelectableItem
import com.morningzeng.ktools.ui.compose.SelectionToolbar
import com.morningzeng.ktools.ui.compose.TagSelectionDialog
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.tag.BatchActionBar
import com.morningzeng.ktools.ui.view.holiday.HolidayCardContent
import com.morningzeng.ktools.ui.view.tag.TagInfoHeader
import com.morningzeng.ktools.vm.TagHolidayListViewModel
import kotlinx.coroutines.launch

/**
 * 标签关联节假日列表页面
 *
 * 展示某个标签关联的所有节假日，支持多选和批量标签操作（添加标签、移除当前标签）。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun TagHolidayListView(
    tagId: Long,
    tagName: String,
    viewModel: TagHolidayListViewModel = hiltViewModel()
) {
    val navController = LocalNavController.current
    val holidays by viewModel.holidays.collectAsState()
    val holidayTagsMap by viewModel.holidayTagsMap.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showRemoveConfirm by remember { mutableStateOf(false) }
    var showAddTagDialog by remember { mutableStateOf(false) }

    // 选择模式下按返回键退出选择模式
    BackHandler(enabled = isSelectionMode) {
        viewModel.clearSelection()
    }

    // 监听错误和成功事件
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            val text = when (message) {
                is UiMessage.Resource -> context.getString(message.resId, *message.args.toTypedArray())
                is UiMessage.Raw -> message.text
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.success.collect { message ->
            val text = when (message) {
                is UiMessage.Resource -> context.getString(message.resId, *message.args.toTypedArray())
                is UiMessage.Raw -> message.text
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .statusBarsPadding()
        ) {
            // 选择模式工具栏
            SelectionToolbar(
                selectedCount = selectedIds.size,
                totalCount = holidays.size,
                isSelectionMode = isSelectionMode,
                onClose = { viewModel.clearSelection() },
                onSelectAll = { viewModel.selectAll(holidays.map { it.id }) },
                onDeselectAll = { viewModel.clearSelection() },
                onDelete = { showRemoveConfirm = true }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = if (isSelectionMode) Dimens.spacing3xl else 0.dp)
            ) {
                // 顶部标签信息栏
                TagInfoHeader(
                    tagName = tagName,
                    holidayCount = holidays.size,
                    onBack = { navController.popBackStack() }
                )

                if (holidays.isEmpty()) {
                    // 空状态
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.tag_holiday_list_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // 节假日列表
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
                        itemsIndexed(
                            items = holidays,
                            key = { _: Int, item: Holiday -> item.id }
                        ) { index, holiday ->
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 200,
                                        delayMillis = index * 30
                                    )
                                ) + slideInVertically(
                                    animationSpec = tween(
                                        durationMillis = 200,
                                        delayMillis = index * 30
                                    ),
                                    initialOffsetY = { it / 2 }
                                )
                            ) {
                                SelectableItem(
                                    isSelected = selectedIds.contains(holiday.id),
                                    isSelectionMode = isSelectionMode,
                                    onLongPress = { viewModel.toggleSelection(holiday.id) },
                                    onToggle = { viewModel.toggleSelection(holiday.id) }
                                ) {
                                    val tags = holidayTagsMap[holiday.id] ?: emptyList()
                                    val result = viewModel.getDescriptionPair(holiday)
                                    val distance = result.distance
                                    val dateLine = result.dateLine
                                    val secondaryDateLine = result.secondaryDateLine
                                    val contextLine = result.contextLine
                                    HolidayCardContent(
                                        holiday = holiday,
                                        tags = tags,
                                        distance = distance,
                                        dateLine = dateLine,
                                        secondaryDateLine = secondaryDateLine,
                                        contextLine = contextLine,
                                        showTagIcon = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 底部批量操作栏（选择模式下显示）
            AnimatedVisibility(
                visible = isSelectionMode,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                BatchActionBar(
                    currentTagName = tagName,
                    onAddTag = { showAddTagDialog = true },
                    onRemoveTag = { showRemoveConfirm = true }
                )
            }
        }
    }

    // 批量添加标签对话框
    if (showAddTagDialog) {
        val availableTags = allTags.filter { it.id != tagId }
        val successMessage = stringResource(R.string.tag_holiday_batch_add_success, selectedIds.size)
        TagSelectionDialog(
            selectedTags = emptyList(),
            allTags = availableTags,
            onConfirm = { selectedTags ->
                showAddTagDialog = false
                if (selectedTags.isNotEmpty()) {
                    coroutineScope.launch {
                        var total = 0
                        for (tag in selectedTags) {
                            total = viewModel.addTagToSelected(tag.id)
                        }
                        if (total > 0) {
                            snackbarHostState.showSnackbar(successMessage)
                        }
                    }
                }
            },
            onCreateTag = { /* 在此场景中不支持创建新标签 */ },
            onDismiss = { showAddTagDialog = false }
        )
    }

    // 批量移除当前标签确认对话框
    if (showRemoveConfirm) {
        val removeSuccessMessage = stringResource(R.string.tag_holiday_batch_remove_success, selectedIds.size)
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text(stringResource(R.string.tag_holiday_batch_remove_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.tag_holiday_batch_remove_confirm_message,
                        selectedIds.size,
                        tagName
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveConfirm = false
                        coroutineScope.launch {
                            val count = viewModel.removeCurrentTagFromSelected()
                            if (count > 0) {
                                snackbarHostState.showSnackbar(removeSuccessMessage)
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
