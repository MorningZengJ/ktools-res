package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.vm.MainViewModel

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
@Composable
fun SettingsView(mainViewModel: MainViewModel) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LaunchedEffect(Unit) { mainViewModel.modifyTopBarTitle(DrawerNavigationEnum.Settings.title) }
        Text(text = "设置页面")
    }
}