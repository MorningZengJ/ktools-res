package com.morningzeng.ktools.ui.compose.batch

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.BatchTagItem
import com.morningzeng.ktools.model.seal.BatchTagState
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 批量标签列表项
 *
 * @param item 标签关联状态项
 * @param onClick 点击切换回调
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Composable
fun BatchTagListItem(
    item: BatchTagItem,
    onClick: () -> Unit
) {
    val typeColor = Color(item.tag.effectiveColor)

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = when (item.state) {
            BatchTagState.All -> typeColor.copy(alpha = 0.12f)
            BatchTagState.Partial -> typeColor.copy(alpha = 0.06f)
            BatchTagState.None -> MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingSm
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 三态 Checkbox
            BatchTriStateCheckbox(
                state = item.state,
                typeColor = typeColor
            )

            Spacer(modifier = Modifier.width(Dimens.spacingMd))

            // 标签名
            Text(
                text = item.tag.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // 状态指示文本
            Text(
                text = when (item.state) {
                    BatchTagState.All -> stringResource(R.string.batch_tag_state_all)
                    BatchTagState.Partial -> stringResource(R.string.batch_tag_state_partial)
                    BatchTagState.None -> stringResource(R.string.batch_tag_state_none)
                },
                style = MaterialTheme.typography.labelSmall,
                color = when (item.state) {
                    BatchTagState.All -> typeColor
                    BatchTagState.Partial -> MaterialTheme.colorScheme.onSurfaceVariant
                    BatchTagState.None -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                }
            )
        }
    }
}

/**
 * 三态 Checkbox 组件
 *
 * @param state 关联状态
 * @param typeColor 标签类型颜色
 */
@Composable
private fun BatchTriStateCheckbox(
    state: BatchTagState,
    typeColor: Color
) {
    val scale by animateFloatAsState(
        targetValue = if (state == BatchTagState.None) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "checkbox_scale"
    )

    Box(
        modifier = Modifier
            .size(Dimens.iconMd)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            BatchTagState.All -> {
                // 全部关联：实心方块 + Check 图标
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = typeColor
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = stringResource(R.string.batch_tag_state_all),
                        tint = Color.White,
                        modifier = Modifier
                            .padding(Dimens.spacingXxs)
                            .fillMaxSize()
                    )
                }
            }
            BatchTagState.Partial -> {
                // 部分关联：半透明背景 + 减号图标
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = typeColor.copy(alpha = 0.3f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.batch_tag_state_partial),
                        tint = typeColor,
                        modifier = Modifier
                            .padding(Dimens.spacingXxs)
                            .fillMaxSize()
                    )
                }
            }
            BatchTagState.None -> {
                // 未关联：空心框
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = Dimens.borderMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                ) {}
            }
        }
    }
}
