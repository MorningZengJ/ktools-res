package com.morningzeng.ktools.ui.view.tag

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.ui.compose.TagColorSelector
import com.morningzeng.ktools.ui.compose.TagTypeSelector
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 标签编辑对话框
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun TagEditDialog(
    title: String,
    initialName: String,
    initialType: TagType?,
    initialColor: Long?,
    onConfirm: (name: String, type: TagType, color: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedType by remember { mutableStateOf(initialType) }
    var selectedColor by remember { mutableStateOf(initialColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmMd)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.tag_create_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )

                // 情绪类型选择
                Column {
                    Text(
                        text = stringResource(R.string.tag_type_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingXs))
                    TagTypeSelector(
                        selectedType = selectedType,
                        onTypeSelected = { selectedType = it }
                    )
                }

                // 颜色选择
                Column {
                    Text(
                        text = stringResource(R.string.tag_color_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingXs))
                    TagColorSelector(
                        selectedColor = selectedColor,
                        tagType = selectedType,
                        onColorSelected = { selectedColor = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val type = selectedType
                    if (type != null) {
                        onConfirm(name, type, selectedColor)
                    }
                },
                enabled = name.isNotBlank() && selectedType != null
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
