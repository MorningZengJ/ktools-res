package com.morningzeng.ktools.ui.view

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DragAnchors
import com.morningzeng.ktools.enums.HolidayType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import com.morningzeng.ktools.vm.HolidayViewModel
import com.morningzeng.ktools.vm.MainViewModel
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * 节假日列表页面
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayView(
    mainViewModel: MainViewModel,
    viewModel: HolidayViewModel = hiltViewModel()
) {
    val navController = mainViewModel.navController()
    val holidays by viewModel.displayHolidays.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedTypes by viewModel.selectedTypes.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val isFiltering by viewModel.isFiltering.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle("${ChineseCalendar(LocalDate.now())}")
        viewModel.refreshTrigger.collect {
            viewModel.refresh()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PullToRefreshBox(
            modifier = Modifier.align(Alignment.TopCenter),
            state = pullRefreshState,
            isRefreshing = refreshing,
            onRefresh = { viewModel.refresh() }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.spacingMd,
                    end = Dimens.spacingMd,
                    top = Dimens.spacingSm,
                    bottom = 100.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                item {
                    HolidaySearchBar(
                        query = searchQuery,
                        onQueryChange = viewModel::updateSearchQuery,
                        onClearClick = viewModel::clearSearch
                    )
                }

                item {
                    HolidayTypeFilter(
                        selectedTypes = selectedTypes,
                        onTypeToggle = viewModel::toggleType
                    )
                }

                if (isSearching || isFiltering) {
                    item {
                        SearchResultCount(
                            count = holidays.size,
                            isSearching = true
                        )
                    }
                }

                itemsIndexed(
                    items = holidays,
                    key = { _: Int, item: Holiday -> item.id }
                ) { index, holiday ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = AnimationDurations.listItemDuration,
                                delayMillis = index * AnimationDurations.listItemDelay
                            )
                        ) + slideInVertically(
                            animationSpec = tween(
                                durationMillis = AnimationDurations.listItemDuration,
                                delayMillis = index * AnimationDurations.listItemDelay
                            ),
                            initialOffsetY = { it / 2 }
                        )
                    ) {
                        if (holiday.id < 0) {
                            VirtualHolidayItem(holiday)
                        } else {
                            SwipeItem(navController, holiday, viewModel)
                        }
                    }
                }
            }

            DraggableFloatingButton(
                modifier = Modifier,
                onClick = { navController.navigate("holiday_editor") }
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add),
                    tint = Color.White
                )
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeItem(
    navController: NavHostController,
    holiday: Holiday,
    viewModel: HolidayViewModel
) {
    val context = LocalContext.current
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
            positionalThreshold = { distance: Float -> distance * 0.5f },
            velocityThreshold = { with(density) { 100.dp.toPx() } },
            snapAnimationSpec = spring(
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = 0.5f
            ),
            decayAnimationSpec = exponentialDecay(),
        )
    }

    val height = remember { mutableStateOf(0.dp) }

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
        // 操作按钮背景 - 放在右侧
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .requiredWidth(endActionWidth)
                .requiredHeight(height.value)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.error),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                modifier = Modifier.requiredWidth((endActionWidth.value / 2).dp),
                onClick = { navController.navigate("holiday_editor?${holiday.id}") }
            ) {
                Icon(
                    Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.cd_edit),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                modifier = Modifier.requiredWidth((endActionWidth.value / 2).dp),
                onClick = { viewModel.deleteHoliday(holiday) }
            ) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 主要内容卡片 - 覆盖在按钮上方
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { height.value = with(density) { it.size.height.toDp() } }
                .offset { IntOffset(x = state.requireOffset().roundToInt(), y = 0) }
                .anchoredDraggable(state, Orientation.Horizontal)
                .shadow(
                    elevation = 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                    spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 类型图标
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = holiday.holidayType.painter(),
                    contentDescription = holiday.holidayType.desc,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // 文字内容
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = holiday.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = viewModel.calendarService.getDescription(
                        context,
                        holiday.title,
                        holiday.year,
                        holiday.month,
                        holiday.day,
                        holiday.calendarType
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 距离天数
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${viewModel.calendarService.calculateDistance(holiday.year, holiday.month, holiday.day, holiday.calendarType)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = stringResource(R.string.label_day),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 虚拟节假日条目组件（不可滑动操作）
 *
 * 用于显示24节气等虚拟条目，不支持编辑/删除操作。
 *
 * @author Morning Zeng
 * @since 2025-06-02
 */
@Composable
fun VirtualHolidayItem(holiday: Holiday) {
    val context = LocalContext.current
    val viewModel: HolidayViewModel = hiltViewModel()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 类型图标
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = holiday.holidayType.painter(),
                contentDescription = holiday.holidayType.desc,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // 文字内容
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = holiday.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = viewModel.calendarService.getDescription(
                    context,
                    holiday.title,
                    holiday.year,
                    holiday.month,
                    holiday.day,
                    holiday.calendarType
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 距离天数
        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "${viewModel.calendarService.calculateDistance(holiday.year, holiday.month, holiday.day, holiday.calendarType)}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Light
            )
            Text(
                text = stringResource(R.string.label_day),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 搜索框组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun HolidaySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    val elevation by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 0.dp,
        animationSpec = tween(200),
        label = "search_elevation"
    )

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = elevation,
                shape = RoundedCornerShape(Dimens.radiusLg),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            ),
        placeholder = {
            Text(
                text = stringResource(R.string.search_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                IconButton(onClick = onClearClick) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { /* 隐藏键盘 */ }),
        shape = RoundedCornerShape(Dimens.radiusLg),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    )
}

/**
 * 搜索结果计数组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun SearchResultCount(
    count: Int,
    isSearching: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isSearching,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Text(
            text = if (count > 0) {
                stringResource(R.string.search_results_count, count)
            } else {
                stringResource(R.string.search_no_results)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = Dimens.spacingXs)
        )
    }
}

/**
 * 类型筛选器组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun HolidayTypeFilter(
    selectedTypes: Set<HolidayType>,
    onTypeToggle: (HolidayType) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        contentPadding = PaddingValues(vertical = Dimens.spacingXs)
    ) {
        items(HolidayType.entries) { type ->
            HolidayTypeChip(
                type = type,
                isSelected = selectedTypes.contains(type),
                onClick = { onTypeToggle(type) }
            )
        }
    }
}

/**
 * 类型筛选 Chip 组件
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Composable
fun HolidayTypeChip(
    type: HolidayType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chip_scale"
    )

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier
            .semantics { selected = isSelected }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        label = {
            Text(
                text = stringResource(type.descResId),
                style = MaterialTheme.typography.labelMedium
            )
        },
        leadingIcon = {
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconXs)
                )
            }
        },
        shape = RoundedCornerShape(Dimens.radiusSm),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent,
            enabled = true,
            selected = isSelected
        )
    )
}
