package com.morningzeng.ktools.ui.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagCategory
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.compose.SelectableItem
import com.morningzeng.ktools.ui.compose.SelectionToolbar
import com.morningzeng.ktools.ui.compose.TagCategorySelector
import com.morningzeng.ktools.ui.compose.TagTypeSelector
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.TagViewModel
import kotlinx.coroutines.launch

/**
 * 标签管理页面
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
    var editingTag by remember { mutableStateOf<HolidayTag?>(null) }
    var deletingTag by remember { mutableStateOf<HolidayTag?>(null) }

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
                    .padding(top = if (isSelectionMode) 56.dp else 0.dp),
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
            initialCategory = null,
            onConfirm = { name, type, category ->
                coroutineScope.launch {
                    viewModel.createTag(name, type, category)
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
            initialCategory = tag.category,
            onConfirm = { newName, newType, newCategory ->
                coroutineScope.launch {
                    viewModel.updateTag(tag, newName, newType, newCategory)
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

@Composable
private fun TagManagerItem(
    tag: HolidayTag,
    holidayCount: Int,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { if (!isSelectionMode) onClick() },
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = Dimens.cardElevationLow,
                shape = MaterialTheme.shapes.medium,
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
            ),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 标签图标
            Box(
                modifier = Modifier
                    .size(Dimens.cardIconContainerSize)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(Dimens.iconMd)
                )
            }

            Spacer(modifier = Modifier.width(Dimens.spacingMd))

            // 标签信息
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.tag_holiday_count, holidayCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 操作按钮（选择模式下隐藏）
            if (!isSelectionMode) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun TagEditDialog(
    title: String,
    initialName: String,
    initialType: TagType?,
    initialCategory: TagCategory?,
    onConfirm: (name: String, type: TagType, category: TagCategory) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedType by remember { mutableStateOf(initialType) }
    var selectedCategory by remember { mutableStateOf(initialCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.tag_create_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )

                // 语义分类选择
                Column {
                    Text(
                        text = stringResource(R.string.tag_category_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TagCategorySelector(
                        selectedCategory = selectedCategory,
                        onCategorySelected = { selectedCategory = it }
                    )
                }

                // 情绪类型选择
                Column {
                    Text(
                        text = stringResource(R.string.tag_type_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TagTypeSelector(
                        selectedType = selectedType,
                        onTypeSelected = { selectedType = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val type = selectedType
                    val category = selectedCategory
                    if (type != null && category != null) {
                        onConfirm(name, type, category)
                    }
                },
                enabled = name.isNotBlank() && selectedType != null && selectedCategory != null
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
