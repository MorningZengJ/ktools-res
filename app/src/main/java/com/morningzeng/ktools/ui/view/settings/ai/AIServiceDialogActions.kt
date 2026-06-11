package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * AI 服务对话框底部按钮
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun AIServiceDialogActions(
    isNewService: Boolean,
    canSave: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = Dimens.spacingLg,
                vertical = Dimens.spacingMd
            ),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onDismiss) {
            Text(text = stringResource(R.string.settings_ai_cancel))
        }
        Spacer(modifier = Modifier.width(Dimens.spacingSm))
        TextButton(
            onClick = onSave,
            enabled = canSave
        ) {
            Text(
                text = if (isNewService)
                    stringResource(R.string.settings_ai_add)
                else
                    stringResource(R.string.settings_ai_save)
            )
        }
    }
}
