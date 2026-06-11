package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.ui.compose.ProviderDropdownItem
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 添加服务按钮（带下拉菜单选择服务商）
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun AddServiceButton(
    existingProviders: List<AIProvider>,
    onAddService: (AIProvider) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val availableProviders = AIProvider.entries.filter { it !in existingProviders }

    if (availableProviders.isEmpty()) return

    Box {
        OutlinedButton(
            onClick = { showMenu = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.radiusMd),
            contentPadding = PaddingValues(vertical = Dimens.spacingSm)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm)
            )
            Spacer(modifier = Modifier.width(Dimens.spacingXs))
            Text(text = stringResource(R.string.settings_ai_add_service))
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // 国际服务商分组
            val international = availableProviders.filter { !it.isDomestic }
            val domestic = availableProviders.filter { it.isDomestic }

            if (international.isNotEmpty()) {
                DropdownMenuGroupHeader(
                    text = stringResource(R.string.settings_ai_international_providers)
                )
                international.forEach { provider ->
                    ProviderDropdownItem(
                        provider = provider,
                        onClick = {
                            onAddService(provider)
                            showMenu = false
                        }
                    )
                }
            }

            if (international.isNotEmpty() && domestic.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingXxs),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(Dimens.radiusHairline)
                ) {
                    Spacer(modifier = Modifier.height(Dimens.dividerHeight))
                }
            }

            if (domestic.isNotEmpty()) {
                DropdownMenuGroupHeader(
                    text = stringResource(R.string.settings_ai_domestic_providers)
                )
                domestic.forEach { provider ->
                    ProviderDropdownItem(
                        provider = provider,
                        onClick = {
                            onAddService(provider)
                            showMenu = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DropdownMenuGroupHeader(text: String) {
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
