package com.morningzeng.ktools

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.rememberNavController
import com.morningzeng.ktools.ui.navigation.AppNavGraph
import com.morningzeng.ktools.ui.navigation.DrawerContent
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.ModernTopBar
import com.morningzeng.ktools.ui.theme.KToolsTheme
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 权限结果回调，无论授权与否 Worker 均会调度 */ }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermission()
        setContent {
            val settingsViewModel = hiltViewModel<SettingsViewModel>()
            val themeMode by settingsViewModel.themeMode.collectAsState()
            val dynamicColor by settingsViewModel.dynamicColor.collectAsState()

            KToolsTheme(themeMode = themeMode, dynamicColor = dynamicColor) {
                val drawerState = rememberDrawerState(DrawerValue.Closed)
                val coroutineScope = rememberCoroutineScope()
                val viewModel = hiltViewModel<MainViewModel>()
                val topBarTitle by viewModel.topBarTitle.collectAsState()
                val topBarTitleData by viewModel.topBarTitleData.collectAsState()
                val currentRoute by viewModel.currentRoute.collectAsState()
                val navController = rememberNavController()

                CompositionLocalProvider(LocalNavController provides navController) {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = MaterialTheme.colorScheme.surface,
                                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
                            ) {
                                DrawerContent(
                                    viewModel = viewModel,
                                    onNavigate = { route ->
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                        coroutineScope.launch { drawerState.close() }
                                    }
                                )
                            }
                        },
                        content = {
                            Scaffold(
                                topBar = {
                                    ModernTopBar(
                                        title = topBarTitle,
                                        titleData = topBarTitleData,
                                        currentRoute = currentRoute,
                                        onMenuClick = {
                                            coroutineScope.launch { drawerState.open() }
                                        }
                                    )
                                },
                                containerColor = MaterialTheme.colorScheme.background
                            ) { innerPadding ->
                                AppNavGraph(
                                    modifier = Modifier.padding(innerPadding),
                                    mainViewModel = viewModel,
                                    settingsViewModel = settingsViewModel
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    /**
     * 请求通知权限（Android 13+）
     */
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
