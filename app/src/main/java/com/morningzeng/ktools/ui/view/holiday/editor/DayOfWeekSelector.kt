package com.morningzeng.ktools.ui.view.holiday.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DayOfWeek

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
