package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.CheckinViewModel

/** EB 签到站点 Logo 地址 */
private const val EB_LOGO_URL = "http://spzz.100101.cn:13000/logo.png"

/**
 * 签到页面（多站点卡片列表）。
 *
 * 每个站点展示为可折叠卡片，包含登录状态、连续签到天数和日历详情。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckinView(
    viewModel: CheckinViewModel = hiltViewModel()
) {
    val sites by viewModel.sites.collectAsState()
    val siteStates by viewModel.siteStates.collectAsState()
    val expandedSiteIds by viewModel.expandedSiteIds.collectAsState()
    val loginLoadState by viewModel.loginLoadState.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // 登录对话框本地状态
    var showLoginDialog by remember { mutableStateOf(false) }
    var loggingInSiteId by remember { mutableStateOf<Long?>(null) }

    // 错误消息处理
    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            val text = when (message) {
                is UiMessage.Resource -> context.getString(message.resId, *message.args.toTypedArray())
                is UiMessage.Raw -> message.text
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    // 登录成功后关闭对话框
    LaunchedEffect(loginLoadState) {
        if (loginLoadState == LoadState.FINISH && showLoginDialog) {
            showLoginDialog = false
            loggingInSiteId = null
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(EB_LOGO_URL)
                                .crossfade(true)
                                .build(),
                            contentDescription = "EB Logo",
                            modifier = Modifier.size(28.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSm))
                        Text(
                            text = stringResource(R.string.checkin_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (sites.isEmpty()) {
            // ===== 空状态 =====
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.checkin_site_no_sites),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // ===== 站点卡片列表 =====
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingSm
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                items(
                    items = sites,
                    key = { it.id }
                ) { site ->
                    val state = siteStates[site.id] ?: return@items
                    val isExpanded = site.id in expandedSiteIds

                    CheckinSiteCard(
                        site = site,
                        state = state,
                        isExpanded = isExpanded,
                        onToggleExpand = { viewModel.toggleExpanded(site.id) },
                        onCheckin = { viewModel.checkin(site.id) },
                        onLoginClick = {
                            loggingInSiteId = site.id
                            showLoginDialog = true
                        },
                        onLogout = { viewModel.logout(site.id) },
                        onPreviousMonth = { viewModel.navigateMonth(site.id, -1) },
                        onNextMonth = { viewModel.navigateMonth(site.id, 1) }
                    )
                }

                // 底部间距
                item { Spacer(modifier = Modifier.height(Dimens.spacingBottomBar)) }
            }
        }
    }

    // 登录对话框
    if (showLoginDialog) {
        LoginDialog(
            loadState = loginLoadState,
            onDismiss = {
                showLoginDialog = false
                loggingInSiteId = null
            },
            onLogin = { username, password ->
                val siteId = loggingInSiteId ?: return@LoginDialog
                viewModel.login(siteId, username, password)
            }
        )
    }

}
