package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.LocalGlassEffect
import com.morningzeng.ktools.ui.theme.cardGlass

/**
 * 通用卡片组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun AppCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val useGlass = LocalGlassEffect.current
    val cardModifier = if (useGlass) {
        modifier
            .fillMaxWidth()
            .cardGlass(
                backgroundColor = MaterialTheme.colorScheme.surface,
                cornerRadius = Dimens.radiusXl
            )
    } else {
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = Dimens.cardElevation,
                shape = RoundedCornerShape(Dimens.radiusXl),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            )
    }

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(Dimens.radiusXl),
        colors = CardDefaults.cardColors(
            containerColor = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            // 卡片头部
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.spacingMd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                Box(
                    modifier = Modifier
                        .size(Dimens.cardIconContainerSize)
                        .clip(RoundedCornerShape(Dimens.radiusMd))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Dimens.iconMd)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }

            // 分隔线
            if (showDivider) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = Dimens.spacingMd),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }

            // 内容
            content()
        }
    }
}

/**
 * 编辑器卡片组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun EditorCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val useGlass = LocalGlassEffect.current
    val cardModifier = if (useGlass) {
        modifier
            .fillMaxWidth()
            .cardGlass(
                backgroundColor = MaterialTheme.colorScheme.surface,
                cornerRadius = Dimens.radiusXl
            )
    } else {
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = Dimens.cardElevation,
                shape = RoundedCornerShape(Dimens.radiusXl),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            )
    }

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(Dimens.radiusXl),
        colors = CardDefaults.cardColors(
            containerColor = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingLg)
        ) {
            // 卡片标题
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Dimens.spacingMd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                Box(
                    modifier = Modifier
                        .size(Dimens.cardIconSize)
                        .clip(RoundedCornerShape(Dimens.radiusSm))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Dimens.iconSm)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }

            // 内容
            content()
        }
    }
}

/**
 * 统一文本输入框
 *
 * 项目标准 OutlinedTextField 样式，统一圆角、边框颜色和填充行为。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        suffix = suffix,
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        readOnly = readOnly,
        isError = isError,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusMd),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
    )
}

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
 * 信息行组件
 *
 * 用于展示标签-值对，左侧图标 + 标签，右侧数值。
 * 统一用于 JustMySocksView 和 SettingsView。
 *
 * @param label 标签文本
 * @param value 值文本
 * @param icon 左侧图标
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.spacingXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(Dimens.iconSm),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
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

/**
 * 数据操作卡片按钮
 *
 * 竖向布局的卡片按钮，图标在上、标签在下，支持加载状态。
 * 用于数据管理的导出/导入并排展示。
 *
 * @param label 按钮标签
 * @param icon 图标
 * @param onClick 点击回调
 * @param modifier Modifier
 * @param isLoading 是否显示加载指示器
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Composable
fun DataActionCard(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    val useGlass = LocalGlassEffect.current
    val cardModifier = if (useGlass) {
        modifier.cardGlass(
            backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
            cornerRadius = Dimens.radiusMd,
            borderAlpha = 0.08f
        )
    } else {
        modifier.shadow(
            elevation = Dimens.cardElevationLow,
            shape = RoundedCornerShape(Dimens.radiusMd),
            ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
            spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
        )
    }

    Card(
        onClick = onClick,
        modifier = cardModifier,
        enabled = !isLoading,
        shape = RoundedCornerShape(Dimens.radiusMd),
        colors = CardDefaults.cardColors(
            containerColor = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.iconLg),
                    strokeWidth = Dimens.progressIndicatorStrokeWidthSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(Dimens.cardIconContainerSize)
                        .clip(RoundedCornerShape(Dimens.radiusMd))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Dimens.iconMd)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}
