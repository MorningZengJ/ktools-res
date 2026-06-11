package com.morningzeng.ktools.ui.view.settings.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 主题预设选择器
 *
 * @author Morning Zeng
 * @since 2026-06-07
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePresetSelector(
    currentPreset: ThemePreset,
    customColor: Color?,
    onPresetSelected: (ThemePreset) -> Unit,
    onCustomColorSelected: (Color) -> Unit,
    onCustomColorCleared: () -> Unit,
    enabled: Boolean
) {
    var showColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .padding(Dimens.spacingMd)
            .let { if (!enabled) it.then(Modifier.alpha(0.5f)) else it }
    ) {
        Text(
            text = stringResource(R.string.settings_theme_preset_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.spacingMd)
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            ThemePreset.entries.forEach { preset ->
                ThemePresetChip(
                    preset = preset,
                    isSelected = customColor == null && currentPreset == preset,
                    onClick = { onPresetSelected(preset) },
                    enabled = enabled
                )
            }

            CustomColorChip(
                customColor = customColor,
                isSelected = customColor != null,
                onClick = { showColorPicker = true },
                onClear = onCustomColorCleared,
                enabled = enabled
            )
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            currentColor = customColor ?: currentPreset.primaryLight,
            onConfirm = { color ->
                onCustomColorSelected(color)
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

/**
 * 主题预设色块
 */
@Composable
private fun ThemePresetChip(
    preset: ThemePreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "presetScale"
    )

    val borderStroke = if (isSelected) {
        BorderStroke(Dimens.spacingXxs, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(Dimens.borderThin, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .scale(scale)
            .size(width = Dimens.buttonWidth, height = Dimens.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.radiusMd),
        border = borderStroke,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.spacingXs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXxs)
            ) {
                Box(
                    modifier = Modifier
                        .size(Dimens.iconTiny)
                        .clip(RoundedCornerShape(Dimens.radiusXxs))
                        .background(preset.primaryLight)
                )
                Box(
                    modifier = Modifier
                        .size(Dimens.iconTiny)
                        .clip(RoundedCornerShape(Dimens.radiusXxs))
                        .background(preset.secondaryLight)
                )
                Box(
                    modifier = Modifier
                        .size(Dimens.iconTiny)
                        .clip(RoundedCornerShape(Dimens.radiusXxs))
                        .background(preset.tertiaryLight)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingXxs))

            Text(
                text = stringResource(preset.labelResId),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * 自定义色块按钮
 */
@Composable
private fun CustomColorChip(
    customColor: Color?,
    isSelected: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit,
    enabled: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "customScale"
    )

    val borderStroke = if (isSelected) {
        BorderStroke(Dimens.spacingXxs, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(Dimens.borderThin, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .scale(scale)
            .size(width = Dimens.buttonWidth, height = Dimens.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.radiusMd),
        border = borderStroke,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.spacingXs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (customColor != null) {
                Box(
                    modifier = Modifier
                        .size(Dimens.iconMd)
                        .clip(CircleShape)
                        .background(customColor)
                )
                Spacer(modifier = Modifier.height(Dimens.spacingXxs))
                Text(
                    text = stringResource(R.string.settings_custom_color),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.settings_custom_color),
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(Dimens.spacingXxs))
                Text(
                    text = stringResource(R.string.settings_custom_color),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
