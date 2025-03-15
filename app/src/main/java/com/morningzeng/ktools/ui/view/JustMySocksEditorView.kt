package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.vm.JustMySocksViewModel
import com.morningzeng.ktools.vm.MainViewModel

/**
 * @author Morning Zeng
 * @since 2025-03-13
 */
@Composable
fun JustMySocksEditorView(
    mainViewModel: MainViewModel,
    viewModel: JustMySocksViewModel = hiltViewModel()
) {
    val navController = mainViewModel.navController()
    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle("编辑 Just My Socks 配置")
        viewModel.refreshTrigger.collect { viewModel.execute() }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val config by viewModel.config.collectAsState()

        config?.let {
            var host by remember { mutableStateOf(it.host) }
            var service by remember { mutableStateOf(it.service) }
            var id by remember { mutableStateOf(it.id) }

            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("host") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = service,
                onValueChange = { service = it },
                label = { Text("service") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = id,
                onValueChange = { id = it },
                label = { Text("id") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = {
                    it.host = host
                    it.service = service
                    it.id = id
                    viewModel.triggerRefresh()
                    navController.popBackStack()
                }) {
                    Icon(Icons.Filled.Done, contentDescription = "Save")
                    Text("保存")
                }
            }
        }
    }
}