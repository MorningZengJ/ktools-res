package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.seal.AIModelLoadState
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * API Key 输入字段
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun ApiKeyField(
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

/**
 * 模型选择字段
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelField(
    value: String,
    onValueChange: (String) -> Unit,
    provider: AIProvider,
    modelLoadState: AIModelLoadState,
    onFetchModels: () -> Unit,
    canFetch: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val models = remember(modelLoadState) {
        (modelLoadState as? AIModelLoadState.Success)?.models ?: emptyList()
    }
    val isLoading = modelLoadState is AIModelLoadState.Loading
    val errorState = modelLoadState as? AIModelLoadState.Error
    val errorMessage = errorState?.let {
        stringResource(it.messageRes, *it.args.toTypedArray())
    }

    // 区分"用户正在输入"和"已选择/初始值"
    var userInput by remember { mutableStateOf("") }

    // 切换服务商或加载状态变化时重置输入状态
    LaunchedEffect(provider, modelLoadState) {
        userInput = ""
    }

    // 获取成功后自动展开下拉
    LaunchedEffect(modelLoadState) {
        if (modelLoadState is AIModelLoadState.Success && modelLoadState.models.isNotEmpty()) {
            expanded = true
        }
    }

    // 显示的下拉列表：用户输入时按文本过滤，否则显示全部
    val filteredModels = remember(userInput, models) {
        if (userInput.isBlank()) models
        else models.filter { it.contains(userInput, ignoreCase = true) }
    }

    Column {
        // 模型输入 + 下拉
        ExposedDropdownMenuBox(
            expanded = expanded && models.isNotEmpty(),
            onExpandedChange = { expanded = it && models.isNotEmpty() }
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = {
                    userInput = it
                    onValueChange(it)
                    expanded = true
                },
                label = { Text(stringResource(R.string.settings_ai_model)) },
                placeholder = { Text(provider.defaultModel) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm)
                    )
                },
                trailingIcon = if (filteredModels.isNotEmpty()) {
                    { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true),
                shape = RoundedCornerShape(Dimens.radiusMd),
                textStyle = MaterialTheme.typography.bodyMedium,
                isError = errorMessage != null && modelLoadState !is AIModelLoadState.Loading
            )

            // 下拉模型列表
            if (filteredModels.isNotEmpty()) {
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = Dimens.dropdownMaxHeight)
                ) {
                    filteredModels.forEach { modelId ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = modelId,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            onClick = {
                                onValueChange(modelId)
                                userInput = ""
                                expanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }
        }

        // 获取模型列表按钮（WENXIN 不支持）
        if (provider != AIProvider.WENXIN) {
            Spacer(modifier = Modifier.height(Dimens.spacingXs))
            OutlinedButton(
                onClick = onFetchModels,
                enabled = canFetch && !isLoading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Dimens.radiusMd)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(Dimens.iconXs),
                        strokeWidth = Dimens.progressIndicatorStrokeWidthSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                }
                Text(
                    text = if (isLoading)
                        stringResource(R.string.settings_ai_fetching_models)
                    else
                        stringResource(R.string.settings_ai_fetch_models),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // 错误提示
        AnimatedVisibility(
            visible = errorMessage != null && modelLoadState !is AIModelLoadState.Loading,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
        ) {
            errorMessage?.let { msg ->
                Text(
                    text = stringResource(R.string.settings_ai_fetch_models_failed, msg),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = Dimens.spacingMd, top = Dimens.spacingXxs)
                )
            }
        }
    }
}
