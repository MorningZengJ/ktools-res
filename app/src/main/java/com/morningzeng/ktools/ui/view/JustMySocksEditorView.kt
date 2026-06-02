package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.EditorCard
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.vm.JustMySocksViewModel
import com.morningzeng.ktools.vm.MainViewModel

/**
 * @author Morning Zeng
 * @since 2025-03-13
 */
@Composable
fun JustMySocksEditorView(
    mainViewModel: MainViewModel,
    viewModel: JustMySocksViewModel = hiltViewModel()
) {
    val navController = mainViewModel.navController()
    val editorTitle = stringResource(R.string.jms_editor_title)

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(editorTitle)
        viewModel.refreshTrigger.collect { viewModel.execute() }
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
                var service by remember { mutableStateOf(it.service) }
                var id by remember { mutableStateOf(it.id) }

                // 连接配置卡片
                EditorCard(
                    title = stringResource(R.string.jms_editor_connection_config),
                    icon = Icons.Outlined.Settings
                ) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Host") },
                        placeholder = { Text(stringResource(R.string.jms_editor_placeholder_host)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = service,
                        onValueChange = { service = it },
                        label = { Text("Service ID") },
                        placeholder = { Text(stringResource(R.string.jms_editor_placeholder_service_id)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = id,
                        onValueChange = { id = it },
                        label = { Text("Subscription ID") },
                        placeholder = { Text(stringResource(R.string.jms_editor_placeholder_subscription_id)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        singleLine = true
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

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.jms_editor_config_details),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 保存按钮
                Button(
                    onClick = {
                        it.host = host
                        it.service = service
                        it.id = id
                        viewModel.triggerRefresh()
                        navController.popBackStack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.buttonHeight),
                    shape = RoundedCornerShape(Dimens.radiusLg),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 2.dp
                    )
                ) {
                    Icon(
                        Icons.Filled.Done,
                        contentDescription = stringResource(R.string.cd_save),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.jms_editor_save_config),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 底部间距
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
