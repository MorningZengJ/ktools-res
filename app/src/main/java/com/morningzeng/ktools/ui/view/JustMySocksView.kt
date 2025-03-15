package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.ui.compose.DraggableFloatingButton
import com.morningzeng.ktools.ui.compose.LinearProgressIndicatorText
import com.morningzeng.ktools.vm.JustMySocksViewModel
import com.morningzeng.ktools.vm.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JustMySocksView(
    mainViewModel: MainViewModel,
    viewModel: JustMySocksViewModel = hiltViewModel()
) {
    val navController = mainViewModel.navController()
    Box(modifier = Modifier.fillMaxSize()) {
        var error by remember { mutableStateOf<String?>(null) }
        var showError by remember { mutableStateOf(false) }
        LaunchedEffect(error) {
            viewModel.error.collectLatest { err ->
                error = err
                showError = true
            }
        }
        if (showError) {
            BasicAlertDialog(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                onDismissRequest = { showError = false },
                content = {
                    Box(
                        modifier = Modifier
                            .height(300.dp)
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(error!!)
                    }
                },
            )
        }

        val data by viewModel.data.collectAsState()
        val refreshState by viewModel.refreshing.collectAsState()
        val loadState by viewModel.loadState.collectAsState()
        if (!refreshState && loadState == LoadState.LOADING) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center)
            )
        }
        val pullRefreshState = rememberPullToRefreshState()
        LaunchedEffect(Unit) {
            mainViewModel.modifyTopBarTitle(DrawerNavigationEnum.JustMySocks.title)
            viewModel.refreshTrigger.collect {
                viewModel.execute()
            }
        }
        PullToRefreshBox(
            modifier = Modifier.align(Alignment.TopCenter),
            state = pullRefreshState,
            isRefreshing = refreshState,
            onRefresh = { viewModel.refresh() }
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    ProgressCompose(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp), data
                    )
                }
            }
        }
        DraggableFloatingButton(modifier = Modifier, onClick = {
            navController.navigate("just_my_socks_editor")
        }) {
            Icon(Icons.Outlined.Edit, contentDescription = "Add")
        }
    }
}

@Composable
fun ProgressCompose(modifier: Modifier = Modifier, data: JustMySocksDTO) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LinearProgressIndicatorText(data.progress())
        var countdown by remember { mutableLongStateOf(data.countdown()) }
        LaunchedEffect(Unit) {
            while (true) {
                countdown--
                delay(1000)
            }
        }
        Text(data.toString(countdown))
    }
}