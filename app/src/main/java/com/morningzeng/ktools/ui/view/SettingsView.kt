package com.morningzeng.ktools.ui.view

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.vm.ExportState
import com.morningzeng.ktools.vm.ImportState
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel

/**
 * 设置页面
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@Composable
fun SettingsView(
    mainViewModel: MainViewModel,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val exportState by settingsViewModel.exportState.collectAsState()
    val importState by settingsViewModel.importState.collectAsState()

    // 文件选择器
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                settingsViewModel.importData(uri)
            }
        }
    }

    // 显示导出/导入结果
    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(DrawerNavigationEnum.Settings.title)
    }

    LaunchedEffect(exportState) {
        when (val state = exportState) {
            is ExportState.Success -> {
                snackbarMessage = "导出成功：${state.filePath}"
                settingsViewModel.resetExportState()
            }
            is ExportState.Error -> {
                snackbarMessage = "导出失败：${state.message}"
                settingsViewModel.resetExportState()
            }
            else -> {}
        }
    }

    LaunchedEffect(importState) {
        when (val state = importState) {
            is ImportState.Success -> {
                snackbarMessage = state.result.getMessage()
                settingsViewModel.resetImportState()
            }
            is ImportState.Error -> {
                snackbarMessage = "导入失败：${state.message}"
                settingsViewModel.resetImportState()
            }
            else -> {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "数据管理",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 导出按钮
        Button(
            onClick = { settingsViewModel.exportData() },
            modifier = Modifier.fillMaxWidth(),
            enabled = exportState !is ExportState.Loading
        ) {
            if (exportState is ExportState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.height(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("导出数据")
            }
        }

        // 导入按钮
        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                }
                filePickerLauncher.launch(intent)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = importState !is ImportState.Loading
        ) {
            if (importState is ImportState.Loading) {
                CircularProgressIndicator(modifier = Modifier.height(20.dp))
            } else {
                Text("导入数据")
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 说明文字
        Text(
            text = "导出：将节假日数据和 JustMySocks 配置保存为 JSON 文件\n" +
                    "导入：从 JSON 文件恢复数据（会覆盖现有数据）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    // Snackbar 显示
    snackbarMessage?.let { message ->
        Snackbar(
            modifier = Modifier.padding(16.dp),
            action = {
                Text(
                    text = "确定",
                    color = MaterialTheme.colorScheme.inversePrimary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        ) {
            Text(message)
        }
    }
}
