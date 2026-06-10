package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.PresetColors

/**
 * 标签颜色选择器
 *
 * 展示一行可选颜色圆点，第一个为"默认"（使用 TagType 的 colorSeed），
 * 后续为预设颜色。选中态显示外圈边框 + 勾选图标。
 *
 * @param selectedColor 当前选中的自定义颜色，null 表示使用默认颜色
 * @param tagType 当前选中的标签情绪类型（用于"默认"选项的颜色展示）
 * @param onColorSelected 颜色选中回调，null 表示选择默认颜色
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagColorSelector(
    selectedColor: Long?,
    tagType: TagType?,
    onColorSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultColor = tagType?.let { Color(it.colorSeed) }
        ?: MaterialTheme.colorScheme.primary

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        // 默认选项（TagType 颜色）
        ColorDot(
            color = defaultColor,
            isSelected = selectedColor == null,
            label = stringResource(R.string.tag_color_default),
            onClick = { onColorSelected(null) }
        )

        // 预设颜色选项
        PresetColors.forEach { color ->
            ColorDot(
                color = color,
                isSelected = selectedColor == color.toArgbLong(),
                label = null,
                onClick = { onColorSelected(color.toArgbLong()) }
            )
        }
    }
}

/**
 * 颜色圆点
 */
@Composable
private fun ColorDot(
    color: Color,
    isSelected: Boolean,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotSize = Dimens.cardIconContainerSize
    val borderWidth = Dimens.borderThick

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(dotSize + if (isSelected) borderWidth * 2 else 0.dp)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = borderWidth,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(if (isSelected) borderWidth else 0.dp)
                .clip(CircleShape)
                .background(color)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Done,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(Dimens.iconSm)
                )
            }
        }

        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Color 转 ARGB Long（与 Room 存储格式一致）
 */
private fun Color.toArgbLong(): Long = this.value.toLong()
