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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.morningzeng.ktools.ui.navigation.AppNavGraph
import com.morningzeng.ktools.ui.navigation.AppNavigationBar
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.ModernTopBar
import com.morningzeng.ktools.ui.theme.KToolsTheme
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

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
            val themePreset by settingsViewModel.themePreset.collectAsState()
            val customColor by settingsViewModel.customColor.collectAsState()
            val glassEffect by settingsViewModel.glassEffect.collectAsState()

            KToolsTheme(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                themePreset = themePreset,
                customColor = customColor,
                glassEffect = glassEffect
            ) {
                val viewModel = hiltViewModel<MainViewModel>()
                val topBarTitle by viewModel.topBarTitle.collectAsState()
                val topBarTitleData by viewModel.topBarTitleData.collectAsState()
                val currentRoute by viewModel.currentRoute.collectAsState()
                val profileData by viewModel.profileData.collectAsState()
                val topBarSaveCallback by viewModel.topBarSaveCallback.collectAsState()
                val navController = rememberNavController()

                // 跟踪当前路由
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                LaunchedEffect(navBackStackEntry) {
                    viewModel.updateCurrentRoute(navBackStackEntry?.destination?.route)
                }

                CompositionLocalProvider(LocalNavController provides navController) {
                    Scaffold(
                        topBar = {
                            ModernTopBar(
                                title = topBarTitle,
                                titleData = topBarTitleData,
                                currentRoute = currentRoute,
                                profileData = profileData,
                                onNavigate = { route ->
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onSaveClick = topBarSaveCallback
                            )
                        },
                        bottomBar = {
                            AppNavigationBar(
                                currentRoute = currentRoute,
                                onNavigate = { route ->
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.background
                    ) { innerPadding ->
                        AppNavGraph(
                            modifier = Modifier.padding(innerPadding),
                            settingsViewModel = settingsViewModel
                        )
                    }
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
