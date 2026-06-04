package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 标签 Chip 组件
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun TagChip(
    tag: HolidayTag,
    isSelected: Boolean,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tag_scale"
    )

    if (onRemove != null) {
        // 可移除的标签（已选状态）
        InputChip(
            selected = isSelected,
            onClick = { },
            label = { Text(tag.name) },
            trailingIcon = {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(Dimens.iconXs)
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_remove),
                        modifier = Modifier.size(14.dp)
                    )
                }
            },
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            shape = MaterialTheme.shapes.small,
            colors = InputChipDefaults.inputChipColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                labelColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            border = InputChipDefaults.inputChipBorder(
                borderColor = androidx.compose.ui.graphics.Color.Transparent,
                enabled = true,
                selected = isSelected
            )
        )
    } else {
        // 普通标签（可选择状态）
        FilterChip(
            selected = isSelected,
            onClick = onClick ?: { },
            label = { Text(tag.name) },
            leadingIcon = {
                AnimatedVisibility(
                    visible = isSelected,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconXs)
                    )
                }
            },
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            shape = MaterialTheme.shapes.small,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
            ),
            border = FilterChipDefaults.filterChipBorder(
                borderColor = androidx.compose.ui.graphics.Color.Transparent,
                selectedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                enabled = true,
                selected = isSelected
            )
        )
    }
}
