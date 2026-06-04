package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 通用下拉菜单组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownMenuT(
    modifier: Modifier = Modifier,
    title: String,
    value: T,
    values: List<T>,
    onValueChange: (T) -> Unit,
    readOnly: Boolean = false,
    textConvert: (T) -> String = { it.toString() },
    tConvert: (String) -> T = { value },
    itemContent: @Composable (T) -> Unit = { Text(it.toString()) },
) {
    var expanded by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(textConvert(value)) }
    val filters by remember(values, text) {
        mutableStateOf(
            if (readOnly) values else {
                if (text.isBlank()) {
                    values
                } else {
                    val filter = values.filter { v -> v.toString().startsWith(text) }
                    filter.ifEmpty { listOf(tConvert(text)) }
                }
            })
    }
    val itemHeight = Dimens.listItemHeight

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                if (!readOnly) {
                    text = it.toIntOrNull()?.toString() ?: ""
                }
            },
            readOnly = readOnly,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
            label = { Text(title) },
            shape = RoundedCornerShape(Dimens.radiusMd),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .heightIn(max = itemHeight * Dimens.dropdownMaxItems)
                .clip(RoundedCornerShape(Dimens.radiusMd))
        ) {
            values.forEach { item ->
                DropdownMenuItem(
                    modifier = Modifier.height(itemHeight),
                    text = { itemContent(item) },
                    onClick = {
                        onValueChange(item)
                        expanded = false
                        text = textConvert(item)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
