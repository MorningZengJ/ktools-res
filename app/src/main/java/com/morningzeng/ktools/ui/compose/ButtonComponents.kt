package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 编辑器保存按钮
 *
 * 项目标准保存按钮样式，统一用于所有编辑器页面。
 *
 * @param onClick 点击回调
 * @param label 按钮文本
 * @param enabled 是否可用
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun EditorSaveButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.radiusLg),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = Dimens.cardElevation,
            pressedElevation = Dimens.cardElevationLow
        )
    ) {
        Icon(
            Icons.Filled.Done,
            contentDescription = label,
            modifier = Modifier.size(Dimens.iconSm)
        )
        Spacer(modifier = Modifier.width(Dimens.spacingSm))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 操作卡片按钮
 *
 * 统一用于 SettingsView 和 SyncView 的大按钮，支持加载状态和激活状态。
 *
 * @param label 按钮标题
 * @param description 按钮描述
 * @param icon 左侧图标
 * @param onClick 点击回调
 * @param modifier Modifier
 * @param isLoading 是否显示加载指示器
 * @param isActive 是否为激活状态（切换主色调）
 * @param enabled 是否可用
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun ActionCardButton(
    label: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isActive: Boolean = false,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeightLarge),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(Dimens.radiusMd),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (isActive) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            disabledContainerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            },
            disabledContentColor = if (isActive) {
                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            }
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = Dimens.spacingXxs,
            pressedElevation = Dimens.spacingXxs
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.iconLg),
                    strokeWidth = Dimens.progressIndicatorStrokeWidthSmall
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(Dimens.iconLg),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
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
        }
    }
}
