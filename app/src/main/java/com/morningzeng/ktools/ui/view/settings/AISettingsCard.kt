package com.morningzeng.ktools.ui.view.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.Dimens
import kotlin.math.roundToInt

/**
 * AI 服务配置卡片
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
internal fun AISettingsCard(
    isEnabled: Boolean,
    onEnabledChanged: (Boolean) -> Unit,
    configs: List<AIServiceConfigDTO>,
    testStates: Map<AIProvider, AITestState>,
    onReorder: (List<AIServiceConfigDTO>) -> Unit,
    onAddService: (AIProvider) -> Unit,
    onRemoveService: (AIProvider) -> Unit,
    onEditService: (AIServiceConfigDTO) -> Unit,
    onTestService: (AIProvider) -> Unit,
    onTestAll: () -> Unit,
    autoSelect: Boolean,
    onAutoSelectChanged: (Boolean) -> Unit,
) {
    AppCard(
        title = stringResource(R.string.settings_ai_service),
        icon = Icons.Outlined.Star
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            // 启用开关
            SettingsSwitchRow(
                label = stringResource(R.string.settings_ai_enabled),
                description = stringResource(R.string.settings_ai_enabled_description),
                checked = isEnabled,
                onCheckedChange = onEnabledChanged
            )

            AnimatedVisibility(
                visible = isEnabled,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)) {
                    // 分隔线
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(1.dp)
                    ) {
                        Spacer(modifier = Modifier.height(1.dp))
                    }

                    // 服务列表标题 + 操作按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_ai_configured_services),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                            TextButton(
                                onClick = onTestAll,
                                contentPadding = PaddingValues(horizontal = Dimens.spacingSm)
                            ) {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.iconXs)
                                )
                                Spacer(modifier = Modifier.width(Dimens.spacingXxs))
                                Text(
                                    text = stringResource(R.string.settings_ai_test_all),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    // 可拖拽排序的服务列表
                    DraggableServiceList(
                        configs = configs,
                        testStates = testStates,
                        onReorder = onReorder,
                        onEditService = onEditService,
                        onRemoveService = onRemoveService,
                        onTestService = onTestService
                    )

                    // 添加服务按钮
                    AddServiceButton(
                        existingProviders = configs.map { it.provider },
                        onAddService = onAddService
                    )

                    // 分隔线
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(1.dp)
                    ) {
                        Spacer(modifier = Modifier.height(1.dp))
                    }

                    // 自动选择开关
                    SettingsSwitchRow(
                        label = stringResource(R.string.settings_ai_auto_select),
                        description = stringResource(R.string.settings_ai_auto_select_description),
                        checked = autoSelect,
                        onCheckedChange = onAutoSelectChanged
                    )
                }
            }
        }
    }
}

// region Draggable Service List

/**
 * 可拖拽排序的服务列表
 */
@Composable
private fun DraggableServiceList(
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
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "item_offset"
            )
            val elevation by animateDpAsState(
                targetValue = if (isDragged) Dimens.spacingSm else 0.dp,
                label = "item_elevation"
            )
            val scale by animateFloatAsState(
                targetValue = if (isDragged) 1.03f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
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

/**
 * 单个服务列表项
 */
@Composable
private fun ServiceListItem(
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
                1.5.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        else
            androidx.compose.foundation.BorderStroke(
                0.5.dp,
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
                    .size(Dimens.spacingLg)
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

// endregion

// region Test Status Indicator

/**
 * 测试状态指示器
 */
@Composable
private fun TestStatusIndicator(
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
                    strokeWidth = Dimens.spacingXxs,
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
                    contentDescription = testState.message,
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// endregion

// region Add Service Button

/**
 * 添加服务按钮（带下拉菜单选择服务商）
 */
@Composable
private fun AddServiceButton(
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
                    shape = RoundedCornerShape(1.dp)
                ) {
                    Spacer(modifier = Modifier.height(1.dp))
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

@Composable
private fun ProviderDropdownItem(
    provider: AIProvider,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column {
                Text(
                    text = stringResource(provider.displayNameRes),
                    style = MaterialTheme.typography.bodyMedium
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
                    .size(Dimens.iconXl)
                    .clip(RoundedCornerShape(Dimens.radiusSm))
                    .background(
                        if (provider.isDomestic)
                            MaterialTheme.colorScheme.tertiaryContainer
                        else
                            MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(provider.displayNameRes).first().toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (provider.isDomestic)
                        MaterialTheme.colorScheme.onTertiaryContainer
                    else
                        MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    )
}

// endregion
