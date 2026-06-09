package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 标签情绪类型选择器
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagTypeSelector(
    selectedType: TagType?,
    onTypeSelected: (TagType) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
    ) {
        TagType.DISPLAY_ORDER.forEach { type ->
            val selected = type == selectedType
            val typeColor = Color(type.colorSeed)

            FilterChip(
                selected = selected,
                onClick = { onTypeSelected(type) },
                label = { Text("${type.emoji} ${stringResource(type.labelRes)}") },
                modifier = Modifier.semantics { role = Role.RadioButton },
                shape = MaterialTheme.shapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    selectedContainerColor = typeColor.copy(alpha = 0.2f),
                    selectedLabelColor = typeColor
                ),
                border = FilterChipDefaults.filterChipBorder(
                    borderColor = Color.Transparent,
                    selectedBorderColor = typeColor,
                    enabled = true,
                    selected = selected
                )
            )
        }
    }
}
