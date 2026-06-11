package com.morningzeng.ktools.ui.view.holiday.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DayOfWeek
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.ui.compose.InputComponents.AppTextField
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 周期类型选择器
 *
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun RepeatTypeSelector(
    selectedType: RepeatType,
    onTypeChanged: (RepeatType) -> Unit
) {
    val types = listOf(
        RepeatType.YEARLY to stringResource(R.string.repeat_type_yearly),
        RepeatType.MONTHLY to stringResource(R.string.repeat_type_monthly),
        RepeatType.WEEKLY to stringResource(R.string.repeat_type_weekly),
        RepeatType.DAILY to stringResource(R.string.repeat_type_daily),
        RepeatType.CUSTOM to stringResource(R.string.repeat_type_custom)
    )

    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        types.forEachIndexed { index, (type, label) ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = types.size),
                onClick = { onTypeChanged(type) },
                selected = selectedType == type,
                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

/**
 * 星期选择器
 *
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun DayOfWeekSelector(
    selectedDay: DayOfWeek?,
    onDayChanged: (DayOfWeek) -> Unit
) {
    val days = listOf(
        DayOfWeek.MONDAY to stringResource(R.string.day_of_week_monday_short),
        DayOfWeek.TUESDAY to stringResource(R.string.day_of_week_tuesday_short),
        DayOfWeek.WEDNESDAY to stringResource(R.string.day_of_week_wednesday_short),
        DayOfWeek.THURSDAY to stringResource(R.string.day_of_week_thursday_short),
        DayOfWeek.FRIDAY to stringResource(R.string.day_of_week_friday_short),
        DayOfWeek.SATURDAY to stringResource(R.string.day_of_week_saturday_short),
        DayOfWeek.SUNDAY to stringResource(R.string.day_of_week_sunday_short)
    )

    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        days.forEachIndexed { index, (day, label) ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = days.size),
                onClick = { onDayChanged(day) },
                selected = selectedDay == day,
                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
            )
        }
    }
}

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
