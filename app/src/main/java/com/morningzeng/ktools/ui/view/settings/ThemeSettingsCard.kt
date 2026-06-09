package com.morningzeng.ktools.ui.view.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 主题设置卡片
 *
 * 包含主题模式选择、预设色选择、动态取色开关和毛玻璃效果开关。
 *
 * @author Morning Zeng
 * @since 2026-06-07
 */
@Composable
fun ThemeSettingsCard(
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    themePreset: ThemePreset,
    customColor: Color?,
    onPresetSelected: (ThemePreset) -> Unit,
    onCustomColorSelected: (Color) -> Unit,
    onCustomColorCleared: () -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChanged: (Boolean) -> Unit,
    glassEffect: Boolean,
    onGlassEffectChanged: (Boolean) -> Unit,
) {
    AppCard(
        title = stringResource(R.string.settings_theme),
        icon = Icons.Outlined.Settings
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            ThemePreviewSelector(
                currentMode = themeMode,
                onModeSelected = onThemeModeSelected
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ThemePresetSelector(
                currentPreset = themePreset,
                customColor = customColor,
                onPresetSelected = onPresetSelected,
                onCustomColorSelected = onCustomColorSelected,
                onCustomColorCleared = onCustomColorCleared,
                enabled = !dynamicColor
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsSwitchRow(
                label = stringResource(R.string.settings_dynamic_color),
                description = stringResource(R.string.settings_dynamic_color_description),
                checked = dynamicColor,
                onCheckedChange = onDynamicColorChanged
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsSwitchRow(
                label = stringResource(R.string.settings_glass_effect),
                description = stringResource(R.string.settings_glass_effect_description),
                checked = glassEffect,
                onCheckedChange = onGlassEffectChanged
            )
        }
    }
}

/**
 * 主题预览选择器
 */
@Composable
internal fun ThemePreviewSelector(
    currentMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit
) {
    Column(
        modifier = Modifier.padding(Dimens.spacingMd)
    ) {
        Text(
            text = stringResource(R.string.settings_theme_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.spacingMd)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            ThemeMode.entries.forEach { mode ->
                ThemePreviewCard(
                    mode = mode,
                    isSelected = currentMode == mode,
                    onClick = { onModeSelected(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 主题预览卡片
 */
@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "themeCardScale"
    )

    val borderStroke = if (isSelected) {
        BorderStroke(Dimens.spacingXxs, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val previewColors = when (mode) {
        ThemeMode.SYSTEM -> listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surface
        )
        ThemeMode.LIGHT -> listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surface
        )
        ThemeMode.DARK -> listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surface
        )
    }

    Card(
        onClick = onClick,
        modifier = modifier.scale(scale),
        shape = RoundedCornerShape(Dimens.radiusMd),
        border = borderStroke,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingSm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
                previewColors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(Dimens.iconXs)
                            .clip(RoundedCornerShape(Dimens.radiusXs))
                            .background(color)
                    )
                }
            }

            Text(
                text = stringResource(mode.labelResId),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 主题预设选择器
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePresetSelector(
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
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .scale(scale)
            .size(width = 72.dp, height = Dimens.buttonHeight),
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
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(preset.primaryLight)
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(preset.secondaryLight)
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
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
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .scale(scale)
            .size(width = 72.dp, height = Dimens.buttonHeight),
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
                    modifier = Modifier.size(18.dp),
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

/**
 * 颜色选择器对话框
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerDialog(
    currentColor: Color,
    onConfirm: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val presetColors = listOf(
        Color(0xFFC4704B), Color(0xFF4A7FB5), Color(0xFF5E8C6A), Color(0xFF8B7EC8),
        Color(0xFFD4726A), Color(0xFF6B7B8D), Color(0xFFE57373), Color(0xFFFF8A65),
        Color(0xFFFFD54F), Color(0xFF81C784), Color(0xFF4FC3F7), Color(0xFF7986CB),
        Color(0xFFBA68C8), Color(0xFFF06292), Color(0xFFA1887F), Color(0xFF90A4AE),
    )

    var selectedColor by remember { mutableStateOf(currentColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_custom_color)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                Text(
                    text = stringResource(R.string.settings_custom_color_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                ) {
                    presetColors.forEach { color ->
                        val isSelected = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(Dimens.cardIconContainerSize)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = color },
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
                    }
                }

                Surface(
                    shape = RoundedCornerShape(Dimens.radiusMd),
                    color = selectedColor.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.settings_custom_color),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = selectedColor,
                        modifier = Modifier.padding(Dimens.spacingMd),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedColor) }) {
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
 * 设置开关行（通用）
 */
@Composable
internal fun SettingsSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(Dimens.spacingXxs))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
