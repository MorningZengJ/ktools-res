package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.BackupData
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 导入预览对话框
 *
 * 显示备份文件的内容摘要，让用户在确认导入前了解数据概况。
 *
 * @author Morning Zeng
 * @since 2026-07-13
 */
@Composable
fun ImportPreviewDialog(
    backupData: BackupData?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (backupData == null) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(Dimens.spacingMd),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            // 标题
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(Dimens.spacingSm))
                Text(
                    text = stringResource(R.string.backup_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            // 版本信息
            Text(
                text = stringResource(R.string.backup_version_info, backupData.version),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 数据统计
            val stats = buildList {
                if (backupData.holidays.isNotEmpty()) add(
                    stringResource(R.string.backup_preview_holidays, backupData.holidays.size)
                )
                if (backupData.holidayTags.isNotEmpty()) add(
                    stringResource(R.string.backup_preview_tags, backupData.holidayTags.size)
                )
                if (backupData.justMySocksConfig != null) add(
                    stringResource(R.string.backup_preview_config)
                )
                if (backupData.profile != null) add(
                    stringResource(R.string.backup_preview_profile)
                )
                if (backupData.checkinSites != null && backupData.checkinSites.isNotEmpty()) add(
                    stringResource(R.string.backup_preview_checkin_sites, backupData.checkinSites.size)
                )
                if (backupData.settings != null) add(
                    stringResource(R.string.backup_preview_settings)
                )
                if (backupData.aiConfigs != null && backupData.aiConfigs.isNotEmpty()) add(
                    stringResource(R.string.backup_preview_ai, backupData.aiConfigs.size)
                )
            }

            if (stats.isNotEmpty()) {
                stats.forEach { stat ->
                    Text(
                        text = "• $stat",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 32.dp)
                    )
                }
            }

            // 操作按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
                Spacer(modifier = Modifier.width(Dimens.spacingSm))
                Button(onClick = onConfirm) {
                    Text(stringResource(R.string.action_confirm))
                }
            }
        }
    }
}
