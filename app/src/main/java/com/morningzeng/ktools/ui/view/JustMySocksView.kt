package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.morningzeng.ktools.vm.JustMySocksViewModel
import kotlinx.coroutines.flow.collectLatest

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JustMySocksView(navController: NavHostController, viewModel: JustMySocksViewModel) {
    Box(modifier = Modifier.fillMaxSize()) {
        var requestCount by remember { mutableIntStateOf(0) }
        var error by remember { mutableStateOf<String?>(null) }
        var showError by remember { mutableStateOf(false) }
        LaunchedEffect(requestCount) {
            viewModel.error.collectLatest { err ->
                error = err
                showError = true
            }
        }
        if (showError) {
            BasicAlertDialog(
                onDismissRequest = { showError = false },
                content = { Text(error!!) },
            )
        }
    }
}