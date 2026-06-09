package com.morningzeng.ktools.ui.view.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.seal.AIModelLoadState
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * AI 服务编辑对话框
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AIServiceEditDialog(
    isNewService: Boolean,
    availableProviders: List<AIProvider>,
    selectedProvider: AIProvider,
    onProviderSelected: (AIProvider) -> Unit,
    apiKey: String,
    onApiKeyChanged: (String) -> Unit,
    baseUrl: String,
    onBaseUrlChanged: (String) -> Unit,
    model: String,
    onModelChanged: (String) -> Unit,
    modelLoadState: AIModelLoadState,
    onFetchModels: () -> Unit,
    testState: AITestState,
    onTestConnection: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = Dimens.dialogMaxHeight),
            shape = RoundedCornerShape(Dimens.radiusXl),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = Dimens.cardElevationDialog
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // 标题栏
                DialogHeader(
                    title = if (isNewService)
                        stringResource(R.string.settings_ai_add_service)
                    else
                        stringResource(R.string.settings_ai_edit_service),
                    onDismiss = onDismiss
                )

                Column(
                    modifier = Modifier.padding(horizontal = Dimens.spacingLg),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                ) {
                    // 服务商选择
                    ProviderSelector(
                        providers = if (isNewService) availableProviders else AIProvider.entries,
                        selectedProvider = selectedProvider,
                        onProviderSelected = onProviderSelected,
                        enabled = isNewService
                    )

                    // API Key 输入
                    ApiKeyField(
                        value = apiKey,
                        onValueChange = onApiKeyChanged,
                        placeholder = stringResource(R.string.settings_ai_api_key),
                        masked = !isNewService && apiKey.isNotBlank()
                    )

                    // Base URL 输入
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = onBaseUrlChanged,
                        label = { Text(stringResource(R.string.settings_ai_base_url)) },
                        placeholder = { Text(selectedProvider.defaultBaseUrl) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconSm)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.radiusMd),
                        textStyle = MaterialTheme.typography.bodyMedium
                    )

                    // 模型输入（带获取和下拉选择）
                    ModelField(
                        value = model,
                        onValueChange = onModelChanged,
                        provider = selectedProvider,
                        modelLoadState = modelLoadState,
                        onFetchModels = onFetchModels,
                        canFetch = apiKey.isNotBlank()
                    )

                    // 测试连接区域
                    TestConnectionSection(
                        testState = testState,
                        onTest = onTestConnection,
                        canTest = apiKey.isNotBlank()
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingSm))
                }

                // 底部按钮
                DialogActions(
                    isNewService = isNewService,
                    canSave = apiKey.isNotBlank(),
                    onSave = onSave,
                    onDismiss = onDismiss
                )
            }
        }
    }
}

// region Dialog Header

@Composable
private fun DialogHeader(
    title: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Dimens.spacingLg,
                end = Dimens.spacingSm,
                top = Dimens.spacingMd,
                bottom = Dimens.spacingSm
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold
            )
        )
        IconButton(onClick = onDismiss) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(R.string.settings_ai_close)
            )
        }
    }
}

// endregion

// region Provider Selector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderSelector(
    providers: List<AIProvider>,
    selectedProvider: AIProvider,
    onProviderSelected: (AIProvider) -> Unit,
    enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = stringResource(selectedProvider.displayNameRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.settings_ai_provider)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled),
            shape = RoundedCornerShape(Dimens.radiusMd),
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyMedium
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = Dimens.dropdownMaxHeight)
        ) {
            // 国际服务商
            val international = providers.filter { !it.isDomestic }
            val domestic = providers.filter { it.isDomestic }

            if (international.isNotEmpty()) {
                DropdownGroupLabel(
                    text = stringResource(R.string.settings_ai_international_providers)
                )
                international.forEach { provider ->
                    ProviderDropdownItem(
                        provider = provider,
                        isSelected = provider == selectedProvider,
                        onClick = {
                            onProviderSelected(provider)
                            expanded = false
                        }
                    )
                }
            }

            if (international.isNotEmpty() && domestic.isNotEmpty()) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.dividerHeight)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                )
            }

            if (domestic.isNotEmpty()) {
                DropdownGroupLabel(
                    text = stringResource(R.string.settings_ai_domestic_providers)
                )
                domestic.forEach { provider ->
                    ProviderDropdownItem(
                        provider = provider,
                        isSelected = provider == selectedProvider,
                        onClick = {
                            onProviderSelected(provider)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DropdownGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = Dimens.spacingMd,
            top = Dimens.spacingSm,
            end = Dimens.spacingMd,
            bottom = Dimens.spacingXxs
        )
    )
}

@Composable
private fun ProviderDropdownItem(
    provider: AIProvider,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column {
                Text(
                    text = stringResource(provider.displayNameRes),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                    )
                )
                Text(
                    text = provider.defaultModel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = onClick,
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(Dimens.cardIconSize)
                    .clip(RoundedCornerShape(Dimens.radiusSm))
                    .background(
                        if (isSelected)
                            MaterialTheme.colorScheme.primaryContainer
                        else if (provider.isDomestic)
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                        else
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(provider.displayNameRes).first().toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isSelected)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else if (provider.isDomestic)
                        MaterialTheme.colorScheme.onTertiaryContainer
                    else
                        MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        trailingIcon = if (isSelected) {
            {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        } else null,
        contentPadding = PaddingValues(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm)
    )
}

// endregion

// region API Key Field

@Composable
private fun ApiKeyField(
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

// endregion

// region Model Field

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelField(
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
                        strokeWidth = Dimens.spacingXxs,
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

// endregion

// region Test Connection Section

@Composable
private fun TestConnectionSection(
    testState: AITestState,
    onTest: () -> Unit,
    canTest: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusMd),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = androidx.compose.foundation.BorderStroke(
            Dimens.spacingHairline,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 测试按钮
            TextButton(
                onClick = onTest,
                enabled = canTest && testState !is AITestState.Testing
            ) {
                AnimatedContent(
                    targetState = testState is AITestState.Testing,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(200)) using SizeTransform()
                    },
                    label = "test_button"
                ) { isTesting ->
                    if (isTesting) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(Dimens.iconTiny),
                                strokeWidth = Dimens.spacingXxs,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_ai_testing),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconXs)
                            )
                            Text(
                                text = stringResource(R.string.settings_ai_test_connection),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // 测试结果
            AnimatedContent(
                targetState = testState,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(200)) using SizeTransform()
                },
                label = "test_result"
            ) { state ->
                when (state) {
                    is AITestState.Idle -> {
                        Text(
                            text = stringResource(R.string.settings_ai_not_tested),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }

                    is AITestState.Testing -> {
                        Text(
                            text = stringResource(R.string.settings_ai_testing),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is AITestState.Success -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXxs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconTiny),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_ai_test_success,
                                    state.latencyMs
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    is AITestState.Error -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXxs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconTiny),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = stringResource(state.messageRes, *state.args.toTypedArray()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

// endregion

// region Dialog Actions

@Composable
private fun DialogActions(
    isNewService: Boolean,
    canSave: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = Dimens.spacingLg,
                vertical = Dimens.spacingMd
            ),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onDismiss) {
            Text(text = stringResource(R.string.settings_ai_cancel))
        }
        Spacer(modifier = Modifier.width(Dimens.spacingSm))
        TextButton(
            onClick = onSave,
            enabled = canSave
        ) {
            Text(
                text = if (isNewService)
                    stringResource(R.string.settings_ai_add)
                else
                    stringResource(R.string.settings_ai_save)
            )
        }
    }
}

// endregion
