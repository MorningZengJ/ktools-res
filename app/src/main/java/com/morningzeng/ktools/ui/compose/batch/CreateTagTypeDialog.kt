package com.morningzeng.ktools.ui.compose.batch

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.ui.compose.TagTypeSelector
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 创建标签类型选择对话框
 *
 * @param tagName 待创建的标签名
 * @param onConfirm 确认回调（携带选择的类型）
 * @param onDismiss 取消回调
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Composable
fun CreateTagTypeDialog(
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
