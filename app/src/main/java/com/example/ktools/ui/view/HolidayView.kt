package com.example.ktools.ui.view

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ktools.enums.DragAnchors
import com.example.ktools.model.HolidayDTO
import kotlin.math.roundToInt

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayView() {
    fun getHolidayData(): List<HolidayDTO> {
        return listOf(
            HolidayDTO(title = "元旦", day = 1, month = 1),
        )
    }

    var holidays by remember { mutableStateOf(getHolidayData()) }
    // 刷新状态
    var refreshing by remember { mutableStateOf(false) }
    // 下拉刷新状态
    val pullRefreshState = rememberPullToRefreshState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(isRefreshing = refreshing, state = pullRefreshState) {
                holidays = getHolidayData() + holidays
                refreshing = false
            }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(items = holidays) { holiday ->
                SwipeItem(holiday)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeItem(holiday: HolidayDTO) {
    val density = LocalDensity.current
    var itemWidth by remember { mutableIntStateOf(0) }
    val endActionWidth = 120.dp
    val endActionWidthPx = with(density) { endActionWidth.toPx() }
    val anchors = DraggableAnchors {
        DragAnchors.START at 0f
        DragAnchors.END at -endActionWidthPx
    }
    val state = remember {
        AnchoredDraggableState(
            initialValue = DragAnchors.START,
            anchors = anchors,
            positionalThreshold = { distance: Float -> distance * 0.5f },
            velocityThreshold = { with(density) { 100.dp.toPx() } },
            snapAnimationSpec = spring(
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = 0.5f
            ),
            decayAnimationSpec = exponentialDecay(),
        )
    }

    LaunchedEffect(key1 = state.currentValue) {
        if (state.currentValue == DragAnchors.END) {
            state.animateTo(DragAnchors.START)
        }
    }

    Box(modifier = Modifier
        .fillMaxWidth()
        .onGloballyPositioned { itemWidth = it.size.width }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.LightGray)
                .padding(16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {

            }) {
                Icon(
                    Icons.Outlined.Edit,
                    contentDescription = "Edit",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = {

            }) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Card(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = state.requireOffset().roundToInt(),
                            y = 0
                        )
                    }
                    .anchoredDraggable(state, Orientation.Horizontal)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.MailOutline,
                        contentDescription = "",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(
                                CircleShape
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = holiday.title,
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 14.sp
                        )
                        Text(
                            text = holiday.desc(),
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}