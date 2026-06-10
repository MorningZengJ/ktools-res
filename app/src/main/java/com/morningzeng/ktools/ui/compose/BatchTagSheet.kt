package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.seal.BatchTagItem
import com.morningzeng.ktools.model.seal.BatchTagState
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 批量标签关联底部面板
 *
 * 用于在多选模式下批量关联/取消关联标签到选中的节假日。
 * 支持三态展示：全部关联、部分关联、未关联。
 *
 * @param batchTagItems 标签关联状态列表
 * @param onTagToggle 标签状态切换回调
 * @param onCreateTag 创建新标签回调（标签名 + 类型）
 * @param onDismiss 关闭回调
 * @param selectedCount 选中的节假日数量
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchTagSheet(
    batchTagItems: List<BatchTagItem>,
    onTagToggle: (tagId: Long, newState: BatchTagState) -> Unit,
    onCreateTag: (String, TagType) -> Unit,
    onDismiss: () -> Unit,
    selectedCount: Int
) {
    var searchQuery by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState()

    // 创建标签对话框状态
    var showCreateDialog by remember { mutableStateOf(false) }
    var createTagName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd)
        ) {
            // 标题栏
            Text(
                text = stringResource(R.string.batch_tag_title, selectedCount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = Dimens.spacingMd)
            )

            // 搜索框
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(stringResource(R.string.batch_tag_search_hint))
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    AnimatedVisibility(
                        visible = searchQuery.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            // 标签列表
            val filteredItems = batchTagItems.filter { item ->
                searchQuery.isBlank() || item.tag.name.contains(searchQuery, ignoreCase = true)
            }

            // 是否需要显示创建新标签选项
            val showCreateTag = searchQuery.isNotBlank() && !batchTagItems.any {
                it.tag.name.equals(searchQuery.trim(), ignoreCase = true)
            }

            if (filteredItems.isEmpty() && !showCreateTag) {
                // 空状态：无标签且无搜索关键词
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.buttonHeightLarge),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.batch_tag_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = Dimens.dialogMaxHeight),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                ) {
                    items(
                        items = filteredItems,
                        key = { it.tag.id }
                    ) { item ->
                        BatchTagListItem(
                            item = item,
                            onClick = {
                                val newState = when (item.state) {
                                    BatchTagState.None -> BatchTagState.All
                                    BatchTagState.All -> BatchTagState.None
                                    BatchTagState.Partial -> BatchTagState.All
                                }
                                onTagToggle(item.tag.id, newState)
                            }
                        )
                    }

                    // 创建新标签选项
                    if (showCreateTag) {
                        item {
                            CreateTagItem(
                                tagName = searchQuery.trim(),
                                onClick = {
                                    createTagName = searchQuery.trim()
                                    showCreateDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // 底部安全间距
            Spacer(modifier = Modifier.height(Dimens.spacingLg))
        }
    }

    // 创建标签类型选择对话框
    if (showCreateDialog) {
        CreateTagTypeDialog(
            tagName = createTagName,
            onConfirm = { type ->
                onCreateTag(createTagName, type)
                showCreateDialog = false
                searchQuery = ""
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

/**
 * 创建标签类型选择对话框
 *
 * @param tagName 待创建的标签名
 * @param onConfirm 确认回调（携带选择的类型）
 * @param onDismiss 取消回调
 */
@Composable
private fun CreateTagTypeDialog(
    tagName: String,
    onConfirm: (TagType) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(TagType.JOYFUL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.tag_selector_create, tagName),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.tag_type_selector_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Dimens.spacingSm)
                )
                TagTypeSelector(
                    selectedType = selectedType,
                    onTypeSelected = { selectedType = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedType) }) {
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

/**
 * 批量标签列表项
 *
 * @param item 标签关联状态项
 * @param onClick 点击切换回调
 */
@Composable
private fun BatchTagListItem(
    item: BatchTagItem,
    onClick: () -> Unit
) {
    val typeColor = Color(item.tag.effectiveColor)

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = when (item.state) {
            BatchTagState.All -> typeColor.copy(alpha = 0.12f)
            BatchTagState.Partial -> typeColor.copy(alpha = 0.06f)
            BatchTagState.None -> MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingSm
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 三态 Checkbox
            BatchTriStateCheckbox(
                state = item.state,
                typeColor = typeColor
            )

            Spacer(modifier = Modifier.width(Dimens.spacingMd))

            // 标签名
            Text(
                text = item.tag.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // 状态指示文本
            Text(
                text = when (item.state) {
                    BatchTagState.All -> stringResource(R.string.batch_tag_state_all)
                    BatchTagState.Partial -> stringResource(R.string.batch_tag_state_partial)
                    BatchTagState.None -> stringResource(R.string.batch_tag_state_none)
                },
                style = MaterialTheme.typography.labelSmall,
                color = when (item.state) {
                    BatchTagState.All -> typeColor
                    BatchTagState.Partial -> MaterialTheme.colorScheme.onSurfaceVariant
                    BatchTagState.None -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                }
            )
        }
    }
}

/**
 * 三态 Checkbox 组件
 *
 * @param state 关联状态
 * @param typeColor 标签类型颜色
 */
@Composable
private fun BatchTriStateCheckbox(
    state: BatchTagState,
    typeColor: Color
) {
    val scale by animateFloatAsState(
        targetValue = if (state == BatchTagState.None) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkbox_scale"
    )

    Box(
        modifier = Modifier
            .size(Dimens.iconMd)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            BatchTagState.All -> {
                // 全部关联：实心方块 + Check 图标
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = typeColor
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = stringResource(R.string.batch_tag_state_all),
                        tint = Color.White,
                        modifier = Modifier
                            .padding(Dimens.spacingXxs)
                            .fillMaxSize()
                    )
                }
            }
            BatchTagState.Partial -> {
                // 部分关联：半透明背景 + 减号图标
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = typeColor.copy(alpha = 0.3f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.batch_tag_state_partial),
                        tint = typeColor,
                        modifier = Modifier
                            .padding(Dimens.spacingXxs)
                            .fillMaxSize()
                    )
                }
            }
            BatchTagState.None -> {
                // 未关联：空心框
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = Color.Transparent,
                    border = androidx.compose.foundation.BorderStroke(
                        width = Dimens.borderMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                ) {}
            }
        }
    }
}

/**
 * 创建新标签列表项
 *
 * @param tagName 新标签名称
 * @param onClick 创建回调
 */
@Composable
private fun CreateTagItem(
    tagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(Dimens.iconSm)
            )
            Text(
                text = stringResource(R.string.tag_selector_create, tagName),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
