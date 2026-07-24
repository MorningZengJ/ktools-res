package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens
import kotlinx.coroutines.launch

/**
 * TMDB 登录状态设置卡片
 *
 * 已登录时显示状态 + 退出按钮；未登录时显示登录按钮。
 *
 * @param isLoggedIn 是否已登录（有有效 token）
 * @param onLoginClicked 点击登录按钮回调
 * @param onClearToken 点击退出登录回调
 *
 * @author Morning Zeng
 * @since 2026-07-20
 */
@Composable
fun TmdbSettingsCard(
    isLoggedIn: Boolean,
    onLoginClicked: () -> Unit,
    onClearToken: () -> Unit,
    apiKey: String,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    v4Token: String,
    onSaveV4Token: (String) -> Unit,
    onClearV4Token: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showConfirmLogout by remember { mutableStateOf(false) }

    val loggedInMessage = stringResource(R.string.tmdb_login_status_logged_in)
    val loggedOutMessage = stringResource(R.string.tmdb_login_status_logged_out)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        ) {
            Text(
                text = stringResource(R.string.settings_tmdb_api),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.settings_tmdb_token_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLoggedIn) {
                    Text(
                        text = stringResource(R.string.tmdb_login_status_logged_in),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { showConfirmLogout = true }) {
                        Icon(
                            imageVector = Icons.Outlined.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        Text(text = stringResource(R.string.tmdb_logout))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.tmdb_login_status_logged_out),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = onLoginClicked) {
                        Icon(
                            imageVector = Icons.Outlined.Login,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        Text(text = stringResource(R.string.tmdb_login))
                    }
                }
            }

            // TMDB v3 API Key 输入
            var apiKeyText by remember { mutableStateOf(apiKey) }

            OutlinedTextField(
                value = apiKeyText,
                onValueChange = { apiKeyText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_tmdb_api_key_label)) },
                placeholder = { Text(stringResource(R.string.settings_tmdb_api_key_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                trailingIcon = {
                    if (apiKeyText.isNotBlank()) {
                        androidx.compose.material3.IconButton(onClick = { apiKeyText = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = stringResource(R.string.action_clear),
                            )
                        }
                    }
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            ) {
                if (apiKey.isNotBlank()) {
                    TextButton(onClick = onClearApiKey) {
                        Text(
                            text = stringResource(R.string.tmdb_api_key_clear),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = {
                        onSaveApiKey(apiKeyText)
                    },
                    enabled = apiKeyText.trim().isNotBlank() && apiKeyText.trim() != apiKey,
                ) {
                    Text(stringResource(R.string.tmdb_api_key_save))
                }
            }

            // TMDB v4 Read Access Token 输入
            var v4TokenText by remember { mutableStateOf(v4Token) }

            OutlinedTextField(
                value = v4TokenText,
                onValueChange = { v4TokenText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_tmdb_token)) },
                placeholder = { Text(stringResource(R.string.settings_tmdb_token_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                trailingIcon = {
                    if (v4TokenText.isNotBlank()) {
                        androidx.compose.material3.IconButton(onClick = { v4TokenText = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = stringResource(R.string.action_clear),
                            )
                        }
                    }
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            ) {
                if (v4Token.isNotBlank()) {
                    TextButton(onClick = onClearV4Token) {
                        Text(
                            text = stringResource(R.string.tmdb_api_key_clear),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = {
                        onSaveV4Token(v4TokenText)
                    },
                    enabled = v4TokenText.trim().isNotBlank() && v4TokenText.trim() != v4Token,
                ) {
                    Text(stringResource(R.string.tmdb_api_key_save))
                }
            }
        }
    }

    if (showConfirmLogout) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showConfirmLogout = false },
            title = { Text(text = stringResource(R.string.tmdb_logout_confirm_title)) },
            text = { Text(text = stringResource(R.string.tmdb_logout_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmLogout = false
                        onClearToken()
                        scope.launch {
                            snackbarHostState.showSnackbar(loggedOutMessage)
                        }
                    }
                ) {
                    Text(text = stringResource(R.string.tmdb_logout), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmLogout = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(Dimens.spacingMd),
    )
}
