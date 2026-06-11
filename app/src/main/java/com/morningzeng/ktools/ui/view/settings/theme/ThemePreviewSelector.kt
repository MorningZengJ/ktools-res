package com.morningzeng.ktools.ui.view.settings.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 主题预览选择器
 *
 * @author Morning Zeng
 * @since 2026-06-07
 */
@Composable
fun ThemePreviewSelector(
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
        BorderStroke(Dimens.borderThin, MaterialTheme.colorScheme.outlineVariant)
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
