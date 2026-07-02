package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.SiteCheckinState
import kotlin.math.roundToInt

/**
 * 可拖拽排序的签到站点列表
 *
 * @author Morning Zeng
 * @since 2026-07-02
 */
@Composable
fun DraggableCheckinList(
    sites: List<CheckinSite>,
    siteStates: Map<Long, SiteCheckinState>,
    expandedSiteIds: Set<Long>,
    isEditMode: Boolean,
    onToggleExpand: (Long) -> Unit,
    onCheckin: (Long) -> Unit,
    onLoginClick: (Long) -> Unit,
    onLogout: (Long) -> Unit,
    onCopy: (CheckinSite) -> Unit,
    onEdit: (CheckinSite) -> Unit,
    onDelete: (CheckinSite) -> Unit,
    onReorder: (List<CheckinSite>) -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (sites.isEmpty()) {
        return
    }

    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd),
        modifier = modifier.fillMaxWidth()
    ) {
        itemsIndexed(
            items = sites,
            key = { _, site -> site.id }
        ) { index, site ->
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
            val scale by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (isDragged) 1.02f else 1f,
                animationSpec = spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
                label = "item_scale"
            )

            val state = siteStates[site.id] ?: SiteCheckinState()
            val isExpanded = site.id in expandedSiteIds

            CheckinSiteCard(
                site = site,
                state = state,
                isExpanded = isExpanded,
                onToggleExpand = { onToggleExpand(site.id) },
                onCheckin = { onCheckin(site.id) },
                onLoginClick = { onLoginClick(site.id) },
                onLogout = { onLogout(site.id) },
                onCopy = { onCopy(site) },
                isEditMode = isEditMode,
                onEdit = { onEdit(site) },
                onDelete = { onDelete(site) },
                onDragStart = {
                    draggedIndex = index
                    dragOffsetY = 0f
                },
                onDrag = { delta ->
                    dragOffsetY += delta
                    val targetIndex = (index + (dragOffsetY / 72).roundToInt())
                        .coerceIn(0, sites.size - 1)
                    if (targetIndex != draggedIndex && draggedIndex >= 0) {
                        val mutable = sites.toMutableList()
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
                },
                isDragged = isDragged,
                dragOffsetY = offsetY,
                onLongClick = onLongClick,
                modifier = if (isDragged) {
                    Modifier.offset { androidx.compose.ui.unit.IntOffset(0, offsetY.roundToPx()) }
                } else {
                    Modifier
                }
            )
        }

        item { Spacer(modifier = Modifier.height(Dimens.spacingBottomBar)) }
    }
}
