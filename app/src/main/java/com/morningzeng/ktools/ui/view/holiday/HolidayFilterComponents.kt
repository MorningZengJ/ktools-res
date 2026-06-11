package com.morningzeng.ktools.ui.view.holiday

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.service.usecase.HolidayFilterUseCase
import com.morningzeng.ktools.ui.theme.*

/**
 * 搜索框组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun HolidaySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    val elevation by animateDpAsState(
        targetValue = if (isFocused) Dimens.cardElevationLow else 0.dp,
        animationSpec = tween(200),
        label = "search_elevation"
    )

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = elevation,
                shape = RoundedCornerShape(Dimens.radiusLg),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            ),
        placeholder = {
            Text(
                text = stringResource(R.string.search_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                IconButton(onClick = onClearClick) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { /* 隐藏键盘 */ }),
        shape = RoundedCornerShape(Dimens.radiusLg),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    )
}

/**
 * 搜索结果计数组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun SearchResultCount(
    count: Int,
    isSearching: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isSearching,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Text(
            text = if (count > 0) {
                stringResource(R.string.search_results_count, count)
            } else {
                stringResource(R.string.search_no_results)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = Dimens.spacingXs)
        )
    }
}

/**
 * 标签筛选器组件
 *
 * 包含"未关联标签"特殊选项，用于筛选没有标签的节假日。
 * "未关联标签"与普通标签互斥。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun TagFilter(
    tags: List<HolidayTag>,
    selectedTagIds: Set<Long>,
    onTagToggle: (Long) -> Unit,
    hasUntaggedHolidays: Boolean,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        contentPadding = PaddingValues(vertical = Dimens.spacingXs)
    ) {
        // "未关联标签"选项（仅当存在未关联标签的节假日时显示）
        if (hasUntaggedHolidays) {
            item(key = HolidayFilterUseCase.UNTAGGED_FILTER_ID) {
                UntaggedFilterChip(
                    isSelected = selectedTagIds.contains(HolidayFilterUseCase.UNTAGGED_FILTER_ID),
                    onClick = { onTagToggle(HolidayFilterUseCase.UNTAGGED_FILTER_ID) }
                )
            }
        }
        // 普通标签选项
        items(tags, key = { it.id }) { tag ->
            TagFilterChip(
                tag = tag,
                isSelected = selectedTagIds.contains(tag.id),
                onClick = { onTagToggle(tag.id) }
            )
        }
    }
}

/**
 * "未关联标签"筛选 Chip 组件
 *
 * 选中时使用 secondaryContainer 色系以区别于普通标签的 primaryContainer。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
private fun UntaggedFilterChip(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "untagged_chip_scale"
    )

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier
            .semantics { selected = isSelected }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        label = {
            Text(
                text = stringResource(R.string.tag_filter_untagged),
                style = MaterialTheme.typography.labelMedium
            )
        },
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
        shape = RoundedCornerShape(Dimens.radiusSm),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent,
            enabled = true,
            selected = isSelected
        )
    )
}

/**
 * 标签筛选 Chip 组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun TagFilterChip(
    tag: HolidayTag,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chip_scale"
    )

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier
            .semantics { selected = isSelected }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        label = {
            Text(
                text = tag.name,
                style = MaterialTheme.typography.labelMedium
            )
        },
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
        shape = RoundedCornerShape(Dimens.radiusSm),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent,
            enabled = true,
            selected = isSelected
        )
    )
}
