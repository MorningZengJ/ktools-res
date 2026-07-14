package com.morningzeng.ktools.ui.view.holiday

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DragAnchors
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import kotlin.math.roundToInt

/**
 * 可滑动操作的节假日条目组件
 *
 * 支持左滑显示编辑/删除操作按钮。选择模式下滑动功能禁用。
 *
 * @param holiday 节假日实体
 * @param tags 关联标签列表
 * @param dateLine 日期行文案
 * @param secondaryDateLine 副日期行文案
 * @param contextLine 情境行文案
 * @param distance 距离天数
 * @param onDelete 删除回调
 * @param isSelectionMode 是否为选择模式
 * @param onClick 点击回调（用于打开详情页）
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeItem(
    holiday: Holiday,
    tags: List<HolidayTag>,
    dateLine: String,
    secondaryDateLine: String,
    contextLine: String,
    distance: Int,
    onDelete: (Holiday) -> Unit,
    isSelectionMode: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val navController = LocalNavController.current
    val density = LocalDensity.current
    var itemWidth by remember { mutableIntStateOf(0) }
    val endActionWidth = Dimens.swipeActionWidth
    val endActionWidthPx = with(density) { endActionWidth.toPx() }

    val anchors = DraggableAnchors {
        DragAnchors.START at 0f
        DragAnchors.END at -endActionWidthPx
    }

    val state = remember {
        AnchoredDraggableState(
            initialValue = DragAnchors.START,
            anchors = anchors,
        )
    }

    val height = remember { mutableStateOf(0.dp) }

    // 选择模式下自动收起滑动
    LaunchedEffect(isSelectionMode) {
        if (isSelectionMode && state.currentValue == DragAnchors.END) {
            state.animateTo(DragAnchors.START)
        }
    }

    LaunchedEffect(key1 = state.currentValue) {
        if (state.currentValue == DragAnchors.END) {
            state.animateTo(DragAnchors.START)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { itemWidth = it.size.width }
    ) {
        // 操作按钮背景 - 放在右侧（选择模式下隐藏）
        if (!isSelectionMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .requiredWidth(endActionWidth)
                    .requiredHeight(height.value)
                    .clip(RoundedCornerShape(Dimens.radiusLg))
                    .background(MaterialTheme.colorScheme.error),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    modifier = Modifier.requiredWidth((endActionWidth.value / 2).dp),
                    onClick = { navController.navigate(Route.HolidayEditor.createRoute(holiday.id)) }
                ) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_edit),
                        tint = Color.White,
                        modifier = Modifier.size(Dimens.iconMd)
                    )
                }
                IconButton(
                    modifier = Modifier.requiredWidth((endActionWidth.value / 2).dp),
                    onClick = { onDelete(holiday) }
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = Color.White,
                        modifier = Modifier.size(Dimens.iconMd)
                    )
                }
            }
        }

        // 主要内容卡片 - 覆盖在按钮上方
        HolidayCardContent(
            holiday = holiday,
            tags = tags,
            dateLine = dateLine,
            secondaryDateLine = secondaryDateLine,
            contextLine = contextLine,
            distance = distance,
            modifier = Modifier
                .onGloballyPositioned { height.value = with(density) { it.size.height.toDp() } }
                .offset { IntOffset(x = state.requireOffset().roundToInt(), y = 0) }
                .then(
                    if (isSelectionMode) Modifier
                    else Modifier.anchoredDraggable(
                        state = state,
                        orientation = Orientation.Horizontal,
                        flingBehavior = AnchoredDraggableDefaults.flingBehavior(
                            state = state,
                            positionalThreshold = { distance: Float -> distance * 0.5f },
                            animationSpec = androidx.compose.animation.core.spring(
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                                visibilityThreshold = 0.5f
                            ),
                        ),
                    )
                )
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        )
    }
}

/**
 * 虚拟节假日条目组件（不可滑动操作）
 *
 * 用于显示24节气等虚拟条目，不支持编辑/删除操作。
 *
 * @param holiday 节假日实体
 * @param tags 关联标签列表
 * @param dateLine 日期行文案
 * @param secondaryDateLine 副日期行文案
 * @param contextLine 情境行文案
 * @param distance 距离天数
 * @param onClick 点击回调（用于打开详情页）
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Composable
fun VirtualHolidayItem(
    holiday: Holiday,
    tags: List<HolidayTag>,
    dateLine: String,
    secondaryDateLine: String,
    contextLine: String,
    distance: Int,
    onClick: (() -> Unit)? = null,
) {
    HolidayCardContent(
        holiday = holiday,
        tags = tags,
        dateLine = dateLine,
        secondaryDateLine = secondaryDateLine,
        contextLine = contextLine,
        distance = distance,
        modifier = Modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    )
}
