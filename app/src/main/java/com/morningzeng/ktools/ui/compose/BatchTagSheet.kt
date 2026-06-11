package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.seal.BatchTagItem
import com.morningzeng.ktools.model.seal.BatchTagState
import com.morningzeng.ktools.ui.compose.batch.BatchTagListItem
import com.morningzeng.ktools.ui.compose.batch.CreateTagItem
import com.morningzeng.ktools.ui.compose.batch.CreateTagTypeDialog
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
