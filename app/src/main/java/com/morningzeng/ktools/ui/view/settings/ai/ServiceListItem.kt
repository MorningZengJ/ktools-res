package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.theme.Dimens
import kotlin.math.roundToInt

/**
 * 单个服务列表项
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun ServiceListItem(
    config: AIServiceConfigDTO,
    index: Int,
    testState: AITestState,
    isDragged: Boolean,
    offsetY: androidx.compose.ui.unit.Dp,
    elevation: androidx.compose.ui.unit.Dp,
    scale: Float,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onTest: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, offsetY.roundToPx()) }
            .zIndex(if (isDragged) 1f else 0f)
            .shadow(elevation, RoundedCornerShape(Dimens.radiusMd))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDrag = { change, offset ->
                        change.consume()
                        onDrag(offset.y)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                )
            },
        shape = RoundedCornerShape(Dimens.radiusMd),
        color = if (isDragged)
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)
        else
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (isDragged)
            androidx.compose.foundation.BorderStroke(
                Dimens.dividerThick,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        else
            androidx.compose.foundation.BorderStroke(
                Dimens.spacingHairline,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingSm, vertical = Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 拖拽手柄
            Icon(
                Icons.AutoMirrored.Outlined.List,
                contentDescription = stringResource(R.string.settings_ai_drag_handle),
                modifier = Modifier
                    .size(Dimens.iconMd)
                    .alpha(0.4f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 优先级序号
            Box(
                modifier = Modifier
                    .padding(horizontal = Dimens.spacingSm)
                    .size(Dimens.iconMd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // 服务商信息
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Dimens.spacingSm)
            ) {
                Text(
                    text = stringResource(config.provider.displayNameRes),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = config.model,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 测试状态
            TestStatusIndicator(
                testState = testState,
                onClick = onTest
            )

            // 操作按钮
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(Dimens.cardIconContainerSize)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.settings_ai_edit),
                        modifier = Modifier.size(Dimens.iconSm),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(Dimens.cardIconContainerSize)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.settings_ai_delete),
                        modifier = Modifier.size(Dimens.iconSm),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

/**
 * 测试状态指示器
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun TestStatusIndicator(
    testState: AITestState,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(Dimens.cardIconContainerSize),
        enabled = testState !is AITestState.Testing
    ) {
        when (testState) {
            is AITestState.Idle -> {
                Icon(
                    Icons.Outlined.PlayArrow,
                    contentDescription = stringResource(R.string.settings_ai_test_connection),
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }

            is AITestState.Testing -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.iconSm),
                    strokeWidth = Dimens.progressIndicatorStrokeWidthSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            is AITestState.Success -> {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(
                        R.string.settings_ai_test_success, testState.latencyMs
                    ),
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }

            is AITestState.Error -> {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(testState.messageRes, *testState.args.toTypedArray()),
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
