package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 标签选择弹窗
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagSelectionDialog(
    selectedTags: List<HolidayTag>,
    allTags: List<HolidayTag>,
    onConfirm: (List<HolidayTag>) -> Unit,
    onCreateTag: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.tag_selector_title)
) {
    var searchQuery by remember { mutableStateOf("") }
    var tempSelectedTags by remember { mutableStateOf(selectedTags.toSet()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.7f),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // 标题栏
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_close)
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { onConfirm(tempSelectedTags.toList()) }
                        ) {
                            Text(stringResource(R.string.action_confirm))
                        }
                    }
                )

                // 搜索框
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.spacingMd),
                    placeholder = {
                        Text(stringResource(R.string.tag_selector_search_hint))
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

                // 已选标签
                if (tempSelectedTags.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.tag_selector_selected),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Dimens.spacingMd)
                    )

                    FlowRow(
                        modifier = Modifier.padding(
                            horizontal = Dimens.spacingMd,
                            vertical = Dimens.spacingSm
                        ),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                    ) {
                        tempSelectedTags.forEach { tag ->
                            TagChip(
                                tag = tag,
                                isSelected = true,
                                onRemove = {
                                    tempSelectedTags = tempSelectedTags - tag
                                }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = Dimens.spacingSm)
                    )
                }

                // 所有标签列表
                Text(
                    text = stringResource(R.string.tag_selector_all),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.spacingMd)
                )

                val filteredTags = allTags.filter { tag ->
                    searchQuery.isBlank() || tag.name.contains(searchQuery, ignoreCase = true)
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Dimens.spacingMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                ) {
                    items(filteredTags, key = { it.id }) { tag ->
                        val isSelected = tempSelectedTags.contains(tag)
                        TagListItem(
                            tag = tag,
                            isSelected = isSelected,
                            onClick = {
                                tempSelectedTags = if (isSelected) {
                                    tempSelectedTags - tag
                                } else {
                                    tempSelectedTags + tag
                                }
                            }
                        )
                    }

                    // 创建新标签选项
                    if (searchQuery.isNotBlank()) {
                        val isDuplicate = allTags.any {
                            it.name.equals(searchQuery.trim(), ignoreCase = true)
                        }
                        if (!isDuplicate) {
                            item {
                                CreateTagItem(
                                    tagName = searchQuery.trim(),
                                    onClick = {
                                        onCreateTag(searchQuery.trim())
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagListItem(
    tag: HolidayTag,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tagColor = Color(tag.effectiveColor)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            // 颜色指示点
            Box(
                modifier = Modifier
                    .size(Dimens.spacingSmMd)
                    .clip(CircleShape)
                    .background(tagColor)
            )

            Text(
                text = tag.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (isSelected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.iconSm)
                )
            }
        }
    }
}

@Composable
private fun CreateTagItem(
    tagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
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
