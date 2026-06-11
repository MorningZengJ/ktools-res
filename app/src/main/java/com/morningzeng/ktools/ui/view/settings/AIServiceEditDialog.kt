package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.seal.AIModelLoadState
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.settings.ai.*

/**
 * AI 服务编辑对话框
 *
 * 主组件，组合各个子组件完成 AI 服务配置功能。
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
                AIServiceDialogHeader(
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
                    AIServiceProviderSelector(
                        providers = if (isNewService) availableProviders else AIProvider.entries,
                        selectedProvider = selectedProvider,
                        onProviderSelected = onProviderSelected,
                        enabled = isNewService
                    )

                    // API Key 输入
                    AIServiceApiKeyField(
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
                AIServiceDialogActions(
                    isNewService = isNewService,
                    canSave = apiKey.isNotBlank(),
                    onSave = onSave,
                    onDismiss = onDismiss
                )
            }
        }
    }
}
