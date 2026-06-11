package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.CardComponents.AppCard
import com.morningzeng.ktools.ui.compose.CardComponents.DataActionCard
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
) {
    AppCard(
        title = stringResource(R.string.settings_data_management),
        icon = Icons.Outlined.Share
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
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
    }
}
