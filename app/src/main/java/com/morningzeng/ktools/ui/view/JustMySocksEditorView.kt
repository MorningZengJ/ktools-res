package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.InputComponents.AppTextField
import com.morningzeng.ktools.ui.compose.CardComponents.EditorCard
import com.morningzeng.ktools.ui.compose.ButtonComponents.EditorSaveButton
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.JustMySocksViewModel
import com.morningzeng.ktools.vm.MainViewModel

/**
 * @author Morning Zeng
 * @since 2025-03-13
 */
@Composable
fun JustMySocksEditorView(
    viewModel: JustMySocksViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val navController = LocalNavController.current
    val editorTitle = stringResource(R.string.jms_editor_title)

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(editorTitle)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
        ) {
            val config by viewModel.config.collectAsState()

            config?.let {
                var host by remember { mutableStateOf(it.host) }
                var service by remember { mutableStateOf(it.serviceId) }
                var id by remember { mutableStateOf(it.subscriptionId) }

                // 连接配置卡片
                EditorCard(
                    title = stringResource(R.string.jms_editor_connection_config),
                    icon = Icons.Outlined.Settings
                ) {
                    AppTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text(stringResource(R.string.jms_editor_host_label)) },
                        placeholder = { Text(stringResource(R.string.jms_editor_placeholder_host)) }
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingMd))

                    AppTextField(
                        value = service,
                        onValueChange = { service = it },
                        label = { Text(stringResource(R.string.jms_editor_service_id_label)) },
                        placeholder = { Text(stringResource(R.string.jms_editor_placeholder_service_id)) }
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingMd))

                    AppTextField(
                        value = id,
                        onValueChange = { id = it },
                        label = { Text(stringResource(R.string.jms_editor_subscription_id_label)) },
                        placeholder = { Text(stringResource(R.string.jms_editor_placeholder_subscription_id)) }
                    )
                }

                // 说明卡片
                EditorCard(
                    title = stringResource(R.string.jms_editor_description),
                    icon = Icons.Outlined.Info
                ) {
                    Text(
                        text = stringResource(R.string.jms_editor_config_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingSm))

                    Text(
                        text = stringResource(R.string.jms_editor_config_details),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 保存按钮
                EditorSaveButton(
                    onClick = {
                        viewModel.saveConfig(host, service, id)
                        navController.popBackStack()
                    },
                    label = stringResource(R.string.jms_editor_save_config)
                )

                // 底部间距
                Spacer(modifier = Modifier.height(Dimens.spacingXl))
            }
        }
    }
}
