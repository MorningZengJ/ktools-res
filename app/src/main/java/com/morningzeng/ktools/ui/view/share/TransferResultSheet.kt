package com.morningzeng.ktools.ui.view.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.AppTransferState
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 传输结果 BottomSheet 内容
 *
 * @param transferState 传输状态
 * @param lastReceivedFiles 最后接收的文件列表
 * @param onInstallAll 安装全部回调
 * @param onInstallSingle 安装单个回调
 * @param onDone 完成回调
 * @author Morning Zeng
 * @since 2026-06-09
 */
@Composable
fun TransferResultSheet(
    transferState: AppTransferState,
    lastReceivedFiles: List<java.io.File>,
    onInstallAll: () -> Unit,
    onInstallSingle: (java.io.File) -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimens.spacingLg),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        when (transferState) {
            is AppTransferState.Sending -> {
                Text(
                    text = stringResource(R.string.app_share_sending, transferState.deviceName),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.app_share_sending_app, transferState.currentAppName),
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { transferState.progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.app_share_progress, transferState.progress * 100),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is AppTransferState.Receiving -> {
                Text(
                    text = stringResource(R.string.app_share_receiving, transferState.deviceName),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.app_share_receiving_app, transferState.currentAppName),
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { transferState.progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.app_share_progress, transferState.progress * 100),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is AppTransferState.TransferComplete -> {
                Text(
                    text = stringResource(R.string.app_share_complete_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.app_share_complete_received,
                        transferState.deviceName,
                        transferState.result.successCount
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )

                if (lastReceivedFiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(Dimens.spacingSm))
                    lastReceivedFiles.forEach { file ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onInstallSingle(file) }) {
                                Text(stringResource(R.string.app_share_install))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.spacingSm))
                    Button(
                        onClick = onInstallAll,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.radiusMd)
                    ) {
                        Text(stringResource(R.string.app_share_install_all))
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.spacingSm))
                TextButton(
                    onClick = onDone,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.sync_done))
                }
            }

            is AppTransferState.Installing -> {
                Text(
                    text = stringResource(R.string.app_share_install_description),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            else -> {}
        }
    }
}
