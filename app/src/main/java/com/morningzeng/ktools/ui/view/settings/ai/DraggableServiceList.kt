package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.theme.Dimens
import kotlin.math.roundToInt

/**
 * 可拖拽排序的服务列表
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun DraggableServiceList(
    configs: List<AIServiceConfigDTO>,
    testStates: Map<AIProvider, AITestState>,
    onReorder: (List<AIServiceConfigDTO>) -> Unit,
    onEditService: (AIServiceConfigDTO) -> Unit,
    onRemoveService: (AIProvider) -> Unit,
    onTestService: (AIProvider) -> Unit,
) {
    if (configs.isEmpty()) {
        EmptyServiceHint()
        return
    }

    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val itemHeightPx = with(density) { Dimens.buttonHeightLarge.toPx() }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.buttonHeightLarge * configs.size.coerceAtMost(3) + Dimens.spacingSm * (configs.size.coerceAtMost(3) - 1))
    ) {
        itemsIndexed(
            items = configs,
            key = { _, config -> config.provider.name }
        ) { index, config ->
            val isDragged = draggedIndex == index
            val offsetY by animateDpAsState(
                targetValue = if (isDragged) dragOffsetY.dp else 0.dp,
                animationSpec = spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
                label = "item_offset"
            )
            val elevation by animateDpAsState(
                targetValue = if (isDragged) Dimens.spacingSm else 0.dp,
                label = "item_elevation"
            )
            val scale by animateFloatAsState(
                targetValue = if (isDragged) 1.03f else 1f,
                animationSpec = spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
                label = "item_scale"
            )

            ServiceListItem(
                config = config,
                index = index,
                testState = testStates[config.provider] ?: AITestState.Idle,
                isDragged = isDragged,
                offsetY = offsetY,
                elevation = elevation,
                scale = scale,
                onEdit = { onEditService(config) },
                onRemove = { onRemoveService(config.provider) },
                onTest = { onTestService(config.provider) },
                onDragStart = {
                    draggedIndex = index
                    dragOffsetY = 0f
                },
                onDrag = { delta ->
                    dragOffsetY += delta / itemHeightPx * 72
                    // 计算目标位置并交换
                    val targetIndex = (index + (dragOffsetY / 72).roundToInt())
                        .coerceIn(0, configs.size - 1)
                    if (targetIndex != draggedIndex && draggedIndex >= 0) {
                        val mutable = configs.toMutableList()
                        val item = mutable.removeAt(draggedIndex)
                        mutable.add(targetIndex, item)
                        onReorder(mutable)
                        draggedIndex = targetIndex
                        dragOffsetY = 0f
                    }
                },
                onDragEnd = {
                    draggedIndex = -1
                    dragOffsetY = 0f
                }
            )
        }
    }
}

/**
 * 空状态提示
 */
@Composable
private fun EmptyServiceHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.spacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        Icon(
            Icons.Outlined.Star,
            contentDescription = null,
            modifier = Modifier.size(Dimens.cardIconContainerSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Text(
            text = stringResource(R.string.settings_ai_no_services),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}
