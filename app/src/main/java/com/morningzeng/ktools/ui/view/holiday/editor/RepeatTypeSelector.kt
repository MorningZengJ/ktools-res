package com.morningzeng.ktools.ui.view.holiday.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.RepeatType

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
