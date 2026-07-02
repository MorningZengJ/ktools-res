package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.checkin.DraggableCheckinList
import com.morningzeng.ktools.ui.view.checkin.EditSiteDialog
import com.morningzeng.ktools.vm.CheckinViewModel

/**
 * 签到页面（多站点卡片列表）。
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
    val isEditMode by viewModel.isEditMode.collectAsState()
    val editingSite by viewModel.editingSite.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // 登录对话框本地状态
    var showLoginDialog by remember { mutableStateOf(false) }
    var loggingInSiteId by remember { mutableStateOf<Long?>(null) }

    // 删除确认对话框本地状态
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var siteToDelete by remember { mutableStateOf<CheckinSite?>(null) }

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
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSm))
                        Text(
                            text = stringResource(R.string.checkin_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                },
                actions = {
                    if (isEditMode) {
                        TextButton(onClick = { viewModel.setEditMode(false) }) {
                            Text(stringResource(R.string.checkin_done))
                        }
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
            DraggableCheckinList(
                sites = sites,
                siteStates = siteStates,
                expandedSiteIds = expandedSiteIds,
                isEditMode = isEditMode,
                onToggleExpand = { viewModel.toggleExpanded(it) },
                onCheckin = { viewModel.checkin(it) },
                onLoginClick = {
                    loggingInSiteId = it
                    showLoginDialog = true
                },
                onLogout = { viewModel.logout(it) },
                onCopy = { viewModel.copySite(it) },
                onEdit = { viewModel.startEdit(it) },
                onDelete = { siteToDelete = it; showDeleteConfirm = true },
                onReorder = { viewModel.reorderSites(it) },
                onLongClick = { viewModel.setEditMode(true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }

    // 编辑站点对话框
    if (editingSite != null) {
        var name by remember(editingSite) { mutableStateOf(editingSite!!.name) }
        var baseUrl by remember(editingSite) { mutableStateOf(editingSite!!.baseUrl) }
        var description by remember(editingSite) { mutableStateOf(editingSite!!.description) }

        EditSiteDialog(
            initialName = name,
            initialBaseUrl = baseUrl,
            initialDescription = description,
            onDismiss = { viewModel.cancelEdit() },
            onConfirm = { n, u, d -> viewModel.saveEdit(n, u, d) }
        )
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

    // 删除站点确认对话框
    if (showDeleteConfirm) {
        val site = siteToDelete
        if (site != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text(stringResource(R.string.checkin_delete_title)) },
                text = { Text(stringResource(R.string.checkin_delete_confirm, site.name)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirm = false
                            siteToDelete = null
                            viewModel.deleteSite(site)
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text(stringResource(R.string.checkin_delete_button)) }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
    }

}
