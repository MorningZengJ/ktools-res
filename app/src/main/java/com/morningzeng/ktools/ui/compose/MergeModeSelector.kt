package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 合并模式选择器
 *
 * 使用 SegmentedButton 让用户选择增量合并或覆盖替换。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergeModeSelector(
    selectedMode: MergeMode,
    onModeChange: (MergeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.sync_merge_mode),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSm))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            MergeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = selectedMode == mode,
                    onClick = { onModeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = MergeMode.entries.size
                    ),
                    label = {
                        Text(
                            text = when (mode) {
                                MergeMode.INCREMENTAL -> stringResource(R.string.sync_merge_incremental)
                                MergeMode.OVERWRITE -> stringResource(R.string.sync_merge_overwrite)
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = when (mode) {
                                MergeMode.INCREMENTAL -> Icons.Outlined.Refresh
                                MergeMode.OVERWRITE -> Icons.Outlined.Warning
                            },
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSm)
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingXs))

        AnimatedContent(
            targetState = selectedMode,
            label = "MergeModeDescription"
        ) { mode ->
            Text(
                text = when (mode) {
                    MergeMode.INCREMENTAL -> stringResource(R.string.sync_merge_incremental_desc)
                    MergeMode.OVERWRITE -> stringResource(R.string.sync_merge_overwrite_desc)
                },
                style = MaterialTheme.typography.bodySmall,
                color = when (mode) {
                    MergeMode.INCREMENTAL -> MaterialTheme.colorScheme.onSurfaceVariant
                    MergeMode.OVERWRITE -> MaterialTheme.colorScheme.error
                }
            )
        }
    }
}
