package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
