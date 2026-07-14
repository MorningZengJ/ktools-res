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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.morningzeng.ktools.ui.navigation.AppNavGraph
import com.morningzeng.ktools.ui.navigation.AppNavigationBar
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.ModernTopBar
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.KToolsTheme
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient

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
                // 配置 Coil ImageLoader（支持 HTTP 明文传输）
                setSingletonImageLoaderFactory { context ->
                    ImageLoader.Builder(context)
                        .components {
                            add(OkHttpNetworkFetcherFactory(okHttpClient))
                        }
                        .build()
                }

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

                // 统一的顶级导航回调
                val topLevelNavigate: (String) -> Unit = remember(navController) {
                    { route ->
                        val startRoute = navController.graph.startDestinationRoute
                        if (route == startRoute) {
                            // 返回 start destination：直接 popBackStack 避免 navigate +
                            // launchSingleTop 在 popUpTo 后变成 no-op 导致不重组
                            navController.popBackStack(route, inclusive = false)
                        } else {
                            navController.navigate(route) {
                                popUpTo(startRoute!!) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                }

                // 全屏路由（如裁切页面）隐藏 TopBar 和 BottomBar
                val isFullscreen = remember(currentRoute) {
                    Route.findRoute(currentRoute)?.fullscreen == true
                }

                CompositionLocalProvider(LocalNavController provides navController) {
                    Scaffold(
                        topBar = {
                            if (!isFullscreen) {
                                ModernTopBar(
                                    title = topBarTitle,
                                    titleData = topBarTitleData,
                                    currentRoute = currentRoute,
                                    profileData = profileData,
                                    onNavigate = topLevelNavigate,
                                    onSaveClick = topBarSaveCallback
                                )
                            }
                        },
                        bottomBar = {
                            if (!isFullscreen) {
                                AppNavigationBar(
                                    currentRoute = currentRoute,
                                    onNavigate = topLevelNavigate
                                )
                            }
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

    companion object {
        private val okHttpClient = OkHttpClient.Builder()
            .connectionPool(ConnectionPool(5, 1, java.util.concurrent.TimeUnit.MINUTES))
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.CLEARTEXT))
            .build()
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
