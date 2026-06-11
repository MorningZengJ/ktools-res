package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.CardComponents.AppCard
import com.morningzeng.ktools.ui.compose.ButtonComponents.ActionCardButton
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 通知设置卡片
 *
 * 包含提醒时间选择、提前天数选择和通知清除按钮。
 *
 * @author Morning Zeng
 * @since 2026-06-07
 */
@Composable
fun NotificationSettingsCard(
    reminderHour: Int,
    onReminderHourChanged: (Int) -> Unit,
    advanceDays: Int,
    onAdvanceDaysChanged: (Int) -> Unit,
    onClearAndResend: () -> Unit,
) {
    AppCard(
        title = stringResource(R.string.settings_notification),
        icon = Icons.Outlined.Notifications
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            ReminderTimeSelector(
                currentHour = reminderHour,
                onHourSelected = onReminderHourChanged
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AdvanceDaysSelector(
                currentDays = advanceDays,
                onDaysChanged = onAdvanceDaysChanged
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ActionCardButton(
                label = stringResource(R.string.settings_clear_notification),
                description = stringResource(R.string.settings_clear_notification_description),
                icon = Icons.Outlined.Refresh,
                onClick = onClearAndResend
            )
        }
    }
}

/**
 * 提醒时间选择器
 */
@Composable
private fun ReminderTimeSelector(
    currentHour: Int,
    onHourSelected: (Int) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_reminder_time),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(Dimens.spacingXxs))
            Text(
                text = stringResource(R.string.settings_reminder_time_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(Dimens.radiusSm),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ) {
            Text(
                text = stringResource(R.string.settings_reminder_time_value, currentHour),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingXs
                )
            )
        }
    }

    if (showDialog) {
        TimePickerDialog(
            currentHour = currentHour,
            onConfirm = { hour ->
                onHourSelected(hour)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

/**
 * 时间选择弹窗
 */
@Composable
private fun TimePickerDialog(
    currentHour: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(currentHour) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time_dialog_title)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_reminder_time_dialog_description))
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
                Slider(
                    value = selectedHour.toFloat(),
                    onValueChange = { selectedHour = it.toInt() },
                    valueRange = 0f..23f,
                    steps = 22
                )
                Text(
                    text = stringResource(R.string.settings_reminder_time_value, selectedHour),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedHour) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * 提前天数选择器
 */
@Composable
private fun AdvanceDaysSelector(
    currentDays: Int,
    onDaysChanged: (Int) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_advance_days),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(Dimens.spacingXxs))
            Text(
                text = stringResource(R.string.settings_advance_days_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(Dimens.radiusSm),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ) {
            Text(
                text = if (currentDays == 0) stringResource(R.string.settings_advance_days_today)
                else stringResource(R.string.settings_advance_days_value, currentDays),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingXs
                )
            )
        }
    }

    if (showDialog) {
        AdvanceDaysDialog(
            currentDays = currentDays,
            onConfirm = { days ->
                onDaysChanged(days)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

/**
 * 提前天数选择弹窗
 */
@Composable
private fun AdvanceDaysDialog(
    currentDays: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDays by remember { mutableIntStateOf(currentDays) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_advance_days_dialog_title)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_advance_days_dialog_description))
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
                Slider(
                    value = selectedDays.toFloat(),
                    onValueChange = { selectedDays = it.toInt() },
                    valueRange = 0f..30f,
                    steps = 29
                )
                Text(
                    text = if (selectedDays == 0) stringResource(R.string.settings_advance_days_today)
                    else stringResource(R.string.settings_advance_days_value, selectedDays),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedDays) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
