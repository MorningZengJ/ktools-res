package com.morningzeng.ktools.ui.view

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.model.entity.JustMySocksHistory
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.*
import com.morningzeng.ktools.utils.sizeHumanReadable
import com.morningzeng.ktools.vm.JustMySocksViewModel
import com.morningzeng.ktools.vm.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JustMySocksView(
    viewModel: JustMySocksViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val navController = LocalNavController.current
    var error by remember { mutableStateOf<String?>(null) }
    var showError by remember { mutableStateOf(false) }
    val appContext = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(error) {
        viewModel.error.collectLatest { err ->
            error = when (err) {
                is com.morningzeng.ktools.model.seal.UiMessage.Resource -> appContext.getString(err.resId, *err.args.toTypedArray())
                is com.morningzeng.ktools.model.seal.UiMessage.Raw -> err.text
            }
            showError = true
        }
    }

    val data by viewModel.data.collectAsState()
    val refreshState by viewModel.refreshing.collectAsState()
    val loadState by viewModel.loadState.collectAsState()
    val history by viewModel.history.collectAsState()
    val isFromCache by viewModel.isFromCache.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()

    val jmsTitle = stringResource(DrawerNavigationEnum.JustMySocks.titleRes)
    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(jmsTitle)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 错误对话框
        if (showError) {
            AlertDialog(
                onDismissRequest = { showError = false },
                title = {
                    Text(
                        text = stringResource(R.string.jms_error_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                },
                text = {
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showError = false }) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(Dimens.radiusXl)
            )
        }

        // 首次加载状态（无缓存时）
        AnimatedVisibility(
            visible = !refreshState && loadState == LoadState.LOADING && !isFromCache,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = Dimens.progressIndicatorStrokeWidthSmall
                )
            }
        }

        PullToRefreshBox(
            modifier = Modifier.align(Alignment.TopCenter),
            state = pullRefreshState,
            isRefreshing = refreshState,
            onRefresh = { viewModel.refresh() }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                item {
                    // 主数据卡片，带动画过渡
                    AnimatedContent(
                        targetState = data,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(300)) togetherWith
                                fadeOut(animationSpec = tween(300))
                        },
                        label = "data_transition"
                    ) { targetData ->
                        ProgressCompose(
                            modifier = Modifier.fillMaxWidth(),
                            data = targetData,
                            isFromCache = isFromCache
                        )
                    }
                }

                // 历史记录
                if (history.size > 1) {
                    item {
                        HistoryHeader(count = history.size - 1)
                    }
                    items(
                        items = history.drop(1), // 跳过最新一条（已在主卡片展示）
                        key = { it.id }
                    ) { record ->
                        HistoryItem(
                            record = record,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        DraggableFloatingButton(
            onClick = { navController.navigate(Route.JustMySocksEditor.createRoute()) }
        ) {
            Icon(
                Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.cd_edit),
                tint = Color.White
            )
        }
    }
}

@Composable
fun ProgressCompose(
    modifier: Modifier = Modifier,
    data: JustMySocksDTO,
    isFromCache: Boolean = false
) {
    // 进度条动画
    val animatedProgress by animateFloatAsState(
        targetValue = data.progress().toFloat(),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "progress_animation"
    )

    Card(
        modifier = modifier
            .shadow(
                elevation = Dimens.cardElevation,
                shape = RoundedCornerShape(Dimens.radius2xl),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
            ),
        shape = RoundedCornerShape(Dimens.radius2xl),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
        ) {
            // 标题行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.jms_traffic_usage),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                AnimatedVisibility(
                    visible = isFromCache,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 2 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 2 })
                ) {
                    SuggestionChip(
                        onClick = {},
                        label = {
                            Text(
                                text = stringResource(R.string.jms_cached),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        shape = RoundedCornerShape(Dimens.radiusSm)
                    )
                }
            }

            // 进度指示器
            Box(
                modifier = Modifier
                    .size(Dimens.progressIndicatorSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .size(Dimens.progressIndicatorInnerSize)
                        .padding(Dimens.spacingSm),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = Dimens.progressIndicatorStrokeWidth
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = stringResource(R.string.jms_traffic_used),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 详细信息
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                InfoRow(
                    label = stringResource(R.string.jms_traffic_total),
                    value = data.total(),
                    icon = "↑"
                )
                InfoRow(
                    label = stringResource(R.string.jms_traffic_used),
                    value = data.used(),
                    icon = "↓"
                )
                InfoRow(
                    label = stringResource(R.string.jms_traffic_remaining),
                    value = data.remaining(),
                    icon = "→"
                )
            }

            // 倒计时
            var countdown by remember(data.reset) { mutableLongStateOf(data.countdown()) }
            LaunchedEffect(data.reset) {
                while (true) {
                    countdown--
                    delay(1000)
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = Dimens.spacingSm),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 重置倒计时
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.jms_traffic_reset),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(Dimens.spacingXs))
                Text(
                    text = formatCountdown(androidx.compose.ui.platform.LocalContext.current, countdown),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun HistoryHeader(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Dimens.spacingSm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.jms_history_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = stringResource(R.string.jms_history_count, count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HistoryItem(
    record: JustMySocksHistory,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val queryTime = remember(record.queriedAt) { dateFormat.format(Date(record.queriedAt)) }
    val progress = remember(record) {
        if (record.total <= 0L) 0f else record.counter.toFloat() / record.total.toFloat()
    }

    Card(
        modifier = modifier
            .shadow(
                elevation = Dimens.cardElevationLow,
                shape = RoundedCornerShape(Dimens.radiusLg),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f)
            ),
        shape = RoundedCornerShape(Dimens.radiusLg),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
                Text(
                    text = queryTime,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.jms_history_detail,
                        record.counter.sizeHumanReadable(),
                        record.total.sizeHumanReadable()
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    icon: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            Text(
                text = icon,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatCountdown(context: android.content.Context, seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60

    return when {
        days > 0 -> context.getString(com.morningzeng.ktools.R.string.jms_time_days_hours, days, hours)
        hours > 0 -> context.getString(com.morningzeng.ktools.R.string.jms_time_hours_minutes, hours, minutes)
        minutes > 0 -> context.getString(com.morningzeng.ktools.R.string.jms_time_minutes_seconds, minutes, secs)
        else -> context.getString(com.morningzeng.ktools.R.string.jms_time_seconds, secs)
    }
}
