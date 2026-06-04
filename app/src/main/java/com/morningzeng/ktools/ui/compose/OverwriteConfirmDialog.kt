package com.morningzeng.ktools.ui.compose

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 覆盖替换确认弹窗
 *
 * 当用户选择覆盖合并模式时，弹出此确认弹窗，
 * 警告用户本地数据将被删除。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun OverwriteConfirmDialog(
    localHolidayCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = stringResource(R.string.sync_overwrite_confirm_title),
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Text(
                text = stringResource(R.string.sync_overwrite_confirm_message, localHolidayCount),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(stringResource(R.string.sync_overwrite_confirm_ok))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.sync_cancel))
            }
        }
    )
}
