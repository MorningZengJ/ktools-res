package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.settings.theme.SettingsSwitchRow
import com.morningzeng.ktools.ui.view.settings.theme.ThemePreviewSelector
import com.morningzeng.ktools.ui.view.settings.theme.ThemePresetSelector

/**
 * 主题设置卡片
 *
 * 主组件，组合各个子组件完成主题设置功能。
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
