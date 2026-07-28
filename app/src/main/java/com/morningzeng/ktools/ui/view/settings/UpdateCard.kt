package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.UpdateInfo
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.DownloadState
import com.morningzeng.ktools.vm.UpdateCheckState

/**
 * 更新检查卡片
 *
 * 展示更新检查状态、更新信息、下载进度，并提供操作按钮。
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
@Composable
fun UpdateCard(
    checkState: UpdateCheckState,
    downloadState: DownloadState,
    updateInfo: UpdateInfo?,
    downloadProgress: Float,
    onCheckUpdate: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onSkipVersion: () -> Unit,
    onResetState: () -> Unit
) {
    AppCard(
        title = stringResource(R.string.settings_update),
        icon = Icons.Outlined.Refresh,
        showDivider = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            // 更新状态展示
            UpdateStatusSection(
                checkState = checkState,
                updateInfo = updateInfo,
                onCheckUpdate = onCheckUpdate,
                onSkipVersion = onSkipVersion
            )

            // 下载进度展示
            if (downloadState is DownloadState.Downloading) {
                DownloadProgressSection(progress = downloadProgress)
            }

            // 操作按钮
            UpdateActionSection(
                checkState = checkState,
                downloadState = downloadState,
                updateInfo = updateInfo,
                onCheckUpdate = onCheckUpdate,
                onDownload = onDownload,
                onInstall = onInstall,
                onSkipVersion = onSkipVersion,
                onResetState = onResetState
            )
        }
    }
}

@Composable
private fun UpdateStatusSection(
    checkState: UpdateCheckState,
    updateInfo: UpdateInfo?,
    onCheckUpdate: () -> Unit,
    onSkipVersion: () -> Unit
) {
    when (checkState) {
        is UpdateCheckState.Idle -> {
            Text(
                text = stringResource(R.string.update_idle_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        is UpdateCheckState.Checking -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.iconSm),
                    strokeWidth = 2.dp
                )
                Text(
                    text = stringResource(R.string.update_checking),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        is UpdateCheckState.HasUpdate -> {
            updateInfo?.let { info ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                ) {
                    Text(
                        text = stringResource(R.string.update_available, info.versionName),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (!info.releaseNotes.isNullOrBlank()) {
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = stringResource(
                            R.string.update_file_size,
                            formatFileSize(info.fileSize)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UpdateCheckState.UpToDate -> {
            Text(
                text = stringResource(R.string.update_up_to_date),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        is UpdateCheckState.Skipped -> {
            Text(
                text = stringResource(R.string.update_skipped),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        is UpdateCheckState.Error -> {
            Text(
                text = stringResource(R.string.update_error, checkState.message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun DownloadProgressSection(progress: Float) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.update_downloading, "${(progress * 100).toInt()}%"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UpdateActionSection(
    checkState: UpdateCheckState,
    downloadState: DownloadState,
    updateInfo: UpdateInfo?,
    onCheckUpdate: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onSkipVersion: () -> Unit,
    onResetState: () -> Unit
) {
    when (checkState) {
        is UpdateCheckState.Idle, is UpdateCheckState.Error -> {
            // 无需额外按钮，显示检查更新按钮
            Button(
                onClick = onCheckUpdate,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.update_check))
            }
        }

        is UpdateCheckState.Checking -> {
            // 检查中，显示禁用的按钮
            Button(
                onClick = { /* 禁用 */ },
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.update_checking))
            }
        }

        is UpdateCheckState.HasUpdate -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                Button(
                    onClick = onDownload,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_download))
                }

                OutlinedButton(
                    onClick = onSkipVersion,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_skip))
                }
            }
        }

        is UpdateCheckState.UpToDate, is UpdateCheckState.Skipped -> {
            Button(
                onClick = onResetState,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.update_ok))
            }
        }
    }

    // 下载状态对应的按钮
    when (downloadState) {
        is DownloadState.Downloading -> {
            Button(
                onClick = { /* 禁用 */ },
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.update_downloading, "${(downloadState.progress * 100).toInt()}%"))
            }
        }

        is DownloadState.Completed -> {
            Button(
                onClick = onInstall,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.update_install))
            }
        }

        is DownloadState.Error -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                Button(
                    onClick = onDownload,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_retry))
                }

                Button(
                    onClick = onResetState,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        }

        is DownloadState.Idle -> {
            // 空闲状态，无需额外按钮
        }
    }
}

/**
 * 格式化文件大小
 *
 * @param bytes 文件大小（字节）
 * @return 格式化后的字符串（如 "12.3 MB"）
 */
private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0

    return when {
        mb >= 1 -> String.format("%.1f MB", mb)
        kb >= 1 -> String.format("%.1f KB", kb)
        else -> "$bytes B"
    }
}