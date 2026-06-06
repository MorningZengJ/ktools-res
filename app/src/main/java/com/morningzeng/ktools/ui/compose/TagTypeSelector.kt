package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.enums.TagCategory
import com.morningzeng.ktools.enums.TagType

/**
 * 标签语义分类选择器
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagCategorySelector(
    selectedCategory: TagCategory?,
    onCategorySelected: (TagCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TagCategory.DISPLAY_ORDER.forEach { category ->
            val selected = category == selectedCategory
            val containerColor by animateColorAsState(
                targetValue = if (selected) {
                    Color(category.emoji.hashCode().toLong() or 0xFF000000).copy(alpha = 0.15f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = spring(),
                label = "category_color"
            )

            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(category) },
                label = { Text(stringResource(category.labelRes)) },
                leadingIcon = { Text(category.emoji) },
                modifier = Modifier.semantics { role = Role.RadioButton },
                shape = MaterialTheme.shapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                border = FilterChipDefaults.filterChipBorder(
                    borderColor = Color.Transparent,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                    enabled = true,
                    selected = selected
                )
            )
        }
    }
}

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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TagType.DISPLAY_ORDER.forEach { type ->
            val selected = type == selectedType
            val typeColor = Color(type.colorSeed)

            FilterChip(
                selected = selected,
                onClick = { onTypeSelected(type) },
                label = { Text(stringResource(type.labelRes)) },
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
