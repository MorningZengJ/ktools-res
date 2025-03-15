package com.morningzeng.ktools.ui.view

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.morningzeng.ktools.enums.DragAnchors
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.utils.ChineseCalendar
import com.morningzeng.ktools.vm.HolidayViewModel
import com.morningzeng.ktools.vm.MainViewModel
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayView(mainViewModel: MainViewModel, viewModel: HolidayViewModel = hiltViewModel()) {
    val navController = mainViewModel.navController()
    // holidays状态变量，用于存储节假日列表，remember 用于在重组（recomposition） 时记住这个状态
    val holidays by viewModel.allHoliday.collectAsState()
    // 刷新状态
    val refreshing by viewModel.refreshing.collectAsState()
    // 下拉刷新状态
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle("${ChineseCalendar(LocalDate.now())}")
        viewModel.refreshTrigger.collect {
            viewModel.refresh()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            modifier = Modifier.align(Alignment.TopCenter),
            state = pullRefreshState,
            isRefreshing = refreshing,
            onRefresh = { viewModel.refresh() }
        ) {
            // LazyColumn 是一个可滚动的列表，类似于 RecyclerView，但更高效
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items = holidays) { holiday ->
                    SwipeItem(navController, holiday, viewModel)
                }
            }
            DraggableFloatingButton(modifier = Modifier, onClick = {
                navController.navigate("holiday_editor")
            }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add")
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeItem(navController: NavHostController, holiday: Holiday, viewModel: HolidayViewModel) {
    // 获取当前屏幕的密度，用于进行像素和 dp 之间的转换。
    val density = LocalDensity.current
    var itemWidth by remember { mutableIntStateOf(0) }
    val endActionWidth = 120.dp
    val endActionWidthPx = with(density) { endActionWidth.toPx() }
    // 拖动操作的锚点
    val anchors = DraggableAnchors {
        DragAnchors.START at 0f
        DragAnchors.END at -endActionWidthPx
    }
    val state = remember {
        // 管理锚点拖动的状态
        AnchoredDraggableState(
            initialValue = DragAnchors.START,
            anchors = anchors,
            // 设置位置阈值，当拖动距离超过一半时，会触发切换到下一个锚点。
            positionalThreshold = { distance: Float -> distance * 0.5f },
            // 设置速度阈值，当拖动速度超过这个值时，也会触发切换到下一个锚点。
            velocityThreshold = { with(density) { 100.dp.toPx() } },
            // 设置吸附动画的参数。
            snapAnimationSpec = spring(
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = 0.5f
            ),
            // 设置衰减动画的参数。
            decayAnimationSpec = exponentialDecay(),
        )
    }
    val height = remember { mutableStateOf(0.dp) }

    // 用于在协程中执行副作用操作，当 state.currentValue 改变时，会重新执行其中的代码
    LaunchedEffect(key1 = state.currentValue) {
        if (state.currentValue == DragAnchors.END) {
            state.animateTo(DragAnchors.START)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { itemWidth = it.size.width }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { height.value = with(density) { it.size.height.toDp() } }
                .offset {
                    IntOffset(
                        x = state.requireOffset().roundToInt(),
                        y = 0
                    )
                }
                .anchoredDraggable(state, Orientation.Horizontal)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = holiday.holidayType.painter(),
                contentDescription = holiday.holidayType.desc,
                tint = Color.Unspecified,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = holiday.title,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = holiday.desc(),
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 12.sp
                )
            }
        }
        Row(
            modifier = Modifier
                .requiredWidth(endActionWidth)
                .requiredHeight(height.value)
                // 将按钮组偏移到右侧，完全隐藏
                .offset { IntOffset(x = itemWidth + state.requireOffset().roundToInt(), y = 0) },
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                modifier = Modifier.requiredWidth((endActionWidth.value / 2).dp),
                onClick = {
                    navController.navigate("holiday_editor?${holiday.id}")
                }) {
                Icon(
                    Icons.Outlined.Edit,
                    contentDescription = "Edit",
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
            IconButton(
                modifier = Modifier.requiredWidth((endActionWidth.value / 2).dp),
                onClick = {
                    viewModel.deleteHoliday(holiday)
                }) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }

        }
    }
}