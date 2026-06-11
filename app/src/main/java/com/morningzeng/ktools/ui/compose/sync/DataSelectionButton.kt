package com.morningzeng.ktools.ui.compose.sync

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 确认按钮组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun SyncConfirmButton(
    label: String,
    selectedCount: Int,
    totalCount: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.radiusMd)
    ) {
        Text(
            text = stringResource(R.string.sync_confirm_with_count, label, selectedCount, totalCount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium
        )
    }
}
