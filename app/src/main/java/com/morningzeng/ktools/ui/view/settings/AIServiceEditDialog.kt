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
import com.morningzeng.ktools.ui.view.settings.ai.ModelField
import com.morningzeng.ktools.ui.view.settings.ai.TestConnectionSection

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
