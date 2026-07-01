package com.morningzeng.ktools.ui.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.compose.SelectableItem
import com.morningzeng.ktools.ui.compose.SelectionToolbar
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.tag.TagEditDialog
import com.morningzeng.ktools.ui.view.tag.TagManagerItem
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.TagViewModel
import kotlinx.coroutines.launch

/**
 * 标签管理页面
 *
 * 主组件，组合各个子组件完成标签管理功能。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun TagManagerView(
    viewModel: TagViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val navController = LocalNavController.current
    val tags by viewModel.allTags.collectAsState()
    val holidayCounts by viewModel.tagHolidayCounts.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<com.morningzeng.ktools.model.entity.HolidayTag?>(null) }
    var deletingTag by remember { mutableStateOf<com.morningzeng.ktools.model.entity.HolidayTag?>(null) }

    // 多选删除状态
    val selectedIds by viewModel.selectedIds.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var selectedTagsHolidayCount by remember { mutableIntStateOf(0) }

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
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            // 选择模式工具栏（覆盖在顶部）
            SelectionToolbar(
                selectedCount = selectedIds.size,
                totalCount = tags.size,
                isSelectionMode = isSelectionMode,
                onClose = { viewModel.clearSelection() },
                onSelectAll = { viewModel.selectAll(tags.map { it.id }) },
                onDeselectAll = { viewModel.clearSelection() },
                onDelete = {
                    coroutineScope.launch {
                        selectedTagsHolidayCount = viewModel.getSelectedTagsHolidayCount()
                        showDeleteConfirm = true
                    }
                }
            )

            PullToRefreshBox(
                modifier = Modifier
                    .fillMaxSize()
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
                    // 统计信息
                    item {
                        Text(
                            text = stringResource(R.string.tag_manager_subtitle, tags.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = Dimens.spacingSm)
                        )
                    }

                    // 标签列表
                    items(
                        items = tags,
                        key = { it.id }
                    ) { tag ->
                        val count = holidayCounts[tag.id] ?: 0
                        SelectableItem(
                            isSelected = selectedIds.contains(tag.id),
                            isSelectionMode = isSelectionMode,
                            onLongPress = { viewModel.toggleSelection(tag.id) },
                            onToggle = { viewModel.toggleSelection(tag.id) }
                        ) {
                            TagManagerItem(
                                tag = tag,
                                holidayCount = count,
                                isSelectionMode = isSelectionMode,
                                onClick = {
                                    navController.navigate(
                                        Route.TagHolidayList.createRoute(tag.id, tag.name)
                                    )
                                },
                                onEdit = { editingTag = tag },
                                onDelete = { deletingTag = tag }
                            )
                        }
                    }
                }
            }

            // FAB 添加按钮（选择模式下隐藏）
            AnimatedVisibility(
                visible = !isSelectionMode,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                DraggableFloatingButton(
                    onClick = { showCreateDialog = true }
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.tag_create_title),
                        tint = Color.White
                    )
                }
            }
        }
    }

    // 创建标签对话框
    if (showCreateDialog) {
        TagEditDialog(
            title = stringResource(R.string.tag_create_title),
            initialName = "",
            initialType = null,
            initialColor = null,
            onConfirm = { name, type, color ->
                coroutineScope.launch {
                    viewModel.createTag(name, type, color)
                }
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    // 编辑标签对话框
    editingTag?.let { tag ->
        TagEditDialog(
            title = stringResource(R.string.tag_edit_title),
            initialName = tag.name,
            initialType = tag.type,
            initialColor = tag.color,
            onConfirm = { newName, newType, newColor ->
                coroutineScope.launch {
                    viewModel.updateTag(tag, newName, newType, newColor)
                }
                editingTag = null
            },
            onDismiss = { editingTag = null }
        )
    }

    // 单个删除确认对话框
    deletingTag?.let { tag ->
        val count = holidayCounts[tag.id] ?: 0
        AlertDialog(
            onDismissRequest = { deletingTag = null },
            title = { Text(stringResource(R.string.tag_delete_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.tag_delete_message, tag.name, count))
                    if (count > 0) {
                        Spacer(modifier = Modifier.height(Dimens.spacingSm))
                        Text(
                            text = stringResource(R.string.tag_delete_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTag(tag)
                        deletingTag = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTag = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // 批量删除确认对话框
    if (showDeleteConfirm) {
        val deleteSuccessMessage = stringResource(R.string.selection_delete_success, selectedIds.size)
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.selection_tag_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.selection_tag_delete_confirm_message,
                        selectedIds.size,
                        selectedTagsHolidayCount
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
}
