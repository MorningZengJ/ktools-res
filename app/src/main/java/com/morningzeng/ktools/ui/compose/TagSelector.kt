package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 标签选择器组件
 *
 * 用于在编辑页面选择多个标签，支持新增标签。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun TagSelector(
    selectedTags: List<HolidayTag>,
    allTags: List<HolidayTag>,
    onTagsChanged: (List<HolidayTag>) -> Unit,
    onCreateTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        // 标题
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            Icon(
                imageVector = Icons.Outlined.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.iconSm)
            )
            Text(
                text = stringResource(R.string.holiday_editor_tags),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingSm))

        // 已选标签展示
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            // 已选标签 Chips
            selectedTags.forEach { tag ->
                TagChip(
                    tag = tag,
                    isSelected = true,
                    onRemove = { onTagsChanged(selectedTags - tag) }
                )
            }

            // 添加标签按钮
            AssistChip(
                onClick = { showDialog = true },
                label = { Text(stringResource(R.string.tag_selector_add)) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconXs)
                    )
                },
                shape = MaterialTheme.shapes.small,
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }

    // 标签选择弹窗
    if (showDialog) {
        TagSelectionDialog(
            selectedTags = selectedTags,
            allTags = allTags,
            onConfirm = { newSelection ->
                onTagsChanged(newSelection)
                showDialog = false
            },
            onCreateTag = onCreateTag,
            onDismiss = { showDialog = false }
        )
    }
}
