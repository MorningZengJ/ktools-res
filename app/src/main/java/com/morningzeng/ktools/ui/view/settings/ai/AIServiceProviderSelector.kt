package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * AI 服务商选择器
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIServiceProviderSelector(
    providers: List<AIProvider>,
    selectedProvider: AIProvider,
    onProviderSelected: (AIProvider) -> Unit,
    enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = stringResource(selectedProvider.displayNameRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.settings_ai_provider)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled),
            shape = RoundedCornerShape(Dimens.radiusMd),
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyMedium
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = Dimens.dropdownMaxHeight)
        ) {
            // 国际服务商
            val international = providers.filter { !it.isDomestic }
            val domestic = providers.filter { it.isDomestic }

            if (international.isNotEmpty()) {
                DropdownGroupLabel(
                    text = stringResource(R.string.settings_ai_international_providers)
                )
                international.forEach { provider ->
                    ProviderDropdownItem(
                        provider = provider,
                        isSelected = provider == selectedProvider,
                        onClick = {
                            onProviderSelected(provider)
                            expanded = false
                        }
                    )
                }
            }

            if (international.isNotEmpty() && domestic.isNotEmpty()) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.dividerHeight)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                )
            }

            if (domestic.isNotEmpty()) {
                DropdownGroupLabel(
                    text = stringResource(R.string.settings_ai_domestic_providers)
                )
                domestic.forEach { provider ->
                    ProviderDropdownItem(
                        provider = provider,
                        isSelected = provider == selectedProvider,
                        onClick = {
                            onProviderSelected(provider)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DropdownGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = Dimens.spacingMd,
            top = Dimens.spacingSm,
            end = Dimens.spacingMd,
            bottom = Dimens.spacingXxs
        )
    )
}

@Composable
private fun ProviderDropdownItem(
    provider: AIProvider,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column {
                Text(
                    text = stringResource(provider.displayNameRes),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                    )
                )
                Text(
                    text = provider.defaultModel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = onClick,
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(Dimens.cardIconSize)
                    .clip(RoundedCornerShape(Dimens.radiusSm))
                    .background(
                        if (isSelected)
                            MaterialTheme.colorScheme.primaryContainer
                        else if (provider.isDomestic)
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                        else
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(provider.displayNameRes).first().toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isSelected)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else if (provider.isDomestic)
                        MaterialTheme.colorScheme.onTertiaryContainer
                    else
                        MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        trailingIcon = if (isSelected) {
            {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        } else null,
        contentPadding = PaddingValues(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm)
    )
}
