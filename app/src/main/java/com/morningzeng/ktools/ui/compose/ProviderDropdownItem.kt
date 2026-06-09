package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * AI 服务商下拉菜单项
 *
 * @param provider AI 服务商
 * @param isSelected 是否选中（可选，默认 false）
 * @param onClick 点击回调
 * @author Morning Zeng
 * @since 2026-06-09
 */
@Composable
fun ProviderDropdownItem(
    provider: AIProvider,
    isSelected: Boolean = false,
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
                        when {
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            provider.isDomestic -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(provider.displayNameRes).first().toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        provider.isDomestic -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
            }
        }
    )
}
