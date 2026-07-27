package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.compose.DataActionCard
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.ExportState
import com.morningzeng.ktools.vm.ImportState

/**
 * 数据管理卡片
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@Composable
fun DataManagementCard(
    exportState: ExportState,
    importState: ImportState,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onAdvancedExport: () -> Unit = {},
    onAdvancedImport: () -> Unit = {},
) {
    AppCard(
        title = stringResource(R.string.settings_data_management),
        icon = Icons.Outlined.Share
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            // Quick actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                DataActionCard(
                    label = stringResource(R.string.settings_export_short),
                    icon = Icons.Outlined.Add,
                    isLoading = exportState is ExportState.Loading,
                    onClick = onExport,
                    modifier = Modifier.weight(1f)
                )
                DataActionCard(
                    label = stringResource(R.string.settings_import_short),
                    icon = Icons.Outlined.Add,
                    isLoading = importState is ImportState.Loading,
                    onClick = onImport,
                    modifier = Modifier.weight(1f)
                )
            }

            // Advanced options hint
            Text(
                text = stringResource(R.string.settings_advanced_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Advanced export/import row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onAdvancedExport,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.settings_export_advanced))
                }
                TextButton(
                    onClick = onAdvancedImport,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.settings_import_advanced))
                }
            }
        }
    }
}
