package com.morningzeng.ktools.ui.view

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.justmysocks.HistoryHeader
import com.morningzeng.ktools.ui.view.justmysocks.HistoryItem
import com.morningzeng.ktools.ui.view.justmysocks.ProgressCard
import com.morningzeng.ktools.vm.JustMySocksViewModel
import com.morningzeng.ktools.vm.MainViewModel
import kotlinx.coroutines.flow.collectLatest

/**
 * Just My Socks 流量监控页面
 *
 * 主组件，组合各个子组件完成流量监控功能。
 *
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
                is UiMessage.Resource -> appContext.getString(err.resId, *err.args.toTypedArray())
                is UiMessage.Raw -> err.text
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

    val jmsTitle = stringResource(Route.JustMySocks.titleRes)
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
                            fadeIn(animationSpec = androidx.compose.animation.core.tween(300)) togetherWith
                                fadeOut(animationSpec = androidx.compose.animation.core.tween(300))
                        },
                        label = "data_transition"
                    ) { targetData ->
                        ProgressCard(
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
