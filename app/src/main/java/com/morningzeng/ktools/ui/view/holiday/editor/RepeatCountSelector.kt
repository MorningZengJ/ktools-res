package com.morningzeng.ktools.ui.view.holiday.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.AppTextField
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 重复次数选择器
 *
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun RepeatCountSelector(
    enabled: Boolean,
    count: String,
    onEnabledChanged: (Boolean) -> Unit,
    onCountChanged: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        Text(
            text = stringResource(R.string.holiday_editor_repeat_count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !enabled,
                onClick = { onEnabledChanged(false) },
                label = {
                    Text(
                        text = stringResource(R.string.holiday_editor_repeat_count_infinite),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
            FilterChip(
                selected = enabled,
                onClick = { onEnabledChanged(true) },
                label = {
                    Text(
                        text = stringResource(R.string.holiday_editor_repeat_count_finite),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }

        AnimatedVisibility(visible = enabled) {
            AppTextField(
                value = count,
                onValueChange = { newValue ->
                    if (newValue.all { it.isDigit() }) {
                        onCountChanged(newValue)
                    }
                },
                label = { Text(stringResource(R.string.holiday_editor_repeat_count_hint)) },
                suffix = { Text(stringResource(R.string.holiday_editor_repeat_count_suffix)) }
            )
        }
    }
}
