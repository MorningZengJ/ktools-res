package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * AI 服务 API Key 输入框
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun AIServiceApiKeyField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    masked: Boolean,
) {
    var showKey by remember { mutableStateOf(false) }
    val displayValue = if (masked && !showKey) maskKey(value) else value

    OutlinedTextField(
        value = displayValue,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.settings_ai_api_key)) },
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm)
            )
        },
        trailingIcon = {
            IconButton(onClick = { showKey = !showKey }) {
                Icon(
                    if (showKey) Icons.Default.Lock else Icons.Outlined.Edit,
                    contentDescription = if (showKey)
                        stringResource(R.string.settings_ai_hide_key)
                    else
                        stringResource(R.string.settings_ai_show_key),
                    modifier = Modifier.size(Dimens.iconSm)
                )
            }
        },
        singleLine = true,
        visualTransformation = if (masked && !showKey)
            PasswordVisualTransformation()
        else
            VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusMd),
        textStyle = MaterialTheme.typography.bodyMedium
    )
}

/**
 * Key 遮掩函数：显示前4位和后4位
 */
private fun maskKey(key: String): String {
    if (key.length <= 8) return "••••••••"
    return "${key.take(4)}${"•".repeat(key.length - 8)}${key.takeLast(4)}"
}
